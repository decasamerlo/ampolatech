package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.api.OrdersApi;
import dev.ampolatech.adapter.in.web.rest.model.OrderDto;
import dev.ampolatech.adapter.in.web.rest.model.RegisterOrderRequestDto;
import dev.ampolatech.domain.CurrentActor;
import dev.ampolatech.domain.OrderId;
import dev.ampolatech.domain.PrescriptionFile;
import dev.ampolatech.port.in.GetOrderPrescriptionFileQuery;
import dev.ampolatech.port.in.ListOrdersQuery;
import dev.ampolatech.port.in.RegisterOrderUseCase;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class OrderController implements OrdersApi {

  private final CurrentActor currentActor;
  private final ListOrdersQuery listOrders;
  private final RegisterOrderUseCase registerOrder;
  private final GetOrderPrescriptionFileQuery getOrderPrescriptionFile;
  private final OrderWebMapper mapper;

  @Override
  public ResponseEntity<List<OrderDto>> listOrders() {
    List<ListOrdersQuery.Result> results = listOrders.listOrders(currentActor.get());
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            results.stream()
                .map(result ->
                    mapper.toDto(
                        result.order(), result.createdBy(), result.prescriptionFileNames()))
                .toList());
  }

  @Override
  public ResponseEntity<OrderDto> registerOrder(RegisterOrderRequestDto request) {
    RegisterOrderUseCase.Command command = mapper.toCommand(currentActor.get(), request);

    RegisterOrderUseCase.Result registered = registerOrder.registerOrder(command);

    return ResponseEntity.status(HttpStatus.CREATED)
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            mapper.toDto(
                registered.order(), registered.createdBy(), registered.prescriptionFileNames()));
  }

  /**
   * Answers the file as its media type, to be shown inline. The name goes in both {@code filename},
   * as ASCII, and {@code filename*}, as UTF-8, so a browser that reads either keeps it when the
   * file is saved (RFC 6266).
   */
  @Override
  public ResponseEntity<Resource> getOrderPrescriptionFile(UUID orderId, Integer position) {
    PrescriptionFile file =
        getOrderPrescriptionFile.getOrderPrescriptionFile(
            currentActor.get(), OrderId.of(orderId), position);

    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(file.mediaType()))
        .headers(headers ->
            headers.setContentDisposition(
                ContentDisposition.inline().filename(file.name(), StandardCharsets.UTF_8).build()))
        .body(new ByteArrayResource(file.content().bytes()));
  }
}
