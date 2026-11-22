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

## Offenen Testbedarf abschließen

- [ ] Nach dem JUnit-Umbau alle Einträge im [Testbedarf](../testbedarf.md),
  einschließlich wartender Punkte, mit der aktuellen Anwendung und vorhandenen
  Abdeckung abgleichen. Alle sinnvollen und nach den Projektvorgaben umsetzbaren
  Prüfungen abschließen. Ziel ist eine leere Liste, sobald die konkreten
  Hindernisse für weiterhin notwendige Prüfungen geklärt sind.

  - **Automatisieren:** Relevante Lücken auf der passenden Testebene schließen.
    Vorhandene Fälle bevorzugt erweitern und gezielt nachprüfen. Browserfälle in
    DE und EN auf demselben Anwendungsstand prüfen.
  - **Begründet streichen:** Bereits abgedeckte, überholte oder praktisch
    folgenlose Prüfungen aus der Liste nehmen. Im Abschlussreview kurz belegen,
    welche bestehende Prüfung den Ablauf abdeckt oder warum der Eintrag keinen
    ausreichenden Mehrwert bringt.
  - **Gezielt manuell ergänzen:** Einen relevanten Ablauf nur dann in den
    [manuellen Katalog](../manual-tests/README.md) übernehmen, wenn er sich von
    Hand sinnvoller prüfen lässt. Zuerst einen vorhandenen Prüffall ergänzen.
    Einen eigenen Fall nur für einen eigenständigen, wichtigen Prüfzweck anlegen.
  - **Offen lassen:** Wichtige Prüfungen mit konkretem Hindernis im zentralen
    Testbedarf belassen und den Grund sowie die Voraussetzung für die Fortsetzung
    festhalten.

## Texte und Tooltips je Ansicht sichten

Der erste Durchgang hat die deutschen und englischen Oberflächentexte und ihre
Aufrufer sowie vorhandene Tooltips und deaktivierte Aktionen im Java-Code
untersucht. Die folgende Auswertung liefert Vorschläge je Ansicht. Die Wirkung
in der laufenden Anwendung wird beim Vorher-Nachher-Vergleich beurteilt.

Bei einem Themenwechsel einen Absatz oder kurzen Zeilenumbruch erwägen, etwa
zwischen Zustand, Auswirkung und nächstem Schritt. Zusammengehörige Sätze als
Absatz lesen lassen. Kleine Feldhilfen kurz halten. Bei Meldungen mit mehreren
gleichrangigen Punkten prüfen, ob die vorhandene Listenform besser passt.
DE und EN nach Aussage gruppieren. Die Satzgrenzen können je Sprache abweichen.

Tooltips kommen für unklare Icon-Aktionen, abgeschnittene Werte und konkrete
Zustandswechsel infrage. Ein vorhandener sichtbarer Hinweis hat Vorrang. Einen
für die Bedienung nötigen Sperrgrund auch mit Tastatur und Touch erreichbar
machen, etwa als sichtbaren Hinweis am betreffenden Feld oder Button. Der
Sperrgrund im Ticketsystem ist eine Vorlage für Maus und Tastatur. Die allgemeine
Touch-Lösung bleibt ein eigener [TODO-Punkt](../../TODO.md#künftige-anwendungsfunktionen).

### Administration

| Ansicht und Stelle | Kandidaten für Absätze oder kürzere Texte | Tooltip oder Hinweis mit Mehrwert |
| --- | --- | --- |
| Benutzerverwaltung → Filter „Aktiv seit“ | `admin.users.filter.active_since_help` nach dem ersten Satz gliedern. Zuerst erklären, was der Filter einschließt. Danach erklären, wie er aufgehoben wird. | Der Hinweis liegt aktuell im `title` des Filtercontainers. Bei der Sichtung prüfen, ob der Umbruch mit Maus und Tastatur verständlich ankommt. Der Uhrzeit-Picker wird erst bei gültigem Datum aktiv. Bei Bedarf den Schritt „Zuerst Datum wählen“ am Feld erklären. |
| Benutzerverwaltung → Editor und Tabellenaktionen | „Passwort leer lassen“ von den Regeln für ein neues Passwort trennen (`admin.users.password.helper.edit`). Bei Mailaktionen die Nutzung gespeicherter Daten vom Sperrgrund unterscheiden (`admin.users.accountMailActionsHint`). | Bearbeiten und Löschen haben bereits Aktionsnamen. Bei gesperrtem Löschen zwischen eigenem Konto und fehlender Berechtigung für ein Superadmin-Konto unterscheiden. Bei Mailaktionen den konkreten Grund anzeigen, etwa bereits bestätigte Adresse, fehlendes Portalpasswort oder Konto ohne Mailversand. Der allgemeine Hinweis ist bereits vorhanden. |
| Konfiguration → Allgemein, Anmeldung und Sitzungen | Wartungsmodus nach normaler Nutzung, Adminzugang und Auswirkungen auf Registrierung/Reset gliedern. Beim Anmeldeversuchslimit Definition und Sperrverhalten trennen. Bei der Sitzungsgrenze die Erklärung zu gemeinsam genutzten Tabs absetzen. Schlüssel `adminView.config.entry.maintenance_mode.tooltip`, `login_attempts_limit.tooltip` und `max_sessions_per_user.tooltip` aus demselben Bereich. | Die Feldhilfe ist bereits vorhanden. Diese Hinweise gehören in die vorhandene Hilfe. |
| Konfiguration → Mail, Token und Aufbewahrung | Bei Tokenfristen Aufbewahrung und Linkgültigkeit trennen. Bei Inbox- und Historienaufbewahrung Einheit und Bedeutung eines Leerwerts gruppieren. Beim Mailqueue-Retry Wiederholungsregel und unklaren Versand trennen (`email_queue_max_retry.tooltip`). | Bestehende Feldhilfe nutzen. Bei deaktivierter Frist für automatische Queue-Bereinigung auf den zugehörigen Schalter verweisen, falls die Abhängigkeit am Feld schwer erkennbar ist. |
| Konfiguration → Anmeldeanbieter | Freigabe für neue Anmeldungen, Auswirkung auf laufende Sitzungen und Voraussetzungen für betroffene Nutzer gliedern (`admin.providers.hint`, `enableHelp`). In der Feldhilfe für Client-Secret Fundort, Ersetzen und Anzeige gespeicherter Werte trennen. | „Anbieter aktivieren“ ist ohne die benötigten Zugangsdaten gesperrt. Prüfen, ob die derzeitige Feldhilfe dort bereits deutlich genug erklärt, welcher Wert fehlt. |
| Konfiguration → Zwei-Faktor-Schutz | `mfa.inactivity.help` in Frist und Verhalten während der Nutzung gliedern. Bei `mfa.save.hint` Wirksamkeit der Einstellung von der Bestätigung beim Speichern trennen. Beim Entwicklungshinweis Ausnahme und Sicherheitsfolgen getrennt lesbar machen. | Ein sichtbarer kurzer Hinweis kann erklären, wann das Fristfeld aktiv wird. Maßgeblich ist der Schalter zur erneuten Bestätigung nach Inaktivität. |
| Mailwarteschlange → Bereinigungsassistent | Bei `admin.queueResolution.description` trennen, was die Bereinigung abschließt und warum eine bereits angenommene Mail trotzdem eintreffen kann. Bei `admin.queueCleanup.parametersScopeHint` aktuelle Auswahl und später hinzukommende Aufträge absetzen. Bei der Historienhilfe Speicherdauer und erfasste Angaben gliedern. | „Bereinigung starten“ ist bei laufendem oder wartendem Auftrag gesperrt. Die Statuskarte erklärt das bereits. Zusätzliche Hilfe nur erwägen, wenn der Bezug zur Aktion bei schmaler Darstellung schwer erkennbar ist. |
| Mitteilungen → Erstellen und Vorschau | Bei `notifications.recipientsChanged` und `notifications.requestConflict` Zustand und nächsten Schritt auf engem Raum prüfen. Kurze zusammenhängende Meldungen können ein Absatz bleiben. | „Senden“ benötigt eine gültige Vorschau. Die vorhandene Vorab-Hilfe und das Status-Badge zuerst prüfen. Falls der Grund am Button unklar ist, sichtbar erklären, ob die Vorschau erstmals oder erneut geprüft werden muss. |
| Ticketsystem → Liste und Detail | `support.subscriptionHint` nach Beobachten und Benachrichtigung beim Nutzerabschluss gliedern. Bei `support.jump.ticketNumber.hint` Suchumfang und Zurücksetzen der Filter trennen. Im Bestätigungsdialog für Entwicklerkonten die Wirkung und den Ablageort kurz gruppieren (`support.instructionsDevelopmentNotice`). | Der Sperrgrund für „Anleitung senden“ hat bereits einen Tooltip für Maus und Tastatur. Fokusansicht, Rückkehr und Aktualisieren haben ebenfalls einen Tooltip. Für den Filter-Button mit Statuszähler prüfen, ob ein kurzer Hinweis beim Auffinden der Aktion hilft. |

### Portal und Konto

| Ansicht und Stelle | Kandidaten für Absätze oder kürzere Texte | Tooltip oder Hinweis mit Mehrwert |
| --- | --- | --- |
| Postfach und Glockenvorschau | In den Systemmeldungen zu Passwort, E-Mail und Rollen Ereignis, Auswirkungen auf Sitzungen bzw. Oberfläche und nötige Reaktion trennen (`notifications.passwordChangedBody`, `passwordResetBody`, `emailChangedBody`, `rolesChangedBody`). Lesbarkeit in Vorschau und Detail gemeinsam beurteilen. | Die Glocke hat einen zugänglichen Namen mit Zähler. Ein kurzer Tooltip kann die reine Icon-Aktion sichtbarer erklären. Für „Alle als gelesen“ und „Gelesene entfernen“ gibt es bereits Tooltips. Nur bei unklarer Sperre einen Zustandsgrund ergänzen. |
| Persönliche Daten → Profil speichern und Profilbild | In `accountSettings.save.failed` Ergebnis und nächsten Schritt trennen. Im Profilbilddialog Initialenmodus, neuen Zuschnitt und Zeitpunkt des Ersetzens gliedern (`account.avatar.keep.hint`). | Die laufende Speicherung sperrt mehrere Aktionen gemeinsam. Ein Status am Dialog genügt, falls eine Rückmeldung fehlt. Für sichtbare Schließen-Symbole die gemeinsame Entscheidung aus dem Testbedarf verwenden. |
| Kontosicherheit → E-Mail und Passwort ändern | E-Mail-Dialog nach Gültigkeit bis zur Bestätigung und Folgen danach gliedern. Im Passwortdialog aktuelle und andere Sitzungen gegenüberstellen. Erfolgsmeldungen bei Bedarf in Änderung und Sicherheitsfolgen gliedern (`accountSettings.email.dialog.hint`, `accountSettings.password.dialog.hint`, `account.security.password.success`). | Bei ausgeschaltetem Mailversand zuerst prüfen, ob die vorhandene Erklärung für Entwicklungskonten am deaktivierten E-Mail-Button auch erreichbar ist. |
| Kontosicherheit → Anmeldeanbieter und Authenticator | In `external.disconnect.hint` Auswirkungen auf Portalsitzungen von der Aussage zum Anbieterkonto trennen. `mfa.disable.hint` in Folgen des Entfernens und mögliche Sperre durch die 2FA-Regel gliedern. | Der letzte Anmeldeweg hat bereits einen sichtbaren Grund. Beim gesperrten „Authenticator entfernen“ prüfen, ob die jeweilige Ursache eindeutig und per Tastatur oder Touch erreichbar ist. Am Button gibt es bereits Tooltip-Texte. |
| Geräte und Sitzungen | `sessions.management.hint` in Sitzungszählung und Folgen beim Abmelden gliedern. Den Erhalt der aktuellen Sitzung beim passenden Aktionshinweis lassen. | „Andere Sitzungen abmelden“ ist gesperrt, wenn keine andere Sitzung vorhanden ist. Nur bei Bedarf am Sammelbutton erklären. Die aktuelle Sitzung ist bereits als solche gekennzeichnet. |
| Konto deaktivieren oder löschen | In `account.lifecycle.deactivateDescription` die unmittelbare Pause, Reaktivierungsfrist und spätere Löschung trennen. Im Bestätigungsdialog die Folgen vor der Aktion sichtbar lassen. | Die Folgen sind Teil der Entscheidung und gehören in die sichtbare Beschreibung. |
| Wiederherstellungsanfrage → eigene Tickets | Den Hilfsablauf erläutern und den Hinweis zur Grenze der Identitätsprüfung (`support.noUnlock`) als eigenen Absatz absetzen. Den gemeinsam verwendeten Hinweis auch in der Adminansicht ansehen. | Die Auswahl und Abwahl auf Touch bleibt im TODO. Ein Hover-Tooltip wäre dort keine Bedienhilfe. |

### Öffentliche Ansichten und Bestätigungsschritte

| Ansicht und Stelle | Kandidaten für Absätze oder kürzere Texte | Tooltip oder Hinweis mit Mehrwert |
| --- | --- | --- |
| Anmeldung → Sperre und belegte Sitzungen | Bei `login.throttled.message` Sperre und nächsten Schritt trennen. Bei `login.sessions.limit.message` und `sessions.recovery.list.hint` die Aktion zum Freigeben eines Platzes von Hinweisen zu Tabs und gespeicherten Anmeldungen absetzen. | Prüfen, ob „Weiter“ im Schritt zur Sitzungsfreigabe direkt verständlich macht, wann wieder ein Platz frei ist. Die Anweisung soll am Schritt sichtbar sein. |
| Registrierung, Passwort vergessen und Passwort zurücksetzen | In `registrationView.registration.unavailable_message` Betriebszustand und was mit dem Konto passiert ist vom nächsten Schritt trennen. Bei `forgotPasswordView.request_message` Auskunft zum Versand und Tipps bei ausbleibender Mail gliedern. Beim ungültigen Reset-Link den nächsten Schritt absetzen. | Keine zusätzliche Hilfe für die beschrifteten Standardaktionen einplanen. |
| E-Mail bestätigen und Bestätigung erneut senden | Bei erfolgreicher E-Mail-Änderung Ergebnis, erneute Anmeldung und Sicherheitsbenachrichtigung gruppieren. Für `email.verification.wait` zwischen Wartezeit, offenem Versandauftrag und Kontakt zur Administration trennen. Der Text wird auch in der Benutzerverwaltung verwendet. | Hinweise zum erneuten Versand in der sichtbaren Meldung belassen. |
| Zwei-Faktor-Einrichtung und Ersatzcodes | Speicheranweisung und einmalige Anzeige der Codes in `mfa.recovery.storage` gruppieren. Bei `mfa.download.failed` den erhaltenen Zugriff auf die Codes und die nächsten Optionen absetzen. | Kopier-Icons haben bereits Tooltips. „Weiter“ bleibt bis zur Bestätigung der Sicherung gesperrt. Die sichtbare Beziehung zwischen Schalter und Button bei der Sichtung prüfen. Die fehlende Einrichtungsmöglichkeit hat schon einen sichtbaren Hinweis. |
| Wartung und ausstehende Konto-Reaktivierung | Auf der Wartungsseite Status und erlaubten Adminzugang trennen. Beim deaktivierten Konto den Reaktivierungsschritt mit Datum vom Hinweis auf die endgültige Löschung absetzen (`account.reactivationPending.instructions`). | Gesperrte Mailaktionen nur dann mit einer Zusatzhilfe versehen, wenn der Grund im vorhandenen sichtbaren Text fehlt. |

### Umsetzung und Abnahme

- [ ] Wenn die vorrangigen Aufgaben erledigt sind oder dort gerade kein sinnvoller
  nächster Schritt möglich ist, die Vorschläge selbstständig umsetzen. Mit
  „Aktiv seit“, gesperrten Mailaktionen in der Benutzerverwaltung und den
  Sicherheitsmeldungen im Postfach beginnen. Pro geändertem Text oder neuem bzw.
  geändertem Tooltip einen eigenen deutschen Commit erstellen. DE und EN für
  dieselbe Stelle gemeinsam committen.
- [ ] Je Änderung sechs Aufnahmen erstellen: vorher und nachher jeweils auf
  Desktop-, Tablet- und Smartphone-Breite. Je Paar denselben Bildschirmbereich
  im selben Zustand zeigen, bei Sperrgründen also dieselbe deaktivierte Aktion.
  Die Vergleichsbilder auf Deutsch erstellen und Englisch zusätzlich ansehen.
  Wenn Englisch sichtbar anders umbricht, dafür eigene Vergleichsbilder ergänzen.
  Bilder außerhalb von Git im per `runs.directory` konfigurierten
  [Ablageordner](../../browser-tests/README.md#ablageort-lokal-konfigurieren) speichern.
- [ ] Zur Abnahme pro Commit die drei Bildpaare nebeneinander mit Commit-Hash und
  kurzer Erläuterung zeigen. So lässt sich jede Stelle einzeln beurteilen und bei
  Bedarf zurücknehmen. Die vorhandenen visuellen und sprachlichen Prüffälle für
  die Sichtung nutzen.
