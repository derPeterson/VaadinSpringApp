package de.derpeterson.app.security;

import de.derpeterson.app.helper.text.MessageAttachmentLink;
import de.derpeterson.app.model.MessageAttachmentEntity;
import de.derpeterson.app.repository.MessageAttachmentRepository;
import de.derpeterson.app.service.MessageAttachmentService;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MessageAttachmentsController {
  private final MessageAttachmentRepository messageAttachmentRepository;
  private final MessageAttachmentService messageAttachmentService;
  private final UserNotificationService userNotificationService;
  private final SupportTicketService supportTicketService;
  private final MaintenanceService maintenanceService;

  @GetMapping(MessageAttachmentLink.PATH + "/{id}")
  @Transactional(readOnly = true)
  public ResponseEntity<byte[]> image(@PathVariable("id") String id, HttpServletRequest request) {
    return read(MessageAttachmentLink.id(MessageAttachmentLink.PATH + "/" + id), request, false);
  }

  @GetMapping(MessageAttachmentLink.DOWNLOAD_PATH + "/{id}")
  @Transactional(readOnly = true)
  public ResponseEntity<byte[]> download(
      @PathVariable("id") String id, HttpServletRequest request) {
    return read(
        MessageAttachmentLink.downloadId(MessageAttachmentLink.DOWNLOAD_PATH + "/" + id),
        request,
        true);
  }

  private ResponseEntity<byte[]> read(UUID id, HttpServletRequest request, boolean download) {
    if (id == null || maintenanceService.blocks(request)) {
      return unavailable();
    }
    try {
      MessageAttachmentEntity attachment = messageAttachmentRepository.findById(id).orElse(null);
      if (attachment == null
          || (!download && !attachment.getMediaType().startsWith("image/"))
          || !canRead(request, attachment)) {
        return unavailable();
      }
      ResponseEntity.BodyBuilder response =
          ResponseEntity.ok()
              .cacheControl(CacheControl.noStore().cachePrivate())
              .contentType(MediaType.parseMediaType(attachment.getMediaType()))
              .header("X-Content-Type-Options", "nosniff");
      if (download) {
        String filename = attachment.getOriginalFilename();
        if (filename == null) {
          filename = "image" + ("image/png".equals(attachment.getMediaType()) ? ".png" : ".jpg");
        }
        response.header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build()
                .toString());
      }
      return response.body(attachment.getFileData());
    } catch (AccessDeniedException _) {
      return unavailable();
    }
  }

  private boolean canRead(HttpServletRequest request, MessageAttachmentEntity attachment) {
    if (attachment.getDraftId() != null) {
      return attachment.getDraftExpiresAt().isAfter(Instant.now())
          && messageAttachmentService.belongsToSession(
              request.getSession(false),
              attachment.getDraftOwnerId(),
              attachment.getDraftSessionKey());
    }
    if (attachment.getNotificationId() != null) {
      return userNotificationService.canReadNotificationAttachment(
          request.getSession(false), attachment.getNotificationId());
    }
    return supportTicketService.canReadReplyAttachment(request, attachment.getSupportReplyId());
  }

  private ResponseEntity<byte[]> unavailable() {
    return ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build();
  }
}
