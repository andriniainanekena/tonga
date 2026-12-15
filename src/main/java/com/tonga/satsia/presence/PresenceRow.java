package com.tonga.satsia.presence;

import com.tonga.satsia.person.Person;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class PresenceRow {
  private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

  private final Person person;
  private final LocalDate date;
  private final Period period;
  private final Instant checkIn;
  private final Instant checkOut;
  private final String status;
  private final String statusClass;
  private final ZoneId zone;

  public PresenceRow(
      Person person,
      LocalDate date,
      Period period,
      Instant checkIn,
      Instant checkOut,
      String status,
      String statusClass,
      ZoneId zone) {
    this.person = person;
    this.date = date;
    this.period = period;
    this.checkIn = checkIn;
    this.checkOut = checkOut;
    this.status = status;
    this.statusClass = statusClass;
    this.zone = zone;
  }

  public Person getPerson() {
    return person;
  }

  public LocalDate getDate() {
    return date;
  }

  public Period getPeriod() {
    return period;
  }

  public String getStatus() {
    return status;
  }

  public String getStatusClass() {
    return statusClass;
  }

  public String getCheckInTime() {
    return format(checkIn);
  }

  public String getCheckOutTime() {
    return format(checkOut);
  }

  public String getDuration() {
    if (checkIn == null || checkOut == null) {
      return "—";
    }
    Duration duration = Duration.between(checkIn, checkOut);
    return "%dh %02dm".formatted(duration.toHours(), duration.toMinutesPart());
  }

  public boolean isCheckedIn() {
    return checkIn != null && checkOut == null;
  }

  private String format(Instant instant) {
    return instant == null ? "—" : TIME_FORMAT.format(instant.atZone(zone));
  }
}
