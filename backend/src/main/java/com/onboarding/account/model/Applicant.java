package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** Personal data (GDPR): names, date of birth, email, phone. Erased through {@link #anonymise()}. */
@Entity
@Table(name = "applicant")
public class Applicant extends BaseEntity {

  @Column(name = "given_name", length = 100)
  private String givenName;

  @Column(name = "family_name", length = 100)
  private String familyName;

  @Column(name = "preferred_name", length = 100)
  private String preferredName;

  @Column(name = "date_of_birth")
  private LocalDate dateOfBirth;

  @Column(name = "email", length = 254)
  private String email;

  @Column(name = "phone", length = 40)
  private String phone;

  @Column(name = "created_by", length = 64)
  private String createdBy;

  @Column(name = "updated_by", length = 64)
  private String updatedBy;

  protected Applicant() {
    // JPA
  }

  public Applicant(UUID id, String givenName, String familyName, String email, String phone) {
    super(id);
    this.givenName = givenName;
    this.familyName = familyName;
    this.email = email;
    this.phone = phone;
  }

  public void updateDetails(String givenName, String familyName, String preferredName,
      LocalDate dateOfBirth, String phone, String actor) {
    this.givenName = givenName;
    this.familyName = familyName;
    this.preferredName = preferredName;
    this.dateOfBirth = dateOfBirth;
    this.phone = phone;
    this.updatedBy = actor;
  }

  /** Right to erasure: removes every directly identifying field while keeping the row for referential integrity. */
  public void anonymise() {
    this.givenName = null;
    this.familyName = null;
    this.preferredName = null;
    this.dateOfBirth = null;
    this.email = null;
    this.phone = null;
  }

  public String getGivenName() { return givenName; }
  public String getFamilyName() { return familyName; }
  public String getPreferredName() { return preferredName; }
  public LocalDate getDateOfBirth() { return dateOfBirth; }
  public String getEmail() { return email; }
  public String getPhone() { return phone; }
  public String getCreatedBy() { return createdBy; }
  public String getUpdatedBy() { return updatedBy; }
}
