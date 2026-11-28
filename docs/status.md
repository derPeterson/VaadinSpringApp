# PrÃ¼fstand

## Release 0.5.0 vom 28.11.2026

Der lokale Tag `v0.5.0` zeigt auf `9b78e7ca4db1d7d7f68dc68fb3b2601bccc28bf7`.
Das fÃ¼r diesen Stand geprÃ¼fte JAR hat die SHA-256-PrÃ¼fsumme
`0f4d946d9e8a2d3eb644925028e041129d710599a44c6775d30b6b663a39d02a`.
Der isolierte Start lieferte HTTP 200. Die BrowserlÃ¤ufe verwendeten das Image
`sha256:18ce55706501642beb3ead0e88c956d9a91ff473cb81c1642ed46357a2fc8874`.

| PrÃ¼fung | Ergebnis |
| --- | --- |
| Produktionsbuild und gemeinsame Java-Coverage | Bestanden. Zeilenabdeckung Anwendung 86,64 %, Shared 100 % |
| Anwendungs-JUnit | 3.528 bestanden, zwei optionale HTTPS-PrÃ¼fungen Ã¼bersprungen |
| Browser-Helfertests | 145 bestanden |
| JavaScript-Offlinetests | 75 bestanden |
| Offline-Tests fÃ¼r Coverage, Sonar und Release | 19, 50 und 15 bestanden |
| StilprÃ¼fungen | Spotless, Checkstyle, Prettier und Stylelint bestanden |
| Volltest Deutsch | 304 von 305 im ersten Lauf. Der offene Fall bestand im Nachtest mit fÃ¼nf von fÃ¼nf FÃ¤llen |
| Volltest Englisch | 305 von 305 bestanden |
| Aufbau, Abbau und Berichte | In beiden Volltests und im Nachtest bestanden |
| SonarQube | Quality Gate grÃ¼n, 80,7 % Abdeckung im neuen Code und keine offenen Befunde oder Hotspots |

Sonar-Analyse `7e94d122-ebf0-47d6-b226-b33cb1450180` gehÃ¶rt zum Release-Commit.
Der Vergleichsstand `ef184b8e` lag bei 52 offenen Befunden und 49,5 % Abdeckung
im neuen Code. Die 42 vorhandenen Sonar-Ausnahmen blieben erhalten.

### Umfang und deutscher Nachtest

ZusÃ¤tzliche Regressionen prÃ¼fen die Wiederherstellung von EntwÃ¼rfen, verspÃ¤tete
UploadausgÃ¤nge nach einem Entwurfswechsel, das Entfernen von Anhangsverweisen,
Downloadberechtigungen, die manuelle Bereinigung und die Vorschau von AnhÃ¤ngen.
Die EditorprÃ¼fungen decken auÃŸerdem GrÃ¶ÃŸenwahl, Markdown-MenÃ¼s, den Wechsel
der Schreibansicht und das Weiterschreiben nach einem Dateilink ab.

Bei `SEC-LINK-01A` erschien der Titel der Startseite im deutschen Volltest
innerhalb von fÃ¼nf Sekunden noch nicht. Der Fall erreichte den eigentlichen
PrÃ¼fschritt zur Kontosperre erst im gezielten Nachtest. Dort bestand er mit
unverÃ¤ndertem Quellstand und demselben Image.

### Laufzeit und Ablage

Die vier isolierten Testumgebungen benÃ¶tigten je Sprache einschlieÃŸlich Aufbau
und Abbau rund 67 Minuten auf Deutsch und 62 Minuten auf Englisch. Der einmalige
Imagebau beanspruchte rund drei Minuten im deutschen Lauf. Die vorige
vergleichbare Vollrunde dauerte rund 60 beziehungsweise 61 Minuten.
Der deutsche Laufordner belegt 2,27 GiB, der englische 2,16 GiB. Der beobachtete
Belegungsanstieg auf dem Laufwerk lag einschlieÃŸlich Abschluss bei rund
2,35 beziehungsweise 2,17 GiB. Die Nachweise liegen in der konfigurierten
Browser-Ablage.

Automatisierte FolgeprÃ¼fungen stehen im [Testbedarf](testbedarf.md).
Menschliche SonderprÃ¼fungen stehen im [manuellen Katalog](manual-tests/README.md).
