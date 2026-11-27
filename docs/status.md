# Prüfstand

## Große Testrunde zu Editor und Anhängen vom 27.11.2026

Die beiden Volltests und die gezielten Nachtests verwendeten vier beziehungsweise
eine isolierte Umgebung am selben Anwendungsimage.
`sha256:c577450fe5a2b332bb031ad3eaa0c0b811243f3ddf299991391b99ad469303df`
gehört zum geprüften Anwendungsstand `fa40a2a0`.

| Prüfung | Ergebnis |
| --- | --- |
| Produktionsbuild und gemeinsame Java-Coverage | Bestanden. Zeilenabdeckung Anwendung 83,60 %, Shared 100 % |
| Anwendungs-JUnit | 3.485 bestanden, zwei optionale HTTPS-Prüfungen übersprungen |
| Browser-Helfertests | 145 bestanden |
| JavaScript-Offlinetests | 51 bestanden |
| Offline-Tests für Coverage, Sonar und Release | 19, 50 und 15 bestanden |
| Stilprüfungen | Spotless, Checkstyle, Prettier und Stylelint bestanden |
| Editor und Anhänge | 16 von 16 Fällen je Sprache am selben Image bestanden |
| Volltest Deutsch | 303 von 305 im ersten Lauf. Beide offenen Fälle im Nachtest bestanden |
| Volltest Englisch | 305 von 305 bestanden |
| Browser-Aufbau, -Abbau und Bericht | In beiden Volltests und beiden Nachläufen bestanden |

Der deutsche Volltest dauerte rund 60 Minuten, der englische 61 Minuten.
Die Nachweise liegen in der lokal konfigurierten Browser-Ablage.

### Deutsche Browser-Nachtests

- `MFA-20` schreibt den nächsten Vermerk, sobald die öffentliche
  Antwort im Verlauf und das leere Eingabefeld sichtbar sind.
  Der Nachlauf der Ticketansichten bestand mit zwei Fällen.
- `MFA-16` verwendet für den erwarteten Seitentitel dieselbe
  Wartezeit wie für die erste Aktion im Browserkontext.
  Der Nachlauf der Zwei-Faktor-Lebenszyklen bestand mit drei Fällen.

### Eigenständige Browser-Erkundung

Gezielte Vorprüfungen deckten zwei 20-MB-Dateien in getrennten Tabs bei 50 MB
Budget, die Bytegrenze in Chromium und Edge, das Wiederverwenden nach Löschen
ohne F5 und zehn Einfügepositionen für Dateilinks in beiden Editormodi ab.
Beim Download schloss sich der Dateibetrachter. In der Bereinigung blieb
die Benutzerauswahl bei einem Klick in den Dialog offen. Beide Abläufe
wurden korrigiert und sind in den Editorfällen beider Sprachen abgedeckt.

Nach den Volltests wurden 90 Kombinationen aus verfügbaren Formatierungsaktionen,
beiden Editormodi, Textvarianten und drei Fensterbreiten geprüft. In zwölf
Kombinationen aus beiden Rollen, drei Breiten und beiden Schreibansichten
blieb die Vollbildhöhe beim Öffnen der Anhänge stabil. Dazu kamen vier
Uploads im mobilen Ticketvollbild, Einzel- und Gesamtauswahl im
Bereinigungsverlauf sowie 1, 25, 99,9 und 100 % Bildgröße bei drei Breiten.
Der Wert 0 % ließ den bisherigen Wert erhalten.

Die gemessene Browserphase dafür lag zwischen 06:40:06 und 06:51:40 MEZ.
Darauf entfielen rund zehn Minuten Browserläufe einschließlich der
Wiederholungen zur Eingrenzung. Die vorherigen Vorprüfungen liefen separat.
Für PDF wurde aus einer erzeugten Datei extrahierter Text verwendet.
Für OnlyOffice und Notepad++ wurden Zwischenablageinhalte simuliert.

Die spätere Sichtung hat zwei Details geklärt. Im Vollbild darf die
Werkzeugleiste mit „Minimieren“ mitscrollen. Die Schreibfläche behält ihre Höhe.
In schmalen Dateiansichten wird die Info so platziert, dass das Dateisymbol
sichtbar bleibt. Die [Theme-Dokumentation](theme.md) beschreibt die Darstellung.

### Sonar und offene Nachweise

Das Quality Gate der verfügbaren Sonar-Analyse von `main` ist grün.
Für diesen Feature-Stand liegt keine eigene Sonar-Analyse vor.
Automatisierte Nachprüfungen stehen im [Testbedarf](testbedarf.md).
Gemeinsame Abnahmen und manuelle Sonderprüfungen stehen im
[manuellen Katalog](manual-tests/README.md).
