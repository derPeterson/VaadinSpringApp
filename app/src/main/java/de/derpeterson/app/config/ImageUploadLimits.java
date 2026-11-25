package de.derpeterson.app.config;

import de.derpeterson.app.model.enums.ConfigEntry;

/** Gemeinsame Größenprüfung für die Upload-Konfiguration und die Transfergrenzen. */
public final class ImageUploadLimits {
  public static final int BYTES_PER_MIB = 1024 * 1024;
  public static final int MAX_MIB = 20;

  private ImageUploadLimits() {}

  public static boolean valid(String value) {
    try {
      int mib = Integer.parseInt(value);
      return mib >= 1 && mib <= MAX_MIB;
    } catch (NumberFormatException _) {
      return false;
    }
  }

  public static int bytes(String configured, ConfigEntry entry) {
    String mib = valid(configured) ? configured : entry.getDefaultValueString();
    return Integer.parseInt(mib) * BYTES_PER_MIB;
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
