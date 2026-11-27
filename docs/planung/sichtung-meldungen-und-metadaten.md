# Meldungen und Metadaten aus der Sichtung

## Meldungen mit einer einzelnen Textzeile

Die Übersicht umfasst die globalen Meldungen in der Anwendung, die nur einen
Textlieferanten verwenden oder einen Titel ohne zusätzlichen Inhalt anzeigen.
Einzeilige Feld- und Dialoghinweise gehören zu ihren jeweiligen Formularen.
Für die einzelnen Meldungen ist kein Gestaltungsentscheid dokumentiert.
„Titelzeile“ bezeichnet den Fall, in dem der eigentliche Meldungstext im
Titelfeld steht.

| Stelle | Auslöser | Bisheriger Text, gekürzt bei längeren Meldungen | Vorschlag |
| --- | --- | --- | --- |
| Authenticator einrichten | Einrichtungsschlüssel kopieren | Einrichtungsschlüssel wurde kopiert beziehungsweise konnte nicht kopiert werden | Erfolgreich / Fehlgeschlagen |
| Authenticator einrichten | Manuellen Schlüssel laden | Der Einrichtungsschlüssel konnte nicht geladen werden | Fehlgeschlagen |
| Ersatzcodes | PDF herunterladen | Die PDF konnte nicht heruntergeladen werden | Fehlgeschlagen |
| Ersatzcodes | Ersatzcodes abrufen | Die Ersatzcodes konnten nicht geladen werden | Fehlgeschlagen |
| Ersatzcodes | Codes kopieren | Kopierbestätigung beziehungsweise die Codes konnten nicht kopiert werden | Erfolgreich / Fehlgeschlagen |
| Mein Konto → Geräte und Sicherheit | Sitzungsliste aktualisieren | Sitzungen wurden aktualisiert. (Titelzeile) | Erfolgreich |
| Mein Konto → Zwei-Faktor-Anmeldung | Authenticator entfernen | Der Authenticator wurde entfernt. Andere Sitzungen und gespeicherte Anmeldungen wurden beendet. | Erfolgreich |
| Mein Konto → Verbundene Konten | Identitätsbestätigung ohne erreichbaren Anbieter | Keiner Ihrer verbundenen Anmeldeanbieter ist derzeit verfügbar | Warnung |
| Externe Anmeldung bestätigen | Anbieter derzeit nicht erreichbar | Dieser Anbieter ist derzeit für die Anmeldung nicht verfügbar | Warnung |
| Administration → Benutzerverwaltung | Benutzerliste aktualisieren | Benutzerliste aktualisiert. (Titelzeile) | Erfolgreich |
| Administration → Anmeldeanbieter | Rücksprungadresse kopieren | Rücksprungadresse kopiert. beziehungsweise Bitte markieren und kopieren Sie die Rücksprungadresse im Feld. (Titelzeile) | Erfolgreich / Fehlgeschlagen |
| Administration → Anmeldeanbieter | Speichern | Anbietereinstellungen gespeichert. (Titelzeile) | Erfolgreich |
| Administration → Anmeldeanbieter | Gleichzeitige Änderung | Die Einstellungen wurden inzwischen geändert. Laden Sie die Werte neu. (Titelzeile) | Warnung |
| Administration → Anmeldeanbieter | Speichern fehlgeschlagen | Die Anbietereinstellungen konnten nicht gespeichert werden. (Titelzeile) | Fehlgeschlagen |
| Administration → 2FA-Konfiguration | Werte neu laden oder speichern | Konfigurationswerte wurden neu geladen. beziehungsweise Die Zwei-Faktor-Konfiguration wurde gespeichert. | Erfolgreich |
| Administration → E-Mail-Queue → Bereinigungsverlauf | Verlauf aktualisieren | Bereinigungsverlauf aktualisiert. (Titelzeile) | Erfolgreich |
| Ticketsystem und Wiederherstellungshilfe | Liste laden, Antrag erstellen, übernehmen, antworten, internen Vermerk speichern, schließen | Bestätigung der jeweiligen Aktion | Erfolgreich |
| Glocke und Alle Benachrichtigungen | Liste aktualisieren | Benachrichtigungen aktualisiert. (Titelzeile) | Erfolgreich |
| Glocke und Alle Benachrichtigungen | Liste laden oder Benachrichtigung öffnen | Benachrichtigungen sind derzeit nicht verfügbar. Bitte laden Sie die Seite neu. | Fehlgeschlagen |
| Editor → Anhänge | Übertragung bei geschlossener Anhangsliste fehlgeschlagen | Die Datei konnte nicht übertragen werden. Versuchen Sie es erneut. Aktion „Anhänge öffnen“ | Fehlgeschlagen |
| Editor → Anhänge | Freigabeantrag bereits offen | Für Ihr Konto gibt es bereits einen offenen Antrag auf Freigabe des Entwurfsspeichers. | Warnung |
| Editor → Anhänge | Freigabeantrag gescheitert | Der Antrag konnte nicht erstellt werden. | Fehlgeschlagen |
| Editor → Anhänge | Entwurfsplatz oder Budget ausgeschöpft | Hinweis zum Entwurfsplatz oder Budget und Aktion „Freigabe beantragen“ | Fehlgeschlagen, für den Sichtungsstand umgesetzt |
| Editor → Anhänge | Freigabeantrag erfolgreich erstellt | Antrag mit Ticketnummer erstellt | Erfolgreich und Erklärung für den Antragsteller, für den Sichtungsstand umgesetzt |
| Ticketsystem → Entwurfsspeicher | Freigabe erfolgreich ausgeführt | Entwurfsspeicher freigegeben. Sie können den Antrag abschließen. | Erfolgreich, für den Sichtungsstand umgesetzt |
| Versandvorschau und Entwurf | Anhangsverweis ungültig, Versandaktion abgelehnt | Ein Anhang im Text ist nicht verfügbar. Prüfen Sie die Verweise und die Anhangsliste. | Fehlgeschlagen, für den Sichtungsstand umgesetzt |
| Upload-Assistent | Manuelle Bereinigung angenommen | Die Bereinigung wurde gestartet. (Titelzeile) | Erfolgreich, für den Sichtungsstand umgesetzt |
| Upload-Assistent | Aktualisieren | Rückmeldung für die manuelle Aktualisierung | Erfolgreich / Fehlgeschlagen, für den Sichtungsstand umgesetzt |

Die übrigen Vorschläge können anhand der Liste gemeinsam entschieden werden.
Kurze Texte erhalten bei einer Standardüberschrift weiterhin den konkreten
Sachverhalt. Eine Startbestätigung bleibt sprachlich beim Start der Aktion.

## Abstände an Trennpunkten

| Oberfläche | Bisheriger Aufbau | Sichtungsstand oder Vorschlag |
| --- | --- | --- |
| Glocken-Overlay | 9 px Flex-Abstand zu umschließenden Metadatenwerten | 4 px je Seite am Trennpunkt, Wert und Punkt brechen gemeinsam um |
| Alle Benachrichtigungen und Lesedialog | 9 px Flex-Abstand | 6 px je Seite am Trennpunkt |
| Versandvorschau | Layoutabstand zwischen Herkunft und Zeitstempel | Dieselbe Metadatenzeile wie im Lesedialog mit 6 px |
| Ticket-Sprechblasen | 6 px zwischen Komponenten und ein Leerzeichen hinter dem Punkt | 4 px je Seite und gemeinsamer Umbruch von Punkt und Uhrzeit |
| Systemzeilen im Ticketverlauf | Layoutabstand und fester Mittelpunkt | Für eine spätere Vereinheitlichung in der kompakten Gruppe mit 4 px vergleichen |
| Versandhistorie, Anhangskarten und Abschnittsköpfe | Mittelpunkte für Empfänger, Dateibeschreibung, Größe, Zeit und Anzahl | Die Anhangsbeschreibung nutzt bereits je 6 px. Kompakte Abschnittsköpfe bei Bedarf mit 4 px vergleichen |
| Sitzungen, Benutzeraktivität, Queue-Verlauf und „Was ist neu?“ | Texttrenner oder separate Spans je nach Komponente | Tabellen und breite Karten mit 6 px vergleichen. Bei engen Popovern 4 px vorsehen |

Datum und Uhrzeit innerhalb eines formatierten Zeitstempels und Trennzeichen
in Screenreader-Beschriftungen sind Textbestandteile. Die Pixelabstände
betreffen Trennpunkte zwischen separat dargestellten Werten.
