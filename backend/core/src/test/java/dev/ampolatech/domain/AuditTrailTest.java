package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuditTrailTest {

  private static final Instant CREATED_AT = Instant.parse("2026-12-07T13:45:00Z");
  private static final Instant UPDATED_AT = Instant.parse("2026-12-08T09:30:00Z");
  private static final Instant DELETED_AT = Instant.parse("2026-12-09T17:05:00Z");
  private static final Optional<UserId> USER = Optional.of(UserId.of(UUID.randomUUID()));

  @Test
  @DisplayName("should create a trail whose created and updated pairs are the instant and user")
  void should_create_a_trail_whose_created_and_updated_pairs_are_the_instant_and_user() {
    UserId by = UserId.of(UUID.randomUUID());

    var auditTrail = AuditTrail.created(CREATED_AT, by);

    assertThat(auditTrail)
        .isEqualTo(
            new AuditTrail(
                CREATED_AT,
                Optional.of(by),
                CREATED_AT,
                Optional.of(by),
                Optional.empty(),
                Optional.empty()));
  }

  @Test
  @DisplayName("should accept a trail no user wrote")
  void should_accept_a_trail_no_user_wrote() {
    var auditTrail =
        new AuditTrail(
            CREATED_AT,
            Optional.empty(),
            CREATED_AT,
            Optional.empty(),
            Optional.empty(),
            Optional.empty());

    assertThat(auditTrail.createdBy()).isEmpty();
    assertThat(auditTrail.updatedBy()).isEmpty();
  }

  @Test
  @DisplayName("should accept a deletion with the user who deleted")
  void should_accept_a_deletion_with_the_user_who_deleted() {
    var auditTrail =
        new AuditTrail(CREATED_AT, USER, DELETED_AT, USER, Optional.of(DELETED_AT), USER);

    assertThat(auditTrail.deletedAt()).contains(DELETED_AT);
    assertThat(auditTrail.deletedBy()).isEqualTo(USER);
  }

  @Test
  @DisplayName("should accept a deletion no user made")
  void should_accept_a_deletion_no_user_made() {
    var auditTrail =
        new AuditTrail(
            CREATED_AT,
            USER,
            DELETED_AT,
            Optional.empty(),
            Optional.of(DELETED_AT),
            Optional.empty());

    assertThat(auditTrail.deletedAt()).contains(DELETED_AT);
    assertThat(auditTrail.deletedBy()).isEmpty();
  }

  @Test
  @DisplayName("should refuse a user who deleted without an instant of deletion")
  void should_refuse_a_user_who_deleted_without_an_instant_of_deletion() {
    assertThatIllegalArgumentException()
        .isThrownBy(
            () -> new AuditTrail(CREATED_AT, USER, UPDATED_AT, USER, Optional.empty(), USER));
  }

  @Test
  @DisplayName("should reject a null instant of creation")
  void should_reject_a_null_instant_of_creation() {
    assertThatNullPointerException()
        .isThrownBy(
            () -> new AuditTrail(null, USER, UPDATED_AT, USER, Optional.empty(), Optional.empty()));
  }

  @Test
  @DisplayName("should reject a null instant of the last update")
  void should_reject_a_null_instant_of_the_last_update() {
    assertThatNullPointerException()
        .isThrownBy(
            () -> new AuditTrail(CREATED_AT, USER, null, USER, Optional.empty(), Optional.empty()));
  }

  @Test
  @DisplayName("should reject a null in place of an absent creator")
  void should_reject_a_null_in_place_of_an_absent_creator() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            new AuditTrail(CREATED_AT, null, UPDATED_AT, USER, Optional.empty(), Optional.empty()));
  }

  @Test
  @DisplayName("should reject a null in place of an absent last updater")
  void should_reject_a_null_in_place_of_an_absent_last_updater() {
    assertThatNullPointerException()
        .isThrownBy(() ->
            new AuditTrail(CREATED_AT, USER, UPDATED_AT, null, Optional.empty(), Optional.empty()));
  }

  @Test
  @DisplayName("should reject a null in place of an absent instant of deletion")
  void should_reject_a_null_in_place_of_an_absent_instant_of_deletion() {
    assertThatNullPointerException()
        .isThrownBy(
            () -> new AuditTrail(CREATED_AT, USER, UPDATED_AT, USER, null, Optional.empty()));
  }

  @Test
  @DisplayName("should reject a null in place of an absent user who deleted")
  void should_reject_a_null_in_place_of_an_absent_user_who_deleted() {
    assertThatNullPointerException()
        .isThrownBy(
            () -> new AuditTrail(CREATED_AT, USER, UPDATED_AT, USER, Optional.empty(), null));
  }

  @Test
  @DisplayName("should reject a null instant to create a trail")
  void should_reject_a_null_instant_to_create_a_trail() {
    assertThatNullPointerException()
        .isThrownBy(() -> AuditTrail.created(null, UserId.of(UUID.randomUUID())));
  }

  @Test
  @DisplayName("should reject a null user to create a trail")
  void should_reject_a_null_user_to_create_a_trail() {
    assertThatNullPointerException().isThrownBy(() -> AuditTrail.created(CREATED_AT, null));
  }
}
