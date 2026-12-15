package com.tonga.satsia.person;

import com.tonga.satsia.rfid.CardUid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class PersonForm {
  @NotBlank(message = "Code is required")
  @Size(max = 32, message = "Use at most 32 characters")
  private String code = "";

  @NotBlank(message = "First name is required")
  @Size(max = 80, message = "Use at most 80 characters")
  private String firstName = "";

  @NotBlank(message = "Last name is required")
  @Size(max = 80, message = "Use at most 80 characters")
  private String lastName = "";

  @NotBlank(message = "Card UID is required")
  @Pattern(
      regexp = CardUid.PATTERN,
      message = "Enter a 4, 7 or 10 byte UID in hexadecimal")
  private String rfidUid = "";

  public static PersonForm from(Person person) {
    PersonForm form = new PersonForm();
    form.code = person.getCode();
    form.firstName = person.getFirstName();
    form.lastName = person.getLastName();
    form.rfidUid = person.getRfidUid();
    return form;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getFirstName() {
    return firstName;
  }

  public void setFirstName(String firstName) {
    this.firstName = firstName;
  }

  public String getLastName() {
    return lastName;
  }

  public void setLastName(String lastName) {
    this.lastName = lastName;
  }

  public String getRfidUid() {
    return rfidUid;
  }

  public void setRfidUid(String rfidUid) {
    this.rfidUid = rfidUid;
  }
}
