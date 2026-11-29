package dev.ampolatech.adapter.out.persistence.postgresql;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataOrderRepository extends JpaRepository<OrderEntity, UUID> {

  List<OrderEntity> findByPharmacyIdOrderByRegisteredAtDescIdDesc(UUID pharmacyId);
}
