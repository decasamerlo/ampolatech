package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PharmacyTest {

  private static final PharmacyId ID = PharmacyId.of(UUID.randomUUID());
  // Written by no user, as the database's owner writes a pharmacy and a user.
  private static final AuditTrail AUDIT_TRAIL =
      new AuditTrail(
          Instant.parse("2026-12-07T13:45:00Z"),
          Optional.empty(),
          Instant.parse("2026-12-07T13:45:00Z"),
          Optional.empty(),
          Optional.empty(),
          Optional.empty());

  @Test
  @DisplayName("should accept a name of a single character")
  void should_accept_a_name_of_a_single_character() {
    var pharmacy = new Pharmacy(ID, "A", AUDIT_TRAIL);

    assertThat(pharmacy.name()).isEqualTo("A");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "\t\n"})
  @DisplayName("should reject a blank name")
  void should_reject_a_blank_name(String name) {
    assertThatIllegalArgumentException().isThrownBy(() -> new Pharmacy(ID, name, AUDIT_TRAIL));
  }

  @Test
  @DisplayName("should reject a null id")
  void should_reject_a_null_id() {
    assertThatNullPointerException()
        .isThrownBy(() -> new Pharmacy(null, "Farmácia Primavera", AUDIT_TRAIL));
  }

  @Test
  @DisplayName("should reject a null name")
  void should_reject_a_null_name() {
    assertThatNullPointerException().isThrownBy(() -> new Pharmacy(ID, null, AUDIT_TRAIL));
  }

  @Test
  @DisplayName("should reject a null audit trail")
  void should_reject_a_null_audit_trail() {
    assertThatNullPointerException().isThrownBy(() -> new Pharmacy(ID, "Farmácia Primavera", null));
  }
}
