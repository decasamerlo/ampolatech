package dev.ampolatech;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;

/**
 * A multipart/form-data body written part by part, so a test decides each part's headers: a file's
 * name as sent, blank included, and a part with no Content-Type, which Spring's own multipart
 * writer never leaves out.
 */
final class TestMultipart {

  private static final String BOUNDARY = "ampolatech-test-boundary";

  static final MediaType CONTENT_TYPE =
      MediaType.parseMediaType("multipart/form-data; boundary=" + BOUNDARY);

  private TestMultipart() {}

  /** A body of one {@code files} part per file, in the order given. */
  static byte[] ofFiles(List<FilePart> files) {
    var body = new ByteArrayOutputStream();
    for (FilePart file : files) {
      body.writeBytes(head(file).getBytes(StandardCharsets.UTF_8));
      body.writeBytes(file.content());
      body.writeBytes("\r\n".getBytes(StandardCharsets.UTF_8));
    }
    body.writeBytes(("--" + BOUNDARY + "--\r\n").getBytes(StandardCharsets.UTF_8));
    return body.toByteArray();
  }

  private static String head(FilePart file) {
    String contentType =
        file.contentType() == null ? "" : "\r\nContent-Type: " + file.contentType();
    return "--"
        + BOUNDARY
        + "\r\nContent-Disposition: form-data; name=\"files\"; filename=\""
        + file.fileName()
        + "\""
        + contentType
        + "\r\n\r\n";
  }

  /** A file as a client sends it. A null {@code contentType} leaves the header out. */
  record FilePart(String fileName, @Nullable String contentType, byte[] content) {}
}
