package de.derpeterson.app.security;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.derpeterson.app.model.MessageAttachmentEntity;
import de.derpeterson.app.repository.MessageAttachmentRepository;
import de.derpeterson.app.service.MessageAttachmentService;
import de.derpeterson.app.service.SupportTicketService;
import de.derpeterson.app.service.UserNotificationService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;

class MessageAttachmentsControllerTest {
  private final MessageAttachmentRepository repository = mock(MessageAttachmentRepository.class);
  private final MessageAttachmentService drafts = mock(MessageAttachmentService.class);
  private final UserNotificationService notifications = mock(UserNotificationService.class);
  private final SupportTicketService tickets = mock(SupportTicketService.class);
  private final MaintenanceService maintenance = mock(MaintenanceService.class);
  private final MessageAttachmentsController controller =
      new MessageAttachmentsController(repository, drafts, notifications, tickets, maintenance);
  private final MockHttpServletRequest request = new MockHttpServletRequest();
  private final UUID id = UUID.randomUUID();

  @Test
  void maintenanceHidesAttachmentsWithoutLoadingThem() {
    when(maintenance.blocks(request)).thenReturn(true);

    assertUnavailable(controller.download(id.toString(), request));

    verifyNoInteractions(repository, drafts, notifications, tickets);
  }

  @Test
  void malformedAndMissingIdsHaveTheSameUnavailableResponse() {
    assertUnavailable(controller.image("missing", request));
    assertUnavailable(controller.image(id.toString(), request));
  }

  @Test
  void inlineImagesHavePrivateNoStoreHeadersAndNoDownloadFilename() {
    MessageAttachmentEntity image = attachment("image/png", null);
    image.setNotificationId(10L);
    when(notifications.canReadNotificationAttachment(request.getSession(false), 10L))
        .thenReturn(true);

    ResponseEntity<byte[]> response = controller.image(id.toString(), request);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(MediaType.IMAGE_PNG, response.getHeaders().getContentType());
    assertEquals("nosniff", response.getHeaders().getFirst("X-Content-Type-Options"));
    assertTrue(response.getHeaders().getCacheControl().contains("no-store"));
    assertTrue(response.getHeaders().getCacheControl().contains("private"));
    assertEquals(ContentDisposition.empty(), response.getHeaders().getContentDisposition());
    assertArrayEquals(image.getFileData(), response.getBody());
  }

  @ParameterizedTest
  @CsvSource({"image/png,,image.png", "image/jpeg,,image.jpg", "text/plain,Größe.txt,Größe.txt"})
  void authorizedDownloadsExposeTheFilenameAndBytes(
      String type, String name, String expectedFilename) {
    MessageAttachmentEntity file = attachment(type, name);
    file.setSupportReplyId(2L);
    when(tickets.canReadReplyAttachment(request, 2L)).thenReturn(true);
    if (name != null) {
      assertUnavailable(controller.image(id.toString(), request));
    }

    ResponseEntity<byte[]> response = controller.download(id.toString(), request);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    ContentDisposition disposition = response.getHeaders().getContentDisposition();
    assertTrue(disposition.isAttachment());
    assertEquals(expectedFilename, disposition.getFilename());
    assertArrayEquals(file.getFileData(), response.getBody());
  }

  @Test
  void draftDownloadsRequireTheOwningSessionAndAnUnexpiredDraft() {
    MessageAttachmentEntity file = attachment("text/plain", "notes.txt");
    UUID sessionKey = UUID.randomUUID();
    file.setDraftId(UUID.randomUUID());
    file.setDraftOwnerId(3L);
    file.setDraftSessionKey(sessionKey);
    file.setDraftExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));

    assertUnavailable(controller.download(id.toString(), request));
    when(drafts.belongsToSession(request.getSession(false), 3L, sessionKey)).thenReturn(true);
    assertEquals(HttpStatus.OK, controller.download(id.toString(), request).getStatusCode());

    file.setDraftExpiresAt(Instant.EPOCH);
    assertUnavailable(controller.download(id.toString(), request));
  }

  @Test
  void inaccessibleNotificationsAndRepliesReturnTheSameUnavailableResponse() {
    MessageAttachmentEntity file = attachment("text/plain", "notes.txt");
    file.setNotificationId(4L);
    assertUnavailable(controller.download(id.toString(), request));

    file.setNotificationId(null);
    file.setSupportReplyId(5L);
    when(tickets.canReadReplyAttachment(request, 5L))
        .thenThrow(new AccessDeniedException("closed"));
    assertUnavailable(controller.download(id.toString(), request));
  }

  private MessageAttachmentEntity attachment(String mediaType, String filename) {
    MessageAttachmentEntity file = new MessageAttachmentEntity();
    file.setId(id);
    file.setMediaType(mediaType);
    file.setOriginalFilename(filename);
    file.setFileData(new byte[] {3, 2, 1});
    when(repository.findById(id)).thenReturn(Optional.of(file));
    return file;
  }

  private static void assertUnavailable(ResponseEntity<byte[]> response) {
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals("no-store", response.getHeaders().getCacheControl());
    assertNull(response.getBody());
  }
}
