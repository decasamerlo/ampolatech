package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.api.OrdersApi;
import dev.ampolatech.adapter.in.web.rest.model.OrderDto;
import dev.ampolatech.domain.CurrentActor;
import dev.ampolatech.port.in.ListOrdersQuery;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class OrderController implements OrdersApi {

  private final CurrentActor currentActor;
  private final ListOrdersQuery listOrders;
  private final OrderWebMapper mapper;

  @Override
  public ResponseEntity<List<OrderDto>> listOrders() {
    List<ListOrdersQuery.Result> results = listOrders.listOrders(currentActor.get());
    return ResponseEntity.ok(results.stream().map(mapper::toDto).toList());
  }
}
