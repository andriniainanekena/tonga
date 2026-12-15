package com.tonga.satsia.presence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.tonga.satsia.person.Person;
import com.tonga.satsia.person.PersonRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PresenceServiceTest {
  @Mock PresenceRepository repository;
  @Mock PersonRepository persons;

  private final ZoneId zone = ZoneId.of("Indian/Antananarivo");
  private final LocalDate date = LocalDate.of(2026, 11, 16);

  @Test
  void absentOnlyAfterPeriodEnds() {
    Person person = storedPerson();
    when(persons.findAllByOrderByLastNameAscFirstNameAsc()).thenReturn(List.of(person));

    PresenceService before =
        new PresenceService(
            repository, persons, Clock.fixed(Instant.parse("2026-11-16T08:30:00Z"), zone));
    List<PresenceRow> early = before.dayRows(date);
    assertThat(early.get(0).getStatus()).isEqualTo("Not checked in");
    assertThat(early.get(1).getStatus()).isEqualTo("Upcoming");

    PresenceService after =
        new PresenceService(
            repository, persons, Clock.fixed(Instant.parse("2026-11-16T14:00:00Z"), zone));
    List<PresenceRow> late = after.dayRows(date);
    assertThat(late.get(0).getStatus()).isEqualTo("Absent");
    assertThat(late.get(1).getStatus()).isEqualTo("Absent");
  }

  @Test
  void weekendHasNoAbsences() {
    Person person = storedPerson();
    when(persons.findAllByOrderByLastNameAscFirstNameAsc()).thenReturn(List.of(person));
    Clock clock = Clock.fixed(Instant.parse("2026-11-23T08:00:00Z"), zone);
    List<PresenceRow> rows =
        new PresenceService(repository, persons, clock).dayRows(LocalDate.of(2026, 11, 21));
    assertThat(rows).extracting(PresenceRow::getStatus).containsOnly("Weekend");
  }

  @Test
  void openMorningRetainsMissingExitLabelAndCheckedInFlag() {
    Person person = storedPerson();
    Presence open = new Presence(person, date, Period.MORNING,
        Instant.parse("2026-11-16T05:30:00Z"));
    when(persons.findAllByOrderByLastNameAscFirstNameAsc()).thenReturn(List.of(person));
    when(repository.findByPresenceDate(date)).thenReturn(List.of(open));
    Clock clock = Clock.fixed(Instant.parse("2026-11-16T10:00:00Z"), zone);

    PresenceRow row = new PresenceService(repository, persons, clock).dayRows(date).getFirst();

    assertThat(row.getState()).isEqualTo(AttendanceState.MISSING_EXIT);
    assertThat(row.getStatus()).isEqualTo("Missing exit");
    assertThat(row.getStatusClass()).isEqualTo("info");
    assertThat(row.isCheckedIn()).isTrue();
  }

  @Test
  void recordedDatesUsesDateProjection() {
    LocalDate last = date.plusDays(6);
    when(repository.findRecordedDates(date, last)).thenReturn(Set.of(date));
    assertThat(new PresenceService(repository, persons, Clock.system(zone))
        .recordedDates(date, last)).containsExactly(date);
  }

  private Person storedPerson() {
    Person person =
        new Person("P001", "Jane", "Doe", "04A1B2C3", Instant.parse("2026-11-15T09:00:00Z"));
    // These tests represent people already saved by JPA.
    ReflectionTestUtils.setField(person, "id", 1L);
    return person;
  }
}
