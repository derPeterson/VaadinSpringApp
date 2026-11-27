# Browsertests

Java 25, Docker Desktop mit Linux-Containern und Docker Compose ab 2.24.4 werden
benötigt. Playwright, JUnit und Allure sind im unabhängigen Maven-Modul definiert.
Der [aktuelle Prüfstand](../docs/status.md) enthält die tatsächlich ausgeführten
Prüfungen; der [Umfang](abdeckung.md) erklärt die Grenzen.

## Arbeiten an Browsertests

Vor dem Schreiben, Ändern oder Ausführen von Browserfällen diese Anleitung lesen
und anwenden; [Codestil](../docs/entwicklung.md#codestil) und
[Testgrundlagen](../docs/tests.md) gelten ergänzend.

Agenten starten Browserläufe nur mit ausdrücklicher Freigabe für den aktuellen
Auftrag. Der Auftrag „große Testrunde“ umfasst die vollständigen isolierten DE-/EN-
Läufe; dafür nicht erneut fragen. Das Bearbeiten einer Anleitung oder eines Skills
ist keine Testfreigabe.

Fortschritt vorzugsweise über die Runnerkonsole verfolgen. Unter Windows können
gewöhnliche Lesezugriffe wie `Get-Content` auf Worker-Ergebnisdateien deren
abschließendes Verschieben in den gemeinsamen Bericht blockieren. Notwendige
Diagnosezugriffe müssen Lesen, Schreiben und Löschen/Verschieben ausdrücklich
teilen (`FileShare.ReadWrite | FileShare.Delete`) und ihre Handles sofort schließen.
In der Abschlussphase keine Worker-Ergebnisdateien parallel lesen. Ein dadurch
abgebrochener Bericht ist kein erfolgreicher Gesamtlauf, auch wenn alle Worker
grün sind; Metadaten nicht nachträglich als Erfolg umdeuten.

`LoginPage.open()` wartet nach `DOMContentLoaded` auf das sichtbare Vaadin-Formular.
Die vorhandenen Prüfungen von URL, Titel, Eingaben und Überschrift bleiben erhalten.
Das allgemeine `load`-Ereignis ist dafür keine zusätzliche Bereitschaftsgarantie;
ein Seitenwechsel kann bereits die bedienbare Anmeldung zeigen, während dieses
Ereignis noch aussteht. Keine pauschalen Timeout-Erhöhungen oder Wiederholungen
als Ersatz für eine passende UI-Wartebedingung verwenden.
[Playwright: Seitenbereitschaft](https://playwright.dev/java/docs/navigations#when-is-the-page-loaded).

Offene Browserergänzungen stehen zentral im [Testbedarf](../docs/testbedarf.md#browser-tests).
Erledigte Einträge erst nach passender Implementierung und erfolgreicher DE-/EN-Prüfung
entfernen. Nicht erledigte oder wegen einer Entscheidung wartende Aufgaben dort erhalten.

### Review neuer Browserfälle

Im Review muss für jeden neuen Browserfall kurz begründet werden, welche Lücke in
einem Nutzerablauf er schließt und warum die Prüfung einen echten Browser braucht.
Vorhandene Abdeckung prüfen und einen passenden Fall erweitern, wenn er dieselbe
Lücke abdecken kann. Fachregeln und Grenzwerte in JUnit prüfen. Die Wirkung von
Icons, Typografie und Abständen gehört zur
[visuellen Abnahme](../docs/manual-tests/README.md#hum-01). Im Browser prüfen, ob
wichtige Inhalte und Aktionen sichtbar, erreichbar und bedienbar bleiben.

Die Gesamtsuite deckt Desktop-, Tablet- und Smartphone-Breiten ab. Im Review
die gewählten Bildschirmbreiten, Wartezeiten und gespeicherten Belege prüfen.
Eine repräsentative Breite pro Ablauf wählen. Weitere Breiten prüfen, wenn sich
dort Bedienung oder Erreichbarkeit ändern. Auf den erwarteten UI-Zustand warten
und echte Fristen nur abwarten, wenn sie Teil des geprüften Ablaufs sind.
Screenshots und Traces erfolgreicher Fälle nur bei konkretem Nachweisbedarf
behalten. Fehlerbelege für die Diagnose erhalten.

## Starten

Vor jedem Browserlauf den [lokalen Ablageort](#ablageort-lokal-konfigurieren) prüfen.

```powershell
# Einmalig den passenden Chromium bereitstellen:
.\browser-tests\run.ps1 -InstallBrowsers
# Einmalig die separate Browser-Test-CA bewusst im Windows-Benutzerkonto einrichten:
.\browser-tests-zertifikat-einrichten.bat
# Helfer und Reporter ohne App-Container:
.\browser-tests\run.ps1 -ReportingTests
# Gesamtprüfung, einmal bauen und dasselbe Image in beiden Sprachen verwenden:
.\browser-tests\run.ps1 -Suite all -Workers 2 -Language de
.\browser-tests\run.ps1 -Suite all -Workers 2 -Language en -NoBuild
```

| Option | Bedeutung |
| --- | --- |
| `-Suite fast` | 34 ausdrücklich markierte Kernfälle |
| `-Suite optimization-pilot` | Auswahl für gezielte Messungen der Browser-Optimierung |
| `-Suite NAME` | Fachliche Auswahl aus der Tabelle |
| `-Language de/en` | Genau eine über die UI gewählte Sprache |
| `-Workers 1..4` | Getrennte JVM-/Docker-/H2-/Mailpit-Umgebungen; Standard 1, lokal meist 2 |
| `-NoBuild` | Vorhandenes Image verwenden; muss zum Quellstand passen |
| `-Headed` | Browser sichtbar anzeigen |
| `-Coverage` | Optional serverseitigen Java-Code messen; für reine Funktionsabnahme nicht erforderlich |
| `-Report` | Letzten Allure-Bericht lokal öffnen, keine Tests starten |
| `-ReportPath PFAD` | Bestimmten vorhandenen HTML-Bericht öffnen |
| `-RunsDirectory PFAD` | Ablagestamm überschreiben, etwa beim Öffnen eines älteren Berichts mit `-Report`. Für neue Läufe gilt der [konfigurierte Ablageort](#ablageort-lokal-konfigurieren). |
| `-Trace PFAD` | Gespeicherte Playwright-Trace-ZIP öffnen |
| `-FailureProbe` | Absichtlich falscher Titelvergleich mit kompaktem Fehlernachweis. Exitcode 1 erwartet. |
| `-SetupHttps` / `-RemoveHttps` | Bewusste einmalige Test-CA-Einrichtung bzw. ausdrücklicher Rückbau, keine Browserfälle |

Parallele Worker haben ein Gesamtbudget von 90 Minuten einschließlich Aufbau,
Testfällen und Abbau. Die umfangreiche Gesamtauswahl enthält echte Inaktivitäts-
und SMTP-Wartezeiten sowie den Mengenfall mit über 100 Konten. Einzelne
UI-Wartebedingungen behalten ihre eigenen kurzen Grenzen; ein erschöpftes
Prozessbudget ist kein bestandener Lauf.

Standardauswahl ist `all`, `de`, ein Worker. Nach App-, Shared-, Text- oder
Styleänderungen zuerst ohne `-NoBuild` ausführen. Der Starter prüft Java 25 und
baut Shared und Browserquellen gemeinsam über die Root-POM mit
`-pl browser-tests -am`, bevor er Worker verteilt. Die Anwendung wird dabei nicht
auf dem Host gebaut. `-ReportingTests` führt die normalen Helfertests im selben
Reactor aus; der Klassenpfadaufbau für Journeys verwendet `package` und das
Dependency-Ziel mit übersprungenen Tests. Ein separates Shared-Install entfällt.
Keine zwei Starter
gleichzeitig gegen dieselben Ausgabeordner ausführen.
Die Browserfixture lässt native Scrollleisten auch ohne sichtbares Browserfenster
eingeblendet, damit Screenshots die tatsächliche Scrollgestaltung zeigen.

## Suites

| Suite | Inhalt | Fälle |
| --- | --- | ---: |
| `inbox-pagination` | Versandhistorie und Postfach am Smartphone mit zweiter Seite, Größenwechsel, Suche und begrenzter Glockenvorschau | 1 |
| `editor-regression` | Mitteilung, Ticketantwort am Smartphone, Syntaxfarben, Anhänge, Zwischenablage, Tab-Sprache, Editorlayout, Markdown-Werkzeuge, live aktualisierte Uploadgrenzen und Rückkehr aus der Vorschau nach Bereinigung | 16 |
| `optimization-pilot` | Anmeldung, Konfigurations- und Kontoformulare, Reiter, Benachrichtigungen, Kontoaktionen, lange Kontodaten und segmentierte Auswahl | 35 |
| `tab-overflow` | Kontosicherheit, 2FA-Rollen, Anmeldeanbieter und Mailqueue bei 1280/1024/390/320 px: lesbare Beschriftungen, bedienbare Überlaufpfeile und Auswahl | 4 |
| `identity-overflow` | Lange Benutzerangaben in Profilkarte und Benutzermenü sowie in der administrativen Löschbestätigung bei 1280/390 px | 2 |
| `mobile-confirmation-footers` | Formularschutz und gesammelte Abmeldung. Aktionen, Fokus, Abbruch und fortbestehende aktuelle Sitzung prüfen. | 2 |
| `account-action-cards` | Konto deaktivieren/löschen bei 1280/390 px: mobile Ausrichtung, erreichbare Aktionen und abbrechbare Identitätsbestätigung | 2 |
| `configuration-footers` | Erreichbare Konfigurationsaktionen für Admin/Superadmin, beide Anmeldeanbieter, Queue-Assistent und vier 2FA-Rollen bei 1280/390 px mit mobiler Vollbreite | 6 |
| `profile-notification` | Profil speichern, Erfolgsmeldung schließen und geänderte Daten erneut speichern | 1 |
| `notification-variants` | Repräsentative Erfolg-/Fehler-/Warn-/Informationsmeldungen, dauerhafte Anzeige, Schließen per Tastatur sowie Hinweise für Registrierung, Neustart und SMTP-Wartezustand | 7 |
| `duration-custom-field` | 2FA-Inaktivitätsdauer am Smartphone mit Einheitenauswahl, Speichern mit 2FA, Eingabefehler und geschütztem Entwurf beim Neuladen | 1 |
| `avatar-group` | Empfängervorschau und Versandhistorie mit Tastatur, Suche und gelöschtem Empfängerkonto | 2 |
| `queue-cleanup-appearance` | Warnung und Abbruch der manuellen Bereinigung sowie Filter und Aktualisieren im Bereinigungsverlauf am Smartphone | 2 |
| `infrastructure` | Startseite, Bilder, Loginformular, Mailpit-Erreichbarkeit und HTTPS-/HTTP-Grenze | 4 |
| `https-night` | Infrastruktur und gespeicherte Anmeldung über echten Chromium- und Anwendungsneustart | 7 |
| `authentication` | Admin-/Benutzerlogin, Fehler einschließlich Weiterleitungen, Gastzugriff und Logout | 8 |
| `login-attempts` | Drei Fälle für Anmeldegrenze und Rücksetzen, acht Anmeldefälle und drei Fälle zur gespeicherten Anmeldung | 14 |
| `session-limits` | Sitzungslimit, eigene Sitzungsverwaltung einschließlich Serverneustart und Login-/Remember-me-/Rechte-/Sitzungsregressionen | 36 |
| `external-login` | Google/Microsoft mit eigenem OIDC-Anbieter, Admin-Anbietereinrichtung, freiwillige Profilfelder sowie bestehende Registrierungs-/Konto-/Sicherheitsfälle und Formularpanels | 48 |
| `external-login-flow` | Google und Microsoft mit eigenem Anbieter, den jeweiligen Nachweisen, Anbietereinstellungen, Verknüpfungen, Kontaktänderung und Wiederanmeldung | 19 |
| `external-login-settings` | Superadmin-Konfiguration mit 2FA, Neustart und Kontozugriff bei deaktivierten Anbietern | 3 |
| `follow-up-regressions` | Anmeldewege, aktive und gespeicherte Sitzungen, 2FA-Hilfe und Ersatzcodes, Ticketliste und Live-Updates, Benachrichtigungsziele und Anwesenheitsauswahl | 14 |
| `two-factor` | Faktoreinrichtung und Wiederanmeldung, Ersatzcode und geschützte Ausgabe, Richtlinien, echte Neustarts, Tickets und Push | 25 |
| `two-factor-and-tickets` | Vollständige 2FA-, Lifecycle- und Push-Klassen mit Ticketabläufen | 28 |
| `two-factor-confirmation` | Bestätigung mit OTP- und Ersatzcodewechsel, geschützter Faktorwechsel und erreichbare Hilfe | 1 |
| `two-factor-otp` | Sechsstellige Codes mit Fokus, Tastatur und Einfügen. Gültige Eingaben bestätigen automatisch in Einrichtung, Anmeldung, Wechsel und Wiederherstellung. | 1 |
| `two-factor-ticket-filters` | Vorgangsfilter und Ticketsprung sowie kompakte Pagination mit 10, 20 und 50 Einträgen, erhaltenen Details und Antwortentwurf auf Desktop/Smartphone | 2 |
| `two-factor-instructions` | Anleitungsvorschau und aufklappbare Anleitung im Ticketverlauf mit isoliertem Mailversand und Zugriffsgrenzen | 1 |
| `two-factor-ticket-panel` | Ticketstatus und Entwurf beim Ansichtswechsel, Werkzeugaktionen, interner Vermerk und separate Nutzeransicht | 1 |
| `two-factor-ticket-layout` | Ticketliste und Tabs über Desktop, Tablet und Smartphone, URL- und Entwurfserhalt, Fokusansicht und mobile Rückkehr sowie live aktualisierte Zähler | 2 |
| `ticket-browser-details` | Gezielte Ticketprüfungen zu Navigationspunkt und Tooltip, Glockensprung bei aktivem Filter, responsiver Liste und Tabs, Lesezählern sowie Sichtbarkeit interner Vermerke und Bearbeiterdaten | 5 |
| `two-factor-configuration` | Superadmin-Konfiguration mit Rollenwahl, Feldhilfe und Rechteprüfung | 1 |
| `two-factor-push` | Echte einminütige Inaktivitätsfrist, native Benutzereingabe gegenüber Hintergrundabrufen, gesperrte Vorschauupdates nach Ablauf und Live-Ticketpunkt außerhalb des Ticketsystems | 2 |
| `two-factor-setup` | Verpflichtender Einstieg, QR-Code, manueller Schlüssel und bedienbare Codeeingabe | 1 |
| `two-factor-recovery-output` | Ersatzcodes und echter PDF-Download, zusätzlich die erhaltene Ausgabe nach Ablauf der Fünf-Minuten-Frist | 1 |
| `two-factor-lifecycle` | Sprachwechsel während Mailcode/QR/Codeausgabe/Hilfe, Entzug der Superadminrolle bei zwei offenen Konfigurationen sowie Startfreigabe und Neustart mit gespeicherten Entwicklungsausnahmen | 3 |
| `external-login-layout` | Getrennte Anmelde- und Registrierungsbereiche, erreichbare Aktionen, Kontoreiter nach dem Neuladen, Bestätigungsdialoge, Anbieterentwürfe und Feldhilfen | 9 |
| `registration` | Registrierung bis zur ausstehenden Bestätigung auf dem Smartphone, Pflichtfelder und Korrektur fehlerhafter Angaben | 3 |
| `verification` | Echte Aktivierungsmails und Linkzustände, ausstehender Nachweis, Rollen bei der Kontoanlage und Startkonto mit Verifikationspflicht | 8 |
| `email-verification` | `verification` plus Google-/Microsoft-Nachweis, Herkunft und verfügbare Anmeldewege | 12 |
| `verification-process` | Gemeinsame Auswahl für Verifikation, Mailvorlagen, Token-Grenzen und Ablauf | 25 |
| `password-reset` | Echte Resetmail, Passwortwechsel, Fehler, Linkverhalten, Sprache neuer Anfragen und Tastaturbedienung bei schmaler Ansicht | 8 |
| `public-panels` | E-Mail-Änderung und Reaktivierung über mobile Bestätigungsseiten mit echten Testmails | 2 |
| `public-account-flows` | Gemeinsame Auswahl für Registrierung, Passwortreset, öffentliche Bestätigungen und Sprach-/Tastaturbedienung | 18 |
| `account-security` | Passwortvalidierung/-wechsel mit SMTP-Mail und verifizierte E-Mail-Änderung mit beiden Sicherheitsmails | 4 |
| `session-persistence` | Gezielte Neustartabnahme: Sitzungs-/Loginfälle, Wartung und eigene Kontosicherheit | 49 |
| `session-management` | Eigene Sitzungen, Einzel- und Sammelwiderruf, gespeicherte Anmeldung, Neustart, Ablauf und eingeschränkter Login | 7 |
| `session-behavior` | Vollständige Klassen für Anmeldegrenzen, Sitzungen, gespeicherte Anmeldung und gesperrte Maillinks | 25 |
| `sign-in-session-layout` | Anmeldewege in Benutzer- und Sitzungsdaten sowie Zugriff und Abmeldung am Sitzungslimit | 3 |
| `account-settings` | Profil speichern, Sprachwahl, Formularentwürfe, Bildwechsel, Status, Deaktivierung und Löschung mit tatsächlichen Bestätigungen | 13 |
| `account-lifecycle` | Einzelvalidierungen, kanonisierte Dubletten, unverifizierte Anfrage und altes Resetformular | 5 |
| `account-behavior` | Vollständige Kontoklassen für Profil, Sicherheit, Verifikation der E-Mail-Änderung und Kontolebenszyklus | 22 |
| `presentation` | Sprachwechsel, gespeicherte Sprache, schmale Registrierung mit Datumeingabe/Kalenderauswahl, Tastaturlogin und Release-Notizen mit Download | 6 |
| `token-configuration` | Je Tokenfeld einen ungültigen Wert ablehnen, die Mindestdauer speichern und beide Zustände nach Neuladen prüfen | 4 |
| `user-management` | Konten anlegen, suchen und bearbeiten. Filter, Pagination, Löschung und geändertes Passwort mit echten UI-Aktionen prüfen. | 17 |
| `user-administration` | Vollständige Klassen für Benutzerrechte, Verwaltung, Filter und Anwesenheitsstatus | 27 |
| `metric-cards` | Kontenzahl und Postfach-Kennzahlen folgen Änderungen, Filtern und Sprache | 2 |
| `confirmation-dialog` | Sammellesebestätigung in Postfach und Glocke. Abbruchwege, Fokus und bestätigte Lesemarkierung am Smartphone prüfen. | 1 |
| `native-confirmations` | Benachrichtigungen, Sitzungen, Profilbild, Formularschutz, Benutzerlöschung, Mailwarteschlange und Wiederherstellungsanleitung | 8 |
| `avatars` | Profilbildmodi und Bildfehler, Header/Sidebar/Menü, Benutzertabelle und Bestätigung, Status-/Namenswechsel, Ticketidentitäten und 2FA-Header auf Desktop/Smartphone | 7 |
| `form-layouts` | Erreichbare Eingaben, Feldhilfen und Aktionen auf Desktop und Smartphone in Konfiguration, Mailtest, Benachrichtigungen, Kontodialogen und öffentlichen Formularen | 12 |
| `native-cards` | Erreichbarkeit der Konto- und Verwaltungskarten auf Desktop und Smartphone, Mailqueue-Assistent und Ticketablauf mit Direktlink | 2 |
| `account-forms` | Registrierung und Benutzeranlage/-bearbeitung, Speichern und Korrektur von Eingabefehlern | 6 |
| `profile-form` | Persönliche Daten speichern und korrigieren, erreichbare Felder bei breiter und schmaler Ansicht, Formularschutz und Sprachwahl | 4 |
| `user-filters` | Kombinierte Filter, Entwürfe und Reset, Datums- und Zeitauswahl sowie Sprachwechsel | 6 |
| `aura-fields` | Kalender und erneut geöffnete Zeitauswahl am Smartphone | 1 |
| `user-access` | Sperren/Freigeben, Rollenvergabe/-entzug mit und ohne bestehende Sitzung, Superadmin-/Gastzugriff, unverifizierte Konten, zwei offene Formulare und Selbstschutz | 8 |
| `session-security` | Alte Aktionen nach Rollenentzug, Sperre und Löschung. Gespeicherte Anmeldung respektiert Sperre und Löschung. | 3 |
| `blocked-links` | Alte Verifikations-/Resetbuttons nach Adminänderung; neutrale Anfrage gesperrter Adresse | 5 |
| `security-journeys` | Rollenentzug, Sperre, Löschung und echte Maillinks mit diesen Kontozuständen | 8 |
| `remember-me` | Echter Chromium-Neustart mit und ohne Remember-me. Zwei Konten prüfen unabhängig voneinander denselben Anwendungsneustart. | 3 |
| `user-status` | Manuelle Wahl, Live-Anzeige in zweitem Tab, Abwesenheit/Rückkehr | 2 |
| `configuration` | Konfiguration speichern, validieren und wiederherstellen. Feldhilfen, Formularschutz, Offline-Zustand und Rollen prüfen. | 14 |
| `configuration-follow-up` | Feldhilfen, Zeitfelder und Entwurfschutz in Konfiguration, Sitzungsfristen und SMTP-Wechsel | 7 |
| `configuration-field-help` | Feldhilfen in Konfiguration, Anmeldeanbietern und 2FA-Regeln | 5 |
| `operations` | Persistenz ohne Bootstrap, zwei eigene SMTP-Ziele und echte begrenzte Transportfehler mit einem kurzen Testintervall | 3 |
| `operations-and-maintenance` | Infrastruktur, Neustart und SMTP sowie Wartungsmodus mit allen Rollen | 16 |
| `mail-queue-resolution` | Echte SMTP-Ablehnung und Antwortabbruch, Mindestfrist, wartende Übernahme ohne zweiten Klick, Rechteentzug, Queue-Reiter und Bereinigungsverlauf | 9 |
| `mail-and-configuration` | Vollständige Klassen für Konfiguration, Mailtest und Bearbeitung ungeklärter Mailaufträge | 25 |
| `queue-full-run` | Echter laufender SMTP-Versand, Vormerkung und Abschluss ohne zweiten Klick. Stapelgrenzen prüft der Persistenztest. | 1 |
| `background-variants` | Gemeinsamer Hintergrund in Besucherbereich, Portal und Administration auf Desktop und Smartphone. Parallaxe und reduzierte Bewegung bei der Anmeldung sowie der echte Link zur Registrierung | 3 |
| `admin-mail` | Formularfehler und echte mehrzeilige Unicode-SMTP-Mail, Feldhilfen und Sprachwechsel ohne Versand | 2 |
| `token-expiry` | Echte Mindestdauer ab E-Mail-Eingang, erneuter Verifikationsversand, abgelaufener Link im offenen Resetformular und korrigierbare Anfragefehler | 3 |
| `remaining-configuration` | Konfiguration, Adminmail und Tokenablauf gemeinsam | 19 |
| `remaining-coverage` | Remember-me/Status sowie weitere Konfiguration/Mailabläufe gemeinsam | 24 |
| `login-layout` | Anmeldung bei vier Fenstergrößen, Maus- und Tastaturbedienung, Anmeldefehler, erfolgreiche Wiederholung und Link zur Registrierung | 5 |
| `responsive-foundation` | Gemeinsame Auswahl der vollständigen Klassen für Hintergrund, responsiven Login und native Karten | 9 |
| `switch-style` | Gezielte Prüfung nativer Schalter bei Login, Konfiguration, Anbietern, 2FA, Benutzerformular, Ersatzcodes, Ticketbeobachtung und Empfängerauswahl | 11 |
| `login-checks` | Loginlayout, bestehende Anmeldung/Zugriff, Präsentation/Tastatur und Remember-me gemeinsam | 21 |
| `segmented-selection` | Profilbild, Inbox/Glockenvorschau und Benutzer-/Ticketfilter: native Tabs, Tastatur und Auswahl bei 1280/320 px | 2 |
| `component-follow-up` | Gezielte Prüfungen für Zeitfelder, Kontoaktionen und -typen, Verifikation und Reaktivierung, Mitteilungen, Benutzerfilter sowie kopierbare E-Mail-Aktionslinks | 27 |
| `cosmos-design` | Erreichbare Kontoformulare und Navigation auf Smartphone, Tablet und Desktop, mobiler Mailablauf, Copyright und Seitenrahmen mit Feldhilfe und Benutzerfilter | 11 |
| `portal-view-layout` | Gemeinsame Auswahl der Klassen für Seitenrahmen und externe Anmeldeansichten | 20 |
| `fast` | Explizit markierte Kernfälle, Auswahl und Grenzen siehe unten | 32 |
| `maintenance` | Wartung, Rollenmatrix, erhaltene Sitzungen, alte Formulare, echte Mailtokens und Remember-me-Neustart | 9 |
| `notifications` | Versand, persönliches Postfach, Glockenvorschau, Lesestatus, Löschaktionen und Versandarchiv | 20 |
| `notification-interaction` | Vollständige Klassen für Postfach, Versand, Anhänge und Vorschau der Empfänger | 22 |
| `form-details` | Scrollen, Rollenauswahl, feste Tagesfelder, mobile Navigation und Formularschutz bei Fokus, Schließen und Neuladen | 8 |
| `cosmos-components` | Rollensuche, native Scrollbereiche, Zeitfelder, Konfigurationsschalter, Navigation, Feldhilfe und Kontomenü | 10 |
| `component-interaction` | Gemeinsame Auswahl der Komponentenbedienung und 2FA-Inaktivitätsdauer | 11 |
| `breadcrumbs` | Native Elternpfade, Sprachwechsel, Überlauf und Profilentwurfsschutz. Bestätigungs- und Sicherheitswege bleiben ohne klickbare Elternlinks. | 2 |
| `duration-field` | Ganzzahlige und präzise Zeitfelder erhöhen, leeren und neu befüllen | 1 |
| `cosmos-scrollbars` | Native Scrollbereiche per Maus und Tastatur bedienen und den Systemkontrast verwenden | 1 |
| `all` | Alle Browserfälle einschließlich der Fast-Fälle | alle |

IDs, Schritte und erwartetes Ergebnis stehen pro Fall in `@DisplayName` und
`@Description`; diese Angaben übernimmt der Bericht. AVATAR-01 enthält zwei
Fenstergrößen, AVATAR-02 prüft beschädigten Upload und anschließende Korrektur.
Sitzungsfälle führen echte Browser-/Serverneustarts mit erhaltenem Testprofil aus.
Tokenablauffälle warten die tatsächliche Mindestdauer ab.

Die externen Anmeldefälle starten je betroffenem Worker einen eigenen OIDC-Testanbieter.
Er liefert signierte Antworten und prüft den Codeaustausch mit PKCE. Google-/Microsoft-
Clientzugänge sind dafür nicht erforderlich. Die Endpunkte bleiben auf diesen Worker
begrenzt. Die Tests kontaktieren keine echten Anbieterkonten. Die zusätzliche Abnahme
mit echten eigenen Clients steht unter [HUM-08](../docs/manual-tests/README.md#hum-08).

Die isolierte Umgebung erhält eigene, voneinander getrennte zufällige Schlüssel
für 2FA und Anbieter-Secrets. Beide bleiben beim gezielten Neustart desselben Workers
erhalten. Entwicklungs-Ausnahmen
sind standardmäßig aus, unabhängig von geerbten Startvariablen. Ausschließlich MFA-16
startet seine eigene Testanwendung bewusst mit der Startfreigabe neu, prüft beide
getrennten Schalter und nimmt die Freigabe im `finally` wieder zurück. Dabei bleiben
Testschlüssel und H2 erhalten, damit auch gespeicherte Ausnahmen nach dem Neustart
nachweislich unwirksam sind. Der Test-Authenticator durchläuft den regulären Einrichtungspfad und liest
seinen Schlüssel über den kontogebundenen geschützten Endpunkt. Er verwendet echte
TOTP und einmalige Ersatzcodes. Keine Datenbankmanipulation und keine Injektion eines
angeblichen MFA-Status. Echte Appbedienung, Druck und Verständlichkeit werden zusätzlich
unter [HUM-09](../docs/manual-tests/README.md#hum-09) gemeinsam abgenommen.

## Schnellprüfung

`fast` verwendet dieselben Implementierungen wie `all`, ausgewählt durch
`@Tag("fast")`. Es erkennt keine geänderten Dateien automatisch.

| Bestehende Fälle im Schnelllauf | Warum enthalten |
| --- | --- |
| INFRA-01/02 | Start, Ressourcen und echtes Loginformular |
| AUTH-01A–D, AUTH-02A, SEC-01A | Anmeldung, Fehler, Gast-/Benutzerrechte und Logout |
| REG-02A/B | Pflichtfelder, E-Mail und Passwortbestätigung |
| VER-01A, RESET-01A | Echte SMTP-Mail, Aktivierung und Passwortreset bis zur Anmeldung |
| LANG-01C, UI-01B, UI-02A | Sprache, Kalenderbedienung und Tastaturlogin |
| COSMOS-01A–E, COSMOS-04, COSMOS-05A–C | Kontoansichten und Home/Admin bei schmalen und breiten Fenstern, Theme und Navigation |
| USER-06B/C, USER-12A/B | Bearbeiten, sicheres Löschen/Abbrechen und Passwortvalidierung beim richtigen Ereignis |
| USER-11A/B | Filterentwürfe, Anwenden, Badges, Datumabhängigkeit und Zeitoverlay |
| CONFIG-05A/B/E | SideNav, Feldinfo und Speichern per Enter |
| MAIL-01 | Formularfehler und tatsächlich empfangene Unicode-Testmail |

Nicht enthalten sind die vollständige Rechte-/Sitzungsmatrix, Tokenwartezeiten,
Chromium-Neustarts, alle Konfigurationsvarianten und die große Pagination-Anlage.
Nach Sicherheits- oder Kontovertragsänderungen die passende Suite bzw. `all` nutzen.

## Parallelisierung

`-Workers 2` führt bis zu zwei Worker gleichzeitig aus; erlaubt sind 1–4.
Es starten höchstens so viele Worker wie ausgewählte Testklassen. Ganze Klassen
werden verteilt, jeder Worker besitzt eine eigene JVM, Anwendung, H2-Datenbank,
Mailpit-Instanz und Ports. Innerhalb eines Workers läuft JUnit sequenziell;
Threadparallelität mit gemeinsamem Fixture nicht als Ersatz aktivieren.

Die Suite `operations` verwendet zusätzlich ein zweites eigenes Mailpit ohne
Hostports. Sie prüft den Wechsel der SMTP-Konfiguration ohne Neustart sowie echte
Verbindungsfehler über einen geschlossenen Port des eigenen Mailpit mit Retry
und terminalem Ende. Anwendungsneustarts verwenden
dieselbe eigene Datenbank und deaktivieren Bootstrap ausdrücklich.

`mail-queue-resolution` verwendet einen eigenen kurzlebigen SMTP-Testdienst, der
nach DATA ohne finale Antwort schließt. So entsteht ein tatsächlich ungeklärter
Ausgang. Ein getrennter Fall erzeugt über die offizielle
[Mailpit-Chaos-API](https://mailpit.axllent.org/docs/integration/chaos/) eine klare
451-Ablehnung. Ohne ausdrückliche Fehlerkonfiguration bleiben alle Wahrscheinlichkeiten
null; der Test setzt sie im `finally` zurück. Die Anwendung wird ausschließlich über
die UI bedient, ohne Queuezeilen zu injizieren. Die Mindestalter-/Intervallgrenzen und
die Minutenfrist vor einer neuen Verifikationsanforderung werden tatsächlich abgewartet.

Der Elternrunner kompiliert Shared-/Browserquellen und baut das Anwendungsimage
einmal vor der Verteilung. Alle Worker verwenden dieselbe unveränderliche Image-ID.
Die Verteilungsgewichte berücksichtigen auch die echten Frist- und Neustartfälle
der 2FA-Klassen; sie dienen der Lastverteilung und sind keine Laufzeitgarantie.
Das Build-Verbot während eines Laufs verbietet keine parallelen Worker, sondern
verhindert wechselnde oder entfernte Images bei laufenden Tests und Neustartfällen.
Die vollständige Runde läuft üblicherweise zuerst auf DE, anschließend EN mit
`-NoBuild`; beide Sprachläufe können jeweils die Worker-Parallelisierung nutzen.

Bei `-Coverage` stammen App-Klassen und das eingebettete Shared-JAR aus dem
tatsächlich gestarteten Container. Das Image enthält zusätzlich
`/app/coverage-sources.jar` mit den beim Imagebuild verwendeten
Java-Quellen beider Module; sie werden zusammen mit dem App-JAR aus demselben
Container übernommen. Der Bericht verwendet ausschließlich diese Klassen und
Quellen, keine lokalen `target/`- oder `src/`-Bestände. Alle Worker müssen dieselbe
Image-ID nachweisen; der Elternrunner übernimmt deren Messdaten und die Archive
des ersten Workers. Fehlende Shared-Klassen/-Quellen, fehlende Archive und bereits
vorhandene Extraktionsverzeichnisse führen zum Fehler statt zu Teilberichten oder
zur Wiederverwendung alter Messstände. Die optionale Browsermessung ersetzt keine
JUnit-Coverage und startet durch sich selbst keine Journeys.

## Laufzeit und Speicher bei Vollrunden

Bei jeder vollständigen Runde mit `-Suite all` Laufzeit und Speicherverbrauch je
Sprache mit der letzten vergleichbaren Vollrunde abgleichen. Rechner, Workerzahl
und Laufoptionen berücksichtigen. Die Dauer einschließlich Aufbau und Abbau
erfassen und den einmaligen Image-Bau separat ausweisen. Die Größe der fertigen
Laufordner und die höchste zusätzliche Belegung während des Laufs getrennt
angeben, damit temporäre Daten im Vergleich sichtbar bleiben.

Fehlen vergleichbare Messwerte, die aktuellen Werte als Ausgangspunkt festhalten.
Zusätzlicher Aufwand soll zur erweiterten fachlichen Abdeckung passen. Wachsen
Laufzeit oder Speicherverbrauch stärker, als es die neuen Prüfziele erklären,
die Ursache im Abschlussreview gezielt untersuchen. Messwerte und wesentliche
Abweichungen knapp im [aktuellen Prüfstand](../docs/status.md) festhalten.

## Isolation

Der Runner verwendet `compose.browser-tests.yaml` mit eindeutigem Projektnamen
und eigenen wegwerfbaren Volumes. Standardports sind 18081 für den HTTPS-Proxy,
18082 für HTTP-Weiterleitung und 18026 für Mailpit; Worker reservieren drei eigene
freie Ports. Die manuellen Zugänge 8443/18443/18080/18025 bleiben unberührt.
H2-Webkonsole und externe SMTP-Zustellung sind aus.

Der lokale HTTPS-Runner benötigt derzeit Windows. Die separate Browser-Test-CA wird
einmalig mit `browser-tests-zertifikat-einrichten.bat` im Projektroot eingerichtet.
Nur dieser bewusst gestartete Vorgang darf einen Windows-Bestätigungsdialog öffnen
(Zeitgrenze 120 Sekunden). Er verwendet ausschließlich `CurrentUser/Root` und ist
von der CA des IDE-/manuellen Zugangs getrennt. Eine vorhandene gültige Einrichtung
wird wiederverwendet. Das Vertrauen bleibt bis zum ausdrücklichen Rückbau bestehen.

Normale Läufe lesen den Zertifikatsspeicher ausschließlich. Fehlende, nicht vertraute,
beschädigte oder binnen eines Tages ablaufende CA-Einrichtung führt vor App-/Dockerstart
zum Fehler; nachts erfolgt kein Import und keine automatische Reparatur. Jeder Worker
erhält einen eigenen Schlüssel und ein für einen Tag gültiges Serverzertifikat für
`127.0.0.1`. Kette, Gültigkeit und Hostname werden vollständig geprüft, auch in eigenen
persistenten Chromium-Profilen. Es gibt keine TLS-Fehlerausnahme.

CA-Schlüssel und zufälliges Keystorepasswort liegen unter
`data/https/browser-tests-ca/`, außerhalb von Git und mit Dateirechten ausschließlich
für den aktuellen Benutzer. Die CA ist drei Jahre gültig; sie darf ausschließlich
für lokale Tests verwendet werden. Nur das Worker-Verzeichnis mit dessen eigenem
Serverzertifikat/-schlüssel und öffentlicher CA wird schreibgeschützt in seinen
Proxy eingebunden. Der CA-Schlüssel gelangt in keinen Container. Nach regulärem Ende,
Fehler oder vom Elternrunner erkanntem hartem Workerabbruch werden eigene
Worker-Schlüssel sowie Compose-Ressourcen entfernt; das Windows-Vertrauen bleibt gleich.

`browser-tests-zertifikat-entfernen.bat` entfernt ausdrücklich nur den eigenen,
durch Zertifikat und Besitzmarker nachgewiesenen Trust samt CA-Schlüsseldateien.
Ein Windows-Entfernungsdialog ist hierbei möglich. Einrichtung/Rückbau sind während
laufender Tests gesperrt. Für Erneuerung vor dem Ablauf bewusst entfernen und neu
einrichten; keinen privaten CA-Schlüssel teilen oder die Dateien vor dem Rückbau löschen.
Nach hartem Rechnerabbruch die eigene Umgebung anhand von `metadata.json` prüfen und
deren Compose-Ressourcen und Worker-Schlüssel gezielt abbauen. Keine fremden
Zertifikate oder systemweiten Stores bereinigen.

Die [Parallelisierungsregeln](#parallelisierung) gelten auch bei Neustartfällen:
Die verwendete Image-Referenz muss bis zum Abbau verfügbar bleiben. Ein noch
laufender Container allein genügt dafür nicht. Tests verwenden frische Browserkontexte,
erfundene Konten und echte UI-Aktionen. Kontoanlage/Änderungen niemals durch SQL oder Serviceaufrufe ersetzen.
Mailjourneys lösen ihre Nachrichten über diese UI aus, nicht über Mailgenerierungs-APIs.
`MailpitInbox` liest nur eigene Empfänger mit lokalisiertem Betreff; Mail-Links
müssen auf die genaue lokale Runner-Adresse zeigen. Konfigurationsfälle stellen
ihre Ausgangswerte wieder her. Das normale Fixture meldet sich über die UI ab,
damit sein Sitzungsplatz frei wird; Neustartfälle verwalten ihr Profil selbst.

Nach Abschluss oder Testfehler baut der Runner nur seine Container/Volumes ab.
Bei hartem Systemabbruch das konkrete eigene Projekt aus `metadata.json` prüfen;
keine globale Docker-Bereinigung ausführen.

Der explizite TLS-Negativtest startet nur eigene native Caddy-/Chromium-Prozesse,
keine Anwendung und keinen Trustimport. Er benötigt die eingerichtete Test-CA und
einen vorhandenen Caddy. Beispiel aus dem Projektroot:

```powershell
.\mvnw.cmd -pl browser-tests -am test '-Dtest=BrowserTlsVerificationTest' `
  '-Dsurefire.failIfNoSpecifiedTests=false' `
  '-Dbrowser.tests.excludedGroups=none' '-Dbrowser.tests.tlsProbe=true' `
  '-Dbrowser.tests.caddyExecutable=C:/Dev/Tools/caddy.exe'
```

Geprüft werden die Annahme der eigenen CA sowie die Ablehnung eines falschen
Hostnamens und einer frischen unvertrauten CA. Ohne ausdrückliche Aktivierung
gehört dieser Prozess-/Browsertest weder zu `-ReportingTests` noch zur Suite `all`.

## Aufbau und Pflege

| Bereich unter `browser-tests/src/test/java/de/derpeterson/browsertests/` | Aufgabe |
| --- | --- |
| `suites/` | Unabhängige fachliche Fälle |
| `pages/` | Wiederkehrende echte UI-Aktionen, Vaadin-Wartebedingungen |
| `mail/` | Eigene SMTP-Mails und lokale Links |
| `i18n/UiTexts` | Gemeinsame MessageTexts-Getter mit fester Locale |
| `BrowserFixture`, `BrowserActor` | Kontexte, Akteure, Belege |
| `BrowserSuites`, `BrowserExecutionPlan` | Auswahl und eindeutige Klassenverteilung |
| `BrowserTestRunner`, `BrowserParallelWorkers` | Docker, Prozesse, Abbau, Berichte |
| `BrowserCoverage`, `MarkdownSummary` | Optionale Messung und Berichtsauswertung |

Neue Journeys in die fachliche Suite einordnen, technische Konkurrenz-/Rollback-
und Grenzregeln in Anwendungs-JUnit prüfen. Wartende Assertions statt beliebiger
Schlafzeiten nutzen. Keine automatischen Wiederholungen oder abgeschwächten
Erwartungen, um Fehler zu verdecken. Fehlende oder übersprungene Fälle und
fehlgeschlagener Abbau sind kein grüner Gesamtlauf.

Übersetzungen kommen aus dem einzigen Shared-Katalog und den originalen
Properties; feste Labels über UiTexts beziehen. Keine gleichzeitige Akzeptanz
beider Sprachen. Nach Login normalerweise die Laufsprache wählen; ein Test der
gespeicherten Präferenz setzt sie bewusst nicht erneut. Routen und Konstanten
ebenfalls aus Shared beziehen: `AppRouteConstants`/`AppConstants` für vorhandene
Routen-/Titel-/Avatarverträge, `BrowserRoutes` für lokale Pfade statt Security-Wildcards.
Fehlende Übersetzungsschlüssel müssen fehlschlagen. Erfundenes Testmaterial von
übersetzten UI-Texten unterscheiden. In IntelliJ ausschließlich die Root-POM
verknüpfen; Shared und Browsermodul werden daraus gemeinsam importiert. Keine
zweiten Shared-Source-Roots anlegen.

Jeden Fall unabhängig mit ID, Bereich, Schritten und Erwartung beschreiben. Browser-
fälle und Berichte hängen nicht vom manuellen Katalog ab; `fast` bleibt eine Auswahl
derselben Implementierungen aus `all`. Bei neuen Fast-Tags die Fallliste oben pflegen.

## Berichte und Fehlerhilfe

### Ablageort lokal konfigurieren

`browser-tests/local.properties.example` nach `browser-tests/local.properties`
kopieren und unter `runs.directory` den gewünschten Ablageort eintragen. Das
gewählte Laufwerk ergibt sich aus diesem Wert. Beispiel:

```properties
runs.directory=D:/VaadinSpringApp/browser-runs
```

Die lokale Datei ist ignoriert. UTF-8 verwenden, Windows-Pfade mit `/` schreiben;
Leerzeichen benötigen in dieser Datei keine Anführungszeichen. Relative Pfade
werden gegen `browser-tests/` aufgelöst.

**Ein gesetztes `runs.directory` ist für den Lauf verbindlich.** Das gilt für
Vollrunden, gezielte Suiten und Nachtests. Vor dem Start den Eintrag lesen und
prüfen, dass der Runner diesen Pfad tatsächlich verwendet. Abweichende Overrides
über `-RunsDirectory`, die Java-Systemeigenschaft `browser.tests.runsDirectory`
oder die Umgebungsvariable `BROWSER_TEST_RUNS_DIRECTORY` vor dem Lauf ausschließen.
Bei fehlendem, leerem oder nicht nutzbarem Eintrag den Ablageort vor dem Start
klären. Soll ein anderes Laufwerk verwendet werden, den Pfad bewusst in der
lokalen Properties-Datei anpassen.

Technisch wertet der Runner zuerst `-RunsDirectory` beziehungsweise die
Java-Systemeigenschaft aus, danach die Umgebungsvariable und dann die lokale Datei.
Ohne Konfiguration ist `browser-tests/runs/` der technische Standard. Eine
vorhandene Datei ohne `runs.directory`, ein leerer Wert oder ein nicht
beschreibbarer Pfad führt bei der Auswertung zum Fehler.

Der Zielstamm muss erreichbar sein und für Docker Desktop als Bind-Mount nutzbar
sein. Der Runner prüft die Schreibbarkeit vor dem Dockerstart; Docker meldet
zusätzliche Freigabe-/Mountfehler beim Aufbau der eigenen Umgebung. Koordinator
und Worker verwenden denselben Stamm und getrennte Unterordner. Worker dürfen
auch über Junctions/Symlinks nicht außerhalb dieses Stamms schreiben. Die gewählte
Ablage steht in den Laufmetadaten unter `runsRoot`.

Neue Berichte, Screenshots, Traces, Allure-Daten, workerbezogenes TLS-Testmaterial, aus Container-
Tests eingesammelte Daten und optionale Browser-Coverage liegen dort. Maven-
`target/`, Maven-/Playwright-Caches und der Docker-VM-Speicher werden damit **nicht**
verschoben. Auch die bereits bewusst eingerichtete zentrale Test-CA bleibt
an ihrem bisherigen, im Abschnitt Isolation dokumentierten Ort. Kurzlebige
Java-/Browser-Werkzeugdateien im System-Tempordner bleiben ebenfalls dort;
die Konfiguration verlagert die dauerhaften Laufbelege. Der neue Stamm benötigt ausreichenden Platz und passende Zugriffsrechte;
Belege können Testdaten und Sitzungstoken enthalten.

`-Report` liest `latest.txt` am aktuell konfigurierten Stamm. Vorhandene Läufe am
alten Ort werden weder verschoben noch gelöscht und bleiben explizit aufrufbar:

```powershell
.\browser-tests\run.ps1 -ReportPath 'C:\alter Projektpfad\browser-tests\runs\LAUF\html'
.\browser-tests\run.ps1 -Trace 'D:\VaadinSpringApp\browser-runs\LAUF\allure-results\TRACE.zip'
```

Neue `html/open-report.bat` verwenden den absoluten Projektstarter und den eigenen
Berichtsordner. Sie funktionieren auch außerhalb des Projekts; das ursprüngliche
Projekt mit seinen Testwerkzeugen muss weiterhin vorhanden sein. Wird das Projekt
verschoben, den Bericht über `-ReportPath` aus dem neuen Projekt öffnen.
Die Dokumentationslinks in neuen `report.md` verweisen als lokale Datei-URLs
auf Anleitung und Abdeckung im ursprünglichen Projekt. Leerzeichen und Umlaute
werden URL-kodiert; Belege und HTML-Einstieg bleiben relativ zum Laufordner.

### Inhalt und Diagnose

Der konfigurierte Stamm enthält pro Lauf `report.md`, `metadata.json`, `runner.log`, Allure-Daten,
Screenshots/Traces und `html/`. Metadaten halten Sprache, Quellstand, Image-ID und
Aufbau/Abbau fest. Bei Fehlern die erste konkrete Ursache und den Trace ansehen.

Für Fälle mit `compact-browser-evidence` verwirft die BrowserFixture den Trace des
Hauptkontexts nach einem erfolgreichen Test. Bei einem Fehler im Testkörper
hängt sie vor dem Aufräumen Screenshot und Trace an. Zusätzliche Browserkontexte
aus `BrowserActor` behalten ihre bisherige Diagnose.
`html/open-report.bat` oder `-Report` verwenden; `index.html` benötigt einen lokalen
HTTP-Server. Chromium fehlt: `-InstallBrowsers`. Port-/Dockerfehler: eigene
Metadaten und verfügbare Ports prüfen. Falsches JDK nicht durch Downgrade umgehen.

Runs sind ignorierte lokale Diagnosedaten. Sie können Testeingaben und
Sitzungstoken enthalten und müssen nicht dauerhaft archiviert werden. Nicht mehr
benötigte ganze Runs dürfen auf entsprechenden Benutzerauftrag nach bewusster
Auswahl gelöscht werden; keine automatische Löschroutine. Der dauerhafte Prüfstand
steht knapp in [docs/status.md](../docs/status.md), ohne eine Liste alter Run-Ordner.

Die Suite `background-variants` prüft den einzigen Anwendungshintergrund
(`cosmos-background.css`); eine Variantenumschaltung gibt es nicht mehr.
