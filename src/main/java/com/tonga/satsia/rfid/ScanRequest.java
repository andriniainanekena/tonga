package com.tonga.satsia.rfid;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ScanRequest(
    @NotBlank @Size(max = 80) @Pattern(regexp = "[A-Za-z0-9_-]{1,80}") String eventId,
    @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9_-]{1,64}") String deviceId,
    @NotBlank @Pattern(regexp = CardUid.PATTERN) String cardUid) {}
