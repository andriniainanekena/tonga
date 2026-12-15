package com.tonga.satsia.presence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class PresencePolicyTest {
  private static final LocalDate MONDAY = LocalDate.of(2026, 11, 16);

  @Test
  void periodsAcceptStartAndRejectEnd() {
    assertThat(PresencePolicy.entryPeriod(MONDAY, LocalTime.of(8, 0))).contains(Period.MORNING);
    assertThat(PresencePolicy.entryPeriod(MONDAY, LocalTime.of(8, 0, 1))).contains(Period.MORNING);
    assertThat(PresencePolicy.entryPeriod(MONDAY, LocalTime.NOON)).isEmpty();
    assertThat(PresencePolicy.entryPeriod(MONDAY, LocalTime.of(13, 0))).contains(Period.AFTERNOON);
    assertThat(PresencePolicy.entryPeriod(MONDAY, LocalTime.of(17, 0))).isEmpty();
  }

  @Test
  void weekendsAndEarlyHoursAreNotEntryWindows() {
    assertThat(PresencePolicy.entryPeriod(MONDAY, LocalTime.of(7, 59, 59))).isEmpty();
    assertThat(PresencePolicy.entryPeriod(MONDAY.plusDays(5), LocalTime.of(8, 0))).isEmpty();
    assertThat(PresencePolicy.entryPeriod(MONDAY.plusDays(6), LocalTime.of(13, 0))).isEmpty();
  }

  @Test
  void lateFullPeriodIsLate() {
    assertThat(
            PresencePolicy.completedStatus(
                Period.MORNING, LocalTime.of(8, 15), Duration.ofHours(4)))
        .isEqualTo(PresenceStatus.LATE);
    assertThat(
            PresencePolicy.completedStatus(
                Period.AFTERNOON, LocalTime.of(13, 0, 1), Duration.ofHours(4)))
        .isEqualTo(PresenceStatus.LATE);
  }

  @Test
  void earlyExitTakesPriorityOverLateArrival() {
    assertThat(
            PresencePolicy.completedStatus(
                Period.MORNING, LocalTime.of(8, 20), Duration.ofHours(3).plusMinutes(40)))
        .isEqualTo(PresenceStatus.EARLY_EXIT);
  }

  @Test
  void exactFourHoursOnTimeIsPresent() {
    assertThat(
            PresencePolicy.completedStatus(Period.MORNING, LocalTime.of(8, 0), Duration.ofHours(4)))
        .isEqualTo(PresenceStatus.PRESENT);
  }
}
