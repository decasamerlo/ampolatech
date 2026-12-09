package dev.ampolatech.application;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.InvalidInputException;
import dev.ampolatech.domain.NotFoundException;
import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.domain.User;
import dev.ampolatech.domain.UserId;
import dev.ampolatech.port.in.GetOrderPrescriptionFileQuery;
import dev.ampolatech.port.in.ListOrdersQuery;
import dev.ampolatech.port.in.RegisterOrderUseCase;
import dev.ampolatech.port.out.OrderRepositoryPort;
import dev.ampolatech.port.out.PrescriptionRepositoryPort;
import dev.ampolatech.port.out.UserRepositoryPort;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationService
    implements ListOrdersQuery, RegisterOrderUseCase, GetOrderPrescriptionFileQuery {

  private final OrderRepositoryPort orders;
  private final UserRepositoryPort users;
  private final PrescriptionRepositoryPort prescriptions;
  private final Clock clock;
  private final Supplier<OrderId> ids;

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
    Set<UserId> userIds =
        pharmacyOrders.stream().map(Order::registeredBy).collect(Collectors.toSet());
    return users.listByIds(userIds, pharmacyId).stream()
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

  @Override
  public RegisterOrderUseCase.Result registerOrder(RegisterOrderUseCase.Command command) {
    Actor actor = command.actor();
    User registeredBy = registeringUser(actor);

    Order order =
        Order.create(
            ids.get(),
            actor.pharmacyId(),
            command.patientName(),
            command.doctorName(),
            command.prescriptionId(),
            clock.instant(),
            actor.userId());
    refuseUnknown(order.prescriptionId(), actor.pharmacyId());
    orders.save(order, actor.pharmacyId());

    return new RegisterOrderUseCase.Result(order, registeredBy);
  }

  private User registeringUser(Actor actor) {
    return users
        .findById(actor.userId(), actor.pharmacyId())
        .orElseThrow(() ->
            new IllegalStateException(
                "The signed-in user "
                    + actor.userId().value()
                    + " does not exist in pharmacy "
                    + actor.pharmacyId().value()));
  }

  // Another pharmacy's prescription is refused as one that doesn't exist, so the answer tells a
  // user nothing about another pharmacy's ids (ADR 0003).
  private void refuseUnknown(Optional<PrescriptionId> prescriptionId, PharmacyId pharmacyId) {
    if (prescriptionId.isPresent() && !prescriptions.existsById(prescriptionId.get(), pharmacyId)) {
      throw new InvalidInputException("prescriptionId", InvalidInputException.Code.UNKNOWN);
    }
  }

  @Override
  public PrescriptionFile getOrderPrescriptionFile(Actor actor, OrderId orderId, int position) {
    Order order =
        orders
            .findById(orderId, actor.pharmacyId())
            .orElseThrow(() -> new NotFoundException(NotFoundException.Code.ORDER_NOT_FOUND));
    PrescriptionId prescriptionId =
        order
            .prescriptionId()
            .orElseThrow(
                () -> new NotFoundException(NotFoundException.Code.PRESCRIPTION_NOT_FOUND));

    return prescriptions
        .findFile(prescriptionId, position, actor.pharmacyId())
        .orElseThrow(() -> new NotFoundException(NotFoundException.Code.FILE_NOT_FOUND));
  }
}
