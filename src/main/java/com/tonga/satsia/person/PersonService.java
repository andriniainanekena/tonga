package com.tonga.satsia.person;

import com.tonga.satsia.presence.PresenceRepository;
import com.tonga.satsia.rfid.CardUid;
import com.tonga.satsia.rfid.ScanEventRepository;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PersonService {
  private final PersonRepository persons;
  private final PresenceRepository presence;
  private final ScanEventRepository scans;
  private final Clock clock;

  public PersonService(
      PersonRepository persons,
      PresenceRepository presence,
      ScanEventRepository scans,
      Clock clock) {
    this.persons = persons;
    this.presence = presence;
    this.scans = scans;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<Person> list(String search) {
    String query = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
    List<Person> all = persons.findAllByOrderByLastNameAscFirstNameAsc();
    if (query.isEmpty()) {
      return List.copyOf(all);
    }
    return all.stream()
        .filter(
            person ->
                person.getFullName().toLowerCase(Locale.ROOT).contains(query)
                    || person.getCode().toLowerCase(Locale.ROOT).contains(query))
        .toList();
  }

  @Transactional(readOnly = true)
  public long count() {
    return persons.count();
  }

  @Transactional(readOnly = true)
  public Person find(long id) {
    return persons
        .findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Person not found"));
  }

  @Transactional
  public void create(PersonForm form) {
    String code = normalizeCode(form.getCode());
    String uid = CardUid.normalize(form.getRfidUid().strip());
    ensureUnique(code, uid, null);
    persons.save(
        new Person(
            code, form.getFirstName().strip(), form.getLastName().strip(), uid, clock.instant()));
  }

  @Transactional
  public void update(long id, PersonForm form) {
    Person person = findForUpdate(id);
    String code = normalizeCode(form.getCode());
    String uid = CardUid.normalize(form.getRfidUid().strip());
    ensureUnique(code, uid, id);
    person.update(code, form.getFirstName().strip(), form.getLastName().strip(), uid);
  }

  @Transactional
  public void delete(long id) {
    Person person = findForUpdate(id);
    presence.deleteByPersonId(id);
    scans.deletePersonHistory(id, person.getRfidUid());
    persons.delete(person);
    persons.flush();
  }

  private Person findForUpdate(long id) {
    return persons.findByIdForUpdate(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Person not found"));
  }

  private void ensureUnique(String code, String uid, Long currentId) {
    boolean duplicate =
        persons.findByCode(code).filter(person -> !person.getId().equals(currentId)).isPresent()
            || persons
                .findByRfidUid(uid)
                .filter(person -> !person.getId().equals(currentId))
                .isPresent();
    if (duplicate) {
      throw new DuplicatePersonException();
    }
  }

  private String normalizeCode(String code) {
    return code.strip().toUpperCase(Locale.ROOT);
  }
}
