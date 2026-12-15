package dev.ampolatech.application;

import dev.ampolatech.domain.Actor;
import dev.ampolatech.domain.AuditTrail;
import dev.ampolatech.domain.InvalidInputException;
import dev.ampolatech.domain.NotFoundException;
import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.Permission;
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
    actor.requirePermission(Permission.LIST_ORDERS);

    List<Order> pharmacyOrders = orders.listNewestFirst(actor.pharmacyId());
    if (pharmacyOrders.isEmpty()) {
      return List.of();
    }

    Map<UserId, User> creators = creatorsOf(pharmacyOrders, actor.pharmacyId());
    Map<PrescriptionId, List<String>> fileNamesByPrescription =
        fileNamesByPrescriptionOf(pharmacyOrders, actor.pharmacyId());
    return pharmacyOrders.stream()
        .map(order -> result(order, creators, fileNamesByPrescription))
        .toList();
  }

  private Map<UserId, User> creatorsOf(List<Order> pharmacyOrders, PharmacyId pharmacyId) {
    Set<UserId> userIds =
        pharmacyOrders.stream()
            .map(OrderApplicationService::creatorIdOf)
            .collect(Collectors.toSet());
    return users.listByIds(userIds, pharmacyId).stream()
        .collect(Collectors.toMap(User::id, Function.identity()));
  }

  private Map<PrescriptionId, List<String>> fileNamesByPrescriptionOf(
      List<Order> pharmacyOrders, PharmacyId pharmacyId) {
    Set<PrescriptionId> prescriptionIds =
        pharmacyOrders.stream()
            .flatMap(order -> order.prescriptionId().stream())
            .collect(Collectors.toSet());
    if (prescriptionIds.isEmpty()) {
      return Map.of();
    }
    return prescriptions.listFileNames(prescriptionIds, pharmacyId).stream()
        .collect(
            Collectors.toMap(
                PrescriptionRepositoryPort.FileNames::prescriptionId,
                PrescriptionRepositoryPort.FileNames::names));
  }

  private static ListOrdersQuery.Result result(
      Order order,
      Map<UserId, User> creators,
      Map<PrescriptionId, List<String>> fileNamesByPrescription) {
    User creator = creators.get(creatorIdOf(order));
    if (creator == null) {
      throw new IllegalStateException(
          "The user "
              + creatorIdOf(order).value()
              + ", who registered order "
              + order.id().value()
              + ", does not exist in pharmacy "
              + order.pharmacyId().value());
    }
    return new ListOrdersQuery.Result(
        order, creator, prescriptionFileNames(order, fileNamesByPrescription));
  }

  // Order refuses an audit trail that names no creator.
  private static UserId creatorIdOf(Order order) {
    return order.auditTrail().createdBy().orElseThrow();
  }

  // Every prescription has a file, and an order refers only to a prescription of its own pharmacy,
  // so an order's prescription with no names breaks an invariant.
  private static List<String> prescriptionFileNames(
      Order order, Map<PrescriptionId, List<String>> fileNamesByPrescription) {
    if (order.prescriptionId().isEmpty()) {
      return List.of();
    }
    PrescriptionId prescriptionId = order.prescriptionId().get();
    List<String> names = fileNamesByPrescription.get(prescriptionId);
    if (names == null) {
      throw new IllegalStateException(
          "Prescription "
              + prescriptionId.value()
              + ", which order "
              + order.id().value()
              + " refers to, has no file in pharmacy "
              + order.pharmacyId().value());
    }
    return names;
  }

  @Override
  public RegisterOrderUseCase.Result registerOrder(RegisterOrderUseCase.Command command) {
    command.actor().requirePermission(Permission.REGISTER_ORDER);

    Actor actor = command.actor();
    User creator = creator(actor);

    Order order =
        Order.create(
            ids.get(),
            actor.pharmacyId(),
            command.patientName(),
            command.doctorName(),
            command.prescriptionId(),
            AuditTrail.created(clock.instant(), actor.userId()));
    refuseUnknown(order.prescriptionId(), actor.pharmacyId());
    List<String> prescriptionFileNames =
        order
            .prescriptionId()
            .flatMap(id -> prescriptions.findFileNames(id, actor.pharmacyId()))
            .map(PrescriptionRepositoryPort.FileNames::names)
            .orElse(List.of());
    orders.save(order, actor.pharmacyId());

    return new RegisterOrderUseCase.Result(order, creator, prescriptionFileNames);
  }

  private User creator(Actor actor) {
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
    actor.requirePermission(Permission.OPEN_PRESCRIPTION_FILE);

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
