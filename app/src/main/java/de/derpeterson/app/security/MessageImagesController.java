package de.derpeterson.app.security;

import de.derpeterson.app.helper.text.MessageImageLink;
import de.derpeterson.app.model.MessageImageEntity;
import de.derpeterson.app.repository.MessageImageRepository;
import de.derpeterson.app.service.MessageImageService;
import de.derpeterson.app.service.SupportTicketService;
import de.derpeterson.app.service.UserNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MessageImagesController {
  private final MessageImageRepository messageImageRepository;
  private final MessageImageService messageImageService;
  private final UserNotificationService userNotificationService;
  private final SupportTicketService supportTicketService;
  private final MaintenanceService maintenanceService;

  @GetMapping(MessageImageLink.PATH + "/{id}")
  @Transactional(readOnly = true)
  public ResponseEntity<byte[]> image(
      @PathVariable("id") String id,
      @RequestParam(name = "download", defaultValue = "false") boolean download,
      HttpServletRequest request) {
    UUID imageId = MessageImageLink.id(MessageImageLink.PATH + "/" + id);
    if (imageId == null || maintenanceService.blocks(request)) {
      return unavailable();
    }
    try {
      MessageImageEntity image = messageImageRepository.findById(imageId).orElse(null);
      if (image == null || !canRead(request, image)) {
        return unavailable();
      }
      ResponseEntity.BodyBuilder response =
          ResponseEntity.ok()
              .cacheControl(CacheControl.noStore().cachePrivate())
              .contentType(MediaType.parseMediaType(image.getMediaType()))
              .header("X-Content-Type-Options", "nosniff");
      if (download) {
        String filename = image.getOriginalFilename();
        if (filename == null) {
          filename = "image" + ("image/png".equals(image.getMediaType()) ? ".png" : ".jpg");
        }
        response.header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build()
                .toString());
      }
      return response.body(image.getImage());
    } catch (AccessDeniedException _) {
      return unavailable();
    }
  }

  private boolean canRead(HttpServletRequest request, MessageImageEntity image) {
    if (image.getDraftId() != null) {
      return image.getDraftExpiresAt().isAfter(Instant.now())
          && messageImageService.belongsToSession(
              request.getSession(false), image.getDraftOwnerId(), image.getDraftSessionKey());
    }
    if (image.getNotificationId() != null) {
      return userNotificationService.canReadNotificationImage(
          request.getSession(false), image.getNotificationId());
    }
    return supportTicketService.canReadReplyImage(request, image.getSupportReplyId());
  }

  private ResponseEntity<byte[]> unavailable() {
    return ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build();
  }
}
