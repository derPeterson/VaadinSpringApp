package de.derpeterson.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derpeterson.app.service.AvatarImageProcessor.InvalidImage;
import de.derpeterson.app.service.AvatarImageProcessor.Problem;
import de.derpeterson.app.service.MessageImageProcessor.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class MessageImageProcessorTest {
  private final MessageImageProcessor messageImageProcessor =
      new MessageImageProcessor(new AvatarImageProcessor());

  @Test
  void imageValuesCompareRasterContentsAndDimensions() {
    Image image = new Image("image/png", 3, 2, new byte[] {1, 2});
    Image copy = new Image("image/png", 3, 2, new byte[] {1, 2});
    assertEquals(image, copy);
    assertEquals(image.hashCode(), copy.hashCode());
    assertNotEquals(image, new Image("image/png", 3, 2, new byte[] {4, 2}));
    assertNotEquals(image, new Image("image/png", 3, 4, new byte[] {1, 2}));
    assertNotEquals(image, new Image("image/png", 2, 2, new byte[] {1, 2}));
    assertNotEquals(image, new Image("image/jpeg", 3, 2, new byte[] {1, 2}));
    assertTrue(image.toString().contains("width=3"));
  }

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
  void detailRichPngIsResizedFurtherToFitTheStorageLimit() throws IOException {
    int width = 1100;
    int height = 900;
    BufferedImage raster = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    Random colors = new Random(22);
    int[] pixels = new int[width];
    try (ByteArrayOutputStream upload = new ByteArrayOutputStream()) {
      for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
          pixels[x] = colors.nextInt();
        }
        raster.setRGB(0, y, width, 1, pixels, 0, width);
      }
      assertTrue(ImageIO.write(raster, "png", upload));
      assertTrue(upload.size() > MessageImageProcessor.MAX_RESULT_BYTES);
      Image image = normalize(upload.toByteArray());
      assertTrue(image.width() < width);
      assertEquals(width / (double) height, image.width() / (double) image.height(), 0.002);
      assertTrue(image.bytes().length <= MessageImageProcessor.MAX_RESULT_BYTES);
      assertTrue(ImageIO.read(new ByteArrayInputStream(image.bytes())).getColorModel().hasAlpha());
    } finally {
      raster.flush();
    }
  }

  @Test
  void rejectsFilesBeyondTheConfiguredSizeAndUnsupportedFormats() throws IOException {
    byte[] upload = createImage("png", BufferedImage.TYPE_INT_ARGB, 32, 16);
    int limit = upload.length - 1;
    ByteArrayInputStream oversizedUpload = new ByteArrayInputStream(upload);
    InvalidImage oversized =
        assertThrows(
            InvalidImage.class, () -> messageImageProcessor.normalize(oversizedUpload, limit));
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
