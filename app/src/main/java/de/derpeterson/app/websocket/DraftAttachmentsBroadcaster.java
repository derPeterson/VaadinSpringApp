package de.derpeterson.app.websocket;

import static de.derpeterson.app.helper.logging.LogSafety.safeFailure;

import com.vaadin.flow.shared.Registration;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Invalidiert nur Entwürfe der betroffenen Konten nach erfolgreicher Bereinigung. */
@Component
@Slf4j
public class DraftAttachmentsBroadcaster {
  private final CopyOnWriteArrayList<Consumer<Set<Long>>> listeners = new CopyOnWriteArrayList<>();

  public Registration register(Consumer<Set<Long>> listener) {
    listeners.add(listener);
    return () -> listeners.remove(listener);
  }

  public void afterCleanup(Set<Long> affectedAccounts) {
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
