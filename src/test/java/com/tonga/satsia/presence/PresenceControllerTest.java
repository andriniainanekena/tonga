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
}
