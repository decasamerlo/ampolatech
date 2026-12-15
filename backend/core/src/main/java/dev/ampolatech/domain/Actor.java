package dev.ampolatech.domain;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * The signed-in user a request acts for, as far as the request needs them: who they are, the
 * pharmacy they work for, and the roles they hold, if any. The rest of what AmpolaTech knows about
 * them is a {@link User}. {@code roles} is an unmodifiable copy of the set given, in no particular
 * order.
 *
 * <p>What the actor may do comes from these roles alone, never from a stored user: the sign-in
 * answers for their matching the user's (ADR 0014).
 */
public record Actor(UserId userId, PharmacyId pharmacyId, Set<Role> roles) {

  public Actor {
    Objects.requireNonNull(userId, "userId must not be null");
    Objects.requireNonNull(pharmacyId, "pharmacyId must not be null");
    Objects.requireNonNull(roles, "roles must not be null");
    // Set.copyOf also refuses a null role.
    roles = Set.copyOf(roles);
  }

  /** Every permission one of the actor's roles grants, unmodifiable and in no particular order. */
  public Set<Permission> permissions() {
    Set<Permission> granted = EnumSet.noneOf(Permission.class);
    for (Role role : roles) {
      granted.addAll(role.permissions());
    }
    return Set.copyOf(granted);
  }

  /**
   * Returns when one of the actor's roles grants {@code permission}, and throws a {@link
   * PermissionDeniedException} otherwise. An operation that needs a permission asks for it first,
   * before it reads or writes anything (ADR 0014).
   */
  public void requirePermission(Permission permission) {
    Objects.requireNonNull(permission, "permission must not be null");
    if (!permissions().contains(permission)) {
      throw new PermissionDeniedException(permission);
    }
  }
}
