package com.tonga.satsia.presence;

import com.tonga.satsia.person.Person;
import com.tonga.satsia.person.PersonRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PresenceService {
  private final PresenceRepository presence;
  private final PersonRepository persons;
  private final Clock clock;

  public PresenceService(PresenceRepository presence, PersonRepository persons, Clock clock) {
    this.presence = presence;
    this.persons = persons;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<PresenceRow> dayRows(LocalDate date) {
    return dayRows(date, clock.instant());
  }

  @Transactional(readOnly = true)
  public List<PresenceRow> dayRows(LocalDate date, Instant now) {
    Map<PersonPeriod, Presence> records = new HashMap<>();
    for (Presence entry : presence.findByPresenceDate(date)) {
      records.put(new PersonPeriod(entry.getPerson().getId(), entry.getPeriod()), entry);
    }
    List<PresenceRow> rows = new ArrayList<>();
    for (Person person : persons.findAllByOrderByLastNameAscFirstNameAsc()) {
      if (date.isBefore(person.getCreatedAt().atZone(clock.getZone()).toLocalDate())) {
        continue;
      }
      for (Period period : Period.values()) {
        rows.add(
            toRow(person, date, period, records.get(new PersonPeriod(person.getId(), period)), now));
      }
    }
    return rows;
  }

  @Transactional(readOnly = true)
  public List<PresenceRow> personHistory(long personId) {
    Instant now = clock.instant();
    Person person = persons.findById(personId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Person not found"));
    return presence.findByPersonIdOrderByPresenceDateDescPeriodAsc(personId).stream()
        .map(entry -> toRow(person, entry.getPresenceDate(), entry.getPeriod(), entry, now))
        .toList();
  }

  @Transactional(readOnly = true)
  public Set<LocalDate> recordedDates(LocalDate first, LocalDate last) {
    return presence.findRecordedDates(first, last);
  }

  public LocalDate today() {
    return LocalDate.now(clock);
  }

  private PresenceRow toRow(
      Person person, LocalDate date, Period period, Presence entry, Instant now) {
    if (!PresencePolicy.isWorkday(date)) {
      return row(person, date, period, entry, AttendanceState.WEEKEND);
    }
    if (entry != null && !entry.isOpen()) {
      return switch (entry.getStatus()) {
        case PRESENT -> row(person, date, period, entry, AttendanceState.PRESENT);
        case LATE -> row(person, date, period, entry, AttendanceState.LATE);
        case EARLY_EXIT -> row(person, date, period, entry, AttendanceState.EARLY_EXIT);
      };
    }
    Instant periodEnd = date.atTime(period.getEnd()).atZone(clock.getZone()).toInstant();
    Instant periodStart = date.atTime(period.getStart()).atZone(clock.getZone()).toInstant();
    if (entry != null) {
      return row(
          person,
          date,
          period,
          entry,
          !now.isBefore(periodEnd) ? AttendanceState.MISSING_EXIT : AttendanceState.CHECKED_IN);
    }
    if (now.isBefore(periodStart)) {
      return row(person, date, period, null, AttendanceState.UPCOMING);
    }
    if (now.isBefore(periodEnd)) {
      return row(person, date, period, null, AttendanceState.NOT_CHECKED_IN);
    }
    return row(person, date, period, null, AttendanceState.ABSENT);
  }

  private PresenceRow row(
      Person person, LocalDate date, Period period, Presence entry, AttendanceState state) {
    return new PresenceRow(
        person,
        date,
        period,
        entry == null ? null : entry.getCheckIn(),
        entry == null ? null : entry.getCheckOut(),
        state,
        clock.getZone());
  }

  private record PersonPeriod(long personId, Period period) {}
}
