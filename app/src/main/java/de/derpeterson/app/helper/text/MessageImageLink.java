package de.derpeterson.app.helper.text;

import java.util.UUID;

public final class MessageImageLink {
  public static final String PATH = "/editor-bilder";
  public static final String UPLOAD_TARGET = "message-image";
  public static final int DESCRIPTION_LIMIT = 160;
  private static final String REFERENCE_PREFIX = "#attachment-";

  private MessageImageLink() {}

  public static String url(UUID id) {
    return PATH + "/" + id;
  }

  public static String reference(UUID id) {
    return REFERENCE_PREFIX + id;
  }

  public static UUID referenceId(String source) {
    if (source == null || !source.startsWith(REFERENCE_PREFIX)) {
      return null;
    }
    return id(PATH + "/" + source.substring(REFERENCE_PREFIX.length()));
  }

  /** Akzeptiert nur die unveränderte, kanonische Pfadform ohne weitere URL-Bestandteile. */
  public static UUID id(String source) {
    if (source == null || !source.startsWith(PATH + "/") || source.length() != PATH.length() + 37) {
      return null;
    }
    try {
      UUID id = UUID.fromString(source.substring(PATH.length() + 1));
      return url(id).equals(source) ? id : null;
    } catch (IllegalArgumentException _) {
      return null;
    }
  }
}
