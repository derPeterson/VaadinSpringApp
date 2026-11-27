package de.derpeterson.app.service;

import de.derpeterson.app.model.enums.AvatarImageFormat;
import de.derpeterson.app.service.AvatarImageProcessor.InvalidImage;
import de.derpeterson.app.service.AvatarImageProcessor.Problem;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Bereitet ein geprüftes Nachrichtenbild in seiner ursprünglichen Proportion auf. */
@Component
@RequiredArgsConstructor
public class MessageImageProcessor {
  static final int MAX_EDGE = 1920;
  static final int MAX_RESULT_BYTES = 2 * 1024 * 1024;
  private static final double SMALLER_IMAGE_SCALE = 0.75;
  private final AvatarImageProcessor rasterProcessor;

  public record Image(String mediaType, int width, int height, byte[] bytes) {
    @Override
    public boolean equals(Object candidate) {
      return candidate instanceof Image(String type, int imageWidth, int imageHeight, byte[] data)
          && width == imageWidth
          && height == imageHeight
          && Objects.equals(mediaType, type)
          && Arrays.equals(bytes, data);
    }

    @Override
    public int hashCode() {
      return 31 * Objects.hash(mediaType, width, height) + Arrays.hashCode(bytes);
    }

    @Override
    public String toString() {
      return "Image[mediaType=" + mediaType + ", width=" + width + ", height=" + height + "]";
    }
  }

  public Image normalize(InputStream stream, int uploadLimit) throws IOException {
    byte[] upload = AvatarImageProcessor.readLimited(stream, uploadLimit);
    return rasterProcessor.decodeRaster(
        upload,
        uploadLimit,
        true,
        (raster, metadata, orientation) -> resizeAndEncode(raster, metadata.format(), orientation));
  }

  private Image resizeAndEncode(BufferedImage raster, AvatarImageFormat format, int orientation)
      throws IOException {
    int width = raster.getWidth();
    int height = raster.getHeight();
    int orientedWidth = orientation >= 5 ? height : width;
    int orientedHeight = orientation >= 5 ? width : height;
    double scale = Math.min(1.0, (double) MAX_EDGE / Math.max(orientedWidth, orientedHeight));
    boolean png = format == AvatarImageFormat.PNG;
    int imageType =
        png && raster.getColorModel().hasAlpha()
            ? BufferedImage.TYPE_INT_ARGB
            : BufferedImage.TYPE_INT_RGB;
    while (true) {
      int targetWidth = Math.max(1, (int) Math.round(orientedWidth * scale));
      int targetHeight = Math.max(1, (int) Math.round(orientedHeight * scale));
      try {
        byte[] bytes =
            encodeResizedRaster(raster, format, orientation, imageType, targetWidth, targetHeight);
        return new Image(png ? "image/png" : "image/jpeg", targetWidth, targetHeight, bytes);
      } catch (InvalidImage failure) {
        if (failure.problem() != Problem.OUTPUT || targetWidth == 1 && targetHeight == 1) {
          throw failure;
        }
        // Detailreiche Bilder können trotz zulässiger Kantenlänge größer als das Speicherlimit
        // sein.
        scale *= SMALLER_IMAGE_SCALE;
      }
    }
  }

  private byte[] encodeResizedRaster(
      BufferedImage raster,
      AvatarImageFormat format,
      int orientation,
      int imageType,
      int targetWidth,
      int targetHeight)
      throws IOException {
    int orientedWidth = orientation >= 5 ? raster.getHeight() : raster.getWidth();
    int orientedHeight = orientation >= 5 ? raster.getWidth() : raster.getHeight();
    BufferedImage result = new BufferedImage(targetWidth, targetHeight, imageType);
    try {
      Graphics2D graphics = result.createGraphics();
      try {
        graphics.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.scale(
            (double) targetWidth / orientedWidth, (double) targetHeight / orientedHeight);
        graphics.transform(
            AvatarImageProcessor.transform(orientation, raster.getWidth(), raster.getHeight()));
        graphics.drawImage(raster, 0, 0, null);
      } finally {
        graphics.dispose();
      }

      return AvatarImageProcessor.encodeRaster(result, format, MAX_RESULT_BYTES);
    } finally {
      result.flush();
    }
  }
}
