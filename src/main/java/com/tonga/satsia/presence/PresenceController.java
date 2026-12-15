package com.tonga.satsia.presence;

import com.tonga.satsia.person.PersonService;
import com.tonga.satsia.rfid.ScanActivity;
import com.tonga.satsia.rfid.ScanEventRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class PresenceController {
  private final PresenceService presence;
  private final PersonService persons;
  private final ScanEventRepository scans;
  private final Clock clock;

  public PresenceController(
      PresenceService presence, PersonService persons, ScanEventRepository scans, Clock clock) {
    this.presence = presence;
    this.persons = persons;
    this.scans = scans;
    this.clock = clock;
  }

  @GetMapping("/dashboard")
  public String dashboard(Model model) {
    LocalDate date = presence.today();
    List<PresenceRow> allRows = presence.dayRows(date);
    List<PresenceRow> rows =
        allRows.stream().filter(row -> row.getPeriod() == presence.selectedPeriod()).toList();
    model.addAttribute("date", date);
    model.addAttribute("period", presence.selectedPeriod());
    model.addAttribute("totalPeople", persons.list("").size());
    model.addAttribute("summary", summary(rows, allRows));
    DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("HH:mm").withZone(clock.getZone());
    model.addAttribute(
        "recentScans",
        scans.findTop8ByOrderByReceivedAtDesc().stream()
            .map(
                scan ->
                    new ScanActivity(
                        scan.getAction().name().replace('_', ' '),
                        scan.getCardUid(),
                        scan.getResult(),
                        timeFormat.format(scan.getReceivedAt())))
            .toList());
    model.addAttribute("todayRows", rows);
    return "dashboard";
  }

  @GetMapping("/dashboard/summary")
  @ResponseBody
  public Map<String, Long> dashboardSummary() {
    List<PresenceRow> allRows = presence.dayRows(presence.today());
    List<PresenceRow> selected =
        allRows.stream().filter(row -> row.getPeriod() == presence.selectedPeriod()).toList();
    return summary(selected, allRows);
  }

  @GetMapping("/presence")
  public String calendar(
      @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
      @RequestParam(required = false) LocalDate date,
      @RequestParam(defaultValue = "ALL") String period,
      Model model) {
    LocalDate selected = date == null ? presence.today() : date;
    YearMonth visible = month == null ? YearMonth.from(selected) : month;
    if (!visible.equals(YearMonth.from(selected))) {
      selected = visible.atDay(1);
    }
    Period selectedPeriod = "AFTERNOON".equals(period) ? Period.AFTERNOON : Period.MORNING;
    boolean both = !period.equals("MORNING") && !period.equals("AFTERNOON");
    List<PresenceRow> rows = presence.dayRows(selected);
    if (!both) {
      rows = rows.stream().filter(row -> row.getPeriod() == selectedPeriod).toList();
    }
    model.addAttribute("calendarDays", days(visible, selected));
    model.addAttribute("month", visible);
    model.addAttribute(
        "monthTitle", visible.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)));
    model.addAttribute("previousMonth", visible.minusMonths(1));
    model.addAttribute("nextMonth", visible.plusMonths(1));
    model.addAttribute("selected", selected);
    model.addAttribute("selectedPeriod", period);
    model.addAttribute("rows", rows);
    model.addAttribute("summary", summary(rows, rows));
    return "presence/calendar";
  }

  @GetMapping(value = "/presence/export", produces = "text/csv")
  public ResponseEntity<byte[]> export(@RequestParam LocalDate date) {
    StringBuilder csv = new StringBuilder("Date,Code,Name,Period,Entry,Exit,Duration,Status\r\n");
    for (PresenceRow row : presence.dayRows(date)) {
      csv.append(
              String.join(
                  ",",
                  csvCell(row.getDate().toString()),
                  csvCell(row.getPerson().getCode()),
                  csvCell(row.getPerson().getFullName()),
                  csvCell(row.getPeriod().getLabel()),
                  csvCell(row.getCheckInTime()),
                  csvCell(row.getCheckOutTime()),
                  csvCell(row.getDuration()),
                  csvCell(row.getStatus())))
          .append("\r\n");
    }
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=presence-" + date + ".csv")
        .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
        .body(("\uFEFF" + csv).getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  private List<CalendarDay> days(YearMonth visible, LocalDate selected) {
    LocalDate first = visible.atDay(1);
    LocalDate start = first.minusDays(first.getDayOfWeek().getValue() - 1);
    LocalDate last = visible.atEndOfMonth();
    LocalDate end = last.plusDays(7 - last.getDayOfWeek().getValue());
    Set<LocalDate> recorded = presence.recordedDates(first, last);
    List<CalendarDay> days = new ArrayList<>();
    for (LocalDate cursor = start; !cursor.isAfter(end); cursor = cursor.plusDays(1)) {
      days.add(
          new CalendarDay(
              cursor,
              YearMonth.from(cursor).equals(visible),
              cursor.equals(presence.today()),
              cursor.equals(selected),
              recorded.contains(cursor)));
    }
    return days;
  }

  private Map<String, Long> summary(List<PresenceRow> rows, List<PresenceRow> allRows) {
    long checkedIn = allRows.stream().filter(PresenceRow::isCheckedIn).count();
    return Map.of(
        "checkedIn",
        checkedIn,
        "present",
        count(rows, "Present"),
        "late",
        count(rows, "Late"),
        "early",
        count(rows, "Early exit"),
        "absent",
        count(rows, "Absent"),
        "missing",
        count(allRows, "Missing exit"));
  }

  private long count(List<PresenceRow> rows, String status) {
    return rows.stream().filter(row -> status.equals(row.getStatus())).count();
  }

  private String csvCell(String content) {
    String safe = content;
    String trimmed = content.stripLeading();
    if (!trimmed.isEmpty() && "=+-@\t\r".indexOf(trimmed.charAt(0)) >= 0) {
      safe = "'" + safe;
    }
    return "\"" + safe.replace("\"", "\"\"") + "\"";
  }
}
