package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OrderTest {

  private static final OrderId ID = OrderId.of(UUID.randomUUID());
  private static final PharmacyId PHARMACY_ID = PharmacyId.of(UUID.randomUUID());
  private static final String PATIENT_NAME = "Marina Duarte";
  private static final String DOCTOR_NAME = "Dr. Paulo Reis";
  private static final Instant REGISTERED_AT = Instant.parse("2026-11-28T22:13:00Z");
  private static final UserId REGISTERED_BY = UserId.of(UUID.randomUUID());

  @Test
  @DisplayName("should accept a patient's name of a single character")
  void should_accept_a_patients_name_of_a_single_character() {
    var order = new Order(ID, PHARMACY_ID, "A", DOCTOR_NAME, REGISTERED_AT, REGISTERED_BY);

    assertThat(order.patientName()).isEqualTo("A");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "\t\n"})
  @DisplayName("should reject a blank patient's name")
  void should_reject_a_blank_patients_name(String patientName) {
    assertThatIllegalArgumentException()
        .isThrownBy(() ->
            new Order(ID, PHARMACY_ID, patientName, DOCTOR_NAME, REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should accept a doctor's name of a single character")
  void should_accept_a_doctors_name_of_a_single_character() {
    var order = new Order(ID, PHARMACY_ID, PATIENT_NAME, "A", REGISTERED_AT, REGISTERED_BY);

    assertThat(order.doctorName()).isEqualTo("A");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "\t\n"})
  @DisplayName("should reject a blank doctor's name")
  void should_reject_a_blank_doctors_name(String doctorName) {
    assertThatIllegalArgumentException()
        .isThrownBy(() ->
            new Order(ID, PHARMACY_ID, PATIENT_NAME, doctorName, REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null id")
  void should_reject_a_null_id() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            new Order(null, PHARMACY_ID, PATIENT_NAME, DOCTOR_NAME, REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null pharmacy id")
  void should_reject_a_null_pharmacy_id() {
    assertThatNullPointerException()
        .isThrownBy(
            () -> new Order(ID, null, PATIENT_NAME, DOCTOR_NAME, REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null patient's name")
  void should_reject_a_null_patients_name() {
    assertThatNullPointerException()
        .isThrownBy(
            () -> new Order(ID, PHARMACY_ID, null, DOCTOR_NAME, REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null doctor's name")
  void should_reject_a_null_doctors_name() {
    assertThatNullPointerException()
        .isThrownBy(
            () -> new Order(ID, PHARMACY_ID, PATIENT_NAME, null, REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null instant of registration")
  void should_reject_a_null_instant_of_registration() {
    assertThatNullPointerException()
        .isThrownBy(
            () -> new Order(ID, PHARMACY_ID, PATIENT_NAME, DOCTOR_NAME, null, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null registering user")
  void should_reject_a_null_registering_user() {
    assertThatNullPointerException()
        .isThrownBy(
            () -> new Order(ID, PHARMACY_ID, PATIENT_NAME, DOCTOR_NAME, REGISTERED_AT, null));
  }
}
