package com.tonga.satsia.rfid;

import com.tonga.satsia.person.Person;
import com.tonga.satsia.person.PersonRepository;
import com.tonga.satsia.presence.Period;
import com.tonga.satsia.presence.Presence;
import com.tonga.satsia.presence.PresencePolicy;
import com.tonga.satsia.presence.PresenceRepository;
import com.tonga.satsia.presence.PresenceStatus;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScanService {
  private final PersonRepository persons;
  private final PresenceRepository presence;
  private final ScanEventRepository events;
  private final EntityManager entityManager;
  private final Clock clock;
  private final String deviceId;

  public ScanService(
      PersonRepository persons,
      PresenceRepository presence,
      ScanEventRepository events,
      EntityManager entityManager,
      Clock clock,
      @Value("${tonga.device.id}") String deviceId) {
    this.persons = persons;
    this.presence = presence;
    this.events = events;
    this.entityManager = entityManager;
    this.clock = clock;
    this.deviceId = deviceId;
  }

  @Transactional
  public ScanResponse process(ScanRequest request) {
    if (!deviceId.equals(request.deviceId())) {
      return denied("Unknown device");
    }
    String uid = CardUid.normalize(request.cardUid());

    // Serialize retries, including rejected scans whose card has no person row to lock.
    entityManager
        .createNativeQuery(
            "SELECT 1 FROM (SELECT pg_advisory_xact_lock("
                + "hashtext(:device), hashtext(:event))) AS acquired")
        .setParameter("device", request.deviceId())
        .setParameter("event", request.eventId())
        .getSingleResult();

    if (events.findByDeviceIdAndEventId(deviceId, request.eventId()).isPresent()) {
      return new ScanResponse(false, ScanAction.DUPLICATE_EVENT, false, "Event already processed");
    }

    Instant now = clock.instant();
    Optional<Person> person = persons.findByUidForUpdate(uid);
    if (person.isEmpty()) {
      events.save(
          new ScanEvent(
              request.eventId(), deviceId, uid, null, now, ScanAction.DENIED, "UNKNOWN_CARD"));
      return denied("Card not recognized");
    }

    ScanResponse result = point(person.get(), now);
    events.save(
        new ScanEvent(
            request.eventId(),
            deviceId,
            uid,
            person.get().getId(),
            now,
            result.action(),
            result.accessGranted() ? "ACCEPTED" : "DENIED"));
    return result;
  }

  private ScanResponse point(Person person, Instant now) {
    LocalDate date = LocalDate.ofInstant(now, clock.getZone());
    LocalTime time = LocalTime.ofInstant(now, clock.getZone());

    List<Presence> entries = presence.findByPersonIdAndPresenceDate(person.getId(), date);
    // Preserve morning-before-afternoon precedence even if both rows are open.
    for (Period period : Period.values()) {
      for (Presence entry : entries) {
        if (entry.getPeriod() == period && entry.isOpen()) {
          return close(entry, period, now);
        }
      }
    }

    Optional<Period> period = PresencePolicy.entryPeriod(date, time);
    if (period.isEmpty()) {
      return unchanged("Access granted. No presence change.");
    }
    if (entries.stream().anyMatch(entry -> entry.getPeriod() == period.get())) {
      return unchanged("Presence already completed for this period");
    }
    presence.save(new Presence(person, date, period.get(), now));
    return new ScanResponse(true, ScanAction.CHECK_IN, true, "Check-in recorded");
  }

  private ScanResponse close(Presence entry, Period period, Instant now) {
    Duration duration = Duration.between(entry.getCheckIn(), now);
    if (duration.compareTo(PresencePolicy.MIN_SCAN_GAP) < 0) {
      return unchanged("Scan too soon. Present the card again to check out.");
    }
    LocalTime entryTime = LocalTime.ofInstant(entry.getCheckIn(), clock.getZone());
    PresenceStatus status = PresencePolicy.completedStatus(period, entryTime, duration);
    entry.finish(now, status);
    return new ScanResponse(true, ScanAction.CHECK_OUT, true, "Check-out recorded");
  }

  private ScanResponse unchanged(String message) {
    return new ScanResponse(true, ScanAction.NO_PRESENCE_CHANGE, true, message);
  }

  private ScanResponse denied(String message) {
    return new ScanResponse(false, ScanAction.DENIED, false, message);
  }
}
