package dev.ampolatech;

import static org.assertj.core.api.Assertions.assertThat;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.Request;
import com.atlassian.oai.validator.model.Response;
import com.atlassian.oai.validator.model.SimpleResponse;
import com.atlassian.oai.validator.report.ValidationReport;
import com.atlassian.oai.validator.springweb.client.OpenApiValidationClientHttpRequestInterceptor;
import java.net.http.HttpResponse;
import org.springframework.boot.resttestclient.autoconfigure.RestTestClientBuilderCustomizer;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * Checks every exchange of the tests' {@link RestTestClient} against the API's spec, {@code
 * api/openapi.yaml}, which the build puts on the test classpath. A request or a response that
 * drifts from the spec, in its status, content type or body, fails the test that made it.
 *
 * <p>The client lists problem details first in its {@code Accept}, so the check also fails a JSON
 * success that leaves its content type to Spring's negotiation, which would label it as a problem
 * (<i>The generated code</i> in {@code docs/conventions/api.md}).
 */
public class ApiSpecValidation implements RestTestClientBuilderCustomizer {

  private static final OpenApiInteractionValidator VALIDATOR =
      OpenApiInteractionValidator.createForSpecificationUrl("openapi.yaml").build();

  @Override
  public void customize(RestTestClient.Builder<?> builder) {
    builder.defaultHeader(HttpHeaders.ACCEPT, "application/problem+json, application/json");
    builder.requestInterceptor(new OpenApiValidationClientHttpRequestInterceptor(VALIDATOR));
  }

  /**
   * Fails unless the spec declares {@code response} for the operation at {@code method} and {@code
   * path}, whatever the request was: for an answer to a request sent past the check of requests.
   */
  static void assertDeclared(Request.Method method, String path, HttpResponse<String> response) {
    Response answer =
        SimpleResponse.Builder.status(response.statusCode())
            .withContentType(response.headers().firstValue("Content-Type").orElse(null))
            .withBody(response.body())
            .build();

    ValidationReport report = VALIDATOR.validateResponse(path, method, answer);

    assertThat(report.getMessages()).as("what the spec refuses in the answer").isEmpty();
  }
}
