package dev.ampolatech;

import dev.ampolatech.application.OrderApplicationService;
import dev.ampolatech.application.PrescriptionApplicationService;
import dev.ampolatech.application.UserApplicationService;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.PrescriptionId;
import dev.ampolatech.port.out.MediaTypeDetectionPort;
import dev.ampolatech.port.out.OrderRepositoryPort;
import dev.ampolatech.port.out.PharmacyRepositoryPort;
import dev.ampolatech.port.out.PrescriptionRepositoryPort;
import dev.ampolatech.port.out.UserRepositoryPort;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The application layer has no Spring dependency, so its services are wired here. */
@Configuration(proxyBeanMethods = false)
class ApplicationServiceConfiguration {

  /** The one clock every application service reads the time from. */
  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  OrderApplicationService orderApplicationService(
      OrderRepositoryPort orders,
      UserRepositoryPort users,
      PrescriptionRepositoryPort prescriptions,
      Clock clock) {
    return new OrderApplicationService(
        orders, users, prescriptions, clock, () -> OrderId.of(UUID.randomUUID()));
  }

  @Bean
  PrescriptionApplicationService prescriptionApplicationService(
      PrescriptionRepositoryPort prescriptions, MediaTypeDetectionPort mediaTypes, Clock clock) {
    return new PrescriptionApplicationService(
        prescriptions, mediaTypes, clock, () -> PrescriptionId.of(UUID.randomUUID()));
  }

  @Bean
  UserApplicationService userApplicationService(
      UserRepositoryPort users, PharmacyRepositoryPort pharmacies) {
    return new UserApplicationService(users, pharmacies);
  }
}
