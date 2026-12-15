package com.tonga.satsia.rfid;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tonga.satsia.person.Person;
import com.tonga.satsia.person.PersonRepository;
import com.tonga.satsia.presence.Period;
import com.tonga.satsia.presence.Presence;
import com.tonga.satsia.presence.PresenceRepository;
import com.tonga.satsia.presence.PresenceStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScanServiceTest {
  @Mock PersonRepository persons;
  @Mock PresenceRepository presence;
  @Mock ScanEventRepository events;
  @Mock EntityManager entityManager;
  @Mock Query advisoryLock;

  private Person person;
  private final ZoneId zone = ZoneId.of("Indian/Antananarivo");
  private final LocalDate monday = LocalDate.of(2026, 11, 16);

  @BeforeEach
  void setUp() {
    person = new Person("P001", "Jane", "Doe", "04A1B2C3", Instant.parse("2026-11-15T00:00:00Z"));
    org.springframework.test.util.ReflectionTestUtils.setField(person, "id", 1L);
  }

  private ScanService service(Instant instant) {
    when(entityManager.createNativeQuery(any(String.class))).thenReturn(advisoryLock);
    when(advisoryLock.setParameter(any(String.class), any(String.class))).thenReturn(advisoryLock);
    return new ScanService(
        persons, presence, events, entityManager, Clock.fixed(instant, zone), "reader-01");
  }

  private ScanRequest request() {
    return new ScanRequest("unique-1", "reader-01", "04A1B2C3");
  }

  @Test
  void unknownCardDoesNotOpenGate() {
    ScanResponse response = service(Instant.parse("2026-11-16T05:00:00Z")).process(request());
    assertThat(response.openGate()).isFalse();
    assertThat(response.action()).isEqualTo(ScanAction.DENIED);
  }

  @Test
  void duplicateEventDoesNotOpenGateAgain() {
    when(events.findByDeviceIdAndEventId("reader-01", "unique-1"))
        .thenReturn(
            Optional.of(
                new ScanEvent(
                    "unique-1",
                    "reader-01",
                    "04A1B2C3",
                    1L,
                    Instant.EPOCH,
                    ScanAction.CHECK_IN,
                    ScanResult.ACCEPTED)));
    ScanResponse response = service(Instant.parse("2026-11-16T05:00:00Z")).process(request());
    assertThat(response.action()).isEqualTo(ScanAction.DUPLICATE_EVENT);
    assertThat(response.openGate()).isFalse();
  }

  @Test
  void firstScanCreatesCheckIn() {
    when(persons.findByUidForUpdate("04A1B2C3")).thenReturn(Optional.of(person));
    ScanResponse response = service(Instant.parse("2026-11-16T05:00:00Z")).process(request());
    assertThat(response.action()).isEqualTo(ScanAction.CHECK_IN);
    assertThat(response.openGate()).isTrue();
    ArgumentCaptor<Presence> saved = ArgumentCaptor.forClass(Presence.class);
    verify(presence).save(saved.capture());
    assertThat(saved.getValue().getPeriod()).isEqualTo(Period.MORNING);
  }

  @Test
  void secondScanClosesPeriodAsLateAfterFullFourHours() {
    Instant entryTime = Instant.parse("2026-11-16T05:15:00Z");
    Presence open = new Presence(person, monday, Period.MORNING, entryTime);
    when(persons.findByUidForUpdate("04A1B2C3")).thenReturn(Optional.of(person));
    when(presence.findByPersonIdAndPresenceDate(person.getId(), monday))
        .thenReturn(List.of(open));
    ScanResponse response = service(Instant.parse("2026-11-16T09:15:00Z")).process(request());
    assertThat(response.action()).isEqualTo(ScanAction.CHECK_OUT);
    assertThat(open.getStatus()).isEqualTo(PresenceStatus.LATE);
  }

  @Test
  void afternoonScanStillClosesOpenMorning() {
    Presence open = new Presence(person, monday, Period.MORNING,
        Instant.parse("2026-11-16T05:30:00Z"));
    when(persons.findByUidForUpdate("04A1B2C3")).thenReturn(Optional.of(person));
    when(presence.findByPersonIdAndPresenceDate(person.getId(), monday))
        .thenReturn(List.of(open));

    ScanResponse response = service(Instant.parse("2026-11-16T10:05:00Z")).process(request());

    assertThat(response.action()).isEqualTo(ScanAction.CHECK_OUT);
    assertThat(open.getStatus()).isEqualTo(PresenceStatus.LATE);
    verify(presence, never()).save(any(Presence.class));
  }

  @Test
  void completedMorningCannotBeOpenedAgain() {
    Presence completed = new Presence(person, monday, Period.MORNING,
        Instant.parse("2026-11-16T05:00:00Z"));
    completed.finish(Instant.parse("2026-11-16T06:00:00Z"), PresenceStatus.EARLY_EXIT);
    when(persons.findByUidForUpdate("04A1B2C3")).thenReturn(Optional.of(person));
    when(presence.findByPersonIdAndPresenceDate(person.getId(), monday))
        .thenReturn(List.of(completed));

    ScanResponse response = service(Instant.parse("2026-11-16T06:30:00Z")).process(request());

    assertThat(response.action()).isEqualTo(ScanAction.NO_PRESENCE_CHANGE);
    verify(presence, never()).save(any(Presence.class));
  }

  @Test
  void quickRescanDoesNotClosePresence() {
    Presence open = new Presence(person, monday, Period.MORNING,
        Instant.parse("2026-11-16T05:00:00Z"));
    when(persons.findByUidForUpdate("04A1B2C3")).thenReturn(Optional.of(person));
    when(presence.findByPersonIdAndPresenceDate(person.getId(), monday))
        .thenReturn(List.of(open));

    ScanResponse response = service(Instant.parse("2026-11-16T05:00:04Z")).process(request());

    assertThat(response.action()).isEqualTo(ScanAction.NO_PRESENCE_CHANGE);
    assertThat(open.isOpen()).isTrue();
  }

}
