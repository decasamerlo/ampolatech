package dev.ampolatech.port.in;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.User;
import java.util.List;

public interface ListOrdersQuery {

  /** The orders of the actor's pharmacy, the one registered last first. */
  List<Result> listOrders(Actor actor);

  record Result(Order order, User registeredBy) {}
}
