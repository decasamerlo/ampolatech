package dev.ampolatech.port.out;

import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.PharmacyId;
import java.util.List;

/**
 * Every method works within the pharmacy it is given: an order of another pharmacy is never listed
 * or stored (ADR 0003).
 */
public interface OrderRepositoryPort {

  /**
   * The pharmacy's orders, the one registered last first, in an order that stays the same from one
   * call to the next.
   */
  List<Order> listNewestFirst(PharmacyId pharmacyId);

  /**
   * Stores an order the pharmacy registered. It throws an {@link IllegalArgumentException} for an
   * order of another pharmacy.
   */
  void save(Order order, PharmacyId pharmacyId);
}
