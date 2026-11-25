package de.derpeterson.app.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class MessageFileUploadTest {
  private static final int LIMIT_BYTES = 1_000_000;

  @Test
  void acceptsPdfAndZipRepresentationsWithoutChangingTheirBytes() throws IOException {
    byte[] pdf = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);
    byte[] emptyZip = new byte[22];
    emptyZip[0] = 'P';
    emptyZip[1] = 'K';
    emptyZip[2] = 5;
    emptyZip[3] = 6;

    assertEquals(MessageFileUpload.PDF, MessageFileUpload.fromFilename("reference.PDF"));
    assertEquals(MessageFileUpload.ZIP, MessageFileUpload.fromFilename("export.zip"));
    assertArrayEquals(pdf, MessageFileUpload.PDF.read(new ByteArrayInputStream(pdf), LIMIT_BYTES));
    assertArrayEquals(
        emptyZip, MessageFileUpload.ZIP.read(new ByteArrayInputStream(emptyZip), LIMIT_BYTES));
    assertInvalidFile(MessageFileUpload.ZIP, pdf);
    assertInvalidFile(MessageFileUpload.PDF, emptyZip);
  }

  @Test
  void rejectsOversizedFilesAndNonTextBytesInTextFiles() throws IOException {
    byte[] allowed = new byte[LIMIT_BYTES];
    Arrays.fill(allowed, (byte) 'A');

    assertArrayEquals(
        allowed, MessageFileUpload.TEXT.read(new ByteArrayInputStream(allowed), LIMIT_BYTES));
    byte[] oversized = Arrays.copyOf(allowed, allowed.length + 1);
    MessageAttachmentService.Rejected failure =
        assertThrows(
            MessageAttachmentService.Rejected.class,
            () -> MessageFileUpload.TEXT.read(new ByteArrayInputStream(oversized), LIMIT_BYTES));
    assertEquals(MessageAttachmentService.Problem.FILE_TOO_LARGE, failure.problem());
    assertInvalidFile(MessageFileUpload.TEXT, new byte[] {'A', 0, 'B'});
    assertInvalidFile(MessageFileUpload.TEXT, new byte[] {(byte) 0x80});
  }

  private static void assertInvalidFile(MessageFileUpload type, byte[] upload) {
    MessageAttachmentService.Rejected failure =
        assertThrows(
            MessageAttachmentService.Rejected.class,
            () -> type.read(new ByteArrayInputStream(upload), LIMIT_BYTES));
    assertEquals(MessageAttachmentService.Problem.INVALID_FILE, failure.problem());
  }
}
