package com.tonga.satsia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tonga.satsia.person.Person;
import com.tonga.satsia.person.PersonRepository;
import com.tonga.satsia.rfid.ScanAction;
import com.tonga.satsia.rfid.ScanEvent;
import com.tonga.satsia.rfid.ScanEventRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
    "spring.datasource.url=${TONGA_TEST_DB_URL}",
    "spring.datasource.username=${TONGA_TEST_DB_USER}",
    "spring.datasource.password=${TONGA_TEST_DB_PASSWORD}",
    "tonga.admin.password=integration-test-password",
    "tonga.device.key=integration-test-device-key"
})
@AutoConfigureMockMvc
class TongaApplicationIT {
  @Autowired MockMvc mvc;
  @Autowired ScanEventRepository events;
  @Autowired PersonRepository persons;

  @Test
  void contextLoads() {}

  @Test
  void dashboardRequiresLogin() throws Exception {
    mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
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
        ScanAction.CHECK_IN, "ACCEPTED"));
    events.save(new ScanEvent("previous", device, uid, previousOwner, Instant.EPOCH,
        ScanAction.CHECK_IN, "ACCEPTED"));
    events.save(new ScanEvent("unknown", device, uid, null, Instant.EPOCH,
        ScanAction.DENIED, "UNKNOWN_CARD"));
    events.flush();

    events.deletePersonHistory(owner, uid);

    assertThat(events.findByDeviceIdAndEventId(device, "owner")).isEmpty();
    assertThat(events.findByDeviceIdAndEventId(device, "unknown")).isEmpty();
    assertThat(events.findByDeviceIdAndEventId(device, "previous")).isPresent();
  }
}
