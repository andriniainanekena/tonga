package com.tonga.satsia.rfid;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "scan_events")
public class ScanEvent {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "event_id", nullable = false, length = 80)
  private String eventId;

  @Column(name = "device_id", nullable = false, length = 64)
  private String deviceId;

  @Column(name = "card_uid", nullable = false, length = 20)
  private String cardUid;

  @Column(name = "person_id")
  private Long personId;

  @Column(name = "received_at", nullable = false)
  private Instant receivedAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 32)
  private ScanAction action;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 24)
  private ScanResult result;

  protected ScanEvent() {}

  public ScanEvent(
      String eventId,
      String deviceId,
      String uid,
      Long personId,
      Instant receivedAt,
      ScanAction action,
      ScanResult result) {
    this.eventId = eventId;
    this.deviceId = deviceId;
    this.cardUid = uid;
    this.personId = personId;
    this.receivedAt = receivedAt;
    this.action = action;
    this.result = result;
  }

  public Long getId() {
    return id;
  }

  public String getEventId() {
    return eventId;
  }

  public String getDeviceId() {
    return deviceId;
  }

  public String getCardUid() {
    return cardUid;
  }

  public Long getPersonId() {
    return personId;
  }

  public Instant getReceivedAt() {
    return receivedAt;
  }

  public ScanAction getAction() {
    return action;
  }

  public ScanResult getResult() {
    return result;
  }
}
