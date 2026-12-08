package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dev.ampolatech.domain.InvalidInputException.Code;
import java.time.Instant;
import java.util.Optional;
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
  private static final Optional<PrescriptionId> PRESCRIPTION_ID =
      Optional.of(PrescriptionId.of(UUID.randomUUID()));
  private static final Instant REGISTERED_AT = Instant.parse("2026-11-28T22:13:00Z");
  private static final UserId REGISTERED_BY = UserId.of(UUID.randomUUID());

  @Test
  @DisplayName("should accept a patient's name of a single character")
  void should_accept_a_patients_name_of_a_single_character() {
    var order = order("A", DOCTOR_NAME, PRESCRIPTION_ID);

    assertThat(order.patientName()).isEqualTo("A");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "\t\n", " "})
  @DisplayName("should refuse a blank patient's name")
  void should_refuse_a_blank_patients_name(String patientName) {
    InvalidInputException refused =
        catchThrowableOfType(
            InvalidInputException.class, () -> order(patientName, DOCTOR_NAME, PRESCRIPTION_ID));

    assertThat(refused.field()).isEqualTo("patientName");
    assertThat(refused.code()).isEqualTo(Code.BLANK);
  }

  @Test
  @DisplayName("should accept a doctor's name of a single character")
  void should_accept_a_doctors_name_of_a_single_character() {
    var order = order(PATIENT_NAME, "A", PRESCRIPTION_ID);

    assertThat(order.doctorName()).isEqualTo("A");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "\t\n", " "})
  @DisplayName("should refuse a blank doctor's name")
  void should_refuse_a_blank_doctors_name(String doctorName) {
    InvalidInputException refused =
        catchThrowableOfType(
            InvalidInputException.class, () -> order(PATIENT_NAME, doctorName, PRESCRIPTION_ID));

    assertThat(refused.field()).isEqualTo("doctorName");
    assertThat(refused.code()).isEqualTo(Code.BLANK);
  }

  @Test
  @DisplayName("should accept an order with no prescription")
  void should_accept_an_order_with_no_prescription() {
    var order = order(PATIENT_NAME, DOCTOR_NAME, Optional.empty());

    assertThat(order.prescriptionId()).isEmpty();
  }

  @Test
  @DisplayName("should register an order with its names stripped of whitespace at either end")
  void should_register_an_order_with_its_names_stripped_of_whitespace_at_either_end() {
    var order =
        Order.create(
            ID,
            PHARMACY_ID,
            "  Marina Duarte\t",
            "\nDr. Paulo Reis ",
            PRESCRIPTION_ID,
            REGISTERED_AT,
            REGISTERED_BY);

    assertThat(order)
        .isEqualTo(
            new Order(
                ID,
                PHARMACY_ID,
                "Marina Duarte",
                "Dr. Paulo Reis",
                PRESCRIPTION_ID,
                REGISTERED_AT,
                REGISTERED_BY));
  }

  @Test
  @DisplayName("should keep the whitespace inside a name it registers")
  void should_keep_the_whitespace_inside_a_name_it_registers() {
    var order =
        Order.create(
            ID,
            PHARMACY_ID,
            "Marina  Duarte",
            "Dr. Paulo Reis",
            PRESCRIPTION_ID,
            REGISTERED_AT,
            REGISTERED_BY);

    assertThat(order.patientName()).isEqualTo("Marina  Duarte");
    assertThat(order.doctorName()).isEqualTo("Dr. Paulo Reis");
  }

  @Test
  @DisplayName("should refuse to register an order whose patient's name is whitespace alone")
  void should_refuse_to_register_an_order_whose_patients_name_is_whitespace_alone() {
    InvalidInputException refused =
        catchThrowableOfType(
            InvalidInputException.class,
            () ->
                Order.create(
                    ID,
                    PHARMACY_ID,
                    "   ",
                    DOCTOR_NAME,
                    PRESCRIPTION_ID,
                    REGISTERED_AT,
                    REGISTERED_BY));

    assertThat(refused.field()).isEqualTo("patientName");
    assertThat(refused.code()).isEqualTo(Code.BLANK);
  }

  @Test
  @DisplayName("should reject a null id")
  void should_reject_a_null_id() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            new Order(
                null,
                PHARMACY_ID,
                PATIENT_NAME,
                DOCTOR_NAME,
                PRESCRIPTION_ID,
                REGISTERED_AT,
                REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null pharmacy id")
  void should_reject_a_null_pharmacy_id() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            new Order(
                ID,
                null,
                PATIENT_NAME,
                DOCTOR_NAME,
                PRESCRIPTION_ID,
                REGISTERED_AT,
                REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null patient's name")
  void should_reject_a_null_patients_name() {
    assertThatNullPointerException().isThrownBy(() -> order(null, DOCTOR_NAME, PRESCRIPTION_ID));
  }

  @Test
  @DisplayName("should reject a null patient's name to register")
  void should_reject_a_null_patients_name_to_register() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            Order.create(
                ID, PHARMACY_ID, null, DOCTOR_NAME, PRESCRIPTION_ID, REGISTERED_AT, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null doctor's name")
  void should_reject_a_null_doctors_name() {
    assertThatNullPointerException().isThrownBy(() -> order(PATIENT_NAME, null, PRESCRIPTION_ID));
  }

  @Test
  @DisplayName("should reject a null doctor's name to register")
  void should_reject_a_null_doctors_name_to_register() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            Order.create(
                ID,
                PHARMACY_ID,
                PATIENT_NAME,
                null,
                PRESCRIPTION_ID,
                REGISTERED_AT,
                REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null in place of an absent prescription")
  void should_reject_a_null_in_place_of_an_absent_prescription() {
    assertThatNullPointerException().isThrownBy(() -> order(PATIENT_NAME, DOCTOR_NAME, null));
  }

  @Test
  @DisplayName("should reject a null instant of registration")
  void should_reject_a_null_instant_of_registration() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            new Order(
                ID, PHARMACY_ID, PATIENT_NAME, DOCTOR_NAME, PRESCRIPTION_ID, null, REGISTERED_BY));
  }

  @Test
  @DisplayName("should reject a null registering user")
  void should_reject_a_null_registering_user() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            new Order(
                ID, PHARMACY_ID, PATIENT_NAME, DOCTOR_NAME, PRESCRIPTION_ID, REGISTERED_AT, null));
  }

  private static Order order(
      String patientName, String doctorName, Optional<PrescriptionId> prescriptionId) {
    return new Order(
        ID, PHARMACY_ID, patientName, doctorName, prescriptionId, REGISTERED_AT, REGISTERED_BY);
  }
}
