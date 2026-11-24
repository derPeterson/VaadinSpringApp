package de.derpeterson.app.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.derpeterson.app.model.enums.ConfigEntry;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ImageUploadLimitsTest {
  @ParameterizedTest
  @CsvSource({"1,1", "12,12", "20,20", "0,5", "21,5", "abc,5", "'',5"})
  void configuredLimitsStayWithinTheAvailableRange(String setting, int effectiveMiB) {
    assertEquals(
        effectiveMiB * ImageUploadLimits.BYTES_PER_MIB,
        ImageUploadLimits.bytes(setting, ConfigEntry.MESSAGE_IMAGE_UPLOAD_MIB));
    assertEquals(
        effectiveMiB * ImageUploadLimits.BYTES_PER_MIB,
        ImageUploadLimits.bytes(setting, ConfigEntry.AVATAR_IMAGE_UPLOAD_MIB));
  }
}
