package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.icon.SvgIcon;

/** Lokale Anwendungssymbole aus Lucide, Tabler, Material Symbols und HugeRTE. */
public enum AppIcon {
  ANGLE_DOUBLE_LEFT("chevrons-left"),
  ANGLE_DOUBLE_RIGHT("chevrons-right"),
  ANGLE_DOWN("chevron-down"),
  ANGLE_LEFT("chevron-left"),
  ANGLE_RIGHT("chevron-right"),
  ANGLE_UP("chevron-up"),
  ARCHIVE("archive"),
  ARROW_FORWARD("arrow-right"),
  BELL("bell"),
  BOT("bot"),
  BRUSH_CLEANING("brush-cleaning"),
  BULB(Library.TABLER, "bulb"),
  TERMINAL(Library.TABLER, "terminal-2"),
  SLIDERS("sliders-horizontal"),
  CALENDAR_USER("calendar-days"),
  CHECK("check"),
  CHECK_CHECK("check-check"),
  CHECK_CIRCLE("circle-check"),
  CLIPBOARD_COPY("clipboard-copy"),
  CLIPBOARD_LIST("clipboard-list"),
  CLOSE("x"),
  CLOSE_CIRCLE("circle-x"),
  CLOUD_LOCK(Library.TABLER, "cloud-lock"),
  NUMBER_ZERO(Library.TABLER, "square-rounded-number-0"),
  NUMBER_ONE(Library.TABLER, "square-rounded-number-1"),
  NUMBER_TWO(Library.TABLER, "square-rounded-number-2"),
  NUMBER_THREE(Library.TABLER, "square-rounded-number-3"),
  NUMBER_FOUR(Library.TABLER, "square-rounded-number-4"),
  NUMBER_FIVE(Library.TABLER, "square-rounded-number-5"),
  NUMBER_SIX(Library.TABLER, "square-rounded-number-6"),
  NUMBER_SEVEN(Library.TABLER, "square-rounded-number-7"),
  NUMBER_EIGHT(Library.TABLER, "square-rounded-number-8"),
  NUMBER_NINE(Library.TABLER, "square-rounded-number-9"),
  EXTERNAL_LINK_TABLER(Library.TABLER, "external-link"),
  EXPAND("expand"),
  CODE("code"),
  COG("settings"),
  COGS("settings-2"),
  DASHBOARD("layout-dashboard"),
  DESKTOP("monitor"),
  DOWNLOAD("download"),
  EDIT("square-pen"),
  EDITOR_ALIGN_LEFT(Library.HUGERTE, "align-left"),
  EDITOR_BOLD(Library.HUGERTE, "bold"),
  EDITOR_BULLET_LIST(Library.HUGERTE, "unordered-list"),
  EDITOR_CLEAR_FORMATTING(Library.HUGERTE, "remove-formatting"),
  EDITOR_CODE_BLOCK(Library.HUGERTE, "code-sample"),
  EDITOR_ITALIC(Library.HUGERTE, "italic"),
  EDITOR_LINK(Library.HUGERTE, "link"),
  EDITOR_MONOSPACE(Library.HUGERTE, "sourcecode"),
  EDITOR_NUMBERED_LIST(Library.HUGERTE, "ordered-list"),
  EDITOR_QUOTE(Library.HUGERTE, "quote"),
  EDITOR_UNDO(Library.HUGERTE, "undo"),
  EDITOR_REDO(Library.HUGERTE, "redo"),
  EDITOR_STRIKETHROUGH(Library.HUGERTE, "strike-through"),
  EDITOR_TABLE(Library.HUGERTE, "table"),
  EDITOR_UNDERLINE(Library.HUGERTE, "underline"),
  ELLIPSIS("ellipsis"),
  ENVELOPE("mail"),
  EYE("eye"),
  FILE_TEXT("file-text"),
  FILE_TYPE_PDF(Library.TABLER, "file-type-pdf"),
  FILE_TYPE_TXT(Library.TABLER, "file-type-txt"),
  FILE_TYPE_ZIP(Library.TABLER, "file-type-zip"),
  FILE_DIFF(Library.TABLER, "file-diff"),
  FILE_X(Library.TABLER, "file-x"),
  FILTER("list-filter"),
  FONT("type"),
  HOME("house"),
  INFO_CIRCLE("info"),
  KEY("key-round"),
  LANGUAGES("languages"),
  LIST("list"),
  LOCK("lock-keyhole"),
  LOCK_QUESTION(Library.TABLER, "lock-question"),
  LOCK_RESET(Library.MATERIAL_SYMBOLS, "lock-reset"),
  MENU("menu"),
  MESSAGE("message-square"),
  MESSAGE_SQUARE_PLUS("message-square-plus"),
  MESSAGES("messages-square"),
  MINUS("minus"),
  MINIMIZE("minimize"),
  MOUSE_POINTER_CLICK("mouse-pointer-click"),
  OPEN_SECTION("square-arrow-right-enter"),
  PAPERCLIP("paperclip"),
  PAPERPLANE("send"),
  PICTURE("image"),
  PLUS("plus"),
  QUESTION_CIRCLE("circle-help"),
  QR_CODE("qr-code"),
  REFRESH("refresh-cw"),
  ROTATE_LEFT("rotate-ccw"),
  SEARCH("search"),
  SHIELD("shield"),
  SHIELD_CHECK("shield-check"),
  SHIELD_COG("shield-cog"),
  SHIELD_KEYHOLE("shield-keyhole"),
  STATUS_CHANGE(Library.TABLER, "status-change"),
  SIGN_IN("log-in"),
  SIGN_OUT("log-out"),
  SPARKLES(Library.TABLER, "sparkles"),
  LUCIDE_SPARKLES("sparkles"),
  TRASH("trash-2"),
  UPLOAD("upload"),
  USER("user-round"),
  USERS("users-round"),
  USER_PLUS("user-round-plus"),
  USER_QUESTION(Library.TABLER, "user-question"),
  USER_COG(Library.TABLER, "user-cog"),
  USER_PAUSE(Library.TABLER, "user-pause"),
  USER_X(Library.TABLER, "user-x"),
  VERSIONS(Library.TABLER, "versions"),
  WARNING_TRIANGLE("triangle-alert"),
  WRENCH("wrench"),
  ERROR("circle-x"),
  DEVICES("monitor-smartphone"),
  MOBILE("smartphone"),
  ENVELOPE_OPEN("mail-open"),
  MAIL_CHECK("mail-check"),
  CIRCLE_MINUS("circle-minus"),
  CLOCK("clock");

  private final String iconFileName;
  private final Library library;

  private enum Library {
    LUCIDE("lucide"),
    TABLER("tabler"),
    HUGERTE("hugerte"),
    MATERIAL_SYMBOLS("material-symbols");
    private final String iconDirectory;

    Library(String iconDirectory) {
      this.iconDirectory = iconDirectory;
    }
  }

  AppIcon(String iconFileName) {
    this(Library.LUCIDE, iconFileName);
  }

  AppIcon(Library library, String iconFileName) {
    this.library = library;
    this.iconFileName = iconFileName;
  }

  public String getSource() {
    return "icons/" + library.iconDirectory + "/" + iconFileName + ".svg";
  }

  public SvgIcon create() {
    SvgIcon applicationSvgIcon = new SvgIcon(getSource());
    applicationSvgIcon.addClassName("cosmos-" + library.iconDirectory + "-icon");
    applicationSvgIcon.getElement().setAttribute("aria-hidden", "true");
    applicationSvgIcon.getElement().setAttribute("data-" + library.iconDirectory, iconFileName);

    return applicationSvgIcon;
  }
}
