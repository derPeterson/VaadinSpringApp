package de.derpeterson.app.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

enum MessageFileUpload {
  PDF(".pdf", "application/pdf"),
  ZIP(".zip", "application/zip"),
  TEXT(".txt", "text/plain");

  private final String extension;
  private final String mediaType;

  MessageFileUpload(String extension, String mediaType) {
    this.extension = extension;
    this.mediaType = mediaType;
  }

  static MessageFileUpload fromFilename(String filename) {
    if (filename == null) {
      return null;
    }
    String lower = filename.toLowerCase(Locale.ROOT);
    for (MessageFileUpload type : values()) {
      if (lower.endsWith(type.extension)) {
        return type;
      }
    }
    return null;
  }

  String mediaType() {
    return mediaType;
  }

  byte[] read(InputStream stream, int limitBytes) throws IOException {
    byte[] bytes = stream.readNBytes(limitBytes + 1);
    if (bytes.length > limitBytes) {
      throw new MessageAttachmentService.Rejected(MessageAttachmentService.Problem.FILE_TOO_LARGE);
    }
    if (bytes.length == 0 || !matches(bytes)) {
      throw new MessageAttachmentService.Rejected(MessageAttachmentService.Problem.INVALID_FILE);
    }
    return bytes;
  }

  private boolean matches(byte[] bytes) {
    return switch (this) {
      case PDF ->
          bytes.length >= 5
              && bytes[0] == '%'
              && bytes[1] == 'P'
              && bytes[2] == 'D'
              && bytes[3] == 'F'
              && bytes[4] == '-';
      case ZIP ->
          bytes.length >= 4
              && bytes[0] == 'P'
              && bytes[1] == 'K'
              && ((bytes[2] == 3 && bytes[3] == 4) || (bytes[2] == 5 && bytes[3] == 6));
      case TEXT -> isUtf8Text(bytes);
    };
  }

  private static boolean isUtf8Text(byte[] bytes) {
    try {
      return StandardCharsets.UTF_8
          .newDecoder()
          .decode(ByteBuffer.wrap(bytes))
          .chars()
          .noneMatch(c -> Character.isISOControl(c) && c != '\r' && c != '\n' && c != '\t');
    } catch (CharacterCodingException _) {
      return false;
    }
  }
}
