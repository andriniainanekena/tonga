package com.tonga.satsia.person;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "persons")
public class Person {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 32)
  private String code;

  @Column(name = "first_name", nullable = false, length = 80)
  private String firstName;

  @Column(name = "last_name", nullable = false, length = 80)
  private String lastName;

  @Column(name = "rfid_uid", nullable = false, unique = true, length = 20)
  private String rfidUid;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected Person() {}

  public Person(String code, String firstName, String lastName, String rfidUid, Instant createdAt) {
    this.code = code;
    this.firstName = firstName;
    this.lastName = lastName;
    this.rfidUid = rfidUid;
    this.createdAt = createdAt;
  }

  public Long getId() {
    return id;
  }

  public String getCode() {
    return code;
  }

  public String getFirstName() {
    return firstName;
  }

  public String getLastName() {
    return lastName;
  }

  public String getRfidUid() {
    return rfidUid;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public String getFullName() {
    return firstName + " " + lastName;
  }

  public void update(String code, String firstName, String lastName, String rfidUid) {
    this.code = code;
    this.firstName = firstName;
    this.lastName = lastName;
    this.rfidUid = rfidUid;
  }
}
