package com.tonga.satsia.person;

public class DuplicatePersonException extends RuntimeException {
  public static final String MESSAGE = "Code or card UID is already in use";

  public DuplicatePersonException() {
    super(MESSAGE);
  }
}
