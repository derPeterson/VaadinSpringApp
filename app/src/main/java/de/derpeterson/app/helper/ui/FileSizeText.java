package de.derpeterson.app.helper.ui;

import de.derpeterson.app.config.UploadLimits;
import java.text.NumberFormat;
import java.util.Locale;

public final class FileSizeText {
  private FileSizeText() {}

  public static String format(long bytes, Locale locale) {
    NumberFormat numbers = NumberFormat.getNumberInstance(locale);
    numbers.setMaximumFractionDigits(1);
    if (bytes < UploadLimits.BYTES_PER_KB) {
      return numbers.format(bytes) + " B";
    }
    if (bytes < UploadLimits.BYTES_PER_MB) {
      return numbers.format(bytes / (double) UploadLimits.BYTES_PER_KB) + " kB";
    }
    return numbers.format(bytes / (double) UploadLimits.BYTES_PER_MB) + " MB";
  }
}
