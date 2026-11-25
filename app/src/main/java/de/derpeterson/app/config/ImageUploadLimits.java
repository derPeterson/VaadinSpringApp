package de.derpeterson.app.config;

import de.derpeterson.app.model.enums.ConfigEntry;

/** Gemeinsame Größenprüfung für die Upload-Konfiguration und die Transfergrenzen. */
public final class ImageUploadLimits {
  public static final int BYTES_PER_MB = 1_000_000;
  public static final int MAX_MB = 100;

  private ImageUploadLimits() {}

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
      return Integer.parseInt(value) >= 0;
    } catch (NumberFormatException _) {
      return false;
    }
  }

  public static int messageImageCount(String configured) {
    String count =
        validCount(configured)
            ? configured
            : ConfigEntry.MESSAGE_IMAGE_MAX_COUNT.getDefaultValueString();
    return Integer.parseInt(count);
  }
}
