package com.tonga.satsia.rfid;

import java.util.Locale;

public final class CardUid {
  public static final String PATTERN = "(?i)([0-9a-f]{8}|[0-9a-f]{14}|[0-9a-f]{20})";

  private CardUid() {}

  public static String normalize(String uid) {
    return uid.toUpperCase(Locale.ROOT);
  }
}
