package de.derpeterson.app.events;

/** Meldet einen gespeicherten SMTP-Stand ohne Verbindungsdaten. */
public record SmtpSettingsChanged(long revision) {}
