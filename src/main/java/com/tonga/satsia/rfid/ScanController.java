package com.tonga.satsia.rfid;

import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rfid")
public class ScanController {
  private final ScanService scans;

  public ScanController(ScanService scans) {
    this.scans = scans;
  }

  @PostMapping(
      path = "/scan",
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  public ScanResponse scan(@Valid @RequestBody ScanRequest request) {
    return scans.process(request);
  }
}
