package dev.ampolatech.adapter.out.persistence.postgresql;

import dev.ampolatech.domain.Order;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.PharmacyId;
import dev.ampolatech.domain.UserId;
import org.springframework.stereotype.Component;

@Component
class OrderPersistenceMapper {

  Order toDomain(OrderEntity entity) {
    return new Order(
        OrderId.of(entity.getId()),
        PharmacyId.of(entity.getPharmacyId()),
        entity.getPatientName(),
        entity.getDoctorName(),
        entity.getRegisteredAt(),
        UserId.of(entity.getRegisteredBy()));
  }
}
