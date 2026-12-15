package dev.ampolatech.domain;

import java.util.Set;

/**
 * A named set of permissions a user holds in their pharmacy. What each role grants is fixed here,
 * and changes by a release (ADR 0014).
 */
public enum Role {
  PHARMACIST(
      Permission.LIST_ORDERS,
      Permission.OPEN_PRESCRIPTION_FILE,
      Permission.REGISTER_ORDER,
      Permission.REGISTER_PRESCRIPTION),
  SALES_AGENT(
      Permission.LIST_ORDERS,
      Permission.OPEN_PRESCRIPTION_FILE,
      Permission.REGISTER_ORDER,
      Permission.REGISTER_PRESCRIPTION);

  private final Set<Permission> permissions;

  Role(Permission... permissions) {
    this.permissions = Set.of(permissions);
  }

  /** The permissions the role grants, unmodifiable and in no particular order. */
  public Set<Permission> permissions() {
    return permissions;
  }
}
