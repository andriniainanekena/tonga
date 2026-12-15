package com.tonga.satsia.presence;

import com.tonga.satsia.person.Person;
import com.tonga.satsia.person.PersonRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    Map<String, Presence> records = new HashMap<>();
    for (Presence entry : presence.findByPresenceDate(date)) {
      records.put(key(entry.getPerson().getId(), entry.getPeriod()), entry);
    }
    List<PresenceRow> rows = new ArrayList<>();
    for (Person person : persons.findAllByOrderByLastNameAscFirstNameAsc()) {
      if (date.isBefore(person.getCreatedAt().atZone(clock.getZone()).toLocalDate())) {
        continue;
      }
      for (Period period : Period.values()) {
        rows.add(toRow(person, date, period, records.get(key(person.getId(), period))));
      }
    }
    return rows;
  }

  @Transactional(readOnly = true)
  public List<PresenceRow> personHistory(long personId) {
    Person person = persons.findById(personId).orElseThrow();
    return presence.findByPersonIdOrderByPresenceDateDescPeriodAsc(personId).stream()
        .map(entry -> toRow(person, entry.getPresenceDate(), entry.getPeriod(), entry))
        .toList();
  }

  @Transactional(readOnly = true)
  public Set<LocalDate> recordedDates(LocalDate first, LocalDate last) {
    return presence.findByPresenceDateBetweenOrderByPresenceDateAsc(first, last).stream()
        .map(Presence::getPresenceDate)
        .collect(Collectors.toSet());
  }

  public LocalDate today() {
    return LocalDate.now(clock);
  }

  public Period selectedPeriod() {
    LocalTime now = LocalTime.now(clock);
    return now.isBefore(Period.AFTERNOON.getStart()) ? Period.MORNING : Period.AFTERNOON;
  }

  public PresenceRow toRow(Person person, LocalDate date, Period period, Presence entry) {
    Instant now = clock.instant();
    if (!PresencePolicy.isWorkday(date)) {
      return row(person, date, period, entry, "Weekend", "neutral");
    }
    if (entry != null && !entry.isOpen()) {
      return switch (entry.getStatus()) {
        case PRESENT -> row(person, date, period, entry, "Present", "success");
        case LATE -> row(person, date, period, entry, "Late", "warning");
        case EARLY_EXIT -> row(person, date, period, entry, "Early exit", "danger");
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
          !now.isBefore(periodEnd) ? "Missing exit" : "Checked in",
          "info");
    }
    if (now.isBefore(periodStart)) {
      return row(person, date, period, null, "Upcoming", "neutral");
    }
    if (now.isBefore(periodEnd)) {
      return row(person, date, period, null, "Not checked in", "neutral");
    }
    return row(person, date, period, null, "Absent", "danger");
  }

  private PresenceRow row(
      Person person, LocalDate date, Period period, Presence entry, String status, String badge) {
    return new PresenceRow(
        person,
        date,
        period,
        entry == null ? null : entry.getCheckIn(),
        entry == null ? null : entry.getCheckOut(),
        status,
        badge,
        clock.getZone());
  }

  private String key(long id, Period period) {
    return id + ":" + period.name();
  }
}
