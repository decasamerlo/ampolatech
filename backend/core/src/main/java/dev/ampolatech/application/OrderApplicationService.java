package dev.ampolatech.application;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.User;
import dev.ampolatech.domain.UserId;
import dev.ampolatech.port.in.ListOrdersQuery;
import dev.ampolatech.port.out.OrderRepositoryPort;
import dev.ampolatech.port.out.UserRepositoryPort;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationService implements ListOrdersQuery {

  private final OrderRepositoryPort orders;
  private final UserRepositoryPort users;

  @Override
  public List<ListOrdersQuery.Result> listOrders(Actor actor) {
    List<Order> pharmacyOrders = orders.listNewestFirst(actor.pharmacyId());
    if (pharmacyOrders.isEmpty()) {
      return List.of();
    }

    Map<UserId, User> registeringUsers = registeringUsersOf(pharmacyOrders, actor.pharmacyId());
    return pharmacyOrders.stream().map(order -> result(order, registeringUsers)).toList();
  }

  private Map<UserId, User> registeringUsersOf(List<Order> pharmacyOrders, PharmacyId pharmacyId) {
    Set<UserId> ids = pharmacyOrders.stream().map(Order::registeredBy).collect(Collectors.toSet());
    return users.listByIds(ids, pharmacyId).stream()
        .collect(Collectors.toMap(User::id, Function.identity()));
  }

  private static ListOrdersQuery.Result result(Order order, Map<UserId, User> registeringUsers) {
    User registeredBy = registeringUsers.get(order.registeredBy());
    if (registeredBy == null) {
      throw new IllegalStateException(
          "The user "
              + order.registeredBy().value()
              + ", who registered order "
              + order.id().value()
              + ", does not exist in pharmacy "
              + order.pharmacyId().value());
    }
    return new ListOrdersQuery.Result(order, registeredBy);
  }
}
