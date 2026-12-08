package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.api.OrdersApi;
import dev.ampolatech.adapter.in.web.rest.model.OrderDto;
import dev.ampolatech.adapter.in.web.rest.model.RegisterOrderRequestDto;
import dev.ampolatech.domain.CurrentActor;
import dev.ampolatech.port.in.ListOrdersQuery;
import dev.ampolatech.port.in.RegisterOrderUseCase;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class OrderController implements OrdersApi {

  private final CurrentActor currentActor;
  private final ListOrdersQuery listOrders;
  private final RegisterOrderUseCase registerOrder;
  private final OrderWebMapper mapper;

  @Override
  public ResponseEntity<List<OrderDto>> listOrders() {
    List<ListOrdersQuery.Result> results = listOrders.listOrders(currentActor.get());
    return ResponseEntity.ok(
        results.stream()
            .map(result -> mapper.toDto(result.order(), result.registeredBy()))
            .toList());
  }

  @Override
  public ResponseEntity<OrderDto> registerOrder(RegisterOrderRequestDto request) {
    RegisterOrderUseCase.Command command = mapper.toCommand(currentActor.get(), request);

    RegisterOrderUseCase.Result registered = registerOrder.registerOrder(command);

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(mapper.toDto(registered.order(), registered.registeredBy()));
  }
}
