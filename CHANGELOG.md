# Änderungen / Changelog

## [Unreleased]

### DE

Die aufklappbare Upload-Liste zeigt pro Datei die Größe, den Fortschritt
oder den Wartestatus. Übertragungsfehler sind direkt an der Datei markiert.
Bleibt das Anhangspanel geschlossen, führt die Fehlermeldung über „Anhänge öffnen“
direkt zur fehlgeschlagenen Datei. Uploads behalten den gewählten Aufklappzustand
des Panels und der gespeicherten Anhänge bei.
Beim Überschreiten eines Größen- oder Mengenlimits nennt eine Fehlermeldung
die konfigurierte Grenze.

Anhänge lassen sich über „Als Link einfügen“ im Drei-Punkte-Menü verlinken.
Bilder lassen sich zusätzlich direkt in den Text einfügen.

Eingabefelder zeigen den Fokus direkt auf ihrer Feldkante. Beim Tabben
werden vollständig sichtbare Angaben im Profil, im Benutzermenü und in
Löschdialogen übersprungen. Abgeschnittene Angaben lassen sich per Tooltip
lesen. In der Glockenvorschau und im Postfach öffnet der Nachrichtentitel
die Mitteilung per Tastatur.

##### Weitere Verbesserungen

- Die Werkzeugleiste bündelt seltener benötigte Aktionen unter „Weitere
  Formatierungen“. Beim Wechsel zwischen „Formatiert“ und „Markdown“ bleibt
  die Leiste gleich groß. Im Vollbild behält die Schreibfläche ihre Höhe.
- Die Größe von Bildern im Text lässt sich auf 1 bis 100 Prozent einstellen,
  mit einer Nachkommastelle. Codeblöcke in der Vorschau und in gesendeten
  Nachrichten zeigen farbige Syntax.
- Anhänge im Ticketverlauf erscheinen in einer kompakten Liste. Bilder und
  Dateien lassen sich öffnen und von dort herunterladen. „Info“ zeigt den
  vollständigen Dateinamen, die Größe, den Uploadzeitpunkt und eine vorhandene Beschreibung.
- Offene Entwürfe teilen sich das Upload-Budget eines Kontos über alle Tabs.
  Nach dem Neuladen im selben Tab lässt sich der Entwurf in derselben Anmeldung
  fortsetzen. Bei ausgeschöpftem Budget lässt sich eine Freigabe beantragen.
- Die Administration kann Entwurfsspeicher per Ticket freigeben und Bereinigungsläufe für ausgewählte Konten im Upload-Assistenten starten und nachvollziehen. <!-- audience: admin -->

### EN

The collapsible upload list shows each file's size and its progress or queued
status. Transfer failures are marked on the affected file. If the attachment panel
is closed, the error message offers “Open attachments” to jump to the failed upload.
Uploads preserve the expanded or collapsed state of the panel and the saved attachments.
If an attachment exceeds a size or count limit, an error message shows the configured limit.

Use “Insert as link” in the three-dot menu to link to an attachment. Images can
also be inserted directly into the message.

Input fields show focus directly on their border. Tab navigation skips fully
visible details in the profile, the user menu, and delete dialogs. Tooltips
provide the full text when details are truncated. In the bell preview and
inbox, the message title opens the notification by keyboard.

##### Further improvements

- The toolbar groups less frequently used actions under “More formatting”.
  It keeps the same size when switching between formatted and Markdown modes.
  The writing area keeps its height in full-screen mode.
- Inline images can be resized from 1 to 100 percent in steps of 0.1 percentage
  points. Code blocks use syntax highlighting in previews and sent messages.
- Attachments appear in a compact list in the ticket conversation. Images and
  files can be opened and downloaded from the viewer. “Info” shows the full
  filename, size, upload time, and any description.
- Open drafts share the account's upload budget across tabs. Reloading the same
  tab lets you resume your draft while signed in. You can request a cleanup when
  the budget is full.
- Administrators can free draft storage from a ticket and use the upload assistant to run and review cleanups for selected accounts. <!-- audience: admin -->

## [0.4.0] - 2026-11-24

### DE

#### Nachrichten formatieren

Für Wiederherstellungsanfragen gibt es jetzt einen Editor mit zwei Schreibansichten.

##### Weitere Verbesserungen

- Im Profilmenü und in der Profilkarte der Seitennavigation bleiben lange Namen
  und E-Mail-Adressen vollständig lesbar. Bei wenig Platz erscheinen die Angaben
  unter dem Profilbild.
- In der Benutzerverwaltung lässt sich der genaue Zeitpunkt der letzten Aktivität per Klick oder Tipp anzeigen. <!-- audience: admin -->
- Mailtest und Dashboard zeigen den Status der SMTP-Prüfung direkt an. <!-- audience: admin -->
- Beim Wechsel zwischen der formatierten Ansicht und Markdown bleibt der
  Entwurf für eine Anfrage oder Ticketantwort erhalten. Die Feldhilfe erklärt
  Formatierungen, Tabellen, Links und Tastenkürzel.
- Beim Verfassen einer Mitteilung öffnet sich die geprüfte Vorschau über die volle Breite. <!-- audience: admin -->
  Der Entwurf lässt sich formatiert oder als Markdown bearbeiten.
  Empfänger können direkt in der Vorschau geprüft werden. Über „Zurück“
  bleibt der Entwurf erhalten.

#### Technische Änderungen

- Das Backend verwaltet allgemeine Supporttickets zusätzlich zu
  Wiederherstellungsanfragen. Pro Konto können mehrere allgemeine Tickets
  gleichzeitig offen sein. Der Ticketdienst prüft Eigentümer- und
  Administrationsrechte sowie die Ticketversion bei Änderungen.
- Automatisierte Editor-Prüfungen decken den Wechsel zwischen Markdown und
  formatierter Ansicht, Vollbild und den Versand ab. SonarQube analysiert
  neben Java auch das eigene JavaScript und Cosmos-CSS.

### EN

#### Format your messages

Recovery requests now have an editor with two writing modes.

##### Further improvements

- Long names and email addresses remain fully readable in the profile menu and
  the sidebar profile card. When space is limited, the details appear below the
  profile picture.
- In user management, clicking or tapping the last activity shows its exact date and time. <!-- audience: admin -->
- Mail Test and the dashboard show the SMTP check status directly. <!-- audience: admin -->
- Switching between formatted view and Markdown preserves your request or
  reply draft. Field help explains formatting, tables, links, and keyboard
  shortcuts.
- When composing an announcement, the reviewed preview opens at full width. <!-- audience: admin -->
  You can edit the draft in formatted view or Markdown, review recipients
  directly in the preview, and select “Back” to return to the existing draft.

#### Technical changes

- The backend supports general support tickets alongside recovery requests.
  Each account can have multiple general tickets open at the same time.
  The ticket service checks owner and administrator permissions and verifies
  the ticket version before applying changes.
- Automated editor checks cover switching between Markdown and formatted view,
  full-screen editing, and delivery. SonarQube analyzes the application's
  JavaScript and Cosmos CSS alongside Java.

## [0.3.0] - 2026-11-23

### DE

#### Anfragen einfacher verfolgen

Bei Wiederherstellungsanfragen und gesperrten Kontoaktionen hilft das Portal
mit klareren Hinweisen und einem direkten Weg zurück zur Vorgangsliste.

##### Highlights

- **Schnell zurück zur Vorgangsliste** <!-- nav-icon: LOCK_QUESTION -->
  In eigenen Wiederherstellungsanfragen führt ein Zurück-Pfeil zur Vorgangsliste.
  Ein Antwortentwurf bleibt beim erneuten Öffnen erhalten.
- **Bereinigungen der E-Mail-Queue nachvollziehen** <!-- nav-icon: BRUSH_CLEANING --> <!-- audience: admin -->
  Superadmins können den Verlauf aufklappen und nach Zeitraum und Ergebnis filtern.
  Ein Schalter zeigt bei Bedarf nur Läufe mit bereinigten Aufträgen.

##### Weitere Verbesserungen

- Das Admin-Dashboard hebt ungeklärte Mailaufträge hervor. <!-- audience: admin -->
  „Eingegangene Tickets“ öffnet direkt das Ticketsystem.
- Admins und Superadmins sehen in „Was ist neu?“ gekennzeichnete Änderungen für die Administration und Hinweise zum Betrieb. <!-- audience: admin -->
  Dieselbe Auswahl gilt im Archiv und im Markdown-Download.
- Die Kontoeinstellungen erklären, warum die Änderung der E-Mail-Adresse oder das Entfernen des Authenticators gesperrt ist.
- Die Benutzerverwaltung erklärt den Aktivitätsfilter direkt im Filterpanel. <!-- audience: admin -->
  Auch beim Beobachten von Tickets, bei der Beauftragung von Wiederherstellungsanleitungen und bei pausiertem Mitteilungsversand erscheinen sichtbare Hinweise.

##### Hinweise zum Betrieb

- Die SMTP-Verbindung wird beim Start, alle fünf Minuten und nach geänderten
  Einstellungen geprüft. Das Dashboard und der Mail-Test zeigen den Status.
  Die Prüfung sendet keine E-Mail.

### EN

#### Follow your requests more easily

The portal provides clearer guidance for recovery requests and unavailable
account actions, plus a direct way back to the request list.

##### Highlights

- **Return to your request list** <!-- nav-icon: LOCK_QUESTION -->
  A back arrow returns to the list of your recovery requests.
  Unsent replies remain available when you reopen the request.
- **Review email queue cleanup runs** <!-- nav-icon: BRUSH_CLEANING --> <!-- audience: admin -->
  Superadmins can expand the history and filter it by date range and result.
  A switch can show only runs that resolved mail jobs.

##### Further improvements

- The admin dashboard highlights unresolved mail jobs. <!-- audience: admin -->
  The incoming tickets card links directly to the ticket system.
- Admins and superadmins see labeled administration changes and operational notes in What's New. <!-- audience: admin -->
  The archive and Markdown download show the same selection.
- Account settings explain why changing an email address or removing an authenticator is blocked.
- User management explains the activity filter directly in the filter panel. <!-- audience: admin -->
  Visible notices also explain ticket watching, recovery instruction requests, and paused notification delivery.

##### Operational notes

- The application checks the SMTP connection at startup, every five minutes,
  and after settings change. The dashboard and Mail Test show the status.
  The check sends no email.

## [0.2.3] - 2026-11-22

### DE

#### Wichtige Informationen schneller finden

Die Portal-Startseite bietet Direkteinstiege zu den wichtigsten Bereichen.

##### Highlights

- **Kennzahlen im Admin-Dashboard** <!-- nav-icon: DASHBOARD --> <!-- audience: admin -->
  Benutzerkonten, aktive Tickets und Mailaufträge auf einen Blick. Zeitverläufe
  zeigen eingegangene Tickets und für Superadmins auch eigene gesendete Mitteilungen.

##### Weitere Verbesserungen

- Benachrichtigungen, Kontoeinstellungen und „Was ist neu?“ sind direkt von der
  Portal-Startseite erreichbar.
- Aktuelle und frühere Release-Notizen lassen sich nacheinander aus derselben Ansicht herunterladen.
- In der Benutzerverwaltung ist die Hilfe zum Aktivitätsfilter per Tastatur erreichbar. <!-- audience: admin -->
  Ein Hinweis erklärt, wenn die ausstehende E-Mail-Bestätigung
  den Versand eines Passwort-Reset-Links sperrt.
- Hinweise und automatische Benachrichtigungen gliedern Auswirkungen und nächste Schritte in kurze Abschnitte.
- Beim Erstellen einer Mitteilung stehen die Hinweise zum Versand und zur Vorschau zusammen. <!-- audience: admin -->

#### Technische Änderungen

- Browser-Test-Suite deutlich gestrafft. Doppelte Abläufe zusammengeführt,
  maßgebliche Gerätebreiten für die responsive Bedienung beibehalten und die
  gespeicherten Diagnosebelege erfolgreicher Tests reduziert.

### EN

#### Find important information faster

The portal home page provides shortcuts to key areas.

##### Highlights

- **Admin dashboard figures** <!-- nav-icon: DASHBOARD --> <!-- audience: admin -->
  See user accounts, active tickets, and queued mail at a glance. Activity charts
  show incoming tickets and, for superadmins, their own sent notifications.

##### Further improvements

- Open notifications, account settings, and What's New directly from the
  portal home page.
- Download current and earlier release notes consecutively from the same view.
- In user management, the activity filter help is accessible from the keyboard. <!-- audience: admin -->
  A message explains when pending email verification prevents sending a password
  reset link.
- Notices and automatic notifications use short sections to distinguish what happens and what to do next.
- The delivery and preview instructions appear together when composing an announcement. <!-- audience: admin -->

#### Technical changes

- Streamlined the browser test suite. Combined duplicate scenarios, kept the
  viewport sizes needed to verify responsive behavior, and reduced diagnostic
  artifacts saved for passing tests.

## [0.2.1] - 2026-11-21

### DE

#### Release-Notizen direkt im Portal

Die neue Seite bündelt die Neuerungen der aktuellen Version und früherer Ausgaben.

##### Highlights

- **Aktuelle Ausgabe auf einen Blick** <!-- nav-icon: BULB -->
  Lies die Neuerungen deiner installierten Version direkt in deiner Portalsprache.

##### Weitere Verbesserungen

- Frühere Ausgaben lassen sich einzeln aufklappen.
- Die Notizen jeder Ausgabe stehen in der eingestellten Sprache als Markdown-Download bereit.

### EN

#### Release notes in the portal

The new page brings together changes from the current release and earlier versions.

##### Highlights

- **Current release at a glance** <!-- nav-icon: BULB -->
  Read the release notes for your installed version in your portal language.

##### Further improvements

- Earlier releases can be expanded individually.
- Download the notes for each release as Markdown in your selected language.

## [0.2.0] - 2026-11-20

### DE

#### Ein frischer Look fürs Portal

Häufige Aufgaben im Portal und in der Verwaltung sind jetzt leichter zu erledigen.

##### Highlights

- **Wiederherstellungsanfragen** <!-- nav-icon: LOCK_QUESTION -->
  Eigene Anfragen in einer scrollbaren Liste mit höchstens fünf sichtbaren
  Einträgen durchsuchen. Strg+Klick hebt die Ticketauswahl auf und erhält Antwortentwürfe.
- **Empfänger schneller finden** <!-- nav-icon: BELL --> <!-- audience: admin -->
  Die Avatarvorschau einer Mitteilung öffnet eine vollständige Empfängerliste mit
  Suche nach Name und E-Mail-Adresse, auch ohne „+N“-Überlauf.
- **Tickets auf kleinen Bildschirmen** <!-- nav-icon: MESSAGES --> <!-- audience: admin -->
  Im Admin-Ticketsystem öffnet das Vorgangsdetail bei wenig Platz über der Liste.
  Beim Zurückkehren zur Liste bleiben ungesendete Antwortentwürfe erhalten.

##### Weitere Verbesserungen

- Konfiguration, Mail-Test und Mitteilungsentwürfe erklären Eingabefehler beim Speichern, Senden oder Öffnen der Vorschau. <!-- audience: admin -->
- Tickets erklären Eingabefehler beim Speichern oder Senden.
- In der Zwei-Faktor-Bestätigung stehen App-Code und Ersatzcode im Kopf der
  Seite oder des Dialogs. Beim Methodenwechsel werden angefangene Eingaben geleert.
- Vorgänge in der Administration erscheinen mit den neuesten Einträgen zuerst. <!-- audience: admin -->
- Mitteilungen in der Glockenvorschau und im Posteingang erscheinen mit den neuesten Einträgen zuerst.

##### Hinweise zum Betrieb

- Wiederherstellungsanleitungen lassen sich im Ticket nach 60 Sekunden erneut anfordern.
  Offene zugehörige Mailaufträge verhindern Doppelversand. Entwicklerkonten
  erhalten die Anleitung ausschließlich im Ticketverlauf.

### EN

#### A fresh look and feel

Common tasks in the portal and admin area are now easier to complete.

##### Highlights

- **Recovery requests** <!-- nav-icon: LOCK_QUESTION -->
  Browse personal recovery requests in a scrollable list with up to five visible
  entries. Ctrl-click clears the selected ticket while preserving reply drafts.
- **Find recipients faster** <!-- nav-icon: BELL --> <!-- audience: admin -->
  The avatar preview of an announcement opens the complete recipient list with
  search by name and email address, even without a “+N” overflow.
- **Tickets on narrow screens** <!-- nav-icon: MESSAGES --> <!-- audience: admin -->
  In the admin ticket system, ticket details open over the list on narrow screens.
  Returning to the list preserves unsent reply drafts.

##### Further improvements

- Configuration, mail tests and announcement drafts explain invalid input when saving, sending or opening the preview. <!-- audience: admin -->
- Tickets explain invalid input when saving or sending.
- Two-factor verification shows the app code and recovery code tabs in the page
  or dialog header. Switching methods clears partial entries.
- Admin tickets show the newest entries first. <!-- audience: admin -->
- Notifications in the bell preview and inbox show the newest entries first.

##### Operational notes

- You can request recovery instructions again after 60 seconds within a support ticket.
  Pending associated emails prevent duplicate delivery. Development accounts
  receive the instructions only in the ticket conversation.

## [0.1.0] - 2026-11-18

### DE

#### Der erste Portal-Release

Im Portal lassen sich das eigene Konto, die Anmeldewege und persönliche
Benachrichtigungen an einem Ort verwalten.

##### Highlights

- **Zugang und Sicherheit**
  Benutzerkonten registrieren, E-Mail-Adressen bestätigen und Passwörter zurücksetzen.
- **Profil und Zwei-Faktor-Schutz**
  Persönliche Daten, Profilbild, Anmeldeanbieter und Zwei-Faktor-Authentifizierung verwalten.

##### Weitere Verbesserungen

- Eigene Geräte und Sitzungen verwalten sowie Konten selbst deaktivieren, reaktivieren oder löschen.
- Persönliche Benachrichtigungen lesen und bei Zugangsproblemen Wiederherstellungshilfe anfordern.
- Als berechtigter Administrator Benutzer, Benachrichtigungen, Konfiguration und Mailqueue verwalten. <!-- audience: admin -->

### EN

#### The first portal release

The portal brings account settings, sign-in options and personal notifications
together in one place.

##### Highlights

- **Access and security**
  Register accounts, verify email addresses and reset passwords.
- **Profile and two-factor protection**
  Manage personal details, profile pictures, sign-in providers and two-factor authentication.

##### Further improvements

- Manage devices and sessions, and deactivate, reactivate or delete your own account.
- Read personal notifications and request recovery assistance for access problems.
- As an authorized administrator, manage users, notifications, configuration and the mail queue. <!-- audience: admin -->
