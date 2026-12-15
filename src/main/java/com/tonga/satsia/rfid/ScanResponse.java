package com.tonga.satsia.rfid;

public record ScanResponse(
    boolean accessGranted, ScanAction action, boolean openGate, String message) {}
