package com.tonga.satsia.presence;

import com.tonga.satsia.person.Person;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "presence",
    uniqueConstraints =
        @UniqueConstraint(
            name = "presence_one_per_period",
            columnNames = {"person_id", "presence_date", "period"}))
public class Presence {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "person_id", nullable = false)
  private Person person;

  @Column(name = "presence_date", nullable = false)
  private LocalDate presenceDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private Period period;

  @Column(name = "check_in", nullable = false)
  private Instant checkIn;

  @Column(name = "check_out")
  private Instant checkOut;

  @Enumerated(EnumType.STRING)
  @Column(length = 24)
  private PresenceStatus status;

  protected Presence() {}

  public Presence(Person person, LocalDate date, Period period, Instant checkIn) {
    this.person = person;
    this.presenceDate = date;
    this.period = period;
    this.checkIn = checkIn;
  }

  public Long getId() {
    return id;
  }

  public Person getPerson() {
    return person;
  }

  public LocalDate getPresenceDate() {
    return presenceDate;
  }

  public Period getPeriod() {
    return period;
  }

  public Instant getCheckIn() {
    return checkIn;
  }

  public Instant getCheckOut() {
    return checkOut;
  }

  public PresenceStatus getStatus() {
    return status;
  }

  public boolean isOpen() {
    return checkOut == null;
  }

  public void finish(Instant exit, PresenceStatus finalStatus) {
    if (!isOpen() || exit == null || finalStatus == null || exit.isBefore(checkIn)) {
      throw new IllegalStateException("This presence record cannot be closed");
    }
    this.checkOut = exit;
    this.status = finalStatus;
  }
}
