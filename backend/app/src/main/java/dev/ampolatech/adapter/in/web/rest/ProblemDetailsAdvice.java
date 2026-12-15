package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.model.FieldErrorCodeDto;
import dev.ampolatech.adapter.in.web.rest.model.FieldErrorDto;
import dev.ampolatech.adapter.in.web.rest.model.InvalidInputProblemDto;
import dev.ampolatech.adapter.in.web.rest.model.NotFoundProblemDto;
import dev.ampolatech.adapter.in.web.rest.model.PermissionDeniedProblemDto;
import dev.ampolatech.adapter.in.web.rest.model.ProblemDto;
import dev.ampolatech.domain.InvalidInputException;
import dev.ampolatech.domain.NotFoundException;
import dev.ampolatech.domain.PermissionDeniedException;
import java.lang.reflect.RecordComponent;
import java.net.URI;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Writes every problem-details body (RFC 9457): a refused input as the spec's {@code
 * InvalidInputProblem}, a not-found as its {@code NotFoundProblem}, a refused permission as its
 * {@code PermissionDeniedProblem}, and every other problem as its {@code Problem} (ADR 0013). The
 * generated interfaces type only the success response, so the HTTP-seam tests hold these bodies to
 * the spec (ADR 0006).
 */
@RestControllerAdvice
@Slf4j
class ProblemDetailsAdvice extends ResponseEntityExceptionHandler {

  /** The code Bean Validation gives a refusal of {@code @NotNull}: a required property missing. */
  private static final String MISSING = "NotNull";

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

  // A problem the application raises carries no detail and no instance (ADR 0013).
  @ExceptionHandler(NotFoundException.class)
  ResponseEntity<Object> handleNotFound(NotFoundException notFound) {
    var problem =
        new NotFoundProblemDto(
            NotFoundProblemDto.TypeEnum._PROBLEMS_NOT_FOUND,
            HttpStatus.NOT_FOUND.getReasonPhrase(),
            HttpStatus.NOT_FOUND.value(),
            null,
            null,
            notFoundCode(notFound.code()));
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }

  // Each constant written out, as in fieldErrorCode.
  private static NotFoundProblemDto.CodeEnum notFoundCode(NotFoundException.Code code) {
    return switch (code) {
      case ORDER_NOT_FOUND -> NotFoundProblemDto.CodeEnum.ORDER_NOT_FOUND;
      case PRESCRIPTION_NOT_FOUND -> NotFoundProblemDto.CodeEnum.PRESCRIPTION_NOT_FOUND;
      case FILE_NOT_FOUND -> NotFoundProblemDto.CodeEnum.FILE_NOT_FOUND;
    };
  }

  // A problem the application raises carries no detail and no instance (ADR 0013), and this one
  // names no permission (ADR 0014).
  @ExceptionHandler(PermissionDeniedException.class)
  ResponseEntity<Object> handlePermissionDenied() {
    var problem =
        new PermissionDeniedProblemDto(
            PermissionDeniedProblemDto.TypeEnum._PROBLEMS_PERMISSION_DENIED,
            HttpStatus.FORBIDDEN.getReasonPhrase(),
            HttpStatus.FORBIDDEN.value(),
            null,
            null);
    return ResponseEntity.status(HttpStatus.FORBIDDEN)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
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
   * Answers a JSON body that lacks a required property as a refused input, one entry per property
   * missing, where Spring's own answer is a 400 with no entry (ADR 0013). A body refused for any
   * other constraint keeps Spring's answer.
   */
  @Override
  protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<FieldError> refusals = exception.getFieldErrors();
    boolean allMissing =
        !exception.hasGlobalErrors()
            && refusals.stream().allMatch(refusal -> MISSING.equals(refusal.getCode()));
    if (!allMissing) {
      return super.handleMethodArgumentNotValid(exception, headers, status, request);
    }

    List<String> properties = propertiesOf(exception.getBindingResult().getTarget());
    return invalidInput(
        refusals.stream()
            .map(FieldError::getField)
            .sorted(Comparator.comparingInt(properties::indexOf))
            .map(field -> new FieldErrorDto(field, FieldErrorCodeDto.REQUIRED))
            .toList());
  }

  // The generated body is a record whose components follow the spec's properties, so the entries
  // come in the order the spec lists them, which the validator's own order isn't.
  private static List<String> propertiesOf(@Nullable Object body) {
    if (body == null || !body.getClass().isRecord()) {
      throw new IllegalStateException("Expected a generated record for the body, got " + body);
    }
    return Arrays.stream(body.getClass().getRecordComponents())
        .map(RecordComponent::getName)
        .toList();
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
