package de.derpeterson.app.websocket;

import static de.derpeterson.app.helper.logging.LogSafety.safeFailure;

import com.vaadin.flow.shared.Registration;
import de.derpeterson.app.events.MessageUploadLimitsChanged;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Aktualisiert offene Entwürfe nach Änderungen an ihrem belegten Speicher oder an den Limits. */
@Component
@Slf4j
public class DraftAttachmentsBroadcaster {
  private final CopyOnWriteArrayList<Consumer<Set<Long>>> listeners = new CopyOnWriteArrayList<>();
  private final CopyOnWriteArrayList<Runnable> limitListeners = new CopyOnWriteArrayList<>();

  public Registration register(Consumer<Set<Long>> listener) {
    listeners.add(listener);
    return () -> listeners.remove(listener);
  }

  public Registration registerLimitChanges(Runnable listener) {
    limitListeners.add(listener);
    return () -> limitListeners.remove(listener);
  }

  @EventListener(MessageUploadLimitsChanged.class)
  void refreshUploadLimits() {
    for (Runnable listener : limitListeners) {
      try {
        listener.run();
      } catch (RuntimeException failure) {
        log.warn("Draft upload limits refresh deferred", safeFailure(failure));
      }
    }
  }

  public void afterChange(Set<Long> affectedAccounts) {
    if (affectedAccounts.isEmpty()) {
      return;
    }
    Set<Long> accounts = Set.copyOf(affectedAccounts);
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCommit() {
            for (Consumer<Set<Long>> listener : listeners) {
              try {
                listener.accept(accounts);
              } catch (RuntimeException failure) {
                log.warn(
                    "Draft attachment refresh deferred until next request", safeFailure(failure));
              }
            }
          }
        });
  }
}
