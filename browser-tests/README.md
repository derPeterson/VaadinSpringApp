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
Vor neuen Fällen vorhandene Abdeckung prüfen; erledigte Einträge erst nach passender
Implementierung und erfolgreicher DE-/EN-Prüfung entfernen. Nicht erledigte oder
wegen einer Entscheidung wartende Aufgaben dort erhalten.

## Starten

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
| `-RunsDirectory PFAD` | Stamm für diesen Lauf beziehungsweise `-Report` überschreiben; auch außerhalb des Projekts |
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
| `inbox-pagination` | Benutzerverwaltung, Versandhistorie und Inbox bei 1280/390 px: zentrierte Seitenzahlen, Originalaufnahmen und Messwerte; echte Inbox-Seiten, Größenwechsel, Suche/Lesefilter sowie Vorschaugrenze und Sammellesen | 2 |
| `optimization-pilot` | Anmeldung, Konfigurations- und Kontoformulare, Reiter, Benachrichtigungen, Kontoaktionen, lange Kontodaten und segmentierte Auswahl | 35 |
| `tab-overflow` | Kontosicherheit, 2FA-Rollen, Anmeldeanbieter und Mailqueue bei 1280/1024/390/320 px: lesbare Beschriftungen, bedienbare Überlaufpfeile und Auswahl | 4 |
| `identity-overflow` | Lange Benutzerangaben in Profilkarte und Benutzermenü sowie in der administrativen Löschbestätigung bei 1280/390 px | 2 |
| `mobile-confirmation-footers` | Nur Formularschutz und „Alle anderen abmelden“ bei 1280/390 px: Aktionsbreiten, Reihenfolge, Fokus, Abbruch und unveränderte Einzelabmeldung | 4 |
| `account-action-cards` | Konto deaktivieren/löschen bei 1280/390 px: mobile Ausrichtung, erreichbare Aktionen und abbrechbare Identitätsbestätigung | 2 |
| `configuration-footers` | Erreichbare Konfigurationsaktionen für Admin/Superadmin, beide Anmeldeanbieter, Queue-Assistent und vier 2FA-Rollen bei 1280/390 px mit mobiler Vollbreite | 6 |
| `profile-notification` | Bestehender Profil-Speicherfall bei 1280/390 px: Erfolgsmeldung, Originalaufnahmen und Messwerte, automatische/manuelle Schließung und erneut gespeicherte Daten | 2 |
| `notification-variants` | Repräsentative Erfolg-/Fehler-/Warn-/Informationsmeldungen, dauerhafte Anzeige, Schließen per Tastatur sowie Hinweise für Registrierung, Neustart und SMTP-Wartezustand | 9 |
| `duration-custom-field` | Nur 2FA-Inaktivitätsdauer bei 1280/390 px: ausgeschaltet/aktiv, Einheitenauswahl, unveränderte Zahl, Speichern mit 2FA, leere Eingabe, Neuladen und Formularschutz; Originalaufnahmen und Messwerte | 2 |
| `avatar-group` | Administrative Empfängervorschau bei 1280/390 px mit 1/2/3/5/6/7/9 eigenen Empfängern: Avatarrahmen, Überlauf, sichtbare Zeilenzahl, Maus- und Tastaturbedienung, Suche und Auswahl bei gleichen Namen sowie Rückfokus. Die Vorschau löst keinen Versand aus | 2 |
| `queue-cleanup-appearance` | Nur Assistentenwarnung und manuelle Bereinigungsbestätigung bei 1280/390 px: Gestaltung und alle vier Abbruchwege, ohne Bereinigung auszuführen | 2 |
| `infrastructure` | Startseite, Bilder, Loginformular, Mailpit-Erreichbarkeit und HTTPS-/HTTP-Grenze | 4 |
| `https-night` | Infrastruktur und Remember-me: normale Profile, echter Chromium-/Serverneustart; mit zwei Workern gezielter Nachtlaufnachweis | 8 |
| `authentication` | Admin-/Benutzerlogin, Fehler einschließlich Weiterleitungen, Gastzugriff und Logout | 8 |
| `login-attempts` | Drei Sperr-/Resetfälle plus acht Anmelde- und vier Remember-me-Regressionsfälle | 15 |
| `session-limits` | Sitzungslimit, eigene Sitzungsverwaltung einschließlich Serverneustart und Login-/Remember-me-/Rechte-/Sitzungsregressionen | 39 |
| `external-login` | Google/Microsoft mit eigenem OIDC-Anbieter, Admin-Anbietereinrichtung, freiwillige Profilfelder sowie bestehende Registrierungs-/Konto-/Sicherheitsfälle und Formularpanels | 60 |
| `external-login-flow` | Externe Anmeldungen, Superadmin-Anbietereinrichtung mit 2FA, Verknüpfungen, geschützte Google-Ersteinrichtung und frische Microsoft-Bestätigung, Browserneustart, E-Mail-Änderung, Anmeldewege, optionale Adminprofilfelder, Kontobestätigung per Ersatzcode, vollständig deaktivierte Anbieter sowie Standardmeldungen nach Rücksprüngen | 33 |
| `external-login-settings` | Bestehende Anbieterfälle gezielt: Superadmin-Einrichtung mit 2FA, verschlüsselte Zugangsdaten nach Speichern/Neustart und Kontozugriff bei deaktivierten Anbietern, jeweils Desktop/Smartphone | 6 |
| `follow-up-regressions` | Anmeldewege, aktive und gespeicherte Sitzungen, 2FA-Hilfe und Ersatzcodes, Ticketliste und Live-Updates, Benachrichtigungsziele und Anwesenheitsauswahl | 20 |
| `two-factor` | Einrichtung, erneute Anmeldung, aktionsgebundene Bestätigung, geschützter Faktorwechsel/Entfernen, Wiederherstellung mit dem letzten Ersatzcode nach Portal-/Google-/Microsoft-Anmeldung, Ersatzcodes/PDF, eingeschränkte Hilfe und Adminbearbeitung, Superadminrechte, Regelwechsel einer offenen Sitzung, echte Browser-/Anwendungsneustarts, Ticketaktivität und Inaktivität auch bei Push | 40 |
| `two-factor-confirmation` | Nur Bestätigung mit nativer OTP-/Ersatzcodeumschaltung, geschützter Faktorwechsel und Hilfeanfrage auf Desktop/Smartphone | 2 |
| `two-factor-otp` | Nur sechsstellige OTP-Eingaben: echter Anfangsfokus, Teilcodes, automatische Bestätigung nach Tippen und Einfügen, erneute Eingabe nach Fehler sowie freiwillige/verpflichtende Einrichtung, Anmeldung, Adminbestätigung, App-Wechsel und Wiederherstellung auf Desktop/Smartphone | 2 |
| `two-factor-ticket-filters` | Vorgangsfilter und Ticketsprung sowie kompakte Pagination mit 10, 20 und 50 Einträgen, erhaltenen Details und Antwortentwurf auf Desktop/Smartphone | 2 |
| `two-factor-instructions` | Anleitungsvorschau und aufklappbare Anleitung im gemeinsamen Ticketverlauf, mit isoliertem Mailversand und unveränderten Zugriffsgrenzen auf Desktop/Smartphone | 2 |
| `two-factor-ticket-panel` | Nur Ticketpanel-Darstellung aus MFA-19: Info-/Warnicons an der ersten Textzeile, zentriertes Icon bei Fließtext in der Anleitungsvorschau und rechtsbündige Werkzeugaktion, einschließlich Desktop-/Smartphone-Darstellung; zusätzlich Status-History ohne Nachrichtenzählung, öffentliche/interne Editorumschaltung, gespeicherter Vermerk und Ausschluss aus der Nutzeransicht; ohne Versand oder vollständige Glockenregression | 1 |
| `two-factor-ticket-layout` | Nur administrative Ticketansicht: Übersicht mit Mindestbreite, responsivem Umbruch, vollständigen Tabs und Auswahlhinweis bei 1600/1280/1024/390 px; Tab-/Ticketauswahl in der URL und Wiederherstellung nach Browser-Refresh; ausgewähltes Ticketpanel mit Kopf, Werkzeugleiste und Footer vor/nach Übernahme; Fokusansicht und Wiederherstellen mit erhaltenem Entwurf auf Desktop/Smartphone; Tooltip-Mauszeiger an Avatar, Button und Texteingabe; zuständigkeitsabhängige Ticketzähler, Beobachten ein/aus, Nutzerabschluss mit/ohne Bearbeiter und live erledigte Glockenhinweise auf Desktop/Smartphone | 3 |
| `ticket-browser-details` | Gezielte Ticketprüfungen zu Navigationspunkt und Tooltip, Glockensprung bei aktivem Filter, responsiver Liste und Tabs, Lesezählern sowie Sichtbarkeit interner Vermerke und Bearbeiterdaten | 5 |
| `two-factor-configuration` | Superadmin-Konfiguration mit Rollenwechsel, Erklärspalte, Feldhilfe und Rechteprüfung auf Desktop/Smartphone | 2 |
| `two-factor-push` | Echte einminütige Inaktivitätsfrist, native Benutzereingabe gegenüber Hintergrundabrufen, gesperrte Vorschauupdates nach Ablauf und Live-Ticketpunkt außerhalb des Ticketsystems | 3 |
| `two-factor-setup` | Verpflichtender Einstieg, QR/manueller Schlüssel, native OTP-Eingabe mit Einfügen und Tastatur sowie Kopierfehler auf Desktop/Smartphone | 2 |
| `two-factor-recovery-output` | Gezielter Ersatzcode-/PDF-Nachtest auf Desktop und Smartphone: fehlgeschlagener Abruf ohne Fehlerdatei, echter Download ohne Navigation und ausdrückliche Sicherungsbestätigung; auf Desktop zusätzlich echter Ablauf der fünfminütigen Sicherheitsfrist bei weiterhin verfügbaren Codes und PDF | 2 |
| `two-factor-lifecycle` | Sprachwechsel während Mailcode/QR/Codeausgabe/Hilfe, Entzug der Superadminrolle bei zwei offenen Konfigurationen sowie Startfreigabe und Neustart mit gespeicherten Entwicklungsausnahmen | 5 |
| `external-login-layout` | Getrennte Panels für Anmeldung und Registrierung sowie Admin-Anbieter- und Kontosicherheitstabs, Desktop/schmal, Tastaturbedienung, Footerumbrüche, Erhalt ungespeicherter Eingaben und Kontobestätigungsdialoge. Ohne Registrierung, Speicherung oder Versand | 10 |
| `registration` | Registrierung auf Desktop/Smartphone, Pflichtfelder und Korrektur ungültiger Eingaben | 4 |
| `verification` | Tatsächliche Aktivierungsmail und Links, eingeschränkte Bestätigungsseite, normale Adminanlage, Superadmin-Ausnahme und Startkonten mit Verifikationspflicht auf Desktop/Smartphone | 17 |
| `email-verification` | `verification` plus Google-/Microsoft-Nachweis, Herkunft und verfügbare Anmeldewege sowie Passwortstatus vor/nach Einrichtung auf Desktop/Smartphone | 23 |
| `password-reset` | Tatsächliche Resetmail, Passwortwechsel, Formularfehler, Links und Sprache neuer anonymer Anfragen; Anfragekarte mit Aufnahmen, Messwerten und Fokusfolge bei 1280/390 px | 9 |
| `public-panels` | Standardpanels einschließlich Anbieterkarten, Verifikation, Reset, E-Mail-Änderung, Reaktivierung und Wartung mit Aufnahmen/Messwerten bei 1280/390 px | 14 |
| `account-security` | Passwortvalidierung/-wechsel mit SMTP-Mail und verifizierte E-Mail-Änderung mit beiden Sicherheitsmails | 4 |
| `session-persistence` | Gezielte Neustartabnahme: Sitzungs-/Loginfälle, Wartung und eigene Kontosicherheit | 52 |
| `session-management` | Eigene Sitzungen, Einzel-/Sammelwiderruf, dauerhafte Anmeldung, UI-Neuaufbau, abgelaufene Sitzung mit gespeichertem Zugang und eingeschränkter Login | 7 |
| `sign-in-session-layout` | Anmeldeinformationen im Benutzerformular, Sitzungsgruppen, Anmeldewege und Abmeldebestätigungen im Konto und am Sitzungslimit, Desktop und Smartphone | 4 |
| `account-settings` | Profil/Sprachen/E-Mail-Dialog, persistente Profilbilder, kompakte Geburtstage, Status am Kontobild, Formularschutz und eigene Kontodeaktivierung/Reaktivierung/Löschung auf Desktop und Smartphone | 23 |
| `account-lifecycle` | Einzelvalidierungen, kanonisierte Dubletten, unverifizierte Anfrage und altes Resetformular | 5 |
| `presentation` | Sprachwechsel, gespeicherte Sprache, schmale Registrierung mit Datumeingabe/Kalenderauswahl und Tastaturlogin | 5 |
| `token-configuration` | Vier Mindestdauern, Feldfehler, Speicherung und Erklärungen | 4 |
| `user-management` | Suche/Pagination, Filterentwürfe/Badges, Anlage, Bearbeitung, sichere Dialogaktionen und Passwortbestätigung und kompakte Zeit | 18 |
| `metric-cards` | Konten-Karte und Postfach-Kennzahlen auf Desktop/Smartphone: Darstellung, Zähleränderungen, Filter und Sprache | 4 |
| `confirmation-dialog` | Sammellesebestätigung in Inbox und Glockenvorschau: Vergleichsaufnahmen/Messwerte, Abbrechen, Close, Escape, Außenklick, Tastaturfokus und bestätigte persistente Lesemarkierung auf Desktop/Smartphone | 2 |
| `native-confirmations` | Bestehende Benachrichtigungs-, Sitzungs-, Profilbild-, Formularschutz-, Benutzerlösch-, Bereinigungs- und Anleitungsabläufe mit Dialogaufnahmen und Messwerten auf Desktop/Smartphone | 16 |
| `avatars` | Profilbildmodi und Bildfehler, Header/Sidebar/Menü, Benutzertabelle und Bestätigung, Status-/Namenswechsel, Ticketidentitäten und 2FA-Header auf Desktop/Smartphone | 11 |
| `form-layouts` | Erreichbare Eingaben, Feldhilfen und Aktionen auf Desktop und Smartphone in Konfiguration, Mailtest, Benachrichtigungen, Kontodialogen und öffentlichen Formularen | 12 |
| `native-cards` | Erreichbarkeit der Konto- und Verwaltungskarten auf Desktop und Smartphone, Mailqueue-Assistent und Ticketablauf mit Direktlink | 2 |
| `account-forms` | Registrierung sowie Benutzer anlegen/bearbeiten: Vorher-/Nachher-Aufnahmen, Feldmaße, Speichern und Validierung | 8 |
| `profile-form` | Persönliche Daten: Anordnung und Spaltengrenzen auf Desktop/Smartphone, Speichern, Validierung, Formularschutz und Sprachwechsel | 7 |
| `user-filters` | Entwürfe/Anwenden/Badges, Kalender/Datumabhängigkeit, Zeitoverlay und kombinierte Filter/Reset und kompakte Zeit mit Sprachwechsel | 5 |
| `aura-fields` | Deaktivierte native Feldtypen, Fehlertexte, Zahlenplatzhalter, Checkbox-Markierungen, Kalenderstil und erneut geöffnete Zeitauswahl bei 1280/390 px | 6 |
| `user-access` | Sperren/Freigeben, Rollenvergabe/-entzug mit und ohne bestehende Sitzung, Superadmin-/Gastzugriff, unverifizierte Konten, zwei offene Formulare und Selbstschutz | 8 |
| `session-security` | Alte Speichern-Aktion nach Rollenentzug/Sperre/Löschung, Sperre/Löschung auch mit Remember-me | 5 |
| `blocked-links` | Alte Verifikations-/Resetbuttons nach Adminänderung; neutrale Anfrage gesperrter Adresse | 5 |
| `security-journeys` | Sitzungs- und Maillinkfälle gemeinsam | 10 |
| `remember-me` | Echter Chromium- und Anwendungsneustart mit/ohne Remember-me und nach Logout | 4 |
| `user-status` | Manuelle Wahl, Live-Anzeige in zweitem Tab, Abwesenheit/Rückkehr | 2 |
| `configuration` | String-, Boolean- und Dauerwerte, Sprachwechsel mit Feldfehlern, Offline-Speichern, native SideNav, Klick-Infos und Enter-Bedienung | 15 |
| `configuration-follow-up` | Feldhilfen, Zeitfelder und Formularschutz einschließlich Anbieter-/2FA-Entwürfen auf Desktop und Smartphone, bestehende und neue Sitzungsfristen sowie SMTP-Wechsel | 12 |
| `configuration-field-help` | Wirksamkeit in den allgemeinen Feldhilfen, bei beiden Anmeldeanbietern und in den 2FA-Regeln auf Desktop und Smartphone | 8 |
| `operations` | Persistenz ohne Bootstrap, zwei eigene SMTP-Ziele und echte begrenzte Transportausfälle mit Wiederanlauf | 3 |
| `mail-queue-resolution` | Echte SMTP-Ablehnung und Verbindungsabbruch nach DATA; vollständiger Lauf über 101 alte Aufträge, wartende Übernahme ohne zweiten Klick, Rechteentzug, Statusanzeigen, Reiter, Entwürfe und Feldhilfen in beiden Breiten | 9 |
| `queue-full-run` | Vollständiger Lauf über 101 alte Aufträge mit echtem wartendem SMTP, automatischer Übernahme und Gesamtergebnis in beiden Breiten | 1 |
| `background-variants` | Gemeinsamer Hintergrund in Besucherbereich, Portal und Administration auf Desktop und Smartphone. Parallaxe und reduzierte Bewegung bei der Anmeldung sowie der echte Link zur Registrierung | 3 |
| `admin-mail` | Formularfehler, Feldinfos/Sprachwechsel, sicherer mehrzeiliger Text und tatsächliche Unicode-SMTP-Mails | 3 |
| `token-expiry` | Echte Mindestdauer abwarten, erneuter Verifikationsversand, offenes Resetformular, Anfragefehler | 3 |
| `remaining-configuration` | Konfiguration, Adminmail und Tokenablauf gemeinsam | 21 |
| `remaining-coverage` | Remember-me/Status sowie weitere Konfiguration/Mailabläufe gemeinsam | 27 |
| `login-layout` | Anmeldung bei vier Fenstergrößen, Maus- und Tastaturbedienung, Anmeldefehler, erfolgreiche Wiederholung und Link zur Registrierung | 5 |
| `responsive-foundation` | Gemeinsame Auswahl der vollständigen Klassen für Hintergrund, responsiven Login und native Karten | 9 |
| `switch-style` | Gezielte Prüfung nativer Schalter bei Login, Konfiguration, Anbietern, 2FA, Benutzerformular, Ersatzcodes, Ticketbeobachtung und Empfängerauswahl | 13 |
| `login-checks` | Loginlayout, bestehende Anmeldung/Zugriff, Präsentation/Tastatur und Remember-me gemeinsam | 22 |
| `segmented-selection` | Profilbild, Inbox/Glockenvorschau und Benutzer-/Ticketfilter: native Tabs, Tastatur und Auswahl bei 1280/320 px | 2 |
| `component-follow-up` | Gezielte Nachtests für Zeitfelder, Details-Schalter, Kontoaktionen/-typ, Sperre/Selbstdeaktivierung, Verifikations-/Reaktivierungsdarstellung und E-Mail-Linkrahmen; kanonische Mailvorlagen werden ergänzend separat von tatsächlichen Mailpit-Journeys dargestellt | 4 |
| `cosmos-design` | Kontoansichten, mobiler Mailablauf, Copyright, Theme, Navigation, Infoicon-Ausrichtung und gemeinsamer Seitenrahmen mit Feldhilfe/Benutzerfilter bei breitem Desktop, Desktop und Smartphone | 16 |
| `fast` | Explizit markierte Kernfälle; Auswahl und Grenzen siehe unten | 34 |
| `maintenance` | Wartung, Rollenmatrix, erhaltene Sitzungen, alte Formulare, echte Mailtokens und Remember-me-Neustart | 9 |
| `notifications` | Versand, persönliche Inbox/Header-Vorschau, Sammellesebestätigung, Löschaktionen und Versandarchiv | 11 |
| `form-details` | Gemeinsame Hoverflächen in Navigation, Tabelle, Eingaben, Auswahllisten, Kalender und Buttons; Scrollleisten, MultiSelect-Rahmen/Abstand, Pagination-Breite, Tages-Suffixe und Formularschutz mit Fokus, Schließen/Escape, native Neuladehinweise und Verwerfen auf Desktop/Smartphone | 12 |
| `cosmos-components` | Rollensuche, Auswahldetails/Tages-Suffixe, Konfigurations-Switches, SideNav-Zustände, Tooltips, Benutzermenü, Header-/Filter-Mauszeiger und native Scrollleisten sowie integriertes Zeitfeld und Seitenpfade | 12 |
| `breadcrumbs` | Native Elternpfade in Besucherbereich, Portal und Administration; alle Konfigurationsgruppen und gruppenspezifische Titel, Elternnavigation per Tastatur, Profilentwurfsschutz und gesperrte 2FA-/Hilfe-/Verifikations-/Reaktivierungspfade auf Desktop/Smartphone | 3 |
| `duration-field` | Nur die integrierte Zeiteinheit: vertikale Ausrichtung von Fläche, Text und Pfeil sowie freier Feldrahmen auf Desktop/Smartphone | 1 |
| `cosmos-scrollbars` | Nur globale Scrollleisten: Dokument, Chat, Grid, TextArea und Dialog auf Desktop/Smartphone, Scrollbedienung und Systemkontrast | 1 |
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
Verbindungsfehler mit Retry und terminalem Ende. Anwendungsneustarts verwenden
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

Ohne Konfiguration bleibt `browser-tests/runs/` der Standard. Für die Entlastung
der Systemplatte `browser-tests/local.properties.example` nach
`browser-tests/local.properties` kopieren und den gewünschten Stamm eintragen:

```properties
runs.directory=D:/VaadinSpringApp/browser-runs
```

Die lokale Datei ist ignoriert. UTF-8 verwenden, Windows-Pfade mit `/` schreiben;
Leerzeichen benötigen in dieser Datei keine Anführungszeichen. Relative Pfade
werden gegen `browser-tests/` aufgelöst. Priorität: `-RunsDirectory` beziehungsweise
Java-Property `browser.tests.runsDirectory`, dann Umgebungsvariable
`BROWSER_TEST_RUNS_DIRECTORY`, dann lokale Datei, zuletzt Standard. Eine vorhandene
Datei ohne `runs.directory`, ein leerer Wert oder ein nicht beschreibbarer Pfad
führt zum Fehler. Kein stiller Ersatzpfad auf C: und keine automatische Löschung.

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
.\browser-tests\run.ps1 -RunsDirectory 'D:\Browser Belege' -Suite infrastructure -Language de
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
