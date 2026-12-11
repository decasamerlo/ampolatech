package dev.ampolatech.adapter.out.persistence.postgresql;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataOrderRepository extends JpaRepository<OrderEntity, UUID> {

  Optional<OrderEntity> findByIdAndPharmacyId(UUID id, UUID pharmacyId);

  List<OrderEntity> findByPharmacyIdOrderByAuditTrailCreatedAtDescIdDesc(UUID pharmacyId);
}
