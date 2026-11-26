package de.derpeterson.app.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
final class MessageAttachmentStartupCleanup implements SmartInitializingSingleton {
  private final MessageAttachmentService messageAttachmentService;

  @Override
  public void afterSingletonsInstantiated() {
    // Die Repositories sind initialisiert. Der Webserver nimmt erst danach Anfragen an.
    messageAttachmentService.removePreviousRunDrafts();
  }
}
