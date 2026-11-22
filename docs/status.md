# Prüfstand

## Browser-Vollrunde zur Optimierung vom 22.11.2026

Der saubere Commit `40410bae` auf `feature/optimierung` wurde
mit der gesamten Suite auf Deutsch und Englisch geprüft. Beide Sprachläufe
verwendeten je vier isolierte Worker, 48 Klassen und dasselbe
Anwendungsimage `sha256:dcecd277d15cb1b2022dc854841c60576096c86d58111187def3b41193852fcf`.
Aufbau, Abbau und HTML-Bericht waren
in beiden Sprachen erfolgreich. Die Tabellenwerte stammen aus den vollständigen
Läufen einschließlich der beiden später gezielt nachgeprüften Fehler.

| Sprache | Fälle bestanden | Runner gesamt | Ohne Image-Bau | 20.11. ohne Image-Bau | Kürzer |
| --- | ---: | ---: | ---: | ---: | ---: |
| DE | 285/286 | 48,5 min | 45,9 min | 83,4 min | 45,0 % |
| EN | 285/286 | 46,3 min | 46,3 min | 84,2 min | 45,0 % |

Im deutschen Lauf meldete Chromium beim Neuladen eines der vier Tabs nach dem
isolierten Anwendungsneustart „Not attached to an active page“. Der Test öffnet
jetzt nach dem Neustart die Startseite in denselben Tabs. Er prüft weiterhin beide
Anmeldearten, alle vier Tabs und die Abmeldung nach einem weiteren Neustart.
Der gezielte Nachtest mit `remember-me` am identischen Image war auf Deutsch
(3/3) und Englisch (3/3) erfolgreich.

Im englischen Lauf prüfte der mobile Kalender nach der Jahreswahl auf einen
Tag im Jahr 2025, während der Testbeleg 2030 zeigte. Der Test wartet auf den
sichtbaren ausgewählten Kalendertag und das sichtbare Jahr, bevor er in der
virtuell scrollbaren Liste klickt. Die Wahl des Vorjahres und des Datums
bleibt geprüft. `aura-fields` am identischen Image war auf Deutsch
(1/1) und Englisch (1/1) erfolgreich.

Docker BuildKit erfasste für den einmaligen Image-Bau 2 min 38 s. Die Läufe
enthalten Aufbau, Testausführung, Abbau und Bericht. Der frühere englische
Volllauf vom 20.11. wurde für den Vergleich ebenfalls um seinen Image-Bau
von 2 min 37 s bereinigt. Er umfasste wie der damalige deutsche Lauf 389 Fälle.
Für die frühere Vollrunde fehlen vergleichbare Speicherwerte. In den
separaten 13 Paketvergleichen schrumpften die fertigen Laufordner um
89,2 % (DE) und 89,3 % (EN).

| Sprache | Fertiger Laufordner | Spitze im Laufbaum | Spitze der Worker | Playwright-Temp-Spitze |
| --- | ---: | ---: | ---: | ---: |
| DE | 1950,4 MiB | 1950,4 MiB | 961,0 MiB | 1,86 GiB |
| EN | 1907,3 MiB | 1907,3 MiB | 941,3 MiB | 1,78 GiB |

Die aktuelle Laufablage lag auf `D:`, wie in `runs.directory` eingestellt.
Dateigrößen wurden in Stichproben von etwa 20 s erfasst. Die Worker-Spitze
ist bereits in der Laufbaum-Spitze enthalten. Die separat gemessenen
Playwright-Tempdateien stammen aus dem Windows-Tempordner, die deutsche
Stichprobe dafür begann während des laufenden Tests.

| Weitere Speicherbereiche | DE | EN |
| --- | ---: | ---: |
| Maven-Repository, erste → letzte Stichprobe | 3,22 → 3,22 GiB | 3,22 → 3,22 GiB |
| Installierte Playwright-Browser, erste → letzte Stichprobe | 1,21 → 1,21 GiB | 1,21 → 1,21 GiB |
| Browser-Maven-Target, erste → letzte Stichprobe | 38,7 → 38,7 MiB | 38,7 → 38,7 MiB |
| Docker-Volumes aller Projekte, logische Spitze | 1,087 GB | 1,064 GB |
| Zusätzliche Laufwerksbelegung auf C: | 1,96 GiB | 1,90 GiB |

Die Laufwerksmessung umfasst auch andere Prozesse. Docker meldete die
logischen Größen aller Container, Images, Volumes und des Build-Caches.
Eine isolierte physische Spitze der Docker-VM lässt sich daraus nicht
ableiten. Die Browser-Vollrunde ergänzt die unten dokumentierte Gesamt-QA.

## Anwendungs-JUnit nach der Optimierung vom 22.11.2026

Auf Commit `b18f9787` bestand der Maven-Reactor für App und Shared.
Die regulären Anwendungstests meldeten 3288 bestandene Fälle und
2 übersprungene opt-in HTTPS-Prüfungen in 172 Klassenberichten.
Die Sichtung erfasste alle 173 Java-Dateien mit Testfällen. In 21 Klassen
wurden Fälle gegliedert oder zusammengeführt. Die gezielten Paketprüfungen
ergaben 680 → 672 bestandene Fälle.

| Paket | Geänderte Klassen | Bestandene Fälle vorher → nachher |
| --- | ---: | ---: |
| Oberflächen und Komponenten | 8 | 222 → 222 |
| Dienste ohne Datenbank | 4 | 228 → 229 |
| Persistenz und Transaktionen | 3 | 71 → 70 |
| Sicherheit und Sitzungen | 3 | 52 → 52 |
| Grundlagen und übrige Klassen | 3 | 107 → 99 |

Für die abschließenden Änderungen an Hinweisen und Benachrichtigungen
bestanden 426 gezielte JUnit-Fälle. Die Nachprüfung von Rollenmeldung,
Sitzungsfreigabe und Mitteilungsformular bestand mit 3/3 Fällen pro Sprache.
Die 41 Vorher-Nachher-Vergleiche auf Desktop, Tablet und Smartphone sind
abgenommen. Die Regel für neue Hinweise steht in der
[Theme-Anleitung](theme.md#hinweise-und-warnungen).

## Gezielte Nachweise zum Testbedarf

| Bereich | Nachweis |
| --- | --- |
| Portalneuigkeiten | `presentation` mit 6 bestandenen Fällen je Sprache. NEWS-01 prüft Seitennavigation am Desktop und das Menü bei 320 px, die anonyme Weiterleitung und Download-Sperre, das Öffnen des Archivs per Tastatur sowie Dateiname und UTF-8-Inhalt nach Sprachwechsel. Die Seite bleibt nach aufeinanderfolgenden Downloads bedienbar. |
| Empfängervorschau | `avatar-group` mit 1 bestandenem Fall je Sprache. Der letzte Empfänger ist scrollbar erreichbar. Die Auswahl bleibt beim Scrollen erhalten, Strg+Klick auf eine andere Zeile wechselt die Anzeigeauswahl und lässt die Versandempfänger unverändert. |
| Eigene Wiederherstellungsanfragen | `two-factor-instructions` mit 1 bestandenem Fall je Sprache. Drei echte Anfragen prüfen Enter, Leertaste, Mausklick, Strg+Klick und erhaltene Entwürfe. Die fünf sichtbaren Zeilen bei größeren Beständen sowie der Erhalt von Auswahlzuständen sind im Komponententest und in der bestehenden manuellen Abnahme belegt. |
| Ticketvalidierung und Anleitung | `TwoFactorFlowViewTest` mit 91 bestandenen Fällen. Neu geprüft sind die leere Anfrage und abgelehnte Antworten bei Rechten, Status und Versionskonflikt. Fristgrenze, Mail-Sperre und Polling sind in den vorhandenen Dienst- und Komponententests belegt. Der Browserfall sendet eine Anleitung über den lokalen Testdienst. |
| Konfiguration und Benutzerformular | `ConfigurationBrowserTest` und `UserManagementBrowserTest` prüfen repräsentative Fehler und Wiederholung. Die bestehenden JUnit-Fälle sichern unlesbare Zahlen und Geburtsdaten, Pflichtrollen, 2FA-Fristen und Übersetzung bei erhaltenem Entwurf ab. |
| Native Löschaktionen | Das vorhandene Profilformular prüft das native X. Der erweiterte Ticketfall leert einen mehrzeiligen Entwurf per X und Escape und prüft den erhaltenen Entwurf nach Auswahlwechseln. |

Je Browserpaar kam dasselbe App-Image zum Einsatz. Der Portalablauf und die Ticketprüfung liefen nach
der Korrektur am neuen App-Image. Dazu kamen
8 bestandene Fälle in `PortalReleaseNotesComponentTest`.

Für zusätzliche Schließen-Tooltips und Links in globalen Meldungen gibt es
derzeit keinen Anwendungsfall. Die vorhandenen zugänglichen Aktionsnamen
bleiben abgedeckt. Links und Bilder in Portalnotizen benötigen bei tatsächlicher
Verwendung eine passende Prüfung. Zusätzliche Varianten für native
Browserzustände würden die hier geprüften fachlichen Abläufe wiederholen.

## Große Testrunde vom 20.11.2026

Geprüft wurde der saubere Release-Kandidat `05814927` auf `main`.
Die vorherige vollständig erfolgreiche Testrunde lief auf `486a54c0`.

| Prüfung | Ergebnis |
| --- | --- |
| Root-Reactor mit Produktionsbuild und Coverage | Bestanden |
| Anwendungs-JUnit | 3.270 bestanden, zwei optionale IDE-/Caddy-HTTPS-Prüfungen übersprungen |
| Browser-Helfertests | 143 bestanden |
| Frontend-Offlineprüfungen | 23 bestanden |
| Coverage-, Sonar- und Release-Helfer | 18, 49 und 14 bestanden |
| Lokale Zeilenabdeckung | Anwendung 86,10 %, Shared 100 %. Gemeinsame Coverage-Prüfung bestanden. |
| Java- und CSS-Stilprüfungen | Spotless, Checkstyle, Prettier und Stylelint bestanden |
| Browser Deutsch, gesamte Suite | 389 von 389 bestanden, keine Fehler oder Skips |
| Browser Englisch, gesamte Suite | 389 von 389 bestanden, keine Fehler oder Skips |
| Aufbau, Abbau und HTML-Bericht | In beiden Browserläufen bestanden |

Beide Browserläufe verwendeten je vier isolierte Worker und dasselbe
unveränderte Anwendungsimage
`sha256:8ea12c5422a66073b3827eda12b9a1edaeae1093a75d4e0b25644f4a377b7198`.

## Geprüfte Änderungen

- Die Größenänderung in den Mailformularen und im Mitteilungsentwurf
  einschließlich der Folgeschritte in MAIL-02, MAIL-03 und NOTIFY-01 ist
  in beiden Sprachen bestätigt. Die SMTP-Testkonfiguration wird nach dem
  Wiederherstellen anhand der gespeicherten Werte geprüft.
- Im Vorgangsdetail sind die Aktionen auch bei 320 px erreichbar. Die Tests
  decken Rückkehr und Fokus, Entwürfe auf einer gefilterten Folgeseite,
  Größenänderung und Scrollen im Antwortfeld sowie die Pflichtfeldprüfung ab.
- Die Empfängervorschau schließt gesperrte, deaktivierte und unbestätigte
  Konten aus. Der Versand weist zwischenzeitlich ungültig gewordene Auswahlen zurück. Die
  Empfängerliste, der Rückfokus und die Inbox-Aktionen sind geprüft.
- Mobile Kontokarten und Admin-Benachrichtigungsaktionen wurden bei 390 und
  320 px geprüft. Die Anbieterlogos halten den vorgesehenen Abstand zum
  Text ein. Beim Verlassen des Profilbilddialogs trat der behobene
  JavaScript-Fehler im Nachtest nicht mehr auf.

## Offene Nachweise

Weitere automatisierte Szenarien stehen im [Testbedarf](testbedarf.md).
Reale Anbieter, echter SMTP-Versand und menschliche Sonderprüfungen
stehen im [manuellen Katalog](manual-tests/README.md).

## Sonar

Der Nachscan `eb628641-48b9-4fd3-8b3a-b85183fa183c` für `e7bc4b51` auf `main`
bestätigt 30 Codebehebungen und ein grünes Quality Gate. Zwei Hinweise zur
Vaadin-Basis und zur Konstruktorinjektion der Release-Ansicht sind fachlich
begründet akzeptiert. Der anschließende Abruf zeigt null offene Findings,
null Hotspots und 43 dokumentierte Ausnahmen.

Die geschützte Analyse `e93e1381-ae45-4026-9a37-20f6e4f5949f` für
`05814927` meldet Quality Gate OK, null offene Issues, null offene Hotspots
und 45 bestehende Ausnahmen. Sonar weist 83,8 % Gesamtabdeckung, 86,8 %
Zeilenabdeckung und 74,6 % Zweigabdeckung aus.
