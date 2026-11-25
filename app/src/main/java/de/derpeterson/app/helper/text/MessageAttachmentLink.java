package de.derpeterson.app.helper.text;

import java.util.UUID;

public final class MessageAttachmentLink {
  public static final String PATH = "/editor-bilder";
  public static final String DOWNLOAD_PATH = "/editor-anhaenge";
  public static final String UPLOAD_TARGET = "message-image";
  public static final int DESCRIPTION_LIMIT = 160;
  private static final String REFERENCE_PREFIX = "#attachment-";

  private MessageAttachmentLink() {}

  public static String url(UUID id) {
    return PATH + "/" + id;
  }

  public static String reference(UUID id) {
    return REFERENCE_PREFIX + id;
  }

  public static String downloadUrl(UUID id) {
    return DOWNLOAD_PATH + "/" + id;
  }

  public static UUID downloadId(String source) {
    return canonicalId(source, DOWNLOAD_PATH + "/");
  }

  public static UUID referenceId(String source) {
    if (source == null || !source.startsWith(REFERENCE_PREFIX)) {
      return null;
    }
    return canonicalId(source, REFERENCE_PREFIX);
  }

  /** Akzeptiert nur die unveränderte, kanonische Pfadform ohne weitere URL-Bestandteile. */
  public static UUID id(String source) {
    return canonicalId(source, PATH + "/");
  }

  private static UUID canonicalId(String source, String prefix) {
    if (source == null || !source.startsWith(prefix) || source.length() != prefix.length() + 36) {
      return null;
    }
    try {
      UUID id = UUID.fromString(source.substring(prefix.length()));
      return (prefix + id).equals(source) ? id : null;
    } catch (IllegalArgumentException _) {
      return null;
    }
  }
}
