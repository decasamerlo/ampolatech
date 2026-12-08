package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.model.FieldErrorCodeDto;
import dev.ampolatech.adapter.in.web.rest.model.FieldErrorDto;
import dev.ampolatech.adapter.in.web.rest.model.InvalidInputProblemDto;
import dev.ampolatech.adapter.in.web.rest.model.ProblemDto;
import dev.ampolatech.domain.InvalidInputException;
import java.net.URI;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Writes every problem-details body (RFC 9457): a refused input as the spec's {@code
 * InvalidInputProblem}, and every other problem as its {@code Problem} (ADR 0013). The generated
 * interfaces type only the success response, so the HTTP-seam tests hold these bodies to the spec
 * (ADR 0006).
 */
@RestControllerAdvice
@Slf4j
class ProblemDetailsAdvice extends ResponseEntityExceptionHandler {

  /**
   * Answers an exception nothing else handles with a 500 that carries no detail: the exception's
   * message can name a user's or a pharmacy's id.
   */
  @ExceptionHandler(Exception.class)
  @Nullable ResponseEntity<Object> handleUnexpected(Exception exception, WebRequest request) {
    log.error("Unexpected error, answered with a 500", exception);
    return handleExceptionInternal(
        exception,
        ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR),
        new HttpHeaders(),
        HttpStatus.INTERNAL_SERVER_ERROR,
        request);
  }

  @ExceptionHandler(InvalidInputException.class)
  ResponseEntity<Object> handleInvalidInput(InvalidInputException refused) {
    return invalidInput(
        List.of(new FieldErrorDto(refused.field(), fieldErrorCode(refused.code()))));
  }

  // Each constant written out rather than read with FieldErrorCodeDto.valueOf, so a code the domain
  // adds fails the compile here until someone decides what the API says about it, and renaming one
  // leaves the API's value as it is.
  private static FieldErrorCodeDto fieldErrorCode(InvalidInputException.Code code) {
    return switch (code) {
      case BLANK -> FieldErrorCodeDto.BLANK;
      case UNKNOWN -> FieldErrorCodeDto.UNKNOWN;
      case EMPTY -> FieldErrorCodeDto.EMPTY;
      case BLANK_NAME -> FieldErrorCodeDto.BLANK_NAME;
      case TOO_LARGE -> FieldErrorCodeDto.TOO_LARGE;
      case UNSUPPORTED_TYPE -> FieldErrorCodeDto.UNSUPPORTED_TYPE;
    };
  }

  /**
   * Answers a missing required part as a refused input, where Spring's own answer is a 400 with no
   * entry (ADR 0013).
   */
  @Override
  protected ResponseEntity<Object> handleMissingServletRequestPart(
      MissingServletRequestPartException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    return invalidInput(
        List.of(new FieldErrorDto(exception.getRequestPartName(), FieldErrorCodeDto.REQUIRED)));
  }

  /**
   * Answers a multipart body Spring can't read, such as one cut short, with a 400 that carries no
   * detail, as Spring answers any other unreadable body with a 400. An upload over the container's
   * limit is a subclass with a handler of its own in the superclass, so it keeps its 413.
   */
  @ExceptionHandler(MultipartException.class)
  @Nullable ResponseEntity<Object> handleUnreadableMultipart(
      MultipartException exception, WebRequest request) {
    return handleExceptionInternal(
        exception,
        ProblemDetail.forStatus(HttpStatus.BAD_REQUEST),
        new HttpHeaders(),
        HttpStatus.BAD_REQUEST,
        request);
  }

  @Override
  protected ResponseEntity<Object> createResponseEntity(
      @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
    if (!(body instanceof ProblemDetail problemDetail)) {
      throw new IllegalStateException("Expected a ProblemDetail body, got " + body);
    }

    var problem =
        new ProblemDto(
            uriReference(problemDetail.getType()),
            problemDetail.getTitle(),
            problemDetail.getStatus(),
            problemDetail.getDetail(),
            uriReference(problemDetail.getInstance()));
    return ResponseEntity.status(statusCode)
        .headers(headers)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }

  private static @Nullable String uriReference(@Nullable URI uri) {
    return uri == null ? null : uri.toString();
  }

  // A problem the application raises carries no detail and no instance (ADR 0013).
  private static ResponseEntity<Object> invalidInput(List<FieldErrorDto> errors) {
    var problem =
        new InvalidInputProblemDto(
            InvalidInputProblemDto.TypeEnum._PROBLEMS_INVALID_INPUT,
            HttpStatus.BAD_REQUEST.getReasonPhrase(),
            HttpStatus.BAD_REQUEST.value(),
            null,
            null,
            errors);
    return ResponseEntity.badRequest()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }
}
