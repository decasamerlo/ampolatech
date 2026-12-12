package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.port.out.OrderRepositoryPort;
import java.util.List;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

// A @Component, not a @Repository, so a port's caller receives the exception thrown here: the
// exception translation @Repository turns on would rewrap an IllegalStateException or an
// IllegalArgumentException as Spring's InvalidDataAccessApiUsageException.
@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class OrderPostgresqlRepository implements OrderRepositoryPort {

  private final SpringDataOrderRepository springData;
  private final OrderPersistenceMapper mapper;

  @Override
  public Optional<Order> findById(OrderId id, PharmacyId pharmacyId) {
    return springData.findByIdAndPharmacyId(id.value(), pharmacyId.value()).map(mapper::toDomain);
  }

  // Orders created at the same instant come by id, so the list's order never changes between
  // two reads.
  @Override
  public List<Order> listNewestFirst(PharmacyId pharmacyId) {
    return springData
        .findByPharmacyIdOrderByAuditTrailCreatedAtDescIdDesc(pharmacyId.value())
        .stream()
        .map(mapper::toDomain)
        .toList();
  }

  @Override
  public void save(Order order, PharmacyId pharmacyId) {
    if (!order.pharmacyId().equals(pharmacyId)) {
      throw new IllegalArgumentException(
          "Order "
              + order.id().value()
              + " is of pharmacy "
              + order.pharmacyId().value()
              + ", not of pharmacy "
              + pharmacyId.value());
    }

    springData.save(mapper.toEntity(order));
  }
}
