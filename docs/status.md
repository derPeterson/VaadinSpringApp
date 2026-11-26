# Prüfstand

## Große Testrunde zu Editor und Anhängen vom 26.11.2026

Die Volltests liefen mit je vier isolierten Testumgebungen am Anwendungsstand
`65f8c97c` und demselben Image
`sha256:1a4264705658521730ba188f2b1d02f198cc8fab5ddefb72ac34dbb5a3f240eb`.
Die Nachläufe verwendeten dieselbe Anwendung und die überarbeiteten Browserfälle.

| Prüfung | Ergebnis |
| --- | --- |
| Produktionsbuild und gemeinsame Java-Coverage | Bestanden, Anwendung 84,19 % Zeilenabdeckung, Shared 100 % |
| Anwendungs-JUnit | 3.481 bestanden, zwei optionale IDE-/Caddy-HTTPS-Prüfungen übersprungen |
| Browser-Helfertests | 145 bestanden |
| JavaScript-Offlinetests | 50 bestanden |
| Offline-Tests der Coverage-, Sonar- und Release-Helfer | 19, 50 und 15 bestanden |
| Stilprüfungen | Spotless, Checkstyle, Prettier und Stylelint bestanden |
| Gezielte Editor-Browsertests | 15 von 15 auf Deutsch und 15 von 15 auf Englisch am Stand `63853a0f` |
| Volltest Deutsch | 299 von 304 im ersten Lauf, fünf betroffene Fälle im Nachlauf bestanden |
| Volltest Englisch | 302 von 304 im ersten Lauf, beide betroffenen Fälle im Nachlauf bestanden |
| Browser-Aufbau, -Abbau und Bericht | In beiden Volltests bestanden |

### Browser-Nachläufe

Die Browser-Helfer warten nach Anmeldung oder Neustart auf die gerenderte
Oberfläche. Der Ticketfall prüft die Übernahme des eingegebenen Entwurfs
beim Wechsel zum internen Vermerk vor dem Speichern. Der Offline-Speichertest
lädt die Konfiguration frisch, nachdem die Offline-Ansicht verlassen wurde.
So lässt sich von einem späteren Wiederholungsversuch des Browsers unabhängig
prüfen, welcher Wert gespeichert war.

- Deutsch: `MFA-13`, `MFA-16`, `MFA-20`, `OPS-01` und `STATUS-02` bestanden.
  Der Ticketpunkt `MFA-24` bestand außerdem in einem eigenen Lauf ohne die
  zuvor erzeugten Tickets der Pagination-Tests.
- Englisch: `MFA-20` und `CONFIG-06` bestanden. Die Konfigurationssuite
  am Stand `cd54752d` bestand in beiden Sprachen mit je 14 von 14 Fällen.

Die anfänglichen Volltests und die Nachläufe zusammen enthalten für jede
Sprache einen erfolgreichen Nachweis für alle 304 ausgewählten Fälle auf
demselben Anwendungsimage.

### Browserlaufzeit

Der deutsche Volltest dauerte 77 Minuten, der englische 60 Minuten.
Die Nachweise liegen in der lokal konfigurierten Browser-Ablage.

### Browser-Erkundung und Nachtests

Die eigenständige Erkundung lief am 26.11.2026 von 22:01:57 bis 23:01:32
MEZ mit 101 verschiedenen Fällen. Die Browsersteuerung variierte unter
anderem Upload-Wege, Ansichten, Bildschirmbreiten, Konfigurationswechsel,
gleichzeitige Entwürfe und Berechtigungen. Im Testordner
`editor-folgeerkundung-20261126` liegen das Erkundungsprotokoll und
Bildbelege zu den Cosmos-Vergleichen.

Eine abgewiesene Dateiendung nannte pauschal 5 MB, obwohl 22 MB
konfiguriert waren. Die Meldung verweist jetzt auf die gültigen Angaben
unter „Anhänge“. In der schmalen Glockenvorschau brachen Trennpunkt und
Anhangszahl getrennt um. Trennpunkte bleiben jetzt bei ihrem jeweiligen
Metadatenwert.

Die genaue Reproduktion mit Rückmeldung im Panel und als Benachrichtigung
sowie die Umbruchprobe bei 320, 390, 480 und 820 px bestanden auf dem
korrigierten Anwendungsstand `71926666`. Ebenfalls bestanden 207 gezielte
JUnit-Prüfungen und die Editor-Suite mit je 15 von 15 Fällen auf Deutsch
und Englisch. Beide Sprachen liefen auf demselben korrigierten Image
`sha256:813131dc1bd77bbe7d99376db3a5edca8d0a8f5f690883cb1663dd8db70de039`.

### Sonar und offene Nachweise

Die vorhandene Sonar-Analyse von `main` meldet ein grünes Quality Gate.
Auf dem Feature-Stand wurde kein Sonar-Scan ausgeführt.
Offene automatisierte Prüfungen stehen im [Testbedarf](testbedarf.md).
Reale Anbieter, echter SMTP-Versand und menschliche Sonderprüfungen stehen
im [manuellen Katalog](manual-tests/README.md).
