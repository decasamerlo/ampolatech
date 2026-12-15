package dev.ampolatech.domain;

import java.util.Objects;

/**
 * The actor's roles don't grant the permission an operation asks for, so the operation does
 * nothing. The message names the permission and nothing the request held.
 */
public final class PermissionDeniedException extends RuntimeException {

  private final Permission permission;

  public PermissionDeniedException(Permission permission) {
    super(Objects.requireNonNull(permission, "permission must not be null") + " denied");
    this.permission = permission;
  }

  public Permission permission() {
    return permission;
  }
}
