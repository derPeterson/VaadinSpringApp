package de.derpeterson.app.views.admin;

import com.vaadin.flow.component.customfield.CustomField;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.timepicker.TimePicker;
import de.derpeterson.app.helper.ui.CompactDateInput;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.ui.components.CompactTimePicker;
import java.io.Serializable;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

/** Datumsauswahl mit optionaler Uhrzeit, die erst nach einem gültigen Datum aktiv ist. */
class AdminDateTimeFilter extends CustomField<LocalDateTime> {
  protected final DatePicker datePicker = new DatePicker();
  protected final TimePicker timePicker = new CompactTimePicker();
  // Vaadin serialisiert den Filter mit seiner Uhr. Clock selbst garantiert das nicht.
  private final Serializable placeholderClock;
  private final ZoneId placeholderZone;
  private final LocalTime defaultTime;
  private boolean isUpdatingPresentation;
  private LocalTime placeholderLocalTime = LocalTime.MIDNIGHT;

  AdminDateTimeFilter(LocalTime defaultTime) {
    this(Clock.systemDefaultZone(), ZoneId.systemDefault(), defaultTime);
  }

  AdminDateTimeFilter(Clock placeholderClock, ZoneId placeholderZone, LocalTime defaultTime) {
    if (!(placeholderClock instanceof Serializable serializableClock)) {
      throw new IllegalArgumentException("The date filter clock must be serializable");
    }
    Objects.requireNonNull(placeholderZone);
    Objects.requireNonNull(defaultTime);
    super(null, true);
    this.placeholderClock = serializableClock;
    this.placeholderZone = placeholderZone;
    this.defaultTime = defaultTime;
    addClassName("admin-filter-date-time");

    datePicker.setAutoOpen(false);
    timePicker.setAutoOpen(false);
    timePicker.setEnabled(false);
    timePicker.addClassName("admin-filter-time-picker");
    datePicker.setClearButtonVisible(true);
    timePicker.setClearButtonVisible(true);
    // Vaadin offers a time dropdown for steps of at least fifteen minutes.
    timePicker.setStep(Duration.ofMinutes(15));
    datePicker.setWidthFull();
    timePicker.setWidthFull();

    HorizontalLayout dateTimeInputsLayout = new HorizontalLayout(datePicker, timePicker);
    dateTimeInputsLayout.setPadding(false);
    dateTimeInputsLayout.setSpacing(false);
    dateTimeInputsLayout.setWidthFull();
    dateTimeInputsLayout.setAlignItems(FlexComponent.Alignment.END);
    dateTimeInputsLayout.addClassName("admin-filter-date-time-inputs");
    add(dateTimeInputsLayout);

    datePicker.addValueChangeListener(_ -> handleDateTimeInputChange());
    datePicker.addValidationStatusChangeListener(_ -> handleDateTimeInputChange());
    timePicker.addValueChangeListener(_ -> handleDateTimeInputChange());
    timePicker.addValidationStatusChangeListener(_ -> handleDateTimeInputChange());

    timePicker.addFocusListener(_ -> refreshTimePlaceholder());
    timePicker
        .getElement()
        .addEventListener(
            "opened-changed",
            openedChangeDomEvent -> {
              if (openedChangeDomEvent.getEventData().path("event.detail.value").asBoolean()) {
                scrollToTimeListPosition();
              }
            })
        .addEventData("event.detail.value");
  }

  void setLocale(Locale locale) {
    datePicker.setLocale(locale);
    timePicker.setLocale(locale);
    refreshTimePlaceholder();
  }

  void refreshTexts(MessageProperties messageProperties, String dateLabel, String timeLabel) {
    CompactDateInput.configureDatePickerInput(datePicker, messageProperties);
    datePicker.setLabel(dateLabel);
    datePicker.setPlaceholder(messageProperties.getRegistrationBirthDatePlaceholder());
    timePicker.setAriaLabel(timeLabel);
    refreshTimePlaceholder();
  }

  void refreshTimePlaceholder() {
    Locale locale = datePicker.getLocale();
    boolean isGermanLocale = Locale.GERMAN.getLanguage().equals(locale.getLanguage());
    LocalDateTime currentLocalDateTime =
        LocalDateTime.ofInstant(((Clock) placeholderClock).instant(), placeholderZone);
    int stepMinutes = Math.toIntExact(timePicker.getStep().toMinutes());
    LocalTime roundedPlaceholderLocalTime =
        currentLocalDateTime
            .toLocalTime()
            .withMinute(currentLocalDateTime.getMinute() / stepMinutes * stepMinutes)
            .withSecond(0)
            .withNano(0);
    placeholderLocalTime = roundedPlaceholderLocalTime;

    String placeholderTimePattern = isGermanLocale ? "HH:mm" : "h:mm a";
    timePicker.setPlaceholder(
        roundedPlaceholderLocalTime.format(
            DateTimeFormatter.ofPattern(placeholderTimePattern, locale)));
  }

  /**
   * Zeigt beim Öffnen die gewählte Uhrzeit, bei leerem Feld die aktuelle Platzhalterzeit. Vaadin 25
   * scrollt die Liste nicht selbst zur Auswahl und bietet keine öffentliche Java-Scrollmethode.
   */
  private void scrollToTimeListPosition() {
    refreshTimePlaceholder();
    // Nur die Liste scrollen: Ein fokussierter Eintrag würde beim Schließen übernommen.
    // Werte außerhalb des Rasters zeigen den letzten früheren Eintrag; "HH:mm" sortiert als Text.
    timePicker
        .getElement()
        .executeJs(
            """
            requestAnimationFrame(() => requestAnimationFrame(() => {
                if (!this.opened || this._focusedIndex >= 0) return;
                if (!this.value && this.inputElement?.value) return;
                const scroller = this._scroller;
                if (!scroller?.opened || typeof scroller.scrollIntoView !== 'function') return;
                const targetTime = this.value ? this.value.slice(0, 5) : $0;
                const index = scroller.items?.findLastIndex(item => item.value <= targetTime);
                if (index >= 0) scroller.scrollIntoView(index);
            }));
            """,
            placeholderLocalTime.format(DateTimeFormatter.ofPattern("HH:mm")));
  }

  private void handleDateTimeInputChange() {
    if (!isUpdatingPresentation) {
      updateTimePickerAvailability();
      updateValue();
    }
  }

  private void updateTimePickerAvailability() {
    boolean hasValidDate = datePicker.getValue() != null && !datePicker.isInvalid();
    timePicker.setEnabled(hasValidDate);
    if (!hasValidDate) {
      boolean wasUpdatingPresentation = isUpdatingPresentation;
      isUpdatingPresentation = true;
      try {
        timePicker.clear();
        timePicker.setInvalid(false);
      } finally {
        isUpdatingPresentation = wasUpdatingPresentation;
      }
    }
  }

  @Override
  protected LocalDateTime generateModelValue() {
    boolean hasInvalidInput =
        datePicker.isInvalid()
            || timePicker.isInvalid()
            || (datePicker.getValue() == null && timePicker.getValue() != null);
    setInvalid(hasInvalidInput);
    if (hasInvalidInput || datePicker.getValue() == null) {
      return null;
    }

    LocalDateTime localDateTime =
        datePicker
            .getValue()
            .atTime(timePicker.getValue() == null ? defaultTime : timePicker.getValue());

    if (!acceptsDateTime(localDateTime)) {
      setInvalid(true);
      return null;
    }
    return localDateTime;
  }

  protected boolean acceptsDateTime(LocalDateTime dateTime) {
    return dateTime != null;
  }

  @Override
  protected void setPresentationValue(LocalDateTime dateTimeValue) {
    isUpdatingPresentation = true;
    try {
      datePicker.setValue(dateTimeValue == null ? null : dateTimeValue.toLocalDate());
      timePicker.setValue(dateTimeValue == null ? null : dateTimeValue.toLocalTime());
      if (dateTimeValue == null) {
        datePicker.setInvalid(false);
        timePicker.setInvalid(false);
        setInvalid(false);
      }

      updateTimePickerAvailability();
      generateModelValue();
    } finally {
      isUpdatingPresentation = false;
    }
  }

  @Override
  public void clear() {
    // Also clear partial input when the combined model value is already null.
    setPresentationValue(null);
    updateValue();
  }
}
