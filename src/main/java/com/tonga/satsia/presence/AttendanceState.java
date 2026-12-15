package com.tonga.satsia.presence;

public enum AttendanceState {
  PRESENT("Present", "success"),
  LATE("Late", "warning"),
  EARLY_EXIT("Early exit", "danger"),
  MISSING_EXIT("Missing exit", "info"),
  CHECKED_IN("Checked in", "info"),
  UPCOMING("Upcoming", "neutral"),
  NOT_CHECKED_IN("Not checked in", "neutral"),
  ABSENT("Absent", "danger"),
  WEEKEND("Weekend", "neutral");

  private final String label;
  private final String cssClass;

  AttendanceState(String label, String cssClass) {
    this.label = label;
    this.cssClass = cssClass;
  }

  public String getLabel() {
    return label;
  }

  public String getCssClass() {
    return cssClass;
  }
}
