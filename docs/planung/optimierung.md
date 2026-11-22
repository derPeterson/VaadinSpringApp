# Optimierung

## Ziel

Die optimierten Browserläufe in einer Vollrunde bestätigen, die Anwendungs-JUnit-
Tests paketweise überarbeiten und anschließend den offenen Testbedarf abschließen.
Text- und Tooltip-Verbesserungen dienen als Zusatzaufgabe, sobald die vorrangigen
Punkte abgearbeitet sind oder dort gerade kein sinnvoller nächster Schritt möglich ist.

## Vorrangig: Browserläufe wieder alltagstauglich machen

Die Erfahrungswerte am Entwicklungsrechner liegen bei rund 20–30 GB je
Sprachlauf und drei bis vier Stunden für eine grüne Runde in DE und EN.
Mit Korrekturen und Nachtests am offenen Testbedarf wurden rund 120 GB
zusätzliche Daten und 13 bis 15 Stunden beobachtet. Der letzte dokumentierte
Gesamtlauf umfasste 389 Browserfälle je Sprache. Wiederholte Abläufe je
Gerätebreite, erneuter Datenaufbau und Erfolgsbelege haben die gemessenen
Vergleichsläufe verlängert und vergrößert. Für den lokalen Release `0.2.1`
wurde auf ausdrückliche Freigabe die Gesamt-QA ausgesetzt.
`0.2.2-SNAPSHOT` ist die Basis für die Optimierung. Mit der abgeschlossenen
Browser-Vollrunde gilt wieder der reguläre [Release-Ablauf](../releases.md#qa-freigabe).

Ziel sind höchstens 60 Minuten pro Sprache für einen grünen Lauf auf dem
Entwicklungsrechner. Den einmaligen Image-Bau separat ausweisen. Als Sparziel
60–80 % weniger Aufwand anstreben und Laufzeit sowie Speicher getrennt gegen
vergleichbare Läufe messen. Die Zahl der Testfälle ergibt sich aus der
benötigten Abdeckung.

Die 48 Testklassen sind paketweise auf Deutsch und Englisch geprüft.
Repräsentative Gerätebreiten decken die responsive Bedienung ab. Rollen,
Zugriffsschutz, echte Testmails, Fristen und Neustarts bleiben abgedeckt.
Die Messvergleiche zeigen pro Klasse, welche Abläufe zusammengeführt,
welche Darstellungsdetails entfallen und welche Fachregeln die
JUnit-Prüfungen übernehmen.

- [x] Die optimierte Suite auf demselben Image vollständig auf Deutsch und
  Englisch geprüft. Die beiden in der Vollrunde aufgefallenen Fälle nach
  Korrektur in den betroffenen Suiten je Sprache bestätigt. Laufzeiten und
  Speichermessungen stehen im [Prüfstand](../status.md#browser-vollrunde-zur-optimierung-vom-22112026).
- [x] Den Release-Ablauf mit Gesamt-QA, Coverage und grünem Sonar-Gate
  wiederhergestellt und die Übergangsausnahme entfernt.
- [x] Die 13 alten Paketablagen unter `browser-tests/runs/optimierung/`
  nach der Auswertung aufgeräumt (39,7 GiB Dateidaten). Die
  zusammengefassten Klassenmessungen und die Belege der aktuellen Vollrunde
  liegen im konfigurierten Ablageort.

### Ergebnisse der Browser-Arbeit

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

Die Laufordnergrößen messen die gespeicherten Ergebnisse inklusive Berichten.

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

Das Paket „Zwei-Faktor-Schutz und Tickets“ (`two-factor-and-tickets`) prüft
Einrichtung, Anmeldung, Wiederherstellung, Ausgabe der Ersatzcodes, Berechtigungen,
Ticketentwürfe und Live-Aktualisierung. Ablauf- und Neustartprüfungen bleiben
mit ihrer echten Wirkung erhalten. Wiederholungen über Gerätebreiten und
gestalterische Messwerte wurden reduziert.

| Sprache | Grüne Fälle vorher → nachher | Laufzeit | Abgeschlossener Laufordner |
| --- | ---: | ---: | ---: |
| DE | 45 → 26 | 2535,0 → 1414,7 s (−44,2 %) | 3664,10 → 452,83 MiB (−87,6 %) |
| EN | 45 → 26 | 2541,2 → 1410,3 s (−44,5 %) | 3610,34 → 437,31 MiB (−87,9 %) |

#### Summe der 13 Paketmessungen

Der Pilot verwendet ein eigenes Vergleichsimage und ist separat dokumentiert.
Die Tabelle summiert die gezielten Läufe. Die vollständige Suite hat eine andere
Verteilung der Klassen auf die Worker und eigene Aufbauzeiten.

| Sprache | Fälle vorher → nachher | Summe der Laufzeiten | Summe der Laufordner |
| --- | ---: | ---: | ---: |
| DE | 354 → 251 | 171,2 → 91,2 min (−46,8 %) | 17,30 → 1,87 GiB (−89,2 %) |
| EN | 354 → 251 | 169,5 → 90,6 min (−46,6 %) | 16,57 → 1,78 GiB (−89,3 %) |

## Lombok – abgeschlossen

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

**Entscheidung:** `equals()` und `hashCode()` der JPA-Entitäten bleiben bewusst
unverändert. Wenn ein Fachablauf prüfen muss, ob zwei bereits gespeicherte
Objekte dieselbe Datenbankzeile repräsentieren, kann er ihre IDs direkt
vergleichen. Die Prüfung des Ticketbesitzers verwendet bereits diesen Ansatz.

## JUnit – Aussagekraft und Lesbarkeit

Die Ausgangsstichprobe umfasste 16 Klassen mit 328 von 3.288 in den lokalen
Surefire-Berichten erfassten Fällen. Parametrisierte Ausführungen sind mitgezählt.
Für die Analyse dienten die Berichte als Inventar und die Testquellen zur Beurteilung.

Im Pilot wurden `ConfirmEmailChangeViewTest`, `AccountSettingsComponentTest`
und `EmailQueueServiceTest` gezielt umgebaut. Bestätigungsfälle prüfen ihre
Meldungen und Aktionen. Speicherkonflikt und technischer Fehler sind auf DE und EN
getrennt benannt. Die adressierte Mitteilung für ein Entwicklerkonto wird einmal
geprüft. Die Prüfung pro Mailtyp bleibt für die kontogebundene Queueaufnahme
erhalten. Alle 124 Ausführungen vor und 127 nach dem Umbau waren erfolgreich.

| Klasse und Fälle | Befund für die gemeinsame Sichtung |
| --- | --- |
| `PortalReleaseNotesComponentTest` (7) | Sichtbare Release-Auswahl und lokalisierte Downloads sind die fachlichen Verträge. Abschnittsstruktur und Zuordnung der Release-Icons lassen sich mit kleineren, gezielt gewählten Testdaten prüfen. |
| `AccountSettingsComponentTest` (32) | Bei `successUsesReturnedDataAndNewVersionForTheNextSave` die zwei Speichervorgänge behalten und den Versionswechsel sichtbar machen. Den vorhandenen `ComponentTestTree` für gemeinsame Navigation nutzen und Tab-/Dialog-Besonderheiten lokal kapseln. |
| `CosmosSegmentedTabsTest` (3) | Gutes Beispiel für eine kompakte Prüfung. Die Auswahl eines Reiters löst genau eine fachliche Änderung aus. Aktualisierte Beschriftungen erhalten Auswahl und Fokusziel. |
| `ConfigurationCatalogTest` (6) | `startupOnlySecretsNeverBecomeGeneralDatabaseEntriesAndMappingsResolve` prüft für jeden der zwei Schlüssel erneut alle Umgebungszuordnungen. Die vollständige Zuordnung einmal prüfen und die beiden Speichergrenzen separat benannt lassen. |
| `EmailQueueServiceTest` (90) | Die Fallgruppen für Queueaufnahme, SMTP/Retry und Bereinigung getrennt lesbar machen. Vorbedingungen wie aktueller Kontostand und Reihenfolge von Sperre und Eintrag direkt im jeweiligen Fall sichtbar halten. |
| `VerificationServiceTest` (50) | `prepareResend` und `resend` verteilen den gewählten Einstieg über zwei Hilfsmethoden mit String-Verzweigungen. Benannte Varianten für Token, Adresse und Konto verwenden. Doppelsende-Schutz und Ablaufgrenzen bleiben erhalten. Die echte Vorlage und das Escaping sind eigene fachliche Nachweise. |
| `SmtpRejectionExceptionTest` (7), `LogSafetyTest` (5), `EntityLogSummaryTest` (3) | Die Eingaben und die beobachtbare Erwartung sind weitgehend direkt lesbar. Explizite SMTP-Ablehnung, unklarer Ausgang, bereinigte Fehler und sichere Entitätsdarstellung decken unterschiedliche Grenzen ab. |
| `AdminRolePolicyPrincipalSnapshotTest` (7), `CsrfAdmissionTest` (5) | Sicherheitsgrenzen behalten. Benannte Szenarien können die String-Verzweigungen für fehlende Anmeldungen und die drei Login-Einstiege ersetzen. Rotation der Sitzungs-ID und Erhalt des CSRF-Tokens nach der Anmeldung im Test als getrennte Schritte sichtbar machen. |
| `DurableSessionPersistenceTest` (40) | Bei `simultaneousAdmissionsReserveOnlyOneSlot` verdecken Thread-, Request- und Ergebnisaufbau den Vertrag. Die technische Koordination bündeln, beide Anmeldeversuche und das eine vergebene Sitzungsrecht im Haupttest sichtbar lassen. Neustart, Widerruf und parallele Anfragen prüfen eigenständige Fehlerbilder. |
| `AdminAccountVerificationPersistenceTest` (20) | Für `addressChangeQueuesProofUnlessTheStoredAccountIsExempt` erwarteten Status, Mailanzahl und Freigabe in der Falltabelle angeben. Das erneute Senden bei offenem Auftrag bereits gezielt in `duplicateResendKeepsOneMailAndOneActiveLink` nachvollziehen und vor einer Zusammenlegung den Adresswechsel abgleichen. |
| `EmailQueueCleanupPersistenceTest` (32) | `roleRevocationBeforeTheFirstBatchFailsTheQueuedRunWithoutChangingClaims` und `revokedPendingActorFailsInsteadOfUsingTheWorkersMissingPrincipal` prüfen beide widerrufene Rechte vor der Verarbeitung. Der verzögerte Fall kann auch den einzelnen gespeicherten Lauf absichern. Die realen Datenbankprüfungen zu Kontozuständen und Rollback behalten. |
| `AccountLifecycleServicePersistenceTest` (19) | Die beiden Löschtests wiederholen Teile des Aufbaus für Mail, Benachrichtigung und Sitzungen. Der breite Test für eigene, administrative und abgelaufene Löschung kann die noch eigenständigen Erwartungen zum abgelaufenen Sitzungsdatensatz und zur Queueaufnahme übernehmen. SQL-Fixtures nach Fachzweck benennen und Rollback separat prüfen. |

### Geplante Arbeitspakete

Der abgenommene Pilot liefert die Kriterien für die vollständige Sichtung der
JUnit-Tests im Anwendungsmodul. Jede reguläre Testklasse einem Paket zuordnen und
klassenweise prüfen. Bereits klare, fachlich eigenständige Fälle bleiben bestehen.
Bei Doppelungen vor dem Streichen prüfen, welcher Test dieselbe Erwartung und
dieselben relevanten Fehlergrenzen abdeckt. Die Anzahl der Tests ergibt sich aus
den geprüften Verträgen.

1. **Oberflächen und Komponenten.** In `views` und `ui` mit Kontoeinstellungen
   und Portalneuigkeiten beginnen. Meldungen, Aktionen, Fokus und Sprachwechsel
   dort prüfen, wo sie zum Ablauf gehören. Exakte Designwerte der visuellen
   Abnahme überlassen. Bestehende Hilfen für die Komponentensuche wiederverwenden.
2. **Dienste ohne Datenbank.** Mit Mailwarteschlange, Verifikation und
   Konfigurationskatalog beginnen. Benannte Eingaben und erwartete Ergebnisse
   sichtbar halten. Identische Teilprüfungen aus Varianten herauslösen. Fachlich
   unterschiedliche Grenzwerte, Vorlagen und Fehlerreaktionen erhalten.
3. **Persistenz und Transaktionen.** Mit Kontoverifikation, Queuebereinigung und
   Kontolebenszyklus beginnen. Gemeinsam genutzte Testdaten verständlich benennen.
   Zusammenlegungen anhand der tatsächlichen Datenbankwirkungen prüfen. Rollback,
   Sperren, Konkurrenz und Zustandswechsel als eigene Verträge erhalten.
4. **Sicherheit und Sitzungen.** Anmeldung, Rollen, Zwei-Faktor-Schutz und CSRF
   nach ihren erlaubten und abgelehnten Abläufen prüfen. Technische Koordination
   bündeln und die fachliche Erwartung im Test sichtbar lassen. Neustart, Widerruf,
   Sitzungsrotation und parallele Anmeldungen jeweils absichern.
5. **Grundlagen und übrige Klassen.** Konfiguration, Textkatalog, Hilfsklassen,
   Datenmodell und übrige reguläre Anwendungstests vervollständigen. Einfache
   passende Prüfungen (etwa `LogSafetyTest`) als Beispiele beibehalten.

### Paketprüfungen

| Paket | Geänderte Klassen | Bestandene gezielte Fälle vorher → nachher | Im Review bestätigt |
| --- | ---: | ---: | --- |
| Oberflächen und Komponenten | 8 | 222 → 222 | Versionswechsel beim zweiten Profilspeichern, lokalisierte Downloads und Fehler beim Anlegen, Bearbeiten oder Löschen bleiben geprüft. Die Komponentensuche wird gemeinsam genutzt. Die feste Symbolzuordnung aus der Anbieteransicht entfällt. |
| Dienste ohne Datenbank | 4 | 228 → 229 | Verifikations- und Reset-Einstiege sind benannt. Konfigurationszuordnungen werden einmal geprüft. Queuefehler vor dem Versand und bei der Adminmeldung behalten eigene Fälle. |
| Persistenz und Transaktionen | 3 | 71 → 70 | Die gemeinsame Löschprüfung deckt abgelaufene Sitzungen, Kontodaten und die tatsächliche Bestätigungsmail ab. Adresswechsel, gesperrter Nachversand, Rollback und Rechteentzug bleiben eigenständig geprüft. |
| Sicherheit und Sitzungen | 3 | 52 → 52 | Fehlende Anmeldung und unzulässige Anmeldedaten sind getrennt. CSRF- und Sitzungsrotation bleiben für drei Einstiege geprüft. Zwei gleichzeitige Anmeldungen erhalten in Summe genau einen Platz. |
| Grundlagen | 3 | 107 → 99 | Eingaberegeln werden zentral an Grenzfällen geprüft. Die UI-Prüfung bestätigt die gemeinsame Regelverwendung. Docker-Zuordnungen für Dienstname und Basis-URL stehen als benannte Eingaben in der Falltabelle. |

- [x] Die Pakete nach Freigabe umsetzen. Je Paket die betroffenen Klassen vorher
  und nachher gezielt ausführen. Im Review die erhaltenen fachlichen Prüfungen,
  entfernte Doppelungen und Änderungen der Fallzahl gegenüberstellen.
- [x] Zum Abschluss die reguläre Anwendungs-JUnit-Suite ausführen und das
  Ergebnis gegen die gesichteten Klassen abgleichen. Browserläufe und echter
  Mailversand gehören zu ihren eigenen Prüfaufträgen.

Alle 173 Java-Dateien mit Testfällen wurden den Arbeitspaketen zugeordnet und
je Klasse gesichtet. 21 Klassen wurden geändert. Die gezielten Läufe kamen
zusammen auf 680 → 672 bestandene Fälle. Der Anwendungs-Gesamtlauf ergab
3288 bestandene Fälle und 2 optionale HTTPS-Skips.

## Offener Testbedarf – abgeschlossen

Die neue Abdeckung und die Gründe für entfallene Einträge stehen im
[Prüfstand](../status.md#gezielte-nachweise-zum-testbedarf). Der
[Testbedarf](../testbedarf.md) ist leer. Bestehende manuelle Prüffälle gelten
weiter. Der Katalog brauchte keinen zusätzlichen Fall.

## Texte und Tooltips je Ansicht sichten

Die Filterhilfe „Aktiv seit“, der Sperrhinweis zum Passwort-Reset bei ausstehender
E-Mail-Bestätigung und die Absätze in „Passwort geändert“ sind visuell abgenommen.

Für die erneute Sichtung wurden alle 19 Vaadin-Routen, die Unteransichten und
gemeinsamen Komponenten gegen je 1.210 deutsche und englische Katalogschlüssel
abgeglichen. Je Sprache wurden 40 Aufrufe im Headless-Browser protokolliert.
Weiterleitungen wurden als solche erfasst. Die befristeten Testdaten ermöglichten
zusätzlich unter anderem Wartung, ausstehende E-Mail-Bestätigung, Kontoreaktivierung,
die Bestätigung einer Adressänderung und Ticketbeobachtung. Die Quelltextsichtigung
ergänzt Zustände, die in diesen Abläufen nicht ausgelöst wurden.

| Bereich | Geprüfte Ansichten und Zustände | Ergebnis der Sichtung |
| --- | --- | --- |
| Einstieg und Anmeldung | Öffentliche Startseite und Weiterleitung von `/`, Anmeldung, Registrierung, externe Registrierung mit abgelaufenem Vorgang, Passwort vergessen und Reset mit ungültigem Link | Neutrale Antwort beim Passwort-Reset bleibt erhalten. Anmeldesperre, Sitzungslimit und ungültiger Link erhalten klarere Handlungshinweise. In der eingeschränkten Sitzungsverwaltung ist das Freigeben eines Platzes deutlich beschrieben. |
| Öffentliche Sicherheitsseiten | Verifikation, ausstehende E-Mail-Bestätigung, Adresswechsel, Reaktivierung, deaktiviertes Konto, Wartung und Zwei-Faktor-Einstieg | Wartezeit, Reaktivierungsfrist und Wartungsaktionen sind verständlicher. Bei deaktiviertem Konto stehen Reaktivierungsschritt und Löschfrist im Hinweis. |
| Portal | Startseite, „Was ist neu?“, Postfach und Sicherheitsmeldungen im Detail | Die Systemmeldungen zu Passwort-Reset, Adress- und Rollenwechsel trennen Ergebnis und Auswirkungen. Sicherheitsmeldungen nennen den nächsten Schritt bei einem unberechtigten Vorgang. |
| Mein Konto | Persönliche Daten, Passwort- und E-Mail-Dialog, Anmeldeanbieter, Kontoaktionen, Geräte und Sitzungen, Wiederherstellungsanfrage | E-Mail-Dialog, Deaktivierung, Passwort-Rückmeldung und Sitzungsübersicht sind klarer gegliedert. Die Beschriftung des Sitzungslimits passt für jede Platzzahl. Der kurze Passwortdialog erklärt die Folgen für die aktuelle und andere Sitzungen bereits direkt. |
| Administration | Dashboard, Benutzerverwaltung mit Filter und Editor, Mail-Test, Ticketsystem und Mitteilungserstellung | Der Passwort-Hinweis im Editor und die Voraussetzung für die Uhrzeiteingabe sind deutlicher. Der Hinweis zur Ticketbeobachtung trennt Benachrichtigungsanlässe. Die Klartext-Hilfe im Mail-Test ist einmal sichtbar und zusätzlich als zugängliche Feldbeschreibung vorhanden. |
| Konfiguration | Allgemein, Sicherheit, Kontoverwaltung, Anmeldeanbieter, Zwei-Faktor-Schutz, Token, Benutzerstatus, Benachrichtigungen, Absender, SMTP, Mailwarteschlange und Bereinigungsassistent | Feldhilfen trennen Voraussetzungen, Wirkung und Ausnahmen. Die Bereinigung benennt den Umfang des laufenden Auftrags und erklärt, welche Angaben die Historie erfasst. Die bestehenden Eingaberegeln bleiben am Feld. |

Die Wiederherstellungsanfrage zeigt die Grenze der Identitätsprüfung bereits in
einem eigenen Hinweis. Im Mitteilungsentwurf erklären die Vorschau und der
sichtbare Status, wann erneut geprüft werden muss. Für diese Stellen ergibt
sich aus der Sichtung kein zusätzlicher Text.

Anmeldevarianten mit echten externen Anbietern und seltene technische
Fehlermeldungen wurden im Code abgeglichen. Die Browserbilder stammen aus
isolierten Abläufen mit Testkonten.

### Visuelle Abnahme – abgeschlossen

Die 23 direkt freigegebenen Punkte der ersten Sichtung und alle 41 Nachvergleiche
in Deutsch und Englisch auf Desktop, Tablet und Smartphone sind abgenommen.
Die Nachvergleiche decken die Rückmeldungen aus dem Sammelticket und weitere
Funde in Feldhilfen, Warnkästen und Systemmeldungen ab. Sie liegen im konfigurierten
Ablageordner unter `hinweisabstaende-20261122/vergleiche.html`.
Die Regel für künftige Texte steht in der [Theme-Anleitung](../theme.md#hinweise-und-warnungen).

Die allgemeine Tooltip-Bedienung auf Touch-Geräten bleibt eine eigene
[Aufgabe im TODO](../../TODO.md#künftige-anwendungsfunktionen).
