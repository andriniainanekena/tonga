package com.tonga.satsia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tonga.satsia.person.Person;
import com.tonga.satsia.person.PersonRepository;
import com.tonga.satsia.person.PersonService;
import com.tonga.satsia.presence.PresenceRepository;
import com.tonga.satsia.rfid.ScanRequest;
import com.tonga.satsia.rfid.ScanResponse;
import com.tonga.satsia.rfid.ScanService;
import com.tonga.satsia.rfid.ScanAction;
import com.tonga.satsia.rfid.ScanEvent;
import com.tonga.satsia.rfid.ScanEventRepository;
import com.tonga.satsia.rfid.ScanResult;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
    "spring.datasource.url=${TONGA_TEST_DB_URL}",
    "spring.datasource.username=${TONGA_TEST_DB_USER}",
    "spring.datasource.password=${TONGA_TEST_DB_PASSWORD}",
    "tonga.admin.password=integration-test-password",
    "tonga.device.key=integration-test-device-key",
    "tonga.device.id=reader-01"
})
@AutoConfigureMockMvc
@Import(TongaApplicationIT.FixedClockConfig.class)
class TongaApplicationIT {
  @Autowired MockMvc mvc;
  @Autowired ScanEventRepository events;
  @Autowired PersonRepository persons;
  @Autowired PersonService personService;
  @Autowired PresenceRepository presence;
  @Autowired ScanService scans;
  @Autowired JdbcTemplate jdbc;

  private static final LocalDate MONDAY = LocalDate.of(2026, 11, 16);

  @TestConfiguration(proxyBeanMethods = false)
  static class FixedClockConfig {
    @Bean
    @Primary
    Clock testClock() {
      return Clock.fixed(Instant.parse("2026-11-16T05:30:00Z"),
          ZoneId.of("Indian/Antananarivo"));
    }
  }

  @Test
  void contextLoads() {}

  @Test
  void dashboardRequiresLogin() throws Exception {
    mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
  }

  @Test
  void loginPageSendsBrowserSecurityHeaders() throws Exception {
    mvc.perform(get("/login"))
        .andExpect(status().isOk())
        .andExpect(header().string("Referrer-Policy", "no-referrer"))
        .andExpect(header().string("Permissions-Policy",
            "camera=(), microphone=(), geolocation=()"));
  }

  @Test
  void rfidRequiresDeviceKey() throws Exception {
    mvc.perform(post("/api/rfid/scan").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  void webPostRequiresCsrf() throws Exception {
    mvc.perform(post("/persons/1/delete")).andExpect(status().isForbidden());
  }

  @Test
  @Transactional
  void deletingPersonHistoryPreservesOtherPersonEventsForSameCard() {
    String device = "test-" + UUID.randomUUID();
    String uid = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
    String formerUid = UUID.randomUUID().toString().replace("-", "").substring(0, 20);
    long owner = persons.save(new Person(uid, "Current", "Owner", uid, Instant.EPOCH)).getId();
    long previousOwner = persons.save(
        new Person(formerUid, "Former", "Owner", formerUid, Instant.EPOCH)).getId();
    events.save(new ScanEvent("owner", device, uid, owner, Instant.EPOCH,
        ScanAction.CHECK_IN, ScanResult.ACCEPTED));
    events.save(new ScanEvent("previous", device, uid, previousOwner, Instant.EPOCH,
        ScanAction.CHECK_IN, ScanResult.ACCEPTED));
    events.save(new ScanEvent("unknown", device, uid, null, Instant.EPOCH,
        ScanAction.DENIED, ScanResult.UNKNOWN_CARD));
    events.flush();

    events.deletePersonHistory(owner, uid);

    assertThat(events.findByDeviceIdAndEventId(device, "owner")).isEmpty();
    assertThat(events.findByDeviceIdAndEventId(device, "unknown")).isEmpty();
    assertThat(events.findByDeviceIdAndEventId(device, "previous")).isPresent();
  }
  @Test
  @WithMockUser(roles = "ADMIN")
  void exportAcceptsIsoDate() throws Exception {
    mvc.perform(get("/presence/export").param("date", MONDAY.toString()))
        .andExpect(status().isOk());
    mvc.perform(get("/presence/export").param("date", "invalid"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void deviceRequestRecordsOnlyOnePresenceForDuplicateEvent() throws Exception {
    Person person = createTestPerson();
    String event = UUID.randomUUID().toString();
    String body = """
        {"eventId":"%s","deviceId":"reader-01","cardUid":"%s"}
        """.formatted(event, person.getRfidUid());
    try {
      mvc.perform(post("/api/rfid/scan")
              .header("X-Device-Key", "integration-test-device-key")
              .contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.action").value("CHECK_IN"));
      mvc.perform(post("/api/rfid/scan")
              .header("X-Device-Key", "integration-test-device-key")
              .contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.action").value("DUPLICATE_EVENT"))
          .andExpect(jsonPath("$.openGate").value(false));
      assertThat(presence.findByPersonIdAndPresenceDate(person.getId(), MONDAY))
          .singleElement().satisfies(entry -> assertThat(entry.isOpen()).isTrue());
    } finally {
      personService.delete(person.getId());
    }
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void concurrentScansDoNotCreateOrCloseAnotherPresence(boolean duplicate) throws Exception {
    Person person = createTestPerson();
    ScanRequest request = new ScanRequest(UUID.randomUUID().toString(),
        "reader-01", person.getRfidUid());
    ScanRequest secondRequest = duplicate ? request : new ScanRequest(
        UUID.randomUUID().toString(), "reader-01", person.getRfidUid());
    var pool = Executors.newFixedThreadPool(2);
    try {
      CyclicBarrier start = new CyclicBarrier(2);
      var first = pool.submit(() -> {
        start.await(5, TimeUnit.SECONDS);
        return scans.process(request);
      });
      var second = pool.submit(() -> {
        start.await(5, TimeUnit.SECONDS);
        return scans.process(secondRequest);
      });
      ScanAction expected = duplicate ? ScanAction.DUPLICATE_EVENT : ScanAction.NO_PRESENCE_CHANGE;
      assertThat(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
          .extracting(ScanResponse::action)
          .containsExactlyInAnyOrder(ScanAction.CHECK_IN, expected);
      assertThat(presence.findByPersonIdAndPresenceDate(person.getId(), MONDAY))
          .singleElement().satisfies(entry -> assertThat(entry.isOpen()).isTrue());
    } finally {
      pool.shutdownNow();
      if (pool.awaitTermination(10, TimeUnit.SECONDS)) {
        personService.delete(person.getId());
      }
    }
  }

  @Test
  @Transactional
  void databaseRejectsCheckoutWithoutStatus() {
    Person person = createTestPerson();
    assertThatThrownBy(() -> jdbc.update("""
        insert into presence(person_id, presence_date, period, check_in, check_out)
        values (?, ?, 'MORNING', current_timestamp, current_timestamp)
        """, person.getId(), MONDAY)).isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @Transactional
  void databaseRejectsInvalidScanResult() {
    assertThatThrownBy(() -> jdbc.update("""
        insert into scan_events(event_id, device_id, card_uid, received_at, action, result)
        values (?, 'reader-01', '04A1B2C3', current_timestamp, 'DENIED', 'INVALID')
        """, UUID.randomUUID().toString())).isInstanceOf(DataIntegrityViolationException.class);
  }

  private Person createTestPerson() {
    String uid = UUID.randomUUID().toString().replace("-", "").substring(0, 20)
        .toUpperCase(Locale.ROOT);
    return persons.saveAndFlush(new Person(uid, "Test", "Person", uid, Instant.EPOCH));
  }
}
