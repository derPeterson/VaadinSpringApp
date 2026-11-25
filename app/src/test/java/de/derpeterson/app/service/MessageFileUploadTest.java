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
    assertArrayEquals(pdf, MessageFileUpload.PDF.read(new ByteArrayInputStream(pdf)));
    assertArrayEquals(emptyZip, MessageFileUpload.ZIP.read(new ByteArrayInputStream(emptyZip)));
    assertRejected(MessageFileUpload.ZIP, pdf);
    assertRejected(MessageFileUpload.PDF, emptyZip);
  }

  @Test
  void rejectsOversizedFilesAndNonTextBytesInTextFiles() throws IOException {
    byte[] allowed = new byte[MessageFileUpload.MAXIMUM_BYTES];
    Arrays.fill(allowed, (byte) 'A');

    assertArrayEquals(allowed, MessageFileUpload.TEXT.read(new ByteArrayInputStream(allowed)));
    assertRejected(MessageFileUpload.TEXT, Arrays.copyOf(allowed, allowed.length + 1));
    assertRejected(MessageFileUpload.TEXT, new byte[] {'A', 0, 'B'});
    assertRejected(MessageFileUpload.TEXT, new byte[] {(byte) 0x80});
  }

  private static void assertRejected(MessageFileUpload type, byte[] upload) {
    MessageAttachmentService.Rejected failure =
        assertThrows(
            MessageAttachmentService.Rejected.class,
            () -> type.read(new ByteArrayInputStream(upload)));
    assertEquals(MessageAttachmentService.Problem.INVALID_FILE, failure.problem());
  }
}
