package de.derpeterson.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derpeterson.app.model.enums.AvatarImageFormat;
import de.derpeterson.app.service.AvatarImageProcessor.InvalidImage;
import de.derpeterson.app.service.AvatarImageProcessor.Problem;
import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class AvatarDraftStoreTest {
  @Test
  void accountRemovalReleasesOnlyThatAccountsDrafts() throws Exception {
    AvatarDraftStore avatarDraftStore = new AvatarDraftStore(new AvatarImageProcessor());
    UUID removedAccountDraftId = avatarDraftStore.begin(1L);
    UUID retainedAccountDraftId = avatarDraftStore.begin(2L);
    byte[] uploadedImageBytes = AvatarImageProcessorTest.image("png", 10, 10);
    UUID removedAccountImageId =
        avatarDraftStore.upload(
            removedAccountDraftId, 1L, new ByteArrayInputStream(uploadedImageBytes));
    UUID retainedAccountImageId =
        avatarDraftStore.upload(
            retainedAccountDraftId, 2L, new ByteArrayInputStream(uploadedImageBytes));

    avatarDraftStore.releaseForUser(1L);

    assertEquals(
        Problem.EXPIRED,
        assertThrows(
                InvalidImage.class,
                () -> avatarDraftStore.image(removedAccountDraftId, 1L, removedAccountImageId))
            .problem());
    assertNotNull(avatarDraftStore.image(retainedAccountDraftId, 2L, retainedAccountImageId));
  }

  @Test
  void expiryOwnershipAndCapacityBoundTemporaryOriginals() throws Exception {
    AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-10-17T12:00:00Z"));
    Clock clock =
        new Clock() {
          public ZoneId getZone() {
            return ZoneOffset.UTC;
          }

          public Clock withZone(ZoneId zone) {
            return this;
          }

          public Instant instant() {
            return now.get();
          }
        };
    AvatarDraftStore drafts = new AvatarDraftStore(new AvatarImageProcessor(), clock);
    UUID token = drafts.begin(1L);
    now.set(now.get().plusSeconds(5));
    byte[] original = AvatarImageProcessorTest.image("png", 10, 10);
    UUID id = drafts.upload(token, 1L, new ByteArrayInputStream(original));
    AvatarDraftStore.Image snapshot = drafts.image(token, 1L, id);

    assertEquals(now.get(), snapshot.uploadedAt());
    assertEquals(AvatarImageFormat.PNG, snapshot.metadata().format());
    assertEquals(original.length, snapshot.metadata().sizeBytes());
    assertEquals(10, snapshot.metadata().width());
    assertEquals(10, snapshot.metadata().height());
    assertEquals(
        Problem.EXPIRED,
        assertThrows(InvalidImage.class, () -> drafts.image(token, 2L, id)).problem());
    for (int avatarDraftIndex = 0; avatarDraftIndex < 15; avatarDraftIndex++) {
      drafts.begin(1L);
    }
    assertEquals(Problem.BUSY, assertThrows(InvalidImage.class, () -> drafts.begin(1L)).problem());
    now.set(now.get().plusSeconds(601));
    drafts.expire();

    assertEquals(
        Problem.EXPIRED,
        assertThrows(InvalidImage.class, () -> drafts.image(token, 1L, id)).problem());
    assertNotNull(drafts.begin(1L));
  }

  @Test
  void invalidReplacementRetainsTheLastAcceptedOriginal() throws Exception {
    AvatarDraftStore drafts = new AvatarDraftStore(new AvatarImageProcessor());
    UUID token = drafts.begin(1L);
    UUID id =
        drafts.upload(
            token, 1L, new ByteArrayInputStream(AvatarImageProcessorTest.image("png", 10, 10)));
    AvatarDraftStore.Image accepted = drafts.image(token, 1L, id);
    ByteArrayInputStream imageInput = new ByteArrayInputStream("bad image".getBytes());

    assertThrows(InvalidImage.class, () -> drafts.upload(token, 1L, imageInput));
    assertEquals(accepted, drafts.image(token, 1L, id));
    UUID operationId = UUID.randomUUID();

    assertEquals(
        Problem.MISSING,
        assertThrows(InvalidImage.class, () -> drafts.image(token, 1L, operationId)).problem());
    drafts.release(token);

    assertEquals(
        Problem.EXPIRED,
        assertThrows(InvalidImage.class, () -> drafts.image(token, 1L, id)).problem());
  }

  @Test
  void temporaryOriginalsShareABudgetAndReplacementReusesItsSpace() throws IOException {
    byte[] original = AvatarImageProcessorTest.image("png", 10, 10);
    AvatarDraftStore drafts =
        new AvatarDraftStore(new AvatarImageProcessor(), Clock.systemUTC(), original.length);
    UUID firstDraft = drafts.begin(1L);
    UUID secondDraft = drafts.begin(2L);
    drafts.upload(firstDraft, 1L, new ByteArrayInputStream(original));
    UUID replacement = drafts.upload(firstDraft, 1L, new ByteArrayInputStream(original));

    ByteArrayInputStream secondAccountUpload = new ByteArrayInputStream(original);
    InvalidImage full =
        assertThrows(InvalidImage.class, () -> drafts.upload(secondDraft, 2L, secondAccountUpload));
    assertEquals(Problem.BUSY, full.problem());
    assertNotNull(drafts.image(firstDraft, 1L, replacement));

    drafts.release(firstDraft);

    assertNotNull(drafts.upload(secondDraft, 2L, new ByteArrayInputStream(original)));
  }

  @Test
  void parallelUploadIsRejectedAndLateCompletionCannotRestoreACancelledDraft() throws Exception {
    AvatarDraftStore drafts = new AvatarDraftStore(new AvatarImageProcessor());
    UUID token = drafts.begin(1L);
    CountDownLatch entered = new CountDownLatch(1);
    CountDownLatch finish = new CountDownLatch(1);
    byte[] bytes = AvatarImageProcessorTest.image("png", 10, 10);
    var input =
        new FilterInputStream(new ByteArrayInputStream(bytes)) {
          @Override
          public int read(byte[] data, int offset, int length) throws IOException {
            entered.countDown();
            try {
              if (!finish.await(5, TimeUnit.SECONDS)) {
                throw new IOException("test synchronization timeout");
              }
            } catch (InterruptedException failure) {
              Thread.currentThread().interrupt();
              throw new IOException(failure);
            }
            return super.read(data, offset, length);
          }
        };
    try (ExecutorService executorService = Executors.newVirtualThreadPerTaskExecutor()) {
      Future<UUID> transfer = executorService.submit(() -> drafts.upload(token, 1L, input));
      try (ByteArrayInputStream imageInput = new ByteArrayInputStream(bytes)) {
        assertTrue(entered.await(5, TimeUnit.SECONDS));
        assertEquals(
            Problem.BUSY,
            assertThrows(InvalidImage.class, () -> drafts.upload(token, 1L, imageInput)).problem());
        drafts.release(token);
      } finally {
        finish.countDown();
      }
      ExecutionException failure =
          assertThrows(ExecutionException.class, () -> transfer.get(5, TimeUnit.SECONDS));

      assertInstanceOf(InvalidImage.class, failure.getCause());
      assertEquals(Problem.EXPIRED, ((InvalidImage) failure.getCause()).problem());
    }
  }
}
