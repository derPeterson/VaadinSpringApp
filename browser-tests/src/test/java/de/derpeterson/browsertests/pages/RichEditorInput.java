package de.derpeterson.browsertests.pages;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.FilePayload;
import de.derpeterson.browsertests.i18n.UiTexts;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/** Locator für die sichtbare Eingabefläche des eingebetteten Editors. */
public final class RichEditorInput {
  private RichEditorInput() {}

  public static Locator body(Locator field) {
    Locator editor = field.locator("vaadin-huge-rte");
    // Das iframe ist bereits vor Abschluss der asynchronen Editor-Initialisierung sichtbar.
    editor
        .page()
        .waitForCondition(() ->
            Boolean.TRUE.equals(editor.evaluate("node => node.editor?.initialized === true")));
    return field.locator("iframe.tox-edit-area__iframe").contentFrame().locator("body");
  }

  public static Locator toolbar(Locator field, String command) {
    return field.locator(".tox-toolbar [data-mce-name='" + command + "']");
  }

  public static Locator moreFormatting(Locator field, String command) {
    Locator tool = moreFormattingPopup(field).locator("[data-mce-name='" + command + "']");
    if (!tool.isVisible()) {
      moreFormattingButton(field).click();
    }
    return tool;
  }

  public static Locator moreFormattingButton(Locator field) {
    return toolbar(field, "cosmosmoreformatting")
        .or(toolbar(field, "cosmosmarkdownmoreformatting"))
        .filter(new Locator.FilterOptions().setVisible(true));
  }

  public static Locator moreFormattingPopup(Locator field) {
    return field.page().locator(".tox-hugerte-aux .tox-toolbar__overflow:visible");
  }

  public static Locator markdown(Locator field) {
    return field.locator("cosmos-markdown-source").getByRole(AriaRole.TEXTBOX);
  }

  public static String markdownValue(Locator field) {
    return (String) field.locator("cosmos-markdown-source").evaluate("source => source.value");
  }

  public static int attachmentStatus(Page page, String attachmentPath) {
    // Der Abruf verwendet dieselbe HTTPS-Vertrauenskette und Sitzung wie der Browser.
    return ((Number)
            page.evaluate(
                "async path => (await fetch(path, {cache: 'no-store'})).status", attachmentPath))
        .intValue();
  }

  public static Locator openSavedAttachments(Locator container) {
    Locator attachmentDetails = container.locator(".cosmos-message-attachments-details:visible");
    if (!Boolean.TRUE.equals(attachmentDetails.evaluate("details => details.opened"))) {
      attachmentDetails.locator(".cosmos-message-attachments-summary").click();
    }
    Locator savedAttachments = attachmentDetails.locator(".cosmos-message-saved-attachments");
    if (!Boolean.TRUE.equals(savedAttachments.evaluate("details => details.opened"))) {
      savedAttachments.locator("vaadin-details-summary").click();
    }
    return savedAttachments.locator(".cosmos-message-attachment-list");
  }

  public static FilePayload attachmentImage(String filename, String format, int color)
      throws IOException {
    BufferedImage image = new BufferedImage(640, 320, BufferedImage.TYPE_INT_RGB);
    image.setRGB(0, 0, color);
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ImageIO.write(image, format, bytes);
    return new FilePayload(filename, "image/" + format, bytes.toByteArray());
  }

  public static void dropFiles(Locator dropZone, List<FilePayload> files) {
    List<Map<String, String>> fileData =
        files.stream()
            .map(file ->
                Map.of(
                    "name",
                    file.name,
                    "type",
                    file.mimeType,
                    "bytes",
                    Base64.getEncoder().encodeToString(file.buffer)))
            .toList();
    dropZone.evaluate(
        """
        (zone, files) => {
          const window = zone.ownerDocument.defaultView;
          const dataTransfer = new window.DataTransfer();
          for (const file of files) {
            const bytes = Uint8Array.from(atob(file.bytes), character => character.charCodeAt(0));
            dataTransfer.items.add(new window.File([bytes], file.name, { type: file.type }));
          }
          zone.dispatchEvent(new window.DragEvent('drop', { dataTransfer, bubbles: true, cancelable: true }));
        }
        """,
        fileData);
  }

  public static void selectMode(Locator field, boolean markdown) {
    UiTexts texts = UiTexts.selected();
    String label =
        markdown ? texts.getRichEditorMarkdownMode() : texts.getRichEditorFormattedMode();
    field
        .locator(".cosmos-rich-editor-mode")
        .getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(label).setExact(true))
        .click();
    assertThat(field.locator(".cosmos-rich-editor-control"))
        .hasAttribute("data-editor-mode", markdown ? "markdown" : "formatted");
  }

  public static Locator menuItem(Page page, String english, String german) {
    return page.locator(".tox-menu:visible")
        .getByText(
            UiTexts.selected().language().equals("de") ? german : english,
            new Locator.GetByTextOptions().setExact(true));
  }

  public static Locator tableGridCell(Locator field, int columns, int rows) {
    // HugeRTE stellt die Zellen des Einfügerasters zeilenweise mit zehn Spalten bereit.
    return field
        .page()
        .locator(".tox-insert-table-picker:visible [role='button']")
        .nth((rows - 1) * 10 + columns - 1);
  }
}
