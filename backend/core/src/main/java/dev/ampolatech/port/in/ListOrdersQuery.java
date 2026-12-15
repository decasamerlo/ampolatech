package dev.ampolatech.port.in;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.User;
import java.util.List;

public interface ListOrdersQuery {

  /**
   * The orders of the actor's pharmacy, the one registered last first. It refuses an actor whose
   * roles don't grant {@link dev.ampolatech.domain.Permission#LIST_ORDERS} with a {@link
   * dev.ampolatech.domain.PermissionDeniedException}.
   */
  List<Result> listOrders(Actor actor);

  /**
   * {@code prescriptionFileNames} names the files of the prescription the order was registered
   * from, in their order, and is empty when the order has none.
   */
  record Result(Order order, User createdBy, List<String> prescriptionFileNames) {}
}
