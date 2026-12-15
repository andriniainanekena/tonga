package com.tonga.satsia.presence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.tonga.satsia.person.Person;
import com.tonga.satsia.person.PersonService;
import com.tonga.satsia.rfid.ScanEventRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class PresenceControllerTest {
  @Test
  void csvRetainsHeaderEscapesQuotesAndNeutralizesFormulaPrefix() {
    LocalDate date = LocalDate.of(2026, 11, 16);
    Person person = new Person("=1+1", "Jane", "D\"oe", "04A1B2C3", Instant.EPOCH);
    PresenceRow row = new PresenceRow(person, date, Period.MORNING, null, null,
        AttendanceState.ABSENT, ZoneOffset.UTC);
    PresenceService presence = mock(PresenceService.class);
    when(presence.dayRows(date)).thenReturn(List.of(row));
    PresenceController controller = new PresenceController(presence, mock(PersonService.class),
        mock(ScanEventRepository.class), Clock.systemUTC());

    String csv = new String(controller.export(date).getBody(), StandardCharsets.UTF_8);

    assertThat(csv).startsWith("\uFEFFDate,Code,Name,Period,Entry,Exit,Duration,Status\r\n")
        .contains("\"'=1+1\",\"Jane D\"\"oe\"")
        .endsWith("\"Absent\"\r\n");
  }
  @Test
  void missingExitIsNotCountedAsCheckedIn() {
    Instant now = Instant.parse("2026-11-16T14:00:00Z");
    LocalDate date = LocalDate.of(2026, 11, 16);
    Person person = new Person("P001", "Jane", "Doe", "04A1B2C3", Instant.EPOCH);
    PresenceRow missing = new PresenceRow(person, date, Period.MORNING,
        now.minusSeconds(21600), null, AttendanceState.MISSING_EXIT, ZoneOffset.UTC);
    PresenceRow checkedIn = new PresenceRow(person, date, Period.AFTERNOON,
        now.minusSeconds(1800), null, AttendanceState.CHECKED_IN, ZoneOffset.UTC);
    PresenceService presence = mock(PresenceService.class);
    when(presence.dayRows(date, now)).thenReturn(List.of(missing, checkedIn));
    PresenceController controller = new PresenceController(presence, mock(PersonService.class),
        mock(ScanEventRepository.class), Clock.fixed(now, ZoneOffset.UTC));

    assertThat(controller.dashboardSummary())
        .containsEntry("checkedIn", 1L)
        .containsEntry("missing", 1L);
  }
}
