package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.domain.CurrentActor;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives each request a random id, and puts it and the signed-in actor's user and pharmacy ids in
 * the MDC, which the log pattern prints on every line written while the request is served
 * (docs/conventions/logging.md). It puts the id in a request attribute too, from which the advice
 * writes every problem body's {@code instance} (ADR 0015). It never reads an id from a request
 * header, so no client sets one.
 *
 * <p>It comes first in the chain, so its values reach every body the advice writes, the answers no
 * controller wrote included, and it calls nothing that can throw: an exception here would answer
 * every request with the container's own error. With nobody signed in, the request's lines carry no
 * actor.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class RequestCorrelationFilter extends OncePerRequestFilter {

  /** The request attribute that holds the request's id, a {@link UUID}. */
  static final String REQUEST_ID_ATTRIBUTE =
      RequestCorrelationFilter.class.getName() + ".requestId";

  private static final String REQUEST_ID = "requestId";
  private static final String USER_ID = "userId";
  private static final String PHARMACY_ID = "pharmacyId";

  private final CurrentActor currentActor;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    try {
      UUID requestId = UUID.randomUUID();
      request.setAttribute(REQUEST_ID_ATTRIBUTE, requestId);
      MDC.put(REQUEST_ID, requestId.toString());
      currentActor
          .find()
          .ifPresent(actor -> {
            MDC.put(USER_ID, actor.userId().value().toString());
            MDC.put(PHARMACY_ID, actor.pharmacyId().value().toString());
          });

      chain.doFilter(request, response);
    } finally {
      MDC.remove(REQUEST_ID);
      MDC.remove(USER_ID);
      MDC.remove(PHARMACY_ID);
    }
  }
}
