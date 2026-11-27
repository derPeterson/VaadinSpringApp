package de.derpeterson.app.ui.components;

import static de.derpeterson.app.helper.logging.LogSafety.safeFailure;
import static de.derpeterson.app.ui.components.CosmosCssClasses.DELETE_BUTTON;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_DESCRIPTION;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_HEADER;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_HEADING;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_ICON;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_TITLE;
import static de.derpeterson.app.ui.components.CosmosCssClasses.REFERENCE_OVERLAY;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.FlexComponent.JustifyContentMode;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.popover.PopoverPosition;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.QueryParameters;
import de.derpeterson.app.helper.text.RichTextContent;
import de.derpeterson.app.helper.text.RichTextContent.PreviewPart;
import de.derpeterson.app.helper.ui.CompactText;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.i18n.UserNotificationTexts;
import de.derpeterson.app.model.enums.UserNotificationRelevance;
import de.derpeterson.app.model.enums.UserNotificationType;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import de.derpeterson.app.service.UserNotificationService;
import de.derpeterson.app.service.UserNotificationService.AttachmentPreview;
import de.derpeterson.app.service.UserNotificationService.Item;
import de.derpeterson.app.service.UserNotificationService.ReadFilter;
import de.derpeterson.app.ui.components.AccountSettingsComponent.AccountSection;
import de.derpeterson.app.views.AccountView;
import de.derpeterson.app.views.AdminView;
import de.derpeterson.app.views.UserNotificationsView;
import jakarta.servlet.http.HttpSession;
import java.text.NumberFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;

/** Gemeinsame kompakte Vorschau und paginierter eigener Posteingang. */
public class UserNotificationsPanel extends CosmosContentCardComponent {
  private static final String COSMOS_THEME = "cosmos-theme";
  private static final String ARIA_HIDDEN = "aria-hidden";
  private static final String COSMOS_NOTIFICATION_INBOX_TOOL_CLASS =
      "cosmos-notification-inbox-tool";
  private static final String COSMOS_NOTIFICATION_ROW_ACTION_CLASS =
      "cosmos-notification-row-action";
  private static final String COSMOS_PANEL_DESCRIPTION_CLASS = PANEL_DESCRIPTION;
  private static final String COSMOS_PANEL_HEADING_CLASS = PANEL_HEADING;
  private static final String COSMOS_NOTIFICATION_BODY_CLASS = "cosmos-notification-body";

  private static final int PREVIEW_LIMIT = 5;
  private final transient MessageProperties messageProperties;
  private final transient UserNotificationService userNotificationService;
  private final transient HttpSession httpSession;
  private final boolean compact;

  // Posteingang und Lesefilter
  private final Div notificationRows = new Div();
  private final H2 inboxHeading = new H2();
  private final Span inboxDescription = new Span();
  private final Button closeInboxButton = new Button(AppIcon.CLOSE_CIRCLE.create());
  private transient Runnable closeAction = () -> {};
  private transient Consumer<Boolean> detailOpenListener = open -> {};
  private final CosmosSegmentedTabs<ReadFilter> readFilterTabs = new CosmosSegmentedTabs<>();
  private boolean updatingFilterLabels;
  private final Button markAllReadButton = new Button();
  private final Button dismissReadButton = new Button(AppIcon.TRASH.create());

  // Seitenauswahl und Zusammenfassung
  private final CosmosPagination inboxPagination;
  private final Button refreshInboxButton = new Button();
  private final Button openHistoryButton = new Button();
  private long totalItems;
  private final TextField notificationSearchField = new TextField();
  private final CosmosMetricCard totalNotificationsMetricCard = new CosmosMetricCard();
  private final CosmosMetricCard unreadNotificationsMetricCard = new CosmosMetricCard();
  private final Span notificationRetentionSpan = new Span();
  private final Span previewHint = new Span();
  private List<Long> unreadIds = List.of();
  private int page;

  // Detailansicht und Bestätigung von Aktionen
  private Dialog notificationDetailDialog;
  private Popover detailActionsMenu;
  private Item openedNotification;
  private final PortalConfirmationDialog notificationActionConfirmation;
  private final NotificationReadAllConfirmationDialog notificationReadAllConfirmationDialog;

  public UserNotificationsPanel(
      MessageProperties messageProperties,
      UserNotificationService userNotificationService,
      HttpSession httpSession,
      boolean compact) {
    this.messageProperties = messageProperties;
    this.userNotificationService = userNotificationService;
    this.httpSession = httpSession;
    this.compact = compact;
    inboxPagination =
        new CosmosPagination(
            messageProperties,
            selectedPage -> {
              page = selectedPage;
              refreshInbox();
            },
            selectedPageSize -> {
              page = 0;
              refreshInbox();
            });

    notificationActionConfirmation =
        new PortalConfirmationDialog(
            messageProperties,
            compact ? "notifications-preview-confirmation" : "notifications-inbox-confirmation");
    notificationActionConfirmation.addClassName("portal-notification-confirmation");
    notificationActionConfirmation.addOpenedChangeListener(event -> notifyOverlayState());

    notificationReadAllConfirmationDialog =
        new NotificationReadAllConfirmationDialog(
            messageProperties,
            compact
                ? "notifications-preview-read-all-confirmation"
                : "notifications-inbox-read-all-confirmation");
    notificationReadAllConfirmationDialog.addOpenedChangeListener(event -> notifyOverlayState());

    addClassNames(COSMOS_THEME, "cosmos-notifications-panel");
    setId(compact ? "notifications-preview" : "notifications-inbox");
    inboxHeading.addClassName(PANEL_TITLE);
    setAriaLabelledBy(inboxHeading);

    configureReadFilter();
    Div inboxToolbarDiv = new Div(readFilterTabs, refreshInboxButton);
    inboxToolbarDiv.addClassName("cosmos-notifications-actions");
    configureCommonActions();

    openHistoryButton.setVisible(compact);
    notificationRetentionSpan.addClassName("cosmos-notifications-secondary");

    if (compact) {
      buildPreview(inboxToolbarDiv);
    } else {
      buildInbox(inboxToolbarDiv);
    }

    add(notificationActionConfirmation, notificationReadAllConfirmationDialog);
    refreshTexts();
    addDetachListener(detachEvent -> {
      notificationActionConfirmation.close();
      notificationReadAllConfirmationDialog.close();
      if (notificationDetailDialog != null) {
        notificationDetailDialog.close();
      }
    });
  }

  private void configureReadFilter() {
    readFilterTabs.setId(compact ? "notifications-preview-filter" : "notifications-inbox-filter");
    readFilterTabs.setItems(List.of(ReadFilter.ALL, ReadFilter.UNREAD, ReadFilter.READ));
    readFilterTabs.setItemLabelGenerator(this::filterLabel);
    readFilterTabs.setRenderer(
        new com.vaadin.flow.data.renderer.ComponentRenderer<>(notificationReadFilter -> {
          Span filterLabelSpan = new Span(filterLabel(notificationReadFilter));
          Badge filterCountBadge = new Badge();
          filterCountBadge.addClassName("portal-filter-count");
          filterCountBadge.getElement().setAttribute(ARIA_HIDDEN, "true");
          long totalNotificationCount = totalItems;
          long unreadNotificationCount = unreadIds.size();
          filterCountBadge.setText(
              Long.toString(
                  switch (notificationReadFilter) {
                    case ALL -> totalNotificationCount;
                    case UNREAD -> unreadNotificationCount;
                    case READ -> Math.max(0, totalNotificationCount - unreadNotificationCount);
                  }));

          Div filterOptionDiv = new Div(filterLabelSpan, filterCountBadge);
          filterOptionDiv.addClassName("portal-read-filter-option");
          return filterOptionDiv;
        }));
    readFilterTabs.setValue(ReadFilter.ALL);
    readFilterTabs.addValueChangeListener(e -> {
      if (!updatingFilterLabels) {
        page = 0;
        refreshInbox();
      }
    });
  }

  private void configureCommonActions() {
    SvgIcon readAllIcon = AppIcon.CHECK_CHECK.create();
    readAllIcon.getElement().setAttribute(ARIA_HIDDEN, "true");
    markAllReadButton.setIcon(readAllIcon);
    dismissReadButton.addClassName(DELETE_BUTTON);
    dismissReadButton.setEnabled(false);
    dismissReadButton.addClickListener(e -> confirmDismissRead());
    refreshInboxButton.addClickListener(e -> refreshInbox(true));
    markAllReadButton.addClickListener(e -> confirmMarkAllNotificationsAsRead());
    openHistoryButton.addClickListener(e -> {
      closeAction.run();
      UI.getCurrent().navigate(UserNotificationsView.class);
    });
  }

  private void buildPreview(Div previewToolbarDiv) {
    SvgIcon previewBellSvgIcon = AppIcon.BELL.create();
    previewBellSvgIcon.getElement().setAttribute(ARIA_HIDDEN, "true");
    Div previewIconDiv = new Div(previewBellSvgIcon);
    previewIconDiv.addClassName(PANEL_ICON);
    inboxDescription.addClassName(COSMOS_PANEL_DESCRIPTION_CLASS);
    Div previewTitlesDiv = new Div(inboxHeading, inboxDescription);
    previewTitlesDiv.addClassName(COSMOS_PANEL_HEADING_CLASS);
    closeInboxButton.addThemeVariants(ButtonVariant.TERTIARY);
    closeInboxButton.addClassName(CosmosCssClasses.INLINE_BUTTON);
    closeInboxButton.addClassName("cosmos-overlay-close");
    closeInboxButton.addClickListener(e -> closeAction.run());
    Div previewHeaderDiv = new Div(previewIconDiv, previewTitlesDiv, closeInboxButton);
    previewHeaderDiv.addClassName("cosmos-notification-preview-header");
    previewToolbarDiv.addClassName("cosmos-notification-preview-toolbar");
    refreshInboxButton.setIcon(AppIcon.REFRESH.create());
    refreshInboxButton.addClassNames(
        "cosmos-notification-preview-refresh", "cosmos-notification-preview-tool");
    markAllReadButton.addClassNames(
        "cosmos-notification-preview-mark-all", "cosmos-notification-preview-tool");
    Div previewToolsDiv = new Div(refreshInboxButton, markAllReadButton);
    previewToolsDiv.addClassName("cosmos-notification-preview-tools");
    previewToolbarDiv.removeAll();
    previewToolbarDiv.add(readFilterTabs, previewToolsDiv);
    notificationRows.addClassName("cosmos-notification-preview-rows");
    previewHint.addClassName("cosmos-notification-preview-hint");
    previewHint.setVisible(false);
    Div previewContentDiv = new Div(previewToolbarDiv, previewHint, notificationRows);
    previewContentDiv.addClassName("cosmos-notification-preview-content");
    openHistoryButton.setIcon(AppIcon.EYE.create());
    openHistoryButton.addThemeVariants(ButtonVariant.PRIMARY);
    Div previewHintDiv = new Div(AppIcon.INFO_CIRCLE.create(), notificationRetentionSpan);
    previewHintDiv.addClassName("cosmos-notification-preview-retention");
    Div previewFooterDiv = new Div(openHistoryButton, previewHintDiv);
    previewFooterDiv.addClassName("cosmos-notification-preview-footer");
    setHeader(previewHeaderDiv);
    add(previewContentDiv);
    addToFooter(previewFooterDiv);
  }

  private void buildInbox(Div inboxToolbarDiv) {
    SvgIcon inboxArchiveSvgIcon = AppIcon.BELL.create();
    inboxArchiveSvgIcon.getElement().setAttribute(ARIA_HIDDEN, "true");
    Div inboxIconDiv = new Div(inboxArchiveSvgIcon);
    inboxIconDiv.addClassName(PANEL_ICON);
    inboxDescription.addClassName(COSMOS_PANEL_DESCRIPTION_CLASS);
    Div inboxTitlesDiv = new Div(inboxHeading, inboxDescription);
    inboxTitlesDiv.addClassName(COSMOS_PANEL_HEADING_CLASS);

    unreadNotificationsMetricCard.setHighlighted(true);
    totalNotificationsMetricCard.getValueSpan().setId("notifications-inbox-total");
    unreadNotificationsMetricCard.getValueSpan().setId("notifications-inbox-unread-total");
    HorizontalLayout inboxCountsLayout =
        new HorizontalLayout(totalNotificationsMetricCard, unreadNotificationsMetricCard);
    inboxCountsLayout.setPadding(false);
    inboxCountsLayout.setSpacing(false);
    inboxCountsLayout.addClassName("cosmos-notification-inbox-counts");
    Div inboxHeadingDiv = new Div(inboxIconDiv, inboxTitlesDiv);
    inboxHeadingDiv.addClassName("cosmos-notification-inbox-heading");

    Div inboxHeaderDiv = new Div(inboxHeadingDiv, inboxCountsLayout);
    inboxHeaderDiv.addClassNames(PANEL_HEADER, "cosmos-notification-inbox-header");
    refreshInboxButton.setIcon(AppIcon.REFRESH.create());
    notificationSearchField.setId("notifications-inbox-search");
    notificationSearchField.setPrefixComponent(AppIcon.SEARCH.create());
    notificationSearchField.setClearButtonVisible(true);
    notificationSearchField.setMaxLength(UserNotificationService.TITLE_LIMIT);
    notificationSearchField.setValueChangeMode(ValueChangeMode.EAGER);
    notificationSearchField.addValueChangeListener(e -> {
      page = 0;
      refreshInbox();
    });

    Div inboxToolsDiv = new Div(refreshInboxButton, markAllReadButton, dismissReadButton);
    inboxToolsDiv.addClassName("cosmos-notification-inbox-tools");
    refreshInboxButton.addClassName(COSMOS_NOTIFICATION_INBOX_TOOL_CLASS);
    markAllReadButton.addClassName(COSMOS_NOTIFICATION_INBOX_TOOL_CLASS);
    dismissReadButton.addClassName(COSMOS_NOTIFICATION_INBOX_TOOL_CLASS);
    inboxToolbarDiv.removeAll();
    Div inboxControlsDiv = new Div(readFilterTabs, inboxToolsDiv);
    inboxControlsDiv.addClassName("cosmos-notification-inbox-controls");
    inboxToolbarDiv.add(inboxControlsDiv, notificationSearchField);
    inboxToolbarDiv.addClassName("cosmos-notification-inbox-toolbar");
    notificationRows.addClassName("cosmos-notification-inbox-rows");
    inboxPagination.addClassName("cosmos-notification-inbox-pagination-row");
    inboxPagination.getPageSizeSelector().setId("notifications-inbox-page-size");
    inboxPagination.getPageSizeSelector().addClassName("portal-page-size");
    inboxPagination.getPageSizeSelector().setWidth("64px");
    Div retentionNoteDiv = new Div(AppIcon.INFO_CIRCLE.create(), notificationRetentionSpan);
    retentionNoteDiv.addClassName("cosmos-notification-inbox-retention");

    Div inboxFooterDiv = new Div(inboxPagination, retentionNoteDiv);
    inboxFooterDiv.addClassName("cosmos-notification-inbox-footer");
    add(inboxHeaderDiv, inboxToolbarDiv, notificationRows, inboxFooterDiv);
  }

  public void setCloseAction(Runnable closeAction) {
    this.closeAction = Objects.requireNonNull(closeAction);
  }

  public void setDetailOpenListener(Consumer<Boolean> listener) {
    detailOpenListener = Objects.requireNonNull(listener);
  }

  public void refreshTexts() {
    notificationActionConfirmation.refreshTexts();
    notificationReadAllConfirmationDialog.refreshTexts();
    inboxHeading.setText(messageProperties.getNotificationsTitle());
    inboxDescription.setText(
        compact
            ? messageProperties.getNotificationsDescription()
            : messageProperties.getNotificationsInboxDescription());
    totalNotificationsMetricCard.setLabel(messageProperties.getNotificationsTotal());
    unreadNotificationsMetricCard.setLabel(messageProperties.getNotificationsUnread());
    notificationSearchField.setPlaceholder(messageProperties.getNotificationsSearch());
    notificationSearchField.setAriaLabel(messageProperties.getNotificationsSearch());
    closeInboxButton.setAriaLabel(messageProperties.getNotificationsClose());
    readFilterTabs.setAriaLabel(messageProperties.getNotificationsFilter());

    updatingFilterLabels = true;
    try {
      ReadFilter selectedReadFilter = selectedFilter();
      readFilterTabs.refreshItems();
      readFilterTabs.setValue(selectedReadFilter);
    } finally {
      updatingFilterLabels = false;
    }
    refreshInboxButton.setAriaLabel(messageProperties.getNotificationsRefresh());
    refreshInboxButton.setTooltipText(messageProperties.getNotificationsRefresh());
    markAllReadButton.setAriaLabel(messageProperties.getNotificationsMarkAll());
    markAllReadButton.setTooltipText(messageProperties.getNotificationsMarkAll());
    dismissReadButton.setTooltipText(messageProperties.getNotificationsDismissRead());
    dismissReadButton.setAriaLabel(messageProperties.getNotificationsDismissRead());
    inboxPagination.refreshTexts();
    openHistoryButton.setText(messageProperties.getNotificationsHistory());
    refreshRetention();
    refreshPreviewHint();
    if (isAttached()) {
      refreshInbox();
    }
    if (notificationDetailDialog != null
        && notificationDetailDialog.isOpened()
        && openedNotification != null) {
      renderOpenedNotification();
    }
  }

  private void refreshRetention() {
    OptionalInt days = userNotificationService.retentionDays();
    notificationRetentionSpan.setText(
        days.isPresent()
            ? messageProperties.getNotificationsRetention(days.getAsInt())
            : messageProperties.getNotificationsRetentionUnlimited());
  }

  private ReadFilter selectedFilter() {
    return Objects.requireNonNullElse(readFilterTabs.getValue(), ReadFilter.ALL);
  }

  private String filterLabel(ReadFilter filter) {
    return switch (filter) {
      case ALL -> messageProperties.getNotificationsAll();
      case READ -> messageProperties.getNotificationsRead();
      case UNREAD -> messageProperties.getNotificationsUnread();
    };
  }

  private void refreshPreviewHint() {
    previewHint.setText(
        switch (selectedFilter()) {
          case ALL -> messageProperties.getNotificationsLatest(PREVIEW_LIMIT);
          case READ -> messageProperties.getNotificationsLatestRead(PREVIEW_LIMIT);
          case UNREAD -> messageProperties.getNotificationsLatestUnread(PREVIEW_LIMIT);
        });

    if (compact) {
      inboxDescription.setText(previewHint.getText());
    }
  }

  private Page<Item> loadPage() {
    if (compact) {
      return userNotificationService.inbox(httpSession, selectedFilter(), page, PREVIEW_LIMIT);
    }
    if (notificationSearchField.isEmpty()) {
      return userNotificationService.inbox(
          httpSession, selectedFilter(), page, inboxPagination.getPageSize());
    }
    return userNotificationService.searchInbox(
        httpSession,
        selectedFilter(),
        notificationSearchField.getValue(),
        UserNotificationTexts.findMatchingNotificationTypes(
            messageProperties, notificationSearchField.getValue()),
        page,
        inboxPagination.getPageSize());
  }

  public void refreshInbox() {
    refreshInbox(false);
  }

  private void refreshInbox(boolean notifyResult) {
    try {
      refreshRetention();
      refreshPreviewHint();

      Page<Item> notificationPage = loadPage();
      if (page > 0 && page >= notificationPage.getTotalPages()) {
        page = Math.max(0, notificationPage.getTotalPages() - 1);
        refreshInbox(notifyResult);
        return;
      }

      unreadIds = userNotificationService.unreadSnapshot(httpSession);
      totalItems = userNotificationService.inboxCount(httpSession);
      totalNotificationsMetricCard.setValue(totalItems);
      unreadNotificationsMetricCard.setValue(unreadIds.size());

      refreshReadFilterOptions();

      refreshOpenedDetail(notificationPage);
      markAllReadButton.setEnabled(!unreadIds.isEmpty());
      dismissReadButton.setEnabled(!compact && userNotificationService.readCount(httpSession) > 0);
      renderRows(notificationPage);

      if (!compact) {
        inboxPagination.showPage(
            page,
            notificationPage.getTotalElements(),
            inboxPagination.getPageSize(),
            notificationPage.getNumberOfElements());
      }
      if (notifyResult) {
        NotificationHelper.getInstance()
            .showTextNotification(
                messageProperties::getNotificationsRefreshed,
                null,
                NotificationHelper.NotificationType.SUCCESS);
      }
    } catch (RuntimeException _) {
      unavailable();
      if (notifyResult) {
        NotificationHelper.getInstance()
            .showTextNotification(
                messageProperties::getNotificationsUnavailable,
                NotificationHelper.NotificationType.ERROR);
      }
    }
  }

  private void refreshReadFilterOptions() {
    updatingFilterLabels = true;
    try {
      ReadFilter selectedReadFilter = selectedFilter();
      readFilterTabs.refreshItems();
      readFilterTabs.setValue(selectedReadFilter);
    } finally {
      updatingFilterLabels = false;
    }
  }

  private void refreshOpenedDetail(Page<Item> result) {
    if (notificationDetailDialog != null
        && notificationDetailDialog.isOpened()
        && openedNotification != null) {
      Item current =
          result.stream()
              .filter(item -> item.id().equals(openedNotification.id()))
              .findFirst()
              .orElseGet(() ->
                  userNotificationService
                      .inboxItem(httpSession, openedNotification.id())
                      .orElse(null));
      if (current == null) {
        notificationDetailDialog.close();
      } else if (!current.equals(openedNotification)) {
        openedNotification = current;
        renderOpenedNotification();
      }
    }
  }

  private void renderRows(Page<Item> notificationPage) {
    notificationRows.removeAll();
    if (notificationPage.isEmpty()) {
      notificationRows.add(
          new NotificationEmptyState(
              !compact && !notificationSearchField.isEmpty()
                  ? messageProperties.getNotificationsSearchEmpty()
                  : messageProperties.getNotificationsEmpty()));
    }
    List<Long> announcementIds =
        notificationPage.stream()
            .filter(item -> item.type() == UserNotificationType.ADMIN_ANNOUNCEMENT)
            .map(Item::id)
            .toList();
    Map<Long, List<AttachmentPreview>> attachments =
        userNotificationService.inboxAttachmentPreviews(httpSession, announcementIds);
    for (Item item : notificationPage) {
      notificationRows.add(
          buildNotificationRow(item, attachments.getOrDefault(item.id(), List.of())));
    }
  }

  public void unavailable() {
    notificationActionConfirmation.close();
    notificationReadAllConfirmationDialog.close();
    unreadIds = List.of();
    notificationRows.removeAll();
    notificationRows.add(new Span(messageProperties.getNotificationsUnavailable()));
    markAllReadButton.setEnabled(false);
    dismissReadButton.setEnabled(false);
    inboxPagination.showUnavailable();
    totalNotificationsMetricCard.setValue("–");
    unreadNotificationsMetricCard.setValue("–");
    if (notificationDetailDialog != null) {
      notificationDetailDialog.close();
    }
  }

  private void setNotificationBody(Div notificationBodyDiv, Item notificationItem) {
    String notificationBodyText =
        UserNotificationTexts.getNotificationBodyText(messageProperties, notificationItem);
    if (notificationItem.type() == UserNotificationType.ADMIN_ANNOUNCEMENT) {
      notificationBodyDiv.setText(notificationBodyText);
      return;
    }
    CompactText.setText(notificationBodyDiv, notificationBodyText);
  }

  private Div buildNotificationRow(Item item, List<AttachmentPreview> attachments) {
    Button notificationTitleButton =
        new Button(
            UserNotificationTexts.getNotificationTitleText(messageProperties, item),
            e -> runNotificationAction(() -> openNotificationDetails(item)));
    notificationTitleButton.addThemeVariants(ButtonVariant.TERTIARY);
    notificationTitleButton.addClassName(CosmosCssClasses.INLINE_BUTTON);
    notificationTitleButton.addClassName("cosmos-notification-title");

    if (compact) {
      return previewRow(item, notificationTitleButton, attachments);
    }

    Div notificationMetadataDiv = messageMetadata(item, attachments.size());
    notificationMetadataDiv.addClassName("cosmos-notification-inbox-meta");
    Button openNotificationButton =
        new Button(
            AppIcon.EYE.create(), e -> runNotificationAction(() -> openNotificationDetails(item)));
    openNotificationButton.addClassNames(
        COSMOS_NOTIFICATION_ROW_ACTION_CLASS, "cosmos-notification-row-open");
    openNotificationButton.setTooltipText(messageProperties.getNotificationsOpen());
    openNotificationButton.setAriaLabel(
        messageProperties.getNotificationsOpen()
            + ": "
            + UserNotificationTexts.getNotificationTitleText(messageProperties, item));

    Button markNotificationReadButton =
        new Button(AppIcon.CHECK.create(), e -> confirmMarkRead(item));
    markNotificationReadButton.setVisible(item.unread());
    markNotificationReadButton.addClassNames(
        "cosmos-notification-inbox-mark-read", COSMOS_NOTIFICATION_ROW_ACTION_CLASS);
    markNotificationReadButton.setTooltipText(messageProperties.getNotificationsMarkRead());
    markNotificationReadButton.setAriaLabel(
        messageProperties.getNotificationsMarkRead()
            + ": "
            + UserNotificationTexts.getNotificationTitleText(messageProperties, item));
    Div rowActionsDiv =
        new Div(openNotificationButton, markNotificationReadButton, dismissButton(item));
    rowActionsDiv.addClassName("cosmos-notification-inbox-actions");
    Div notificationBodyDiv = new Div();
    setPreviewBody(notificationBodyDiv, item, attachments);
    notificationBodyDiv.addClassNames(
        COSMOS_NOTIFICATION_BODY_CLASS, "cosmos-notification-inbox-message");
    Div notificationRowDiv =
        new Div(
            notificationTitleButton, notificationBodyDiv, notificationMetadataDiv, rowActionsDiv);
    notificationRowDiv.addClassNames("cosmos-notification-row", "cosmos-notification-inbox-row");
    notificationRowDiv.getElement().setAttribute("data-notification-id", item.id().toString());
    notificationRowDiv.setClassName("cosmos-notification-row--unread", item.unread());
    // Buttons behalten ihre eigene Aktion; die restliche Karte öffnet per einfachem Klick.
    notificationRowDiv
        .getElement()
        .addEventListener("click", e -> runNotificationAction(() -> openNotificationDetails(item)))
        .setFilter("!event.composedPath().some(node => node.localName === 'vaadin-button')");
    return notificationRowDiv;
  }

  private Button dismissButton(Item item) {
    Button dismiss = new Button(AppIcon.TRASH.create(), e -> confirmDismiss(item));
    dismiss.addThemeVariants(ButtonVariant.TERTIARY);
    dismiss.addClassName(CosmosCssClasses.INLINE_BUTTON);
    dismiss.addClassNames("cosmos-notification-preview-dismiss", DELETE_BUTTON);
    dismiss.setTooltipText(messageProperties.getNotificationsDismiss());
    dismiss.setAriaLabel(
        messageProperties.getNotificationsDismiss()
            + ": "
            + UserNotificationTexts.getNotificationTitleText(messageProperties, item));
    return dismiss;
  }

  private Div previewRow(
      Item item, Button previewTitleButton, List<AttachmentPreview> attachments) {
    Div previewMetadataDiv = messageMetadata(item, attachments.size());
    previewMetadataDiv.addClassName("cosmos-notification-preview-meta");
    Div previewBodyDiv = new Div();
    setPreviewBody(previewBodyDiv, item, attachments);
    previewBodyDiv.addClassNames(
        COSMOS_NOTIFICATION_BODY_CLASS, "cosmos-notification-preview-message");
    Button open =
        new Button(
            AppIcon.EYE.create(), e -> runNotificationAction(() -> openNotificationDetails(item)));
    open.setAriaLabel(
        messageProperties.getNotificationsOpen()
            + ": "
            + UserNotificationTexts.getNotificationTitleText(messageProperties, item));
    open.addClassNames(COSMOS_NOTIFICATION_ROW_ACTION_CLASS, "cosmos-notification-row-open");
    open.setTooltipText(messageProperties.getNotificationsOpen());

    Button markNotificationReadButton =
        new Button(AppIcon.CHECK.create(), e -> confirmMarkRead(item));
    markNotificationReadButton.addClassNames(
        "cosmos-notification-preview-mark-read", COSMOS_NOTIFICATION_ROW_ACTION_CLASS);
    markNotificationReadButton.setTooltipText(messageProperties.getNotificationsMarkRead());
    markNotificationReadButton.setVisible(item.unread());
    markNotificationReadButton.setAriaLabel(
        messageProperties.getNotificationsMarkRead()
            + ": "
            + UserNotificationTexts.getNotificationTitleText(messageProperties, item));
    Div previewActionsDiv = new Div(open, markNotificationReadButton, dismissButton(item));
    previewActionsDiv.addClassName("cosmos-notification-preview-actions");
    Div previewRowDiv =
        new Div(previewTitleButton, previewBodyDiv, previewMetadataDiv, previewActionsDiv);
    previewRowDiv.addClassNames("cosmos-notification-row", "cosmos-notification-preview-row");
    previewRowDiv.getElement().setAttribute("data-notification-id", item.id().toString());
    // Die Kartenlinie zeigt den Lesestatus, nicht die Bearbeitbarkeit eines Tickets.
    previewRowDiv.setClassName("cosmos-notification-row--unread", !item.read());
    // Buttons behalten ihre eigene Aktion; die restliche Karte öffnet per einfachem Klick.
    previewRowDiv
        .getElement()
        .addEventListener("click", e -> runNotificationAction(() -> openNotificationDetails(item)))
        .setFilter("!event.composedPath().some(node => node.localName === 'vaadin-button')");
    return previewRowDiv;
  }

  private void runNotificationAction(Runnable action) {
    try {
      action.run();
      refreshInbox();
    } catch (RuntimeException failure) {
      if (failure instanceof org.springframework.security.access.AccessDeniedException) {
        unavailable();
      }
      LoggerFactory.getLogger(getClass()).warn("Notification action failed", safeFailure(failure));
      NotificationHelper.getInstance()
          .showTextNotification(
              messageProperties::getNotificationsUnavailable,
              NotificationHelper.NotificationType.ERROR);
    }
  }

  private void openNotificationDetails(Item item) {
    userNotificationService.ownerId(httpSession);
    if (notificationDetailDialog != null) {
      notificationDetailDialog.close();
    }
    openedNotification = item;
    notificationDetailDialog = new Dialog();
    notificationDetailDialog.addOpenedChangeListener(e -> {
      if (!e.isOpened() && detailActionsMenu != null) {
        detailActionsMenu.close();
      }
      notifyOverlayState();
    });
    notificationDetailDialog.addClassNames(
        COSMOS_THEME, REFERENCE_OVERLAY, "cosmos-notification-dialog");
    notificationDetailDialog.setModality(com.vaadin.flow.component.ModalityMode.STRICT);
    notificationDetailDialog.getThemeNames().addAll(List.of("cosmos", "cosmos-reference"));
    notificationDetailDialog.setCloseOnOutsideClick(true);
    notificationDetailDialog.setCloseOnEsc(true);
    renderOpenedNotification();
    notificationDetailDialog.open();
  }

  private void notifyOverlayState() {
    detailOpenListener.accept(
        notificationActionConfirmation.isOpened()
            || notificationReadAllConfirmationDialog.isOpened()
            || notificationDetailDialog != null && notificationDetailDialog.isOpened());
  }

  private PortalContextCard buildNotificationContextCard(Item item) {
    PortalContextCard card =
        new PortalContextCard(
            AppIcon.BELL.create(),
            UserNotificationTexts.getNotificationTitleText(messageProperties, item));
    card.addMetadata(messageMetadata(item, 0));
    return card;
  }

  private void confirmMarkRead(Item item) {
    notificationActionConfirmation.open(
        new PortalConfirmationDialog.Prompt(
            messageProperties::getNotificationsMarkRead,
            messageProperties::getPortalNotificationSelectionHint,
            messageProperties::getPortalMarkReadQuestion,
            messageProperties::getPortalMarkReadExplanation,
            () -> buildNotificationContextCard(item),
            messageProperties::getPortalNotificationSyncHint,
            messageProperties::getPortalConfirmAction,
            false),
        () -> runNotificationAction(() -> markRead(item)));
  }

  private void confirmMarkAllNotificationsAsRead() {
    List<Long> unreadNotificationIds = List.copyOf(unreadIds);
    if (unreadNotificationIds.isEmpty()) {
      return;
    }

    notificationReadAllConfirmationDialog.open(
        unreadNotificationIds.size(),
        () ->
            runNotificationAction(() -> {
              boolean includesOpenedNotification =
                  openedNotification != null
                      && unreadNotificationIds.contains(openedNotification.id());
              userNotificationService.markRead(httpSession, unreadNotificationIds);
              if (includesOpenedNotification) {
                updateOpenedRead();
              }
            }));
  }

  private void confirmDismiss(Item item) {
    notificationActionConfirmation.open(
        new PortalConfirmationDialog.Prompt(
            messageProperties::getNotificationsDismiss,
            messageProperties::getPortalNotificationSelectionHint,
            messageProperties::getPortalDeleteNotificationQuestion,
            messageProperties::getPortalDeleteNotificationExplanation,
            () -> buildNotificationContextCard(item),
            messageProperties::getPortalDeleteNotificationHint,
            messageProperties::getPortalDeleteAction,
            true),
        () ->
            runNotificationAction(() -> {
              userNotificationService.dismiss(httpSession, item.id());
              if (notificationDetailDialog != null
                  && openedNotification != null
                  && openedNotification.id().equals(item.id())) {
                notificationDetailDialog.close();
              }
            }));
  }

  private void confirmDismissRead() {
    runNotificationAction(() ->
        notificationActionConfirmation.open(
            new PortalConfirmationDialog.Prompt(
                messageProperties::getNotificationsDismissRead,
                messageProperties::getPortalNotificationSelectionHint,
                messageProperties::getPortalDeleteReadQuestion,
                messageProperties::getPortalDeleteReadExplanation,
                () ->
                    new PortalContextCard(
                        AppIcon.BELL.create(),
                        messageProperties.getPortalNotificationAffected(
                            userNotificationService.readCount(httpSession))),
                messageProperties::getPortalDeleteNotificationHint,
                messageProperties::getPortalDeleteAction,
                true),
            () ->
                runNotificationAction(() -> {
                  userNotificationService.dismissRead(httpSession);
                  if (notificationDetailDialog != null
                      && openedNotification != null
                      && openedNotification.read()) {
                    notificationDetailDialog.close();
                  }
                })));
  }

  private void markRead(Item item) {
    userNotificationService.markRead(httpSession, List.of(item.id()));
    if (openedNotification != null && openedNotification.id().equals(item.id())) {
      updateOpenedRead();
    }
  }

  private void updateOpenedRead() {
    openedNotification =
        new Item(
            openedNotification.id(),
            openedNotification.type(),
            openedNotification.title(),
            openedNotification.body(),
            openedNotification.createdAt(),
            true,
            openedNotification.supportTicketNumber(),
            openedNotification.relevance(),
            openedNotification.bodyHtml());
    if (notificationDetailDialog != null && notificationDetailDialog.isOpened()) {
      renderOpenedNotification();
    }
  }

  private void setPreviewBody(Div body, Item item, List<AttachmentPreview> attachments) {
    if (item.bodyHtml() == null || attachments.isEmpty()) {
      if (compact) {
        body.setText(UserNotificationTexts.getNotificationBodyText(messageProperties, item));
      } else {
        setNotificationBody(body, item);
      }
      return;
    }
    body.addClassName("cosmos-notification-rich-preview");
    for (PreviewPart part : RichTextContent.parse(item.bodyHtml()).previewParts()) {
      AttachmentPreview attachment =
          part.attachmentId() == null
              ? null
              : attachments.stream()
                  .filter(candidate -> part.attachmentId().equals(candidate.id()))
                  .findFirst()
                  .orElse(null);
      if (attachment != null) {
        Span icon = new Span((attachment.image() ? AppIcon.PICTURE : AppIcon.FILE_TEXT).create());
        icon.addClassName("cosmos-notification-inline-attachment");
        icon.getElement().setAttribute("role", "img");
        icon.getElement()
            .setAttribute(
                "aria-label",
                attachment.image()
                    ? messageProperties.getMessageImageAttachment()
                    : messageProperties.getMessageFileAttachment());
        body.add(icon);
      }
      if (!part.text().isEmpty()) {
        body.add(new Text(part.text()));
      }
      if (attachment != null) {
        String description =
            part.alternative().isBlank() ? attachment.description() : part.alternative();
        if (description != null && !description.isBlank()) {
          body.add(new Text((part.text().isEmpty() ? "" : " ") + "(" + description + ")"));
        }
      }
    }
  }

  private Div messageMetadata(Item item, int attachmentCount, String... stateClasses) {
    boolean administration = item.type() == UserNotificationType.ADMIN_ANNOUNCEMENT;
    Badge notificationSourceBadge = new Badge(resolveNotificationSourceText(item));
    notificationSourceBadge.addClassNames(
        "cosmos-notification-preview-source",
        administration ? "portal-notification-source-admin" : "portal-notification-source-system");
    Span notificationTimeSpan =
        new Span(
            UserNotificationTexts.formatNotificationMetadataTimestamp(
                item.createdAt(), UI.getCurrent().getLocale()));
    notificationTimeSpan.addClassName("cosmos-notification-message-time");
    Badge notificationStatusBadge =
        new Badge(UserNotificationTexts.getNotificationRelevanceText(messageProperties, item));
    notificationStatusBadge.addClassName("cosmos-notification-preview-state");
    notificationStatusBadge.addClassNames(stateClasses);

    if (item.relevance() == UserNotificationRelevance.ACTIVE) {
      notificationStatusBadge.getElement().setAttribute("data-read", Boolean.toString(item.read()));
    } else {
      notificationStatusBadge.getElement().setAttribute("data-relevance", item.relevance().name());
    }

    Div notificationMetadataDiv =
        notificationMetadata(
            notificationSourceBadge, notificationTimeSpan, attachmentCount, messageProperties);
    notificationMetadataDiv.add(separatedMetadata(notificationStatusBadge));
    return notificationMetadataDiv;
  }

  public static Div notificationMetadata(
      Badge sourceBadge, Span timeSpan, int attachmentCount, MessageProperties messageProperties) {
    timeSpan.addClassName("cosmos-notification-message-time");
    Div notificationMetadataDiv = new Div(sourceBadge, separatedMetadata(timeSpan));
    notificationMetadataDiv.addClassName("cosmos-notification-message-meta");
    addAttachmentMetadata(notificationMetadataDiv, attachmentCount, messageProperties);
    return notificationMetadataDiv;
  }

  public static void addAttachmentMetadata(
      HasComponents metadata, int attachmentCount, MessageProperties messageProperties) {
    if (attachmentCount == 0) {
      return;
    }
    String count =
        NumberFormat.getIntegerInstance(UI.getCurrent().getLocale()).format(attachmentCount);
    SvgIcon paperclip = AppIcon.PAPERCLIP.create();
    paperclip.getElement().setAttribute(ARIA_HIDDEN, "true");
    Span attachments = new Span(paperclip, new Text(count));
    attachments.addClassNames(
        "cosmos-notification-message-time", "cosmos-notification-attachment-count");
    attachments.getElement().setAttribute("role", "img");
    attachments
        .getElement()
        .setAttribute(
            "aria-label",
            messageProperties.getNotificationsAttachmentCount(attachmentCount, count));
    metadata.add(separatedMetadata(attachments));
  }

  private static Span separatedMetadata(Component value) {
    Span separator = new Span("·");
    separator.addClassName("cosmos-notification-meta-separator");
    separator.getElement().setAttribute(ARIA_HIDDEN, "true");
    Span metadata = new Span(separator, value);
    metadata.addClassName("cosmos-notification-meta-item");
    return metadata;
  }

  private String resolveNotificationSourceText(Item item) {
    return item.type() == UserNotificationType.ADMIN_ANNOUNCEMENT
        ? messageProperties.getNotificationsSourceAdministration()
        : messageProperties.getNotificationsSourceSystem();
  }

  private void renderOpenedNotification() {
    if (detailActionsMenu != null) {
      detailActionsMenu.close();
    }
    notificationDetailDialog.removeAll();
    notificationDetailDialog.getHeader().removeAll();
    notificationDetailDialog.getFooter().removeAll();
    String subject =
        UserNotificationTexts.getNotificationTitleText(messageProperties, openedNotification);
    buildNotificationDetailHeader(subject);
    Div notificationMessage = buildNotificationDetailContent(subject);
    buildNotificationDetailActions(notificationMessage);
  }

  private void buildNotificationDetailHeader(String notificationSubjectText) {
    H2 detailTitleHeading = new H2(messageProperties.getNotificationsDetailTitle());
    detailTitleHeading.addClassName(PANEL_TITLE);

    Span detailDescriptionSpan = new Span(messageProperties.getNotificationsDetailDescription());
    detailDescriptionSpan.addClassName(COSMOS_PANEL_DESCRIPTION_CLASS);
    Div detailHeadingDiv = new Div(detailTitleHeading, detailDescriptionSpan);
    detailHeadingDiv.addClassName(COSMOS_PANEL_HEADING_CLASS);

    SvgIcon detailBellSvgIcon = AppIcon.BELL.create();
    detailBellSvgIcon.getElement().setAttribute(ARIA_HIDDEN, "true");
    Div detailIconDiv = new Div(detailBellSvgIcon);
    detailIconDiv.addClassName(PANEL_ICON);

    Button closeDetailButton =
        new Button(AppIcon.CLOSE_CIRCLE.create(), e -> notificationDetailDialog.close());
    closeDetailButton.addThemeVariants(ButtonVariant.TERTIARY);
    closeDetailButton.addClassName(CosmosCssClasses.INLINE_BUTTON);
    closeDetailButton.addClassName("cosmos-overlay-close");
    closeDetailButton.setAriaLabel(messageProperties.getNotificationsClose());
    closeDetailButton.setTooltipText(messageProperties.getNotificationsClose());

    Div detailHeaderDiv = new Div(detailIconDiv, detailHeadingDiv, closeDetailButton);
    detailHeaderDiv.addClassName("cosmos-notification-detail-header");
    notificationDetailDialog.getHeader().add(detailHeaderDiv);
    notificationDetailDialog.getElement().setProperty("ariaLabel", notificationSubjectText);
  }

  private Div buildNotificationDetailContent(String notificationSubjectText) {
    H3 notificationTitleHeading = new H3(notificationSubjectText);
    notificationTitleHeading.addClassName("cosmos-notification-detail-title");
    Div notificationTitleRowDiv = new Div(notificationTitleHeading);
    notificationTitleRowDiv.addClassName("cosmos-notification-detail-title-row");

    List<Attachment> attachments =
        userNotificationService.inboxAttachments(httpSession, openedNotification.id());
    Div notificationMetadataDiv =
        messageMetadata(openedNotification, attachments.size(), "cosmos-notification-detail-state");
    notificationMetadataDiv.addClassName("cosmos-notification-detail-meta");

    Div notificationBodyDiv = new Div();
    if (openedNotification.bodyHtml() == null) {
      setNotificationBody(notificationBodyDiv, openedNotification);
    } else {
      notificationBodyDiv.add(
          new CosmosFormattedText(
              openedNotification.body(),
              openedNotification.bodyHtml(),
              userNotificationService.canOpenTickets(httpSession),
              attachments,
              messageProperties,
              CosmosFormattedText.AttachmentPresentation.NOTIFICATION));
    }
    notificationBodyDiv.addClassNames(
        COSMOS_NOTIFICATION_BODY_CLASS, "cosmos-notification-detail-body");

    Div notificationMessageDiv =
        new Div(notificationMetadataDiv, notificationTitleRowDiv, notificationBodyDiv);
    notificationMessageDiv.addClassName("cosmos-notification-detail-message");
    if (openedNotification.unread()) {
      notificationMessageDiv.addClassName("cosmos-notification-detail-message--unread");
    }

    Div detailContentDiv = new Div(notificationMessageDiv);
    detailContentDiv.addClassName("cosmos-notification-detail-content");
    notificationDetailDialog.add(detailContentDiv);
    return notificationMessageDiv;
  }

  private void buildNotificationDetailActions(Div notificationMessageDiv) {
    Button openNotificationHistoryButton =
        new Button(
            messageProperties.getNotificationsHistory(),
            AppIcon.BELL.create(),
            e -> {
              detailActionsMenu.close();
              notificationDetailDialog.close();
              closeAction.run();
              UI.getCurrent().navigate(UserNotificationsView.class);
            });
    openNotificationHistoryButton.setAriaLabel(messageProperties.getNotificationsHistory());
    openNotificationHistoryButton.setTooltipText(messageProperties.getNotificationsHistory());
    openNotificationHistoryButton.addClassName("cosmos-notification-detail-history");
    openNotificationHistoryButton.setVisible(compact);

    Button markNotificationReadButton =
        new Button(
            messageProperties.getNotificationsMarkRead(),
            AppIcon.CHECK.create(),
            e -> confirmMarkRead(openedNotification));
    markNotificationReadButton.addClassName("cosmos-notification-detail-mark-read");
    markNotificationReadButton.addThemeVariants(ButtonVariant.PRIMARY);
    markNotificationReadButton.setVisible(openedNotification.unread());

    HorizontalLayout readActionsLayout = new HorizontalLayout(markNotificationReadButton);
    readActionsLayout.setPadding(false);
    readActionsLayout.setSpacing(false);
    readActionsLayout.setWidthFull();
    readActionsLayout.setJustifyContentMode(JustifyContentMode.END);
    readActionsLayout.addClassName("cosmos-notification-detail-read-actions");
    readActionsLayout.setVisible(openedNotification.unread());
    notificationMessageDiv.add(readActionsLayout);

    Button closeDetailButton =
        new Button(
            messageProperties.getNotificationsClose(),
            AppIcon.CLOSE.create(),
            e -> notificationDetailDialog.close());
    closeDetailButton.addClassName("cosmos-notification-detail-close");

    Button notificationDestinationButton = createNotificationDestinationButton();

    Button dismissNotificationButton =
        new Button(
            messageProperties.getNotificationsDismiss(),
            AppIcon.TRASH.create(),
            event -> {
              detailActionsMenu.close();
              confirmDismiss(openedNotification);
            });
    dismissNotificationButton.addClassNames("cosmos-notification-detail-delete", DELETE_BUTTON);
    dismissNotificationButton.setAriaLabel(messageProperties.getNotificationsDismiss());
    dismissNotificationButton.setTooltipText(messageProperties.getNotificationsDismiss());

    Button moreActionsButton =
        new Button(messageProperties.getNotificationsMoreActions(), AppIcon.ANGLE_DOWN.create());
    moreActionsButton.setIconAfterText(true);
    moreActionsButton.addClassName("cosmos-notification-detail-more");

    detailActionsMenu = new Popover();
    detailActionsMenu.setTarget(moreActionsButton);
    detailActionsMenu.setPosition(PopoverPosition.TOP_START);
    detailActionsMenu.setModal(true);
    detailActionsMenu.setCloseOnEsc(true);
    detailActionsMenu.setCloseOnOutsideClick(true);
    detailActionsMenu.addClassName("cosmos-notification-actions-popover");
    detailActionsMenu.setAriaLabel(messageProperties.getNotificationsMoreActions());

    VerticalLayout detailMenuLayout =
        new VerticalLayout(openNotificationHistoryButton, dismissNotificationButton);
    detailMenuLayout.setPadding(false);
    detailMenuLayout.setSpacing(false);
    detailMenuLayout.addClassNames(
        "cosmos-notification-detail-tools", COSMOS_THEME, REFERENCE_OVERLAY);
    detailActionsMenu.add(detailMenuLayout);
    notificationDetailDialog.add(detailActionsMenu);

    HorizontalLayout primaryActionsLayout = new HorizontalLayout(closeDetailButton);
    primaryActionsLayout.setPadding(false);
    primaryActionsLayout.setSpacing(false);
    primaryActionsLayout.setAlignItems(Alignment.CENTER);
    if (notificationDestinationButton != null) {
      notificationDestinationButton.setAriaLabel(notificationDestinationButton.getText());
      notificationDestinationButton.addThemeVariants(ButtonVariant.PRIMARY);
      notificationDestinationButton.addClassName("cosmos-notification-detail-destination");
      primaryActionsLayout.add(notificationDestinationButton);
    }
    primaryActionsLayout.addClassName("cosmos-notification-detail-primary");

    HorizontalLayout detailActionsLayout =
        new HorizontalLayout(moreActionsButton, primaryActionsLayout);
    detailActionsLayout.setPadding(false);
    detailActionsLayout.setSpacing(false);
    detailActionsLayout.setAlignItems(Alignment.CENTER);
    detailActionsLayout.setJustifyContentMode(JustifyContentMode.BETWEEN);
    detailActionsLayout.setWidthFull();
    detailActionsLayout.addClassNames(
        "cosmos-dialog-actions", "cosmos-notification-detail-actions");
    notificationDetailDialog.getFooter().add(detailActionsLayout);
  }

  private Button createNotificationDestinationButton() {
    Button destination = null;
    if (Set.of(
                UserNotificationType.RECOVERY_REQUEST,
                UserNotificationType.SUPPORT_REPLY,
                UserNotificationType.SUPPORT_REQUESTER_CLOSED)
            .contains(openedNotification.type())
        && openedNotification.supportTicketNumber() != null
        && userNotificationService.canOpenTickets(httpSession)) {
      destination =
          new Button(
              messageProperties.getNotificationsOpenTicket(),
              AppIcon.MESSAGE.create(),
              event -> {
                userNotificationService.ownerId(httpSession);
                notificationDetailDialog.close();
                closeAction.run();
                UI.getCurrent()
                    .navigate(
                        AdminView.class,
                        QueryParameters.simple(
                            Map.of(
                                "section",
                                "support",
                                "ticket",
                                openedNotification.supportTicketNumber().substring(1))));
              });
      destination.addClassName("cosmos-notification-detail-ticket");
    }
    if (Set.of(
            UserNotificationType.PASSWORD_CHANGED,
            UserNotificationType.PASSWORD_RESET,
            UserNotificationType.EMAIL_CHANGED,
            UserNotificationType.ROLES_CHANGED)
        .contains(openedNotification.type())) {
      destination =
          new Button(
              messageProperties.getNotificationsOpenAccount(),
              AppIcon.LOCK.create(),
              e -> {
                notificationDetailDialog.close();
                closeAction.run();
                UI.getCurrent()
                    .navigate(AccountView.class, AccountSection.SECURITY.queryParameters());
              });
      destination.addClassName("cosmos-notification-detail-account");
    }
    return destination;
  }
}
