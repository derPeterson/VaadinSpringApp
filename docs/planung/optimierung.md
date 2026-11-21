# Optimierung

## Ziel

Allgemeine Optimierungspunkte im Portal und im Entwicklungsablauf sammeln.
Jeder Punkt hält das beobachtete Verhalten, den erwarteten Nutzen, den Aufwand
und eine passende Prüfung fest. Die Umsetzung einzelner Punkte wird nach der
Sichtung gemeinsam festgelegt.

## Vorrangig: Browserläufe wieder alltagstauglich machen

Die Erfahrungswerte am Entwicklungsrechner liegen bei rund 20–30 GB je
Sprachlauf und drei bis vier Stunden für eine grüne Runde in DE und EN.
Mit Korrekturen und Nachtests am offenen Testbedarf wurden rund 120 GB
zusätzliche Daten und 13 bis 15 Stunden beobachtet. Der letzte dokumentierte
Gesamtlauf umfasste 389 Browserfälle je Sprache. Die Ursachen für Zeit- und
Speicherverbrauch sind noch zu messen. Bis zur Verbesserung greift der dokumentierte
[Release-Übergangsweg](../releases.md#vorübergehend-ohne-browser-vollrunde).
Für den lokalen Release `0.2.1` wurde auf ausdrückliche Freigabe die
Gesamt-QA einschließlich Browser DE/EN und Sonar-Gate als Freigabebedingung
ausgesetzt. `0.2.2-SNAPSHOT` ist die Basis für die Optimierung.

Ziel sind höchstens 60 Minuten pro Sprache für einen grünen Lauf auf dem
Entwicklungsrechner. Den einmaligen Image-Bau separat ausweisen. Als Sparziel
60–80 % weniger Aufwand anstreben und Laufzeit sowie Speicher getrennt gegen
vergleichbare Läufe messen. Die Zahl der Testfälle ergibt sich aus der
benötigten Abdeckung.

- [ ] Jede Browser-Testklasse und darin jede Prüfung einzeln sichten. Pro Klasse
  die abgedeckten Abläufe, unverzichtbare Prüfungen und Kandidaten zum
  Zusammenlegen, Verschieben oder Streichen mit Begründung festhalten.
  Gemeinsame Browser- und Anwendungsfixtures, Page Objects und Testhelfer
  auf wiederholte Navigation, Anmeldung, Datenaufbau und Wartezeiten prüfen.
  Die Analyse klassenweise abschließen und daraus Arbeitspakete bilden.
- [ ] Kritische Abläufe in Browsern absichern, etwa Anmeldung, Rechte,
  Kontoverwaltung, Tickets, Benachrichtigungen und Konfiguration. Auf festen
  Desktop-, Tablet- und Smartphone-Größen repräsentative responsive Abläufe
  in DE/EN prüfen. Geeignete Kriterien sind erreichbare Aktionen, bedienbare
  Dialoge, verständliche Fehlerzustände, lesbare Inhalte, passende Umbrüche
  und ausbleibender störender Überlauf. Wiederholungen über Sprache und Größe
  auf ihren jeweiligen zusätzlichen Erkenntniswert prüfen.
- [ ] Rein kosmetische Detailprüfungen wie Icon-Varianten und genaue
  Innenabstände aus der regulären Runde herausnehmen. Funktionale Folgen
  wie verdeckte Aktionen und unbedienbare Layouts weiter absichern.
  Fachregeln und Zeitgrenzen nach Möglichkeit mit JUnit prüfen. Für
  notwendige zeitversetzte Browserabläufe kurze isolierte Testzeiten oder
  steuerbare Zeit prüfen, bei unverändertem Anwendungsverhalten. Gezielte
  Suites oder Einzelfälle für Nachtests nutzen.
- [ ] Laufzeit und Spitzenbelegung für Image-Bau, Worker-Aufbau, Tests,
  Nachtests und Berichtserstellung getrennt ermitteln. Vorhandene Berichte
  und Größenmetadaten zuerst nutzen. Laufverzeichnisse und temporäre
  Worker-Dateien getrennt von Maven-, Playwright- und Docker-Daten messen.
  Traces, Screenshots und Report-Anhänge erfolgreicher Fälle auf ihren
  Diagnosewert prüfen. Für erfolgreiche Läufe kompakte Ergebnisse und
  für Fehlschläge gezielte Diagnosebelege vorsehen.
- [ ] Nach der Optimierung Laufzeit, Spitzenbelegung und Abdeckung belegen.
  Danach den bisherigen Release-Ablauf mit verpflichtender Gesamt-QA
  wiederherstellen. Dazu gehören DE/EN am selben Image, Coverage und das
  grüne Sonar-Gate für den Kandidaten. Die Übergangsausnahme dann entfernen.

### Erkenntnisse für die nächste Browser-Arbeit

Der Pilot `optimization-pilot` hat 39 Fälle aus sieben Klassen untersucht.
Nach dem Umbau sind 35 Fälle je Sprache grün. Auf demselben Anwendungsimage
mit zwei Workern sank die Laufzeit um 39–40 % und die Größe der abgeschlossenen
Laufordner um 95,5 %. Die Klassenmessungen wurden separat vorgelegt.

Das Paket Grundlayout prüft Hintergrund, Anmeldung und Karten über
`responsive-foundation`. Beide Sprachläufe verwenden vor und nach dem Umbau
dasselbe Image und drei isolierte Worker. Der einmalige Image-Bau dauerte
157,6 Sekunden.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 12 → 9 | 168,0 → 108,8 s (−35,3 %) | 421,30 → 14,21 MiB (−96,6 %) |
| EN | 12 → 9 | 156,3 → 105,8 s (−32,3 %) | 399,25 → 13,89 MiB (−96,5 %) |

| Klasse | Gezielte Abdeckung nach dem Umbau |
| --- | --- |
| `BackgroundVariantsBrowserTest` | Gemeinsamer Hintergrund auf fünf Ansichten bei Desktop- und Smartphonebreite. Überlauf, Lesbarkeit und reduzierte Bewegung bleiben Teil der Prüfung. Dekorative Stückzahlen und wiederholte Vergleichsbilder entfallen. |
| `LoginLayoutBrowserTest` | Vier Fenstergrößen prüfen Bedienung per Maus und Tastatur, Fehler und erneute Anmeldung. Der Link zur Registrierung bleibt ein echter Navigationsfall. |
| `NativeCardsBrowserTest` | Erreichbarkeit repräsentativer Karten und Ticketablauf in beiden Breiten. Weitere Konfigurationsgruppen und Mail-Test deckt `FormLayoutsBrowserTest` ab. |

Der lokale [Messvergleich](../../browser-tests/runs/optimierung/vergleich.md)
enthält die Fallzeiten, gespeicherten Anhänge und Änderungen je Klasse. Die
Laufordnergrößen messen die gespeicherten Ergebnisse inklusive Berichten.

Das Paket Seitenrahmen (`portal-view-layout`) bündelt Kontoansichten,
Verwaltungsnavigation und externe Anmeldebereiche. Smartphone, Tablet und
Desktop bleiben für die Navigation vertreten. Kontobestätigung und Passwortwechsel
über Testmails, Footer-Konfiguration, erreichbare Dialoge samt Tastaturbedienung und der
Erhalt ungespeicherter Anbieterwerte bleiben geprüft. Exakte Farb-, Schrift-
und Abstandsvergleiche entfallen.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 26 → 20 | 249,1 → 152,5 s (−38,8 %) | 598,49 → 9,69 MiB (−98,4 %) |
| EN | 26 → 20 | 245,6 → 147,4 s (−40,0 %) | 565,97 → 9,47 MiB (−98,3 %) |

Für das Paket Seitenrahmen liegen zusätzlich Speicherstichproben im
Fünf-Sekunden-Takt vor. Der lokale Messvergleich enthält die beobachteten
Höchstwerte der Laufordner und den Rückgang des freien Platzes auf C:.

Das Paket Komponentenbedienung (`component-interaction`) prüft Rollenfilter,
Seitenpfade, Schalter, Scrollen und Zeitfelder über Bedienabläufe. Der mobile
2FA-Fall überprüft Speicherung, Korrektur und Entwurfschutz. Zwölf zusätzliche
Benutzer für Auswahlrahmen und reine Stilprüfungen entfallen. Beim ersten
Nachher-Durchgang lieferte ein Fehler der Schalterprüfung Screenshot und Trace.
Der korrigierte Test klickt auf die sichtbare Schalterfläche und ist in beiden
Sprachen grün.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 18 → 11 | 593,9 → 168,7 s (−71,6 %) | 978,03 → 5,28 MiB (−99,5 %) |
| EN | 18 → 11 | 589,6 → 166,0 s (−71,8 %) | 923,78 → 5,18 MiB (−99,4 %) |

Das Paket „Öffentliche Kontoseiten“ (`public-account-flows`) prüft die
Registrierung bis zum ausstehenden Nachweis, den Passwortwechsel über echte
Testmails, mobile Bestätigungsseiten und Tastatur- sowie Sprachbedienung.
E-Mail-Änderung und Reaktivierung werden auf den mobilen Bestätigungsseiten
geprüft. Die weiteren Abläufe decken die jeweiligen Fachsuiten ab.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 33 → 18 | 220,0 → 141,7 s (−35,6 %) | 529,03 → 27,58 MiB (−94,8 %) |
| EN | 33 → 18 | 216,7 → 138,6 s (−36,0 %) | 501,92 → 27,47 MiB (−94,5 %) |

Das Paket „Verifikation, Mailvorlagen und Token“ (`verification-process`) prüft
echte Aktivierungsmails, Zugriff vor der Bestätigung, Rollen bei der Kontoanlage
und erneuten Versand. Alle vier Tokenfelder behalten eine Prüfung der
Speichergrenze. Zwei Ablauftests messen die echte Mindestdauer ab Eingang
der Testmail. Alle zehn Vorlagen werden weiterhin auf Deutsch und Englisch
geprüft, die Aktionslinks in der schmalen Ansicht.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 32 → 25 | 503,4 → 301,1 s (−40,2 %) | 1048,04 → 135,04 MiB (−87,1 %) |
| EN | 32 → 25 | 506,2 → 298,5 s (−41,0 %) | 975,73 → 124,98 MiB (−87,2 %) |

Das Paket „Konto und Sicherheit“ (`account-behavior`) prüft Profil, Sprache,
Bildwechsel, Formularentwürfe und Kontozugriff. Der Reaktivierungsversand
wartet einmal auf seine echte Fünf-Minuten-Frist. Der E-Mail-Dialog teilt
seine vier Schließwege mit demselben Profil. Passwortänderung, Widerruf
bisheriger Zugänge, E-Mail-Bestätigung und die Prüfungen des Kontolebenszyklus
bleiben mit echten Testmails und über die Oberfläche abgedeckt.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 32 → 22 | 1455,0 → 697,9 s (−52,0 %) | 1596,26 → 81,72 MiB (−94,9 %) |
| EN | 32 → 22 | 1443,7 → 688,8 s (−52,3 %) | 1520,54 → 78,32 MiB (−94,8 %) |

Das Paket „Anmeldung, Sitzungen und gesperrte Links“ (`session-behavior`) prüft
Anmeldegrenzen, einzelne und gesammelte Abmeldungen, gesperrte Konten
sowie echte Aktivierungs- und Resetlinks. Zwei getrennte Sitzungen prüfen
beide Varianten der Anmeldung im selben Anwendungsneustart. Die echten
Chromium-Neustarts bleiben eigene Fälle.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 30 → 25 | 637,9 → 470,6 s (−26,2 %) | 1866,87 → 548,13 MiB (−70,6 %) |
| EN | 30 → 25 | 621,6 → 460,9 s (−25,9 %) | 1755,09 → 515,38 MiB (−70,6 %) |

Das Paket „Benutzerverwaltung“ (`user-administration`) prüft Zugriffsrechte,
Kontenanlage, Suche und Seitenwechsel, Bearbeiten und Löschen, kombinierte
Filter sowie den Statuswechsel. Die echte zweite Seite benötigt elf eigene
Konten. Die Abwesenheitsprüfung nutzt ein kürzeres zulässiges Intervall und
wartet weiterhin auf den echten Scheduler.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 32 → 27 | 578,6 → 408,3 s (−29,4 %) | 1558,10 → 187,91 MiB (−87,9 %) |
| EN | 32 → 27 | 569,9 → 415,3 s (−27,1 %) | 1473,59 → 179,11 MiB (−87,8 %) |

Das Paket „Mitteilungen“ (`notification-interaction`) prüft persönliche Inbox,
Glockenvorschau, Lesestatus, Versand und Empfängersuche. Die für die
Bestätigungswege benötigten Nachrichten teilen dieselben Testdaten. Die
Seitenwechsel, Empfängergrenzen und die Wartung in offenen Tabs bleiben geprüft.
Der Vergleich verwendet für Englisch die erfolgreiche Wiederholung der
Ausgangsmessung. Bei der deutschen Nachprüfung ist die zugängliche
Beschriftung der Löschaktion einschließlich Betreff geprüft.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 14 → 9 | 498,5 → 227,4 s (−54,4 %) | 1328,65 → 118,89 MiB (−91,1 %) |
| EN | 14 → 9 | 487,1 → 224,3 s (−53,9 %) | 1260,37 → 112,24 MiB (−91,1 %) |

Das Paket „Infrastruktur und Wartung“ (`operations-and-maintenance`) prüft
HTTPS, Neustart, SMTP-Fehler und Wartungszugriff. Ein kürzeres Prüfintervall
für den isolierten SMTP-Dienst lässt weiterhin einen vollen Wiederholungszeitraum
beobachten. Rollen, erhaltene Sitzungen, alte Formulare und Mailtokens bleiben geprüft.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 16 → 16 | 461,5 → 300,7 s (−34,8 %) | 829,76 → 108,75 MiB (−86,9 %) |
| EN | 16 → 16 | 458,0 → 307,2 s (−32,9 %) | 781,66 → 105,35 MiB (−86,5 %) |

Das Paket „Mailwarteschlange, Mailtest und Konfiguration“ (`mail-and-configuration`)
prüft die Warteschlange mit zwei älteren Aufträgen und einem laufenden SMTP-Versand.
Die Stapelgrenzen und die vollständige Matrix der Feldhilfen liegen in bestehenden
JUnit-Tests. Browserprüfungen behalten Vormerkung, sichtbares Ergebnis, Empfängerfehler,
mehrzeilige Testmail, Entwurfsschutz und Speicherung in den passenden Ansichten.
Sieben gezielte JUnit-Fälle zu Stapelgrenzen und Feldhilfen sind grün.
Die Vergleichsläufe enthalten die Korrektur, die das eigene Testkonto nach
dem Bereinigungsfall auch bei einem Fehler entfernt.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 31 → 24 | 995,1 → 496,2 s (−50,1 %) | 2070,31 → 58,82 MiB (−97,2 %) |
| EN | 31 → 24 | 982,7 → 503,4 s (−48,8 %) | 2019,83 → 55,87 MiB (−97,2 %) |

Das Paket „Externe Anmeldeabläufe“ (`external-login-flow`) prüft Google und Microsoft
über den eigenen Anbieter, die unterschiedlichen Sicherheitsnachweise, Verknüpfung,
Kontaktwechsel, Superadmin-Einstellungen und echte Neustarts. Jeder Ablauf läuft
in einer passenden Gerätebreite. Die unterschiedlichen fachlichen Varianten bleiben geprüft.
Der Test wartet bei Ersatzcodes auf die Wertübernahme, bevor er bestätigt.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 33 → 19 | 1377,8 → 580,8 s (−57,8 %) | 1229,57 → 161,38 MiB (−86,9 %) |
| EN | 33 → 19 | 1353,8 → 567,7 s (−58,1 %) | 1176,98 → 155,34 MiB (−86,8 %) |

- [ ] Bei der restlichen Suite prüfen, wo dieselbe kompakte Fehlerdiagnose
  sinnvoll ist. Zusätzliche Browserkontexte, Aufbau und Caches gesondert
  betrachten. Wiederholungen aus Rollen- und Breitenvarianten nur dort
  abbauen, wo die gleichen Verhaltensverträge weiter geprüft werden.

### Noch offene Klassenpakete

- [ ] Zwei-Faktor-Schutz und Tickets
  `TwoFactorBrowserTest`,
  `TwoFactorLifecycleBrowserTest`,
  `TwoFactorPushBrowserTest`

## Lombok – Bestandsanalyse und Umsetzung

Die Bestandsanalyse erfasste alle 613 versionierten Java-Dateien in App, Shared
und Browsermodul. Lombok ist in der App eingerichtet. Die expliziten
Konstruktoren und Zugriffsmethoden der übrigen Module behalten ihren
bestehenden Build-Vertrag.

19 App-Klassen verwenden jetzt das bestehende `@Slf4j`-Muster.
Inhalt der Logmeldungen, Loggernamen und IDE-HTTPS-Startprotokoll sind erhalten.
Neun reine Feldzuweisungskonstruktoren und zehn einfache Getter sind auf
`@RequiredArgsConstructor` beziehungsweise gezieltes `@Getter` umgestellt.
Der dokumentierte Getter für die Seitengrößenauswahl in `CosmosPagination`
bleibt als explizite Komponenten-API lesbar.

Acht JPA-Entitäten verwenden gezielte Annotationen anstelle von `@Data`.
Ihre Textdarstellung enthält nur die interne ID. Konstruktoren, fachliche
Setter, Builder und die bisherige Gleichheitssemantik sind erhalten.

- [ ] Bei der Sichtung entscheiden, ob die Identitätssemantik der JPA-Entitäten
  eine eigene Untersuchung braucht. Änderungen an Gleichheit und Hashwerten
  erfordern eine Prüfung der Verwendungen in Persistenz und Sammlungen.

## JUnit – Aussagekraft und Lesbarkeit

Die Stichprobe umfasst 16 Klassen mit 328 von 3.288 in den lokalen
Surefire-Berichten erfassten Fällen. Parametrisierte Ausführungen sind
mitgezählt. Für die Analyse wurden die Berichte als Inventar und die
Testquellen für die Beurteilung verwendet.

| Klasse und Fälle | Befund für die gemeinsame Sichtung |
| --- | --- |
| `PortalReleaseNotesComponentTest` (7), `ConfirmEmailChangeViewTest` (5) | Die Prüfung des exakten SVG-Pfads und der CSS-Klasse macht die Fälle von Designentscheidungen abhängig. Sichtbare Release-Auswahl, lokalisierte Downloads, ausdrücklicher Bestätigungsklick und verständliche Fehler bleiben klare Verträge. Abschnittsstruktur und Zuordnung der Release-Icons lassen sich mit kleineren, gezielt gewählten Testdaten prüfen. |
| `AccountSettingsComponentTest` (30) | `failedAndConflictingSavesKeepDraftsAndShowTranslatedErrors` wechselt mitten im Test den simulierten Fehler. Konflikt und technischer Fehler als benannte Eingaben mit erwarteter Meldung prüfen. Bei `successUsesReturnedDataAndNewVersionForTheNextSave` die zwei Speichervorgänge behalten und den Versionswechsel sichtbar machen. Den vorhandenen `ComponentTestTree` für gemeinsame Navigation nutzen und Tab-/Dialog-Besonderheiten lokal kapseln. |
| `CosmosSegmentedTabsTest` (3) | Gutes Beispiel für eine kompakte Prüfung. Die Auswahl eines Reiters löst genau eine fachliche Änderung aus. Aktualisierte Beschriftungen erhalten Auswahl und Fokusziel. |
| `ConfigurationCatalogTest` (6) | `startupOnlySecretsNeverBecomeGeneralDatabaseEntriesAndMappingsResolve` prüft für jeden der zwei Schlüssel erneut alle Umgebungszuordnungen. Die vollständige Zuordnung einmal prüfen und die beiden Speichergrenzen separat benannt lassen. |
| `EmailQueueServiceTest` (89) | `developmentAccountsNeverQueueAccountMailFromStaleSnapshots` ruft dieselbe adressierte Mitteilung für jeden Mailtyp erneut auf. Den typunabhängigen Weg einmal prüfen. Die Fallgruppen für Queueaufnahme, SMTP/Retry und Bereinigung getrennt lesbar machen. Vorbedingungen wie aktueller Kontostand und Reihenfolge von Sperre und Eintrag direkt im jeweiligen Fall sichtbar halten. |
| `VerificationServiceTest` (50) | `prepareResend` und `resend` verteilen den gewählten Einstieg über zwei Hilfsmethoden mit String-Verzweigungen. Benannte Varianten für Token, Adresse und Konto verwenden. Doppelsende-Schutz und Ablaufgrenzen bleiben erhalten. Die echte Vorlage und das Escaping sind eigene fachliche Nachweise. |
| `SmtpRejectionExceptionTest` (7), `LogSafetyTest` (5), `EntityLogSummaryTest` (3) | Die Eingaben und die beobachtbare Erwartung sind weitgehend direkt lesbar. Explizite SMTP-Ablehnung, unklarer Ausgang, bereinigte Fehler und sichere Entitätsdarstellung decken unterschiedliche Grenzen ab. |
| `AdminRolePolicyPrincipalSnapshotTest` (7), `CsrfAdmissionTest` (5) | Sicherheitsgrenzen behalten. Benannte Szenarien können die String-Verzweigungen für fehlende Anmeldungen und die drei Login-Einstiege ersetzen. Rotation der Sitzungs-ID und Erhalt des CSRF-Tokens nach der Anmeldung im Test als getrennte Schritte sichtbar machen. |
| `DurableSessionPersistenceTest` (40) | Bei `simultaneousAdmissionsReserveOnlyOneSlot` verdecken Thread-, Request- und Ergebnisaufbau den Vertrag. Die technische Koordination bündeln, beide Anmeldeversuche und das eine vergebene Sitzungsrecht im Haupttest sichtbar lassen. Neustart, Widerruf und parallele Anfragen prüfen eigenständige Fehlerbilder. |
| `AdminAccountVerificationPersistenceTest` (20) | Für `addressChangeQueuesProofUnlessTheStoredAccountIsExempt` erwarteten Status, Mailanzahl und Freigabe in der Falltabelle angeben. Das erneute Senden bei offenem Auftrag bereits gezielt in `duplicateResendKeepsOneMailAndOneActiveLink` nachvollziehen und vor einer Zusammenlegung den Adresswechsel abgleichen. |
| `EmailQueueCleanupPersistenceTest` (32) | `roleRevocationBeforeTheFirstBatchFailsTheQueuedRunWithoutChangingClaims` und `revokedPendingActorFailsInsteadOfUsingTheWorkersMissingPrincipal` prüfen beide widerrufene Rechte vor der Verarbeitung. Der verzögerte Fall kann auch den einzelnen gespeicherten Lauf absichern. Die realen Datenbankprüfungen zu Kontozuständen und Rollback behalten. |
| `AccountLifecycleServicePersistenceTest` (19) | Die beiden Löschtests wiederholen Teile des Aufbaus für Mail, Benachrichtigung und Sitzungen. Der breite Test für eigene, administrative und abgelaufene Löschung kann die noch eigenständigen Erwartungen zum abgelaufenen Sitzungsdatensatz und zur Queueaufnahme übernehmen. SQL-Fixtures nach Fachzweck benennen und Rollback separat prüfen. |

- [ ] Die Fundstellen gemeinsam sichten. Für den Vorher-Nachher-Vergleich
  zuerst zwei UI-Klassen und eine Serviceklasse auswählen. Danach die
  überarbeiteten Klassen gezielt ausführen und die fachlichen Prüfungen vor
  und nach dem Umbau gegenüberstellen.

## Erste Prüfpunkte

| Bereich | Ausgangspunkt | Zu prüfen |
| --- | --- | --- |
| Entwicklungsstart | Eine alte lokale Vorschau-Einstellung hat in IntelliJ die Build-Version der Release-Notizen überschrieben. | Prüfen, ob sich die wirksame Build-Version und die Herkunft einer abweichenden Einstellung bei der Diagnose schneller erkennen lassen. |
| Mobile Bedienung | Für Auswahlaufhebung und Hilfetexte auf Touch-Geräten gibt es bereits [offene Punkte](../../TODO.md#künftige-anwendungsfunktionen). | An konkreten Dialogen und Listen prüfen, welche Aktionen auf schmalen Geräten schwer erreichbar sind und welche bestehenden Komponenten helfen. |
| Ladezeiten | Ticketliste und Benachrichtigungseingang sind mögliche Messpunkte. | Zeiten mit isolierten Testdaten messen und erst anhand der Ergebnisse mögliche Engpässe bewerten. |

Bestätigte Fehler kommen mit ihrem Nachtest in [BUGS.md](../../BUGS.md).
Offene automatisierte Prüfungen bleiben im [Testbedarf](../testbedarf.md).

## Offene Arbeit

- [ ] Prüfpunkte mit konkreten Beobachtungen ergänzen und nach Nutzen und Aufwand einordnen.
- [ ] Die Ergebnisse gemeinsam sichten und die ersten Umsetzungspunkte auswählen.
