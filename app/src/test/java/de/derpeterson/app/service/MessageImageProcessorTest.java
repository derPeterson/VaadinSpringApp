package de.derpeterson.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derpeterson.app.service.AvatarImageProcessor.InvalidImage;
import de.derpeterson.app.service.AvatarImageProcessor.Problem;
import de.derpeterson.app.service.MessageImageProcessor.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class MessageImageProcessorTest {
  private final MessageImageProcessor messageImageProcessor =
      new MessageImageProcessor(new AvatarImageProcessor());

  @Test
  void resizesPngProportionallyAndKeepsTransparency() throws IOException {
    byte[] upload = createImage("png", BufferedImage.TYPE_INT_ARGB, 2400, 1200);

    Image image = normalize(upload);
    BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(image.bytes()));
    assertEquals("image/png", image.mediaType());
    assertEquals(1920, image.width());
    assertEquals(960, image.height());
    assertEquals(image.width(), decoded.getWidth());
    assertEquals(image.height(), decoded.getHeight());
    assertTrue(decoded.getColorModel().hasAlpha());
    assertEquals(0, decoded.getRGB(100, 100) >>> 24);
  }

  @Test
  void keepsJpegTypeAndSmallImageSize() throws IOException {
    byte[] upload = createImage("jpeg", BufferedImage.TYPE_INT_RGB, 32, 16);

    Image image = normalize(upload);
    assertEquals("image/jpeg", image.mediaType());
    assertEquals(32, image.width());
    assertEquals(16, image.height());
    assertEquals(32, ImageIO.read(new ByteArrayInputStream(image.bytes())).getWidth());
  }

  @Test
  void rejectsFilesBeyondTheConfiguredSizeAndUnsupportedFormats() throws IOException {
    byte[] upload = createImage("png", BufferedImage.TYPE_INT_ARGB, 32, 16);
    int limit = upload.length - 1;
    InvalidImage oversized =
        assertThrows(
            InvalidImage.class,
            () -> messageImageProcessor.normalize(new ByteArrayInputStream(upload), limit));
    assertEquals(Problem.SIZE, oversized.problem());

    byte[] unsupported = createImage("gif", BufferedImage.TYPE_INT_RGB, 32, 16);
    InvalidImage rejected = assertThrows(InvalidImage.class, () -> normalize(unsupported));
    assertEquals(Problem.TYPE, rejected.problem());
  }

  private Image normalize(byte[] data) throws IOException {
    return messageImageProcessor.normalize(
        new ByteArrayInputStream(data), AvatarImageProcessor.MAX_UPLOAD);
  }

  private byte[] createImage(String format, int imageType, int width, int height)
      throws IOException {
    BufferedImage raster = new BufferedImage(width, height, imageType);
    try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
      assertTrue(ImageIO.write(raster, format, output));
      return output.toByteArray();
    } finally {
      raster.flush();
    }
  }
}
