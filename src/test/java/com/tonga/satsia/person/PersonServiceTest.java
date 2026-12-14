package com.tonga.satsia.person;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tonga.satsia.presence.PresenceRepository;
import com.tonga.satsia.rfid.ScanEventRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PersonServiceTest {
  @Mock PersonRepository persons;
  @Mock PresenceRepository presence;
  @Mock ScanEventRepository scans;

  @Test
  void deleteRemovesPresenceAndCardHistory() {
    Person person = new Person("P001", "Jane", "Doe", "04A1B2C3", Instant.EPOCH);
    when(persons.findByIdForUpdate(1L)).thenReturn(Optional.of(person));
    PersonService service = service();
    service.delete(1L);
    verify(presence).deleteByPersonId(1L);
    verify(scans).deleteByPersonIdOrCardUid(1L, "04A1B2C3");
    verify(persons).delete(person);
  }

  @Test
  void duplicateUidIsRejected() {
    Person person = new Person("P001", "Jane", "Doe", "04A1B2C3", Instant.EPOCH);
    when(persons.findByRfidUid("04A1B2C3")).thenReturn(Optional.of(person));
    org.springframework.test.util.ReflectionTestUtils.setField(person, "id", 1L);
    PersonForm form = new PersonForm();
    form.setCode("P002");
    form.setFirstName("Alex");
    form.setLastName("Lane");
    form.setRfidUid("04a1b2c3");
    assertThatThrownBy(() -> service().create(form)).isInstanceOf(DuplicatePersonException.class);
  }

  private PersonService service() {
    return new PersonService(
        persons,
        presence,
        scans,
        Clock.fixed(Instant.parse("2026-11-16T05:00:00Z"), ZoneOffset.UTC));
  }
}
