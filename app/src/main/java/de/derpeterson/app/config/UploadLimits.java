package de.derpeterson.app.config;

import de.derpeterson.app.model.enums.ConfigEntry;

/** Gemeinsame Größenprüfung für die Upload-Konfiguration und die Transfergrenzen. */
public final class UploadLimits {
  public static final int BYTES_PER_KB = 1024;
  public static final int BYTES_PER_MB = BYTES_PER_KB * BYTES_PER_KB;
  public static final int MAX_MB = 100;
  public static final int MAX_ATTACHMENTS_PER_DRAFT = 20;
  public static final int MAX_DRAFT_BUDGET_FACTOR = 10;

  private UploadLimits() {}

  public static boolean isSizeEntry(ConfigEntry entry) {
    return switch (entry) {
      case MESSAGE_IMAGE_UPLOAD_MIB, MESSAGE_FILE_UPLOAD_MB, AVATAR_IMAGE_UPLOAD_MIB -> true;
      default -> false;
    };
  }

  public static boolean valid(String value) {
    try {
      int megabytes = Integer.parseInt(value);
      return megabytes >= 1 && megabytes <= MAX_MB;
    } catch (NumberFormatException _) {
      return false;
    }
  }

  public static int bytes(String configured, ConfigEntry entry) {
    String megabytes = valid(configured) ? configured : entry.getDefaultValueString();
    return Integer.parseInt(megabytes) * BYTES_PER_MB;
  }

  public static boolean validCount(String value) {
    try {
      int count = Integer.parseInt(value);
      return count >= 1 && count <= MAX_ATTACHMENTS_PER_DRAFT;
    } catch (NumberFormatException _) {
      return false;
    }
  }

  public static boolean validDraftBudgetFactor(String value) {
    try {
      int count = Integer.parseInt(value);
      return count >= 1 && count <= MAX_DRAFT_BUDGET_FACTOR;
    } catch (NumberFormatException _) {
      return false;
    }
  }

  public static int draftBudgetFactor(String configured) {
    return Integer.parseInt(
        validDraftBudgetFactor(configured)
            ? configured
            : ConfigEntry.MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR.getDefaultValueString());
  }

  public static int attachmentCount(String configured) {
    String count =
        validCount(configured)
            ? configured
            : ConfigEntry.MESSAGE_IMAGE_MAX_COUNT.getDefaultValueString();
    return Integer.parseInt(count);
  }
}
