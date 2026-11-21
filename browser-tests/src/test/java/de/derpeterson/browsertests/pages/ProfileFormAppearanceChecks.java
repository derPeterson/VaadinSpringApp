package de.derpeterson.browsertests.pages;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;

/** Prüft die Erreichbarkeit der Profilfelder in der aktuellen Fensterbreite. */
public final class ProfileFormAppearanceChecks {
  private ProfileFormAppearanceChecks() {}

  public static void assertFieldsAreReachable(Page browserPage) {
    Locator form = browserPage.locator("#account-panel-profile .account-profile-form");
    assertThat(form).isVisible();
    browserPage.evaluate("() => document.fonts.ready");

    Locator firstName = form.locator("#account-first-name");
    Locator lastName = form.locator("#account-last-name");
    Locator email = form.locator("#account-email");
    int viewportWidth = browserPage.viewportSize().width;
    BoundingBox first = visibleBounds(firstName, viewportWidth);
    BoundingBox last = visibleBounds(lastName, viewportWidth);
    visibleBounds(email, viewportWidth);

    if (viewportWidth >= 640) {
      assertTrue(last.x >= first.x + first.width, "Die Namensfelder stehen nebeneinander.");
    } else {
      assertTrue(last.y >= first.y + first.height, "Die Namensfelder stehen untereinander.");
    }
  }

  private static BoundingBox visibleBounds(Locator field, int viewportWidth) {
    assertThat(field).isVisible();
    BoundingBox bounds = field.boundingBox();

    assertTrue(
        bounds.x >= -1 && bounds.x + bounds.width <= viewportWidth + 1,
        "Das Profilfeld muss horizontal erreichbar sein: " + field);
    return bounds;
  }
}
