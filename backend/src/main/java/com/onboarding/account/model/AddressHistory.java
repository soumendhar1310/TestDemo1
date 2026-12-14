package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** Personal data (GDPR): an address the applicant has lived at. */
@Entity
@Table(name = "address_history")
public class AddressHistory extends BaseEntity {

  @Column(name = "applicant_id", nullable = false)
  private UUID applicantId;

  @Column(name = "address_line_1", length = 120, nullable = false)
  private String addressLine1;

  @Column(name = "address_line_2", length = 120)
  private String addressLine2;

  @Column(name = "town_city", length = 80, nullable = false)
  private String townCity;

  @Column(name = "region", length = 80)
  private String region;

  @Column(name = "postcode", length = 12, nullable = false)
  private String postcode;

  @Column(name = "country_code", length = 2, nullable = false)
  private String countryCode;

  @Column(name = "resident_from", nullable = false)
  private LocalDate residentFrom;

  @Column(name = "resident_to")
  private LocalDate residentTo;

  @Column(name = "is_current", nullable = false)
  private boolean current;

  @Column(name = "validated", nullable = false)
  private boolean validated;

  protected AddressHistory() {
    // JPA
  }

  public AddressHistory(UUID id, UUID applicantId, String addressLine1, String addressLine2, String townCity,
      String region, String postcode, String countryCode, LocalDate residentFrom, LocalDate residentTo,
      boolean current, boolean validated) {
    super(id);
    this.applicantId = applicantId;
    this.addressLine1 = addressLine1;
    this.addressLine2 = addressLine2;
    this.townCity = townCity;
    this.region = region;
    this.postcode = postcode;
    this.countryCode = countryCode;
    this.residentFrom = residentFrom;
    this.residentTo = residentTo;
    this.current = current;
    this.validated = validated;
  }

  public UUID getApplicantId() { return applicantId; }
  public String getAddressLine1() { return addressLine1; }
  public String getAddressLine2() { return addressLine2; }
  public String getTownCity() { return townCity; }
  public String getRegion() { return region; }
  public String getPostcode() { return postcode; }
  public String getCountryCode() { return countryCode; }
  public LocalDate getResidentFrom() { return residentFrom; }
  public LocalDate getResidentTo() { return residentTo; }
  public boolean isCurrent() { return current; }
  public boolean isValidated() { return validated; }
}
