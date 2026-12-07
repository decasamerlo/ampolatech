package dev.ampolatech;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** File contents for tests, each opening as its format does and filled up to a size. */
final class TestFiles {

  private static final byte[] JPEG_OPENING = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
  private static final byte[] PNG_OPENING = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
  private static final byte[] PDF_OPENING = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] GIF_OPENING = "GIF89a".getBytes(StandardCharsets.US_ASCII);

  private TestFiles() {}

  static byte[] jpeg(int size) {
    return Arrays.copyOf(JPEG_OPENING, size);
  }

  static byte[] png(int size) {
    return Arrays.copyOf(PNG_OPENING, size);
  }

  static byte[] pdf(int size) {
    return Arrays.copyOf(PDF_OPENING, size);
  }

  static byte[] gif(int size) {
    return Arrays.copyOf(GIF_OPENING, size);
  }

  static byte[] text(String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }
}
