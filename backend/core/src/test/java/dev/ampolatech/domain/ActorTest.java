package dev.ampolatech.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ActorTest {

  private static final UserId USER_ID = UserId.of(UUID.randomUUID());
  private static final PharmacyId PHARMACY_ID = PharmacyId.of(UUID.randomUUID());
  private static final Set<Role> ROLES = Set.of(Role.PHARMACIST);

  @Test
  @DisplayName("should accept an empty set of roles")
  void should_accept_an_empty_set_of_roles() {
    var actor = new Actor(USER_ID, PHARMACY_ID, Set.of());

    assertThat(actor.roles()).isEmpty();
  }

  @Test
  @DisplayName("should keep its roles when the set it was given changes")
  void should_keep_its_roles_when_the_set_it_was_given_changes() {
    var roles = new HashSet<>(Set.of(Role.PHARMACIST));
    var actor = new Actor(USER_ID, PHARMACY_ID, roles);

    roles.add(Role.SALES_AGENT);

    assertThat(actor.roles()).containsExactly(Role.PHARMACIST);
  }

  @Test
  @DisplayName("should refuse a change to its roles")
  void should_refuse_a_change_to_its_roles() {
    var actor = new Actor(USER_ID, PHARMACY_ID, ROLES);

    assertThatExceptionOfType(UnsupportedOperationException.class)
        .isThrownBy(() -> actor.roles().add(Role.SALES_AGENT));
  }

  @Test
  @DisplayName("should hold the permissions its roles grant")
  void should_hold_the_permissions_its_roles_grant() {
    var actor = new Actor(USER_ID, PHARMACY_ID, Set.of(Role.PHARMACIST));

    assertThat(actor.permissions()).isEqualTo(Role.PHARMACIST.permissions());
  }

  @Test
  @DisplayName("should hold no permission when it holds no role")
  void should_hold_no_permission_when_it_holds_no_role() {
    var actor = new Actor(USER_ID, PHARMACY_ID, Set.of());

    assertThat(actor.permissions()).isEmpty();
  }

  @Test
  @DisplayName("should allow what one of its roles grants")
  void should_allow_what_one_of_its_roles_grants() {
    var actor = new Actor(USER_ID, PHARMACY_ID, Set.of(Role.SALES_AGENT));

    assertThatCode(() -> actor.requirePermission(Permission.REGISTER_ORDER))
        .doesNotThrowAnyException();
  }

  @Test
  @DisplayName("should refuse what none of its roles grants, naming the permission")
  void should_refuse_what_none_of_its_roles_grants_naming_the_permission() {
    var actor = new Actor(USER_ID, PHARMACY_ID, Set.of());

    assertThatExceptionOfType(PermissionDeniedException.class)
        .isThrownBy(() -> actor.requirePermission(Permission.LIST_ORDERS))
        .satisfies(denied -> assertThat(denied.permission()).isEqualTo(Permission.LIST_ORDERS));
  }

  @Test
  @DisplayName("should reject a null permission to check")
  void should_reject_a_null_permission_to_check() {
    var actor = new Actor(USER_ID, PHARMACY_ID, ROLES);

    assertThatNullPointerException().isThrownBy(() -> actor.requirePermission(null));
  }

  @Test
  @DisplayName("should reject a null user id")
  void should_reject_a_null_user_id() {
    assertThatNullPointerException().isThrownBy(() -> new Actor(null, PHARMACY_ID, ROLES));
  }

  @Test
  @DisplayName("should reject a null pharmacy id")
  void should_reject_a_null_pharmacy_id() {
    assertThatNullPointerException().isThrownBy(() -> new Actor(USER_ID, null, ROLES));
  }

  @Test
  @DisplayName("should reject a null set of roles")
  void should_reject_a_null_set_of_roles() {
    assertThatNullPointerException().isThrownBy(() -> new Actor(USER_ID, PHARMACY_ID, null));
  }

  @Test
  @DisplayName("should reject a set of roles holding null")
  void should_reject_a_set_of_roles_holding_null() {
    var roles = new HashSet<>(Arrays.asList(Role.PHARMACIST, null));

    assertThatNullPointerException().isThrownBy(() -> new Actor(USER_ID, PHARMACY_ID, roles));
  }
}
