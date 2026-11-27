package de.derpeterson.app.views.admin;

import static de.derpeterson.app.helper.logging.LogSafety.safeFailure;
import static de.derpeterson.app.ui.components.CosmosCssClasses.EDITOR_WORKSPACE;
import static de.derpeterson.app.ui.components.CosmosCssClasses.EDITOR_WORKSPACE_ANCHOR;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_CARD;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_DESCRIPTION;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_HEADER;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_HEADING;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_ICON;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_TITLE;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.AvatarGroup;
import com.vaadin.flow.component.avatar.AvatarGroup.AvatarGroupI18n;
import com.vaadin.flow.component.avatar.AvatarGroup.AvatarGroupItem;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.shared.Registration;
import de.derpeterson.app.helper.text.RichTextContent;
import de.derpeterson.app.helper.ui.CompactText;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.i18n.UserNotificationTexts;
import de.derpeterson.app.security.MaintenanceService;
import de.derpeterson.app.security.MaintenanceService.State;
import de.derpeterson.app.service.MessageAttachmentService;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import de.derpeterson.app.service.MessageAttachmentService.DraftAttachments;
import de.derpeterson.app.service.SupportTicketService;
import de.derpeterson.app.service.UserNotificationService;
import de.derpeterson.app.service.UserNotificationService.Preview;
import de.derpeterson.app.service.UserNotificationService.Rejected;
import de.derpeterson.app.service.UserNotificationService.Selection;
import de.derpeterson.app.service.UserNotificationService.Sent;
import de.derpeterson.app.service.UserNotificationService.Target;
import de.derpeterson.app.ui.components.AppIcon;
import de.derpeterson.app.ui.components.CosmosBreadcrumbsComponent.ParentPath;
import de.derpeterson.app.ui.components.CosmosCardComponent;
import de.derpeterson.app.ui.components.CosmosComboBoxStyling;
import de.derpeterson.app.ui.components.CosmosContentCardComponent;
import de.derpeterson.app.ui.components.CosmosFormattedText;
import de.derpeterson.app.ui.components.CosmosPagination;
import de.derpeterson.app.ui.components.CosmosRichTextEditor;
import de.derpeterson.app.ui.components.CosmosSectionHeaderComponent;
import de.derpeterson.app.ui.components.DetailsToggleButton;
import de.derpeterson.app.ui.components.MessageAttachmentEditor;
import de.derpeterson.app.ui.components.NotificationEmptyState;
import de.derpeterson.app.ui.components.NotificationRecipientPopover;
import de.derpeterson.app.ui.components.UserNotificationsPanel;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.FormatStyle;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;

/** Superadmin-Entwurf mit serverseitiger Empfängervorschau und dauerhaftem Request-Schlüssel. */
public class AdminUserNotificationsSection extends VerticalLayout {
  private static final String COSMOS_PANEL_META_CLASS = "cosmos-panel-meta";
  private static final String ARIA_HIDDEN = "aria-hidden";
  private static final String DATA_STATE = "data-state";
  private static final String METADATA_SEPARATOR = "·";
  private static final DateTimeFormatter SENT_TIMESTAMP_FORMATTER =
      new DateTimeFormatterBuilder()
          .appendLocalized(FormatStyle.SHORT, null)
          .appendLiteral(" " + METADATA_SEPARATOR + " ")
          .appendLocalized(null, FormatStyle.SHORT)
          .toFormatter();

  private final transient MessageProperties messageProperties;
  private final transient UserNotificationService userNotificationService;
  private final transient HttpServletRequest httpServletRequest;
  private final transient MessageAttachmentService messageAttachmentService;
  private final MessageAttachmentEditor attachmentEditor;
  private final Span notificationAdminTitleSpan = new Span();
  private final Span notificationAdminDescriptionSpan = new Span();
  private final H2 composeHeadingH2 = new H2();
  private final Span composeDescriptionSpan = new Span();
  private final Badge deliveryStatusBadge = new Badge();
  private final Tooltip deliveryTooltip = Tooltip.forComponent(deliveryStatusBadge);
  private final VerticalLayout notificationComposeLayout;
  private final CosmosCardComponent composeCard;
  private MaintenanceService.State maintenanceState;
  private transient Registration maintenancePollRegistration;
  private int previousPollInterval;
  private int installedPollInterval;
  private final Span deliveryInfoSpan = new Span();
  private final Span everyoneCaptionSpan = new Span();
  private final Span everyoneHintSpan = new Span();
  private final Span titleCountSpan = new Span();
  private final Span bodyCountSpan = new Span();
  private final Badge previewStatusBadge = new Badge();
  private List<Target> eligibleTargets = List.of();
  private final Switch sendToEveryoneSwitch = new Switch();
  private final MultiSelectComboBox<Target> recipientComboBox = new MultiSelectComboBox<>();
  private final TextField everyoneRecipientsTextField = new TextField();
  private final Badge everyoneRecipientCountBadge = new Badge();
  private final Badge everyoneLastRecipientBadge = new Badge();
  private final TextField notificationTitleField = new TextField();
  private final CosmosRichTextEditor notificationBodyField =
      new CosmosRichTextEditor(UserNotificationService.BODY_LIMIT);
  private final Button previewButton = new Button();
  private final Button editDraftButton = new Button(AppIcon.ANGLE_LEFT.create());
  private final Button sendNotificationButton = new Button();
  private final Div notificationPreviewDiv = new Div();
  private final CosmosContentCardComponent previewCard = new CosmosContentCardComponent();
  private final H2 previewTitleH2 = new H2();
  private final Span previewDescriptionSpan = new Span();
  private final H2 historyTitleH2 = new H2();
  private final Span historyDescriptionSpan = new Span();
  private final Badge historyCountBadge = new Badge();
  private final Div sentNotificationHistoryDiv = new Div();
  private final CosmosPagination historyPagination;
  private int historyPageSize = 5;
  private Preview reviewedRecipientPreview;
  private DraftAttachments reviewedAttachments;
  private UUID sendRequestUuid = UUID.randomUUID();
  private int historyPageIndex;

  private record NotificationFormDraft(
      String title, String text, boolean everyone, Set<Long> recipientIds)
      implements Serializable {}

  public AdminUserNotificationsSection(
      MessageProperties messageProperties,
      UserNotificationService userNotificationService,
      HttpServletRequest httpServletRequest) {
    this(messageProperties, userNotificationService, httpServletRequest, null);
  }

  public AdminUserNotificationsSection(
      MessageProperties messageProperties,
      UserNotificationService userNotificationService,
      HttpServletRequest httpServletRequest,
      MessageAttachmentService messageAttachmentService) {
    this.messageProperties = messageProperties;
    this.userNotificationService = userNotificationService;
    this.httpServletRequest = httpServletRequest;
    this.messageAttachmentService = messageAttachmentService;
    attachmentEditor =
        messageAttachmentService == null
            ? null
            : new MessageAttachmentEditor(
                messageAttachmentService,
                httpServletRequest,
                messageProperties,
                notificationBodyField);
    if (attachmentEditor != null) {
      attachmentEditor.setDraftStorageScope("notification");
      attachmentEditor.onFormDraftRestored(this::restoreNotificationDraft);
      attachmentEditor.addMutationListener(_ -> {
        notificationBodyField.setInvalid(false);
        notificationBodyField.setRequiredIndicatorVisible(!attachmentEditor.hasAttachments());
        if (previewCard.isVisible()) {
          clearPreview();
        } else {
          invalidatePreview();
        }
        saveNotificationDraft();
      });
    }

    setPadding(false);
    setSpacing(false);
    setWidthFull();
    setAlignItems(FlexComponent.Alignment.CENTER);
    addClassNames("cosmos-admin-section", "cosmos-admin-section--notifications", "cosmos-theme");
    composeHeadingH2.addClassName(PANEL_TITLE);
    historyTitleH2.addClassName(PANEL_TITLE);
    composeDescriptionSpan.addClassName(PANEL_DESCRIPTION);

    configureComposeInputs();
    notificationComposeLayout = buildNotificationComposeLayout();
    composeCard = new CosmosCardComponent(notificationComposeLayout);
    composeCard.addClassNames("cosmos-admin-form-card", PANEL_CARD);
    setPreviewDisplayed(false);

    historyPagination = buildHistoryPagination();
    Div sentHistoryPanelDiv = buildHistoryPanelDiv();
    CosmosCardComponent sentHistoryCardComponent = new CosmosCardComponent(sentHistoryPanelDiv);
    sentHistoryCardComponent.addClassNames("cosmos-admin-form-card", PANEL_CARD);

    VerticalLayout notificationWorkspaceLayout = new VerticalLayout(composeCard, previewCard);
    notificationWorkspaceLayout.setPadding(false);
    notificationWorkspaceLayout.setWidthFull();
    add(
        new CosmosSectionHeaderComponent(
            messageProperties,
            ParentPath.ADMINISTRATION,
            notificationAdminTitleSpan,
            notificationAdminDescriptionSpan),
        notificationWorkspaceLayout,
        sentHistoryCardComponent);

    refreshTexts();

    addAttachListener(notificationSectionAttachEvent ->
        startMaintenancePolling(notificationSectionAttachEvent.getUI()));
    addDetachListener(notificationSectionDetachEvent ->
        stopMaintenancePolling(notificationSectionDetachEvent.getUI()));
  }

  private void configureComposeInputs() {
    recipientComboBox.setItemLabelGenerator(Target::name);
    recipientComboBox.setClassNameGenerator(
        recipientTarget -> "admin-notification-recipient-option");
    recipientComboBox.setRenderer(
        new ComponentRenderer<>(recipientTarget -> {
          Span recipientNameSpan = new Span(recipientTarget.name());
          Span recipientEmailSpan = new Span(recipientTarget.email());
          Div recipientLabelDiv = new Div(recipientNameSpan, recipientEmailSpan);
          recipientLabelDiv.addClassName("admin-notification-recipient-label");
          return recipientLabelDiv;
        }));
    recipientComboBox.setWidthFull();
    CosmosComboBoxStyling.styleCompactMultiSelect(recipientComboBox);
    recipientComboBox.setManualValidation(true);
    recipientComboBox.setRequiredIndicatorVisible(true);
    recipientComboBox.setId("admin-notifications-recipients");

    sendToEveryoneSwitch.setId("admin-notifications-everyone");
    everyoneRecipientsTextField.setId("admin-notifications-everyone-recipients");
    everyoneRecipientsTextField.setManualValidation(true);
    everyoneRecipientsTextField.setRequiredIndicatorVisible(true);
    everyoneRecipientsTextField.setReadOnly(true);
    everyoneRecipientsTextField.setEnabled(false);
    everyoneRecipientsTextField.setWidthFull();
    HorizontalLayout everyoneRecipientChipsLayout =
        new HorizontalLayout(everyoneRecipientCountBadge, everyoneLastRecipientBadge);
    everyoneRecipientChipsLayout.setSpacing(false);
    everyoneRecipientChipsLayout.addClassName("admin-notification-everyone-chips");
    everyoneRecipientChipsLayout.getElement().setAttribute(ARIA_HIDDEN, "true");
    everyoneRecipientsTextField.setPrefixComponent(everyoneRecipientChipsLayout);

    notificationTitleField.setId("admin-notifications-title");
    notificationTitleField.setClearButtonVisible(true);
    notificationBodyField.setId("admin-notifications-body");
    notificationTitleField.setMaxLength(UserNotificationService.TITLE_LIMIT);
    notificationBodyField.addClassName("admin-notification-body-field");
    notificationBodyField.onDraftCleared(this::saveNotificationDraft);
    notificationTitleField.setManualValidation(true);
    notificationTitleField.setWidthFull();
    notificationTitleField.setRequiredIndicatorVisible(true);
    notificationTitleField.setValueChangeMode(ValueChangeMode.EAGER);
    notificationTitleField.addValueChangeListener(event -> {
      notificationTitleField.setInvalid(false);
      refreshNotificationCharacterCounts();
      invalidatePreview();
      if (event.isFromClient()) {
        saveNotificationDraft();
      }
    });
    notificationBodyField.setRequiredIndicatorVisible(true);
    notificationBodyField.addValueChangeListener(event -> {
      notificationBodyField.setInvalid(false);
      refreshNotificationCharacterCounts();
      invalidatePreview();
      if (event.isFromClient()) {
        saveNotificationDraft();
      }
    });

    sendToEveryoneSwitch.addValueChangeListener(event -> {
      recipientComboBox.setInvalid(false);
      everyoneRecipientsTextField.setInvalid(false);
      refreshRecipientSelectionControls();
      invalidatePreview();
      if (event.isFromClient()) {
        saveNotificationDraft();
      }
    });
    recipientComboBox.addValueChangeListener(event -> {
      recipientComboBox.setInvalid(false);
      invalidatePreview();
      if (event.isFromClient()) {
        saveNotificationDraft();
      }
    });

    previewButton.setId("admin-notifications-preview");
    previewButton.setIcon(AppIcon.EYE.create());
    editDraftButton.setId("admin-notifications-edit-draft");
    editDraftButton.addClickListener(_ -> {
      setPreviewDisplayed(false);
      notificationTitleField.focus();
    });
    sendNotificationButton.setIcon(AppIcon.PAPERPLANE.create());
    sendNotificationButton.setId("admin-notifications-send");
    previewButton.addClickListener(_ -> reviewNotificationDraft());
    sendNotificationButton.addThemeVariants(ButtonVariant.PRIMARY);
    sendNotificationButton.setEnabled(false);
    sendNotificationButton.addClickListener(_ -> sendReviewedNotification());
  }

  private void saveNotificationDraft() {
    if (attachmentEditor == null) {
      return;
    }
    Set<Long> recipientIds =
        recipientComboBox.getValue().stream()
            .map(Target::id)
            .collect(Collectors.toUnmodifiableSet());
    boolean everyone = sendToEveryoneSwitch.getValue();
    boolean hasDraft =
        !notificationTitleField.isEmpty()
            || !notificationBodyField.isEmpty()
            || everyone
            || !recipientIds.isEmpty();
    attachmentEditor.saveFormDraft(
        hasDraft
            ? new NotificationFormDraft(
                notificationTitleField.getValue(),
                notificationBodyField.getValue(),
                everyone,
                recipientIds)
            : null);
  }

  private void restoreNotificationDraft(Serializable content) {
    if (content instanceof NotificationFormDraft retained
        && notificationTitleField.isEmpty()
        && recipientComboBox.isEmpty()
        && !sendToEveryoneSwitch.getValue()) {
      notificationTitleField.setValue(retained.title());
      notificationBodyField.restoreDraft(retained.text());
      recipientComboBox.setValue(
          eligibleTargets.stream()
              .filter(target -> retained.recipientIds().contains(target.id()))
              .collect(Collectors.toSet()));
      sendToEveryoneSwitch.setValue(retained.everyone());
      clearPreview();
    }
  }

  public void configureDraftStorageRelease(SupportTicketService supportTicketService) {
    if (attachmentEditor != null) {
      attachmentEditor.configureDraftStorageRelease(supportTicketService);
    }
  }

  private VerticalLayout buildNotificationComposeLayout() {
    Div composeIconDiv = new Div(createDecorativeSvgIcon(AppIcon.BELL));
    composeIconDiv.addClassName(PANEL_ICON);
    Div composeHeadingDiv = new Div(composeHeadingH2, composeDescriptionSpan);
    composeHeadingDiv.addClassName(PANEL_HEADING);

    deliveryStatusBadge.addClassNames(COSMOS_PANEL_META_CLASS, "cosmos-notification-delivery");
    deliveryStatusBadge.setAriaRole("status");
    Div composeHeaderDiv = new Div(composeIconDiv, composeHeadingDiv, deliveryStatusBadge);
    composeHeaderDiv.addClassName(PANEL_HEADER);

    Div deliveryInfoDiv = new Div(createDecorativeSvgIcon(AppIcon.INFO_CIRCLE), deliveryInfoSpan);
    deliveryInfoDiv.addClassName("cosmos-notification-compose-info");
    sendToEveryoneSwitch.addClassName("cosmos-notification-compose-everyone");
    everyoneHintSpan.addClassName("cosmos-notification-compose-everyone-hint");
    everyoneHintSpan.getElement().setAttribute(ARIA_HIDDEN, "true");
    VerticalLayout everyoneLabelLayout = new VerticalLayout(everyoneCaptionSpan, everyoneHintSpan);
    everyoneLabelLayout.setPadding(false);
    everyoneLabelLayout.setSpacing(false);
    everyoneLabelLayout.setWidth(null);
    everyoneLabelLayout.setAlignItems(FlexComponent.Alignment.START);
    everyoneLabelLayout.addClassName("cosmos-notification-compose-everyone-label");
    sendToEveryoneSwitch.setLabelComponent(everyoneLabelLayout);
    sendToEveryoneSwitch.setAriaDescribedBy(everyoneHintSpan);

    Div recipientInputsDiv = new Div(recipientComboBox, everyoneRecipientsTextField);
    Div recipientSelectionDiv = new Div(sendToEveryoneSwitch, recipientInputsDiv);
    recipientSelectionDiv.addClassName("cosmos-notification-compose-selection");

    notificationPreviewDiv.addClassName("cosmos-notification-compose-preview");
    notificationPreviewDiv.setVisible(false);
    configureNotificationPreviewCard();

    Div previewActionsDiv = new Div(previewButton);
    previewActionsDiv.addClassName("cosmos-panel-actions");
    Div composeFooterDiv = new Div(deliveryInfoDiv, previewActionsDiv);
    composeFooterDiv.addClassName("cosmos-panel-footer");

    previewStatusBadge.addClassName("cosmos-notification-compose-status");
    previewStatusBadge.setAriaRole("status");
    previewStatusBadge.setVisible(false);

    Div messageField = buildFieldWithCounterDiv(notificationBodyField, bodyCountSpan);
    Component messageComposer = messageField;
    if (attachmentEditor != null) {
      messageField.addClassName(EDITOR_WORKSPACE);
      messageField.add(attachmentEditor);
      Div editorAnchorDiv = new Div(messageField);
      editorAnchorDiv.addClassName(EDITOR_WORKSPACE_ANCHOR);
      messageComposer = editorAnchorDiv;
    }
    VerticalLayout composeLayout =
        new VerticalLayout(
            composeHeaderDiv,
            recipientSelectionDiv,
            buildFieldWithCounterDiv(notificationTitleField, titleCountSpan),
            messageComposer,
            composeFooterDiv);
    composeLayout.setPadding(false);
    composeLayout.setSpacing(false);
    composeLayout.setWidthFull();
    composeLayout.addClassNames("cosmos-admin-form", "cosmos-notification-compose");
    return composeLayout;
  }

  private void configureNotificationPreviewCard() {
    previewTitleH2.addClassName(PANEL_TITLE);
    previewTitleH2.getElement().setAttribute("tabindex", "-1");
    previewDescriptionSpan.addClassName(PANEL_DESCRIPTION);
    Div previewHeadingDiv = new Div(previewTitleH2, previewDescriptionSpan);
    previewHeadingDiv.addClassName(PANEL_HEADING);
    Div previewIconDiv = new Div(createDecorativeSvgIcon(AppIcon.EYE));
    previewIconDiv.addClassName(PANEL_ICON);
    Div previewHeaderDiv = new Div(previewIconDiv, previewHeadingDiv);
    previewHeaderDiv.addClassName(PANEL_HEADER);

    HorizontalLayout previewActionsLayout =
        new HorizontalLayout(editDraftButton, sendNotificationButton);
    previewActionsLayout.setSpacing(false);
    previewActionsLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
    previewActionsLayout.addClassName("cosmos-panel-actions");
    Div previewFooterDiv = new Div(previewActionsLayout);
    previewFooterDiv.addClassName("cosmos-panel-footer");

    previewCard.setWidthFull();
    previewCard.setHeader(previewHeaderDiv);
    previewCard.setAriaLabelledBy(previewTitleH2);
    previewCard.add(notificationPreviewDiv);
    previewCard.addToFooter(previewFooterDiv);
    previewCard.addClassNames(PANEL_CARD, "admin-notification-preview-card");
  }

  private CosmosPagination buildHistoryPagination() {
    CosmosPagination sentHistoryPagination =
        new CosmosPagination(
            messageProperties,
            selectedPageIndex -> {
              historyPageIndex = selectedPageIndex;
              loadSentNotificationHistory();
            },
            selectedPageSize -> {
              historyPageSize = selectedPageSize;
              historyPageIndex = 0;
              loadSentNotificationHistory();
            },
            List.of(5, 10, 15));
    sentHistoryPagination.addClassName("cosmos-notification-sent-pagination");
    return sentHistoryPagination;
  }

  private Div buildHistoryPanelDiv() {
    Div archiveIconDiv = new Div(createDecorativeSvgIcon(AppIcon.BELL));
    archiveIconDiv.addClassName(PANEL_ICON);
    historyDescriptionSpan.addClassName(PANEL_DESCRIPTION);
    Div archiveHeadingDiv = new Div(historyTitleH2, historyDescriptionSpan);
    archiveHeadingDiv.addClassName(PANEL_HEADING);
    historyCountBadge.addClassName(COSMOS_PANEL_META_CLASS);
    Div archiveHeaderDiv = new Div(archiveIconDiv, archiveHeadingDiv, historyCountBadge);
    archiveHeaderDiv.addClassName(PANEL_HEADER);

    sentNotificationHistoryDiv.addClassName("cosmos-notification-sent-list");
    Div sentHistoryPanelDiv =
        new Div(archiveHeaderDiv, sentNotificationHistoryDiv, historyPagination);
    sentHistoryPanelDiv.setId("admin-notifications-sent");
    sentHistoryPanelDiv.addClassName("cosmos-notification-sent");
    return sentHistoryPanelDiv;
  }

  private void startMaintenancePolling(UI notificationAdminUi) {
    refreshDeliveryState();

    previousPollInterval = notificationAdminUi.getPollInterval();
    installedPollInterval = previousPollInterval > 0 ? Math.min(previousPollInterval, 5000) : 5000;
    notificationAdminUi.setPollInterval(installedPollInterval);
    maintenancePollRegistration = notificationAdminUi.addPollListener(_ -> refreshDeliveryState());
  }

  private void stopMaintenancePolling(UI notificationAdminUi) {
    if (maintenancePollRegistration != null) {
      maintenancePollRegistration.remove();
    }

    maintenancePollRegistration = null;
    if (installedPollInterval != previousPollInterval
        && notificationAdminUi.getPollInterval() == installedPollInterval) {
      notificationAdminUi.setPollInterval(previousPollInterval);
    }
  }

  public void refreshDeliveryState() {
    State deliveryState = userNotificationService.deliveryState();
    if (deliveryState == null) {
      deliveryState = MaintenanceService.State.UNAVAILABLE;
    }
    if (deliveryState != maintenanceState) {
      invalidatePreview();
      maintenanceState = deliveryState;
      refreshDeliveryInfo();
      if (deliveryState != MaintenanceService.State.OPEN) {
        setPreviewDisplayed(false);
      }
    }

    boolean isDeliveryAvailable = deliveryState == MaintenanceService.State.OPEN;
    // Jede Änderung am Aktivzustand baut den Renderer der Anhangsliste neu auf.
    if (notificationComposeLayout.isEnabled() != isDeliveryAvailable) {
      notificationComposeLayout.setEnabled(isDeliveryAvailable);
    }
    notificationComposeLayout
        .getElement()
        .setAttribute("aria-disabled", Boolean.toString(!isDeliveryAvailable));
    deliveryStatusBadge
        .getElement()
        .setAttribute(DATA_STATE, deliveryState.name().toLowerCase(Locale.ROOT));

    String maintenanceStatusText =
        switch (deliveryState) {
          case OPEN -> messageProperties.getMaintenanceStatusAvailable();
          case ACTIVE -> messageProperties.getMaintenanceStatusActive();
          case UNAVAILABLE -> messageProperties.getMaintenanceStatusUnavailable();
        };

    String deliveryDescriptionText =
        messageProperties.getNotificationsInternal() + ": " + maintenanceStatusText;
    deliveryStatusBadge.getElement().setAttribute("aria-label", deliveryDescriptionText);
    deliveryTooltip.setText(deliveryDescriptionText);
  }

  private void refreshDeliveryInfo() {
    String deliveryInfoText =
        messageProperties.getNotificationsDeliveryInfo()
            + "\n"
            + messageProperties.getNotificationsRecheckHint();
    if (maintenanceState == State.ACTIVE) {
      deliveryInfoText += "\n" + messageProperties.getNotificationsDeliveryPaused();
    }
    CompactText.setText(deliveryInfoSpan, deliveryInfoText);
  }

  private boolean checkDeliveryAvailableForNotificationAction() {
    refreshDeliveryState();
    if (maintenanceState == MaintenanceService.State.OPEN) {
      return true;
    }

    showActionErrorNotification(
        maintenanceState == MaintenanceService.State.ACTIVE
            ? messageProperties::getNotificationsDeliveryPaused
            : messageProperties::getNotificationsUnavailable);
    return false;
  }

  public void activate() {
    refreshDeliveryState();

    // Auch erneute Navigation und jede Serviceaktion prüfen die aktuellen Berechtigungen.
    eligibleTargets =
        List.copyOf(userNotificationService.targets(httpServletRequest.getSession(false)));
    recipientComboBox.setItems(
        (recipientTarget, filterText) -> {
          String searchText = filterText.toLowerCase(Locale.ROOT);
          return recipientTarget.name().toLowerCase(Locale.ROOT).contains(searchText)
              || recipientTarget.email().toLowerCase(Locale.ROOT).contains(searchText);
        },
        eligibleTargets);
    refreshRecipientSelectionControls();

    clearPreview();

    historyPageIndex = 0;
    loadSentNotificationHistory();
  }

  private void invalidatePreview() {
    reviewedRecipientPreview = null;
    reviewedAttachments = null;
    if (notificationPreviewDiv.isVisible()) {
      previewStatusBadge.setText(messageProperties.getNotificationsPreviewNeedsReview());
      previewStatusBadge.setIcon(createDecorativeSvgIcon(AppIcon.BELL));
      previewStatusBadge.getElement().setAttribute(DATA_STATE, "warning");
      previewStatusBadge.setVisible(true);
    }

    sendNotificationButton.setEnabled(false);
    sendRequestUuid = UUID.randomUUID();
  }

  private void clearPreview() {
    clearComposeValidationErrors();
    invalidatePreview();
    notificationPreviewDiv.removeAll();
    notificationPreviewDiv.setVisible(false);
    setPreviewDisplayed(false);
    previewStatusBadge.setText("");
    previewStatusBadge.setIcon(null);
    previewStatusBadge.setVisible(false);
  }

  private void setPreviewDisplayed(boolean showPreview) {
    composeCard.setVisible(!showPreview);
    previewCard.setVisible(showPreview);
  }

  private void clearComposeValidationErrors() {
    notificationTitleField.setInvalid(false);
    notificationBodyField.setInvalid(false);
    recipientComboBox.setInvalid(false);
    everyoneRecipientsTextField.setInvalid(false);
  }

  private boolean validateNotificationDraft() {
    clearComposeValidationErrors();
    notificationTitleField.setInvalid(
        notificationTitleField.getValue().isBlank()
            || notificationTitleField.getValue().length() > UserNotificationService.TITLE_LIMIT);
    boolean imagesCanReplaceText =
        attachmentEditor != null
            && attachmentEditor.hasAttachments()
            && notificationBodyField.textLength() == 0;
    notificationBodyField.setInvalid(
        !notificationBodyField.hasValidText() && !imagesCanReplaceText);

    boolean hasNoRecipients =
        Boolean.TRUE.equals(sendToEveryoneSwitch.getValue())
            ? eligibleTargets.isEmpty()
            : recipientComboBox.getSelectedItems().isEmpty();
    if (hasNoRecipients) {
      markRecipientInputInvalid();
    }

    if (notificationTitleField.isInvalid()
        || notificationBodyField.isInvalid()
        || hasNoRecipients) {
      Supplier<String> errorMessageSupplier = messageProperties::getNotificationsInvalidBody;
      if (hasNoRecipients) {
        errorMessageSupplier = messageProperties::getNotificationsNoRecipients;
      } else if (notificationTitleField.isInvalid()) {
        errorMessageSupplier = messageProperties::getNotificationsInvalidSubject;
      }
      showPreviewValidationFailureNotification(errorMessageSupplier);
      return false;
    }
    return true;
  }

  private void showPreviewValidationFailureNotification(Supplier<String> errorMessageSupplier) {
    NotificationHelper.getInstance()
        .showTextNotification(
            messageProperties::getBaseFailedTitle,
            errorMessageSupplier,
            NotificationHelper.NotificationType.ERROR);
  }

  private void markRecipientInputInvalid() {
    if (Boolean.TRUE.equals(sendToEveryoneSwitch.getValue())) {
      everyoneRecipientsTextField.setInvalid(true);
    } else {
      recipientComboBox.setInvalid(true);
    }
  }

  private void reviewNotificationDraft() {
    if (!checkDeliveryAvailableForNotificationAction()) {
      return;
    }

    invalidatePreview();
    if (!validateNotificationDraft()) {
      return;
    }

    try {
      if (attachmentEditor != null) {
        reviewedAttachments = attachmentEditor.snapshot();
        RichTextContent content = RichTextContent.parse(notificationBodyField.getValue());
        messageAttachmentService.validateSelection(
            httpServletRequest.getSession(false),
            reviewedAttachments,
            content.attachmentIds(),
            content.imageIds());
      }
      reviewedRecipientPreview =
          userNotificationService.preview(
              httpServletRequest.getSession(false),
              new Selection(
                  Boolean.TRUE.equals(sendToEveryoneSwitch.getValue()),
                  recipientComboBox.getSelectedItems().stream()
                      .map(Target::id)
                      .collect(Collectors.toSet())));

      renderNotificationPreview();
      sendNotificationButton.setEnabled(true);
      setPreviewDisplayed(true);
      previewTitleH2.getElement().executeJs("requestAnimationFrame(() => this.focus())");
    } catch (RuntimeException failure) {
      invalidatePreview();
      if (failure instanceof Rejected rejected
          && (rejected.problem() == UserNotificationService.Problem.NO_RECIPIENTS
              || rejected.problem() == UserNotificationService.Problem.RECIPIENTS_CHANGED)) {
        markRecipientInputInvalid();
        showPreviewValidationFailureNotification(
            rejected.problem() == UserNotificationService.Problem.NO_RECIPIENTS
                ? messageProperties::getNotificationsNoRecipients
                : messageProperties::getNotificationsRecipientsChanged);
      } else {
        showNotificationActionFailure(failure);
      }
    }
  }

  private static SvgIcon createDecorativeSvgIcon(AppIcon appIcon) {
    SvgIcon decorativeSvgIcon = appIcon.create();
    decorativeSvgIcon.getElement().setAttribute(ARIA_HIDDEN, "true");
    return decorativeSvgIcon;
  }

  private static Div buildFieldWithCounterDiv(
      Component notificationInputComponent, Span characterCountSpan) {
    characterCountSpan.addClassName("cosmos-notification-compose-counter");
    characterCountSpan.getElement().setAttribute(ARIA_HIDDEN, "true");
    Div fieldWithCounterDiv = new Div(notificationInputComponent, characterCountSpan);
    fieldWithCounterDiv.addClassName("cosmos-notification-compose-field");
    return fieldWithCounterDiv;
  }

  private void refreshNotificationCharacterCounts() {
    titleCountSpan.setText(
        notificationTitleField.getValue().length() + " / " + UserNotificationService.TITLE_LIMIT);
    bodyCountSpan.setText(
        notificationBodyField.textLength() + " / " + UserNotificationService.BODY_LIMIT);
  }

  private void refreshRecipientSelectionControls() {
    boolean isSendingToEveryone = Boolean.TRUE.equals(sendToEveryoneSwitch.getValue());
    recipientComboBox.setEnabled(!isSendingToEveryone);
    recipientComboBox.setVisible(!isSendingToEveryone);
    everyoneRecipientsTextField.setVisible(isSendingToEveryone);
    everyoneRecipientsTextField.setValue(
        messageProperties.getNotificationsEveryonePlaceholder(eligibleTargets.size()));
    String recipientCount = Integer.toString(eligibleTargets.size());
    everyoneRecipientCountBadge.setText(recipientCount);
    everyoneRecipientCountBadge.getElement().setAttribute("data-count", recipientCount);
    everyoneLastRecipientBadge.setVisible(!eligibleTargets.isEmpty());
    if (!eligibleTargets.isEmpty()) {
      everyoneLastRecipientBadge.setText(eligibleTargets.getLast().name());
    }
  }

  private void renderNotificationPreview() {
    notificationPreviewDiv.removeAll();
    notificationPreviewDiv
        .getElement()
        .setAttribute("aria-label", messageProperties.getNotificationsReviewedPreview());
    Div previewHeadingDiv =
        new Div(
            createDecorativeSvgIcon(AppIcon.MESSAGE),
            new Span(messageProperties.getNotificationsContentPreview()));
    previewHeadingDiv.addClassName("admin-notification-preview-heading");
    Div previewHeaderDiv = new Div(previewHeadingDiv, previewStatusBadge);
    previewHeaderDiv.addClassName("cosmos-notification-compose-preview-header");

    HashSet<Long> selectedRecipientIds = new HashSet<>(reviewedRecipientPreview.ids());
    List<Target> selectedRecipientTargets =
        userNotificationService.targets(httpServletRequest.getSession(false)).stream()
            .filter(recipientTarget -> selectedRecipientIds.contains(recipientTarget.id()))
            .toList();

    Div recipientReviewDiv = buildRecipientReviewDiv(selectedRecipientTargets);

    Badge previewSourceBadge = new Badge(messageProperties.getNotificationsSourceAdministration());
    previewSourceBadge.addClassNames(
        "cosmos-notification-preview-source", "portal-notification-source-admin");
    Span previewTimestampSpan =
        new Span(
            UserNotificationTexts.formatNotificationMetadataTimestamp(
                Instant.now(), UI.getCurrent().getLocale()));
    List<Attachment> previewAttachments =
        reviewedAttachments == null ? List.of() : reviewedAttachments.attachments();
    Div previewMetadataDiv =
        UserNotificationsPanel.notificationMetadata(
            previewSourceBadge, previewTimestampSpan, previewAttachments.size(), messageProperties);
    previewMetadataDiv.addClassName("admin-notification-preview-meta");

    Span previewSubjectSpan = new Span(notificationTitleField.getValue());
    previewSubjectSpan.addClassName("cosmos-notification-compose-preview-subject");
    Div previewBodyDiv =
        new CosmosFormattedText(
            "",
            notificationBodyField.getValue(),
            true,
            previewAttachments,
            messageProperties,
            CosmosFormattedText.AttachmentPresentation.NOTIFICATION);
    previewBodyDiv.addClassName("cosmos-notification-body");
    Div messagePreviewDiv = new Div(previewMetadataDiv, previewSubjectSpan, previewBodyDiv);
    messagePreviewDiv.addClassName("cosmos-notification-compose-preview-content");

    notificationPreviewDiv.add(previewHeaderDiv, messagePreviewDiv, recipientReviewDiv);
    notificationPreviewDiv.setVisible(true);
    previewStatusBadge.setText(messageProperties.getNotificationsPreviewUpdated());
    previewStatusBadge.setIcon(createDecorativeSvgIcon(AppIcon.CHECK));
    previewStatusBadge.getElement().setAttribute(DATA_STATE, "success");
    previewStatusBadge.setVisible(true);
  }

  private Div buildRecipientReviewDiv(List<Target> recipientTargets) {
    Span recipientCountSpan =
        new Span(
            createDecorativeSvgIcon(AppIcon.USERS),
            new Span(messageProperties.getNotificationsHistoryRecipients(recipientTargets.size())));
    recipientCountSpan.addClassName("admin-notification-preview-recipient-label");
    Span recipientHintSpan = new Span(messageProperties.getNotificationsBeforeSendHint());
    recipientHintSpan.addClassName(PANEL_DESCRIPTION);
    Div recipientDescriptionDiv = new Div(recipientCountSpan, recipientHintSpan);

    // Vaadin zählt ab dem Überlauf den „+N“-Kreis als sichtbares Element.
    AvatarGroup recipientAvatarGroup = createRecipientAvatarGroup(recipientTargets, 6);
    recipientAvatarGroup.setId("admin-notifications-recipient-avatars");
    recipientAvatarGroup.addClassName("cosmos-notification-compose-avatar-group");
    NotificationRecipientPopover recipientPopover =
        new NotificationRecipientPopover(recipientAvatarGroup, recipientTargets, messageProperties);
    Div recipientAvatarsDiv = new Div(recipientAvatarGroup, recipientPopover);
    recipientAvatarsDiv.addClassName("admin-notification-preview-recipient-avatars");

    Div recipientReviewDiv = new Div(recipientDescriptionDiv, recipientAvatarsDiv);
    recipientReviewDiv.addClassName("cosmos-notification-compose-recipients");
    return recipientReviewDiv;
  }

  private AvatarGroup createRecipientAvatarGroup(List<Target> recipientTargets, int maxVisible) {
    AvatarGroup recipientAvatarGroup = new AvatarGroup();
    recipientAvatarGroup.setMaxItemsVisible(maxVisible);
    recipientAvatarGroup.setI18n(
        new AvatarGroupI18n()
            .setAnonymous(messageProperties.getNotificationsAvatarGroupAnonymous())
            .setOneActiveUser(messageProperties.getNotificationsAvatarGroupOneRecipient())
            .setManyActiveUsers(messageProperties.getNotificationsAvatarGroupManyRecipients()));
    recipientAvatarGroup.setItems(
        recipientTargets.stream()
            .map(recipientTarget -> new AvatarGroupItem(recipientTarget.name()))
            .toList());
    return recipientAvatarGroup;
  }

  private void sendReviewedNotification() {
    if (!checkDeliveryAvailableForNotificationAction()
        || reviewedRecipientPreview == null
        || !previewCard.isVisible()) {
      return;
    }

    sendNotificationButton.setEnabled(false);
    try {
      if (reviewedAttachments == null) {
        userNotificationService.sendFormatted(
            httpServletRequest.getSession(false),
            sendRequestUuid,
            notificationTitleField.getValue(),
            notificationBodyField.getValue(),
            reviewedRecipientPreview);
      } else {
        userNotificationService.sendFormatted(
            httpServletRequest.getSession(false),
            sendRequestUuid,
            notificationTitleField.getValue(),
            notificationBodyField.getValue(),
            reviewedRecipientPreview,
            reviewedAttachments);
        attachmentEditor.saveFormDraft(null);
        attachmentEditor.restore(null);
        notificationBodyField.setRequiredIndicatorVisible(true);
      }

      notificationTitleField.clear();
      notificationBodyField.clear();
      notificationTitleField.setInvalid(false);
      notificationBodyField.setInvalid(false);
      clearPreview();
      historyPageIndex = 0;

      NotificationHelper.getInstance()
          .showTextNotification(
              messageProperties::getBaseSuccessTitle,
              messageProperties::getNotificationsSent,
              NotificationHelper.NotificationType.SUCCESS);
      loadSentNotificationHistory();
    } catch (RuntimeException failure) {
      showNotificationActionFailure(failure);
      if (reviewedRecipientPreview != null) {
        sendNotificationButton.setEnabled(true);
      }
    }
  }

  private void showNotificationActionFailure(RuntimeException failure) {
    if (failure instanceof MessageAttachmentService.Rejected) {
      if (attachmentEditor == null || !attachmentEditor.uploading()) {
        invalidatePreview();
        setPreviewDisplayed(false);
        showActionErrorNotification(messageProperties::getMessageFileReferenceUnavailable);
      }
    } else if (failure instanceof Rejected rejected) {
      switch (rejected.problem()) {
        case INVALID_DRAFT -> {
          invalidatePreview();
          showActionErrorNotification(messageProperties::getNotificationsInvalidDraft);
        }
        case NO_RECIPIENTS -> {
          invalidatePreview();
          showActionErrorNotification(messageProperties::getNotificationsNoRecipients);
        }
        case RECIPIENTS_CHANGED -> {
          invalidatePreview();
          showActionErrorNotification(messageProperties::getNotificationsRecipientsChanged);
        }
        case DELIVERY_PAUSED -> {
          invalidatePreview();
          refreshDeliveryState();
          showActionErrorNotification(messageProperties::getNotificationsDeliveryPaused);
        }
        case REQUEST_CONFLICT -> {
          invalidatePreview();
          showActionErrorNotification(messageProperties::getNotificationsRequestConflict);
        }
      }
    } else {
      LoggerFactory.getLogger(getClass())
          .warn("Admin notification action failed", safeFailure(failure));
      showActionErrorNotification(messageProperties::getNotificationsUnavailable);
    }
  }

  private void showActionErrorNotification(Supplier<String> errorTextSupplier) {
    NotificationHelper.getInstance()
        .showTextNotification(
            messageProperties::getBaseFailedTitle,
            errorTextSupplier,
            NotificationHelper.NotificationType.ERROR);
  }

  private void loadSentNotificationHistory() {
    HttpSession session = httpServletRequest.getSession(false);
    Page<Sent> sentNotificationsPage =
        userNotificationService.sent(session, historyPageIndex, historyPageSize);
    if (historyPageIndex > 0 && historyPageIndex >= sentNotificationsPage.getTotalPages()) {
      historyPageIndex = Math.max(0, sentNotificationsPage.getTotalPages() - 1);
      loadSentNotificationHistory();
      return;
    }

    sentNotificationHistoryDiv.removeAll();
    if (sentNotificationsPage.isEmpty()) {
      sentNotificationHistoryDiv.add(
          new NotificationEmptyState(messageProperties.getNotificationsSentEmpty()));
    } else {
      List<Long> notificationIds = sentNotificationsPage.stream().map(Sent::id).toList();
      Map<Long, List<Target>> recipientsByNotification =
          userNotificationService.sentRecipients(session, notificationIds);
      for (Sent sentNotification : sentNotificationsPage) {
        List<Target> recipients =
            recipientsByNotification.getOrDefault(sentNotification.id(), List.of());
        sentNotificationHistoryDiv.add(buildSentNotificationRowDiv(sentNotification, recipients));
      }
    }

    historyCountBadge.setText(
        messageProperties.getNotificationsHistoryCount(sentNotificationsPage.getTotalElements()));
    historyPagination.showPage(
        historyPageIndex,
        Math.toIntExact(sentNotificationsPage.getTotalElements()),
        historyPageSize);
  }

  private Div buildSentNotificationRowDiv(Sent sentNotification, List<Target> recipients) {
    List<Attachment> attachments =
        userNotificationService.sentAttachments(
            httpServletRequest.getSession(false), sentNotification.id());
    Div notificationIconDiv = new Div(createDecorativeSvgIcon(AppIcon.BELL));
    notificationIconDiv.addClassNames(PANEL_ICON, "cosmos-notification-sent-icon");

    H3 notificationTitleH3 = new H3(sentNotification.title());
    notificationTitleH3.addClassName("cosmos-notification-sent-title");
    Span notificationTimestamp =
        new Span(
            SENT_TIMESTAMP_FORMATTER
                .withLocale(UI.getCurrent().getLocale())
                .withZone(ZoneId.systemDefault())
                .format(sentNotification.createdAt()));
    notificationTimestamp.addClassName("cosmos-notification-sent-timestamp");
    HorizontalLayout notificationMetadataLayout = new HorizontalLayout(notificationTimestamp);
    notificationMetadataLayout.setPadding(false);
    notificationMetadataLayout.setSpacing(false);
    notificationMetadataLayout.setAlignItems(FlexComponent.Alignment.CENTER);
    notificationMetadataLayout.addClassName("cosmos-notification-sent-meta");
    addSentRecipients(notificationMetadataLayout, sentNotification, recipients);
    UserNotificationsPanel.addAttachmentMetadata(
        notificationMetadataLayout, attachments.size(), messageProperties);
    Div sentHeadingDiv = new Div(notificationTitleH3, notificationMetadataLayout);
    sentHeadingDiv.addClassName("cosmos-notification-sent-heading");

    Badge sentStatusBadge =
        new Badge(
            messageProperties.getNotificationsSentStatus(), createDecorativeSvgIcon(AppIcon.CHECK));
    sentStatusBadge.addThemeVariants(BadgeVariant.SUCCESS);
    sentStatusBadge.addClassName("cosmos-notification-sent-status");

    Div sentBodyDiv =
        new CosmosFormattedText(
            sentNotification.body(),
            sentNotification.bodyHtml(),
            true,
            attachments,
            messageProperties,
            CosmosFormattedText.AttachmentPresentation.NOTIFICATION);
    sentBodyDiv.addClassNames("cosmos-notification-body", "cosmos-notification-sent-body");
    Div sentContentHeadingDiv =
        new Div(
            createDecorativeSvgIcon(AppIcon.MESSAGE),
            new Span(messageProperties.getNotificationsMessageContent()));
    sentContentHeadingDiv.addClassName("admin-history-content-heading");
    Div deliveryNoteDiv =
        new Div(
            new Span(messageProperties.getNotificationsHistoryDelivery()),
            new Span(messageProperties.getNotificationsHistoryImmutableLog()));
    deliveryNoteDiv.addClassName("admin-history-note");
    Div sentDetailContentDiv = new Div(sentContentHeadingDiv, sentBodyDiv, deliveryNoteDiv);
    sentDetailContentDiv.addClassName("cosmos-notification-sent-content");

    Details sentNotificationDetails = new Details("", sentDetailContentDiv);
    sentNotificationDetails.setId("admin-notifications-sent-detail-" + sentNotification.id());
    sentNotificationDetails.addClassName("cosmos-notification-sent-details");

    DetailsToggleButton toggleDetailsButton =
        new DetailsToggleButton(
            messageProperties, sentNotificationDetails, sentNotification.title());
    toggleDetailsButton.addClassName("cosmos-notification-sent-toggle");

    Div sentActionsDiv = new Div(sentStatusBadge, toggleDetailsButton);
    sentActionsDiv.addClassName("cosmos-notification-sent-actions");
    Div sentRowDiv =
        new Div(notificationIconDiv, sentHeadingDiv, sentActionsDiv, sentNotificationDetails);
    sentRowDiv.addClassName("cosmos-notification-sent-row");
    return sentRowDiv;
  }

  private void addSentRecipients(
      HorizontalLayout metadata, Sent sentNotification, List<Target> recipients) {
    if (sentNotification.recipientCount() == 0) {
      return;
    }

    Span separator = new Span(METADATA_SEPARATOR);
    separator.getElement().setAttribute(ARIA_HIDDEN, "true");
    Span recipientMetadata = new Span(separator);
    recipientMetadata.addClassName("cosmos-notification-sent-recipients");

    Component trigger;
    if (recipients.isEmpty()) {
      Button recipientCountButton =
          new Button(
              messageProperties.getNotificationsHistoryRecipients(
                  sentNotification.recipientCount()));
      recipientCountButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);
      trigger = recipientCountButton;
    } else {
      AvatarGroup recipientAvatarGroup = createRecipientAvatarGroup(recipients, 3);
      recipientAvatarGroup.addClassName("cosmos-notification-sent-avatar-group");
      trigger = recipientAvatarGroup;
    }
    String id = "admin-notifications-sent-recipients-" + sentNotification.id();
    trigger.setId(id + "-trigger");

    NotificationRecipientPopover recipientPopover =
        new NotificationRecipientPopover(
            trigger, recipients, sentNotification.recipientCount(), id, messageProperties);
    recipientMetadata.add(trigger);
    metadata.add(recipientMetadata, recipientPopover);
  }

  public void refreshTexts() {
    notificationAdminTitleSpan.setText(messageProperties.getNotificationsTitle());
    if (attachmentEditor != null) {
      attachmentEditor.refreshTexts();
    }
    notificationAdminDescriptionSpan.setText(
        messageProperties.getNotificationsAdminPageDescription());

    previewTitleH2.setText(messageProperties.getNotificationsPreviewTitle());
    previewDescriptionSpan.setText(messageProperties.getNotificationsReviewAgain());

    composeHeadingH2.setText(messageProperties.getNotificationsComposeTitle());
    deliveryStatusBadge.setText(messageProperties.getNotificationsInternal());
    refreshDeliveryState();
    refreshDeliveryInfo();
    everyoneHintSpan.setText(messageProperties.getNotificationsEveryoneHint());
    refreshNotificationCharacterCounts();
    refreshRecipientSelectionControls();
    composeDescriptionSpan.setText(messageProperties.getNotificationsAdminDescription());
    everyoneCaptionSpan.setText(messageProperties.getNotificationsEveryone());
    recipientComboBox.setLabel(messageProperties.getNotificationsRecipients());
    recipientComboBox.setPlaceholder(messageProperties.getNotificationsSelectRecipients());
    everyoneRecipientsTextField.setLabel(messageProperties.getNotificationsRecipients());
    notificationTitleField.setLabel(messageProperties.getNotificationsSubject());
    notificationTitleField.setPlaceholder(messageProperties.getNotificationsSubjectPlaceholder());
    notificationBodyField.setTexts(
        CustomI18NProvider.getCurrentLocale(),
        messageProperties.getNotificationsBody(),
        messageProperties.getNotificationsBodyPlaceholder(),
        messageProperties);
    previewButton.setText(messageProperties.getNotificationsPreview());
    editDraftButton.setText(messageProperties.getNotificationsBackToDraft());
    sendNotificationButton.setText(messageProperties.getNotificationsSend());

    historyTitleH2.setText(messageProperties.getNotificationsSentHistory());
    historyDescriptionSpan.setText(messageProperties.getNotificationsHistoryDescription());
    historyPagination.refreshTexts();

    if (isAttached()) {
      clearPreview();
      loadSentNotificationHistory();
    }
  }
}
