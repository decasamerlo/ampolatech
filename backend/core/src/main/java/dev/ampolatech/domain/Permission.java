package dev.ampolatech.domain;

/**
 * One thing a user may do in their pharmacy, each covering one operation. A user holds a permission
 * through a {@link Role} that grants it, never on its own.
 */
public enum Permission {
  LIST_ORDERS,
  OPEN_PRESCRIPTION_FILE,
  REGISTER_ORDER,
  REGISTER_PRESCRIPTION
}
