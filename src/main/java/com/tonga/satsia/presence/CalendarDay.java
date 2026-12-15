package com.tonga.satsia.presence;

import java.time.LocalDate;

public record CalendarDay(
    LocalDate date, boolean currentMonth, boolean today, boolean selected, boolean recorded) {}
