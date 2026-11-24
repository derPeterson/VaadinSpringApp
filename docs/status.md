# Prüfstand

## Große Testrunde für Release 0.4.0 vom 24.11.2026

Geprüft wurde der saubere Kandidat `3415e039` auf `main`. Die vollständigen
Browserläufe prüften die Portalnotizen mit der sichtbaren Version `0.4.0` und
dem Markdown-Download in beiden Sprachen.

| Prüfung | Ergebnis |
| --- | --- |
| Produktionsbuild und gemeinsame Java-Coverage | Bestanden, Anwendung 86,85 % Zeilenabdeckung, Shared 100 % |
| Anwendungs-JUnit | 3.369 bestanden, zwei optionale IDE-/Caddy-HTTPS-Prüfungen übersprungen |
| Browser-Helfertests | 145 bestanden |
| JavaScript-Offlinetests | 35 bestanden |
| Offline-Tests der Coverage-, Sonar- und Release-Helfer | 19, 50 und 15 bestanden |
| Stilprüfungen | Spotless, Checkstyle, Prettier und Stylelint bestanden |
| Browser Deutsch und Englisch | Je 291 von 291 bestanden, keine Fehler oder Skips |
| Browser-Aufbau, -Abbau und HTML-Bericht | In beiden Sprachen bestanden |

Die drei dauerhaften Editorfälle decken den Versand nach der Vorschau,
die mobile Ticketantwort sowie Höhe, Vollbild, Feldhilfe und Löschen beim
Wechsel zwischen Markdown und formatierter Ansicht ab. Die Anwendungstests
prüfen Formatkonvertierung, Ticketrechte und Versionskonflikte. Die gezielten
Nachtests für Profilüberlauf, letzte Aktivität, Benachrichtigungen und SMTP
waren in beiden Sprachen ebenfalls erfolgreich.

### Browserlaufzeit und Speicher

Beide Läufe verwendeten je vier isolierte Worker, 48 Klassen und dasselbe Image
`sha256:880236c6cf24c376223de1504abd8ff5dfe18a4dd51b6a25fb0260c82d489c92`.
Das Image wurde im deutschen Lauf gebaut und im englischen wiederverwendet.

| Sprache | Fälle | Runner gesamt | Bei 0.3.0 | Fertiger Laufordner | Bei 0.3.0 | C: Stichprobenspitze | D: Stichprobenspitze |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| DE | 291/291 | 56,3 min | 51,5 min | 2.067,1 MiB | 1.971,4 MiB | 2,12 GiB | 1,01 GiB |
| EN | 291/291 | 53,1 min | 47,5 min | 2.001,7 MiB | 1.893,1 MiB | 2,49 GiB | 0,97 GiB |

Der Docker-Buildschritt für den Maven-Produktionsbuild dauerte 166,4 Sekunden.
Die Suite enthält drei zusätzliche Editorfälle. Die Vollrunden dauerten
gegenüber 0.3.0 rund fünf Minuten länger pro Sprache. Der Mehrbedarf lässt
sich aus den verfügbaren Gesamtwerten keinem einzelnen Test zuordnen.
Die Laufordner liegen am konfigurierten Ablageort auf D:. Die Laufwerkswerte
sind Stichproben im Abstand von ungefähr 20 Sekunden. Sie erfassen auch
gleichzeitige Systemaktivitäten. Kürzere Spitzen können fehlen.

## Sonar zum Release-Kandidaten

Die Analyse `79487774-1325-4742-88e4-919bae05d3dc` für `3415e039` meldet
ein grünes Quality Gate, null offene Findings und null Sicherheits-Hotspots.
Sie erfasst Java, eigenes JavaScript und Cosmos-CSS. Java-Abdeckung stammt aus
JaCoCo und die JavaScript-Abdeckung aus LCOV. Sonar weist 84,2 % Gesamtabdeckung,
87,3 % Zeilenabdeckung und 74,9 % Zweigabdeckung aus.

Der vorangehende Scan des integrierten Stands `deb0da40` erreichte 84,1 %
Abdeckung für neuen Code. Die offenen Findings des ersten Scans wurden im
Code behoben. Die 42 bestehenden Ausnahmen blieben unberührt.

## Offene Nachweise

Offene automatisierte Prüfungen stehen im [Testbedarf](testbedarf.md).
Reale Anbieter, echter SMTP-Versand und menschliche Sonderprüfungen stehen
im [manuellen Katalog](manual-tests/README.md).
