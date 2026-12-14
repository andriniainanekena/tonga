package com.tonga.satsia.presence;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

public final class PresencePolicy {
  public static final Duration REQUIRED_DURATION = Duration.ofHours(4);
  public static final Duration MIN_SCAN_GAP = Duration.ofSeconds(5);

  private PresencePolicy() {}

  public static boolean isWorkday(LocalDate date) {
    DayOfWeek day = date.getDayOfWeek();
    return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY;
  }

  public static Optional<Period> entryPeriod(LocalDate date, LocalTime time) {
    if (!isWorkday(date)) {
      return Optional.empty();
    }
    for (Period period : Period.values()) {
      if (!time.isBefore(period.getStart()) && time.isBefore(period.getEnd())) {
        return Optional.of(period);
      }
    }
    return Optional.empty();
  }

  public static PresenceStatus completedStatus(
      Period period, LocalTime entryTime, Duration duration) {
    if (duration.compareTo(REQUIRED_DURATION) < 0) {
      return PresenceStatus.EARLY_EXIT;
    }
    if (entryTime.isAfter(period.getStart())) {
      return PresenceStatus.LATE;
    }
    return PresenceStatus.PRESENT;
  }
}
