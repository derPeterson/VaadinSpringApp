package de.derpeterson.app.service;

import de.derpeterson.app.model.enums.AvatarImageFormat;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Bereitet ein geprüftes Nachrichtenbild in seiner ursprünglichen Proportion auf. */
@Component
@RequiredArgsConstructor
public class MessageImageProcessor {
  static final int MAX_EDGE = 1920;
  static final int MAX_RESULT_BYTES = 2 * 1024 * 1024;
  private final AvatarImageProcessor rasterProcessor;

  public record Image(String mediaType, int width, int height, byte[] bytes) {}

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
    int targetWidth = Math.max(1, (int) Math.round(orientedWidth * scale));
    int targetHeight = Math.max(1, (int) Math.round(orientedHeight * scale));

    boolean png = format == AvatarImageFormat.PNG;
    int imageType = png ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
    BufferedImage result = new BufferedImage(targetWidth, targetHeight, imageType);
    try {
      Graphics2D graphics = result.createGraphics();
      try {
        graphics.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.scale(
            (double) targetWidth / orientedWidth, (double) targetHeight / orientedHeight);
        graphics.transform(AvatarImageProcessor.transform(orientation, width, height));
        graphics.drawImage(raster, 0, 0, null);
      } finally {
        graphics.dispose();
      }

      byte[] bytes = AvatarImageProcessor.encodeRaster(result, format, MAX_RESULT_BYTES);
      return new Image(png ? "image/png" : "image/jpeg", targetWidth, targetHeight, bytes);
    } finally {
      result.flush();
    }
  }
}
