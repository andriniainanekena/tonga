package com.tonga.satsia.presence;

import java.time.LocalTime;

public enum Period {
  MORNING(LocalTime.of(8, 0), LocalTime.of(12, 0), "Morning"),
  AFTERNOON(LocalTime.of(13, 0), LocalTime.of(17, 0), "Afternoon");

  private final LocalTime start;
  private final LocalTime end;
  private final String label;

  Period(LocalTime start, LocalTime end, String label) {
    this.start = start;
    this.end = end;
    this.label = label;
  }

  public LocalTime getStart() {
    return start;
  }

  public LocalTime getEnd() {
    return end;
  }

  public String getLabel() {
    return label;
  }
}
