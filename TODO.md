# Offene Aufgaben

## Nächste Umsetzung

- [ ] [Editor und Cosmos-Folgearbeiten](docs/planung/editor-und-cosmos-folgearbeiten.md)
  nach den drei offenen [Browser-Nachtests](docs/testbedarf.md#browser-tests)
  abschließen. Die gemeinsame Sichtung ist abgenommen.

## Zurückgestellte Planungen

- [ ] [Passkey-Planung](docs/planung/passkeys.md) bei einer späteren Freigabe
  erneut gegen den aktuellen Stand prüfen und umsetzen. Planung durchgelesen,
  Umsetzung zurückgestellt; bestehende 2FA beibehalten.
- [ ] [Öffentlichen Testbetrieb](docs/planung/oeffentlicher-testbetrieb.md) später
  auf eigenen Auftrag einrichten. Planung durchgelesen; Anbieter, Domain, SMTP
  und Datenhaltung vor der Bereitstellung entscheiden.

## Künftige Anwendungsfunktionen

- [ ] Vorschautext im Glocken-Overlay und unter „Alle Benachrichtigungen“
  gemeinsam bewerten. Titel und Metadaten mit einer kurzen lesbaren Textzeile
  vergleichen. Reine Bildnachrichten und formatierte Nachrichten berücksichtigen.

- [ ] Nutzen und Aufwand der Rolle GUEST bei späteren Funktionserweiterungen
  erneut bewerten. Ursprünglich für „Als Gast anmelden“ gedacht, aktuell ohne
  konkreten Anwendungsfall für einen solchen Zugang. Vorerst erhalten und keinen
  zusätzlichen Gastablauf bauen. Bei der Bewertung berücksichtigen, ob die Rolle
  Berechtigungen, 2FA-Regeln, Oberflächen und Tests unnötig verkompliziert;
  Beibehaltung, konkrete Nutzung oder Entfernung dann bewusst entscheiden.
  [Aktueller Rollenstand](docs/rollen.md#gast--guest). Keine Nachtaufgabe.

- [ ] Eine Oberfläche für allgemeine Supportanfragen auf dem geplanten Backend
  aufbauen. Den Zugang für nicht mehr angemeldete Benutzer und die nötigen
  Missbrauchsgrenzen in einem späteren Auftrag klären.

## Entwicklungsablauf

- [ ] Codex später gemeinsam in IntelliJ über JetBrains Air ausprobieren.
  Den Chat „Allgemeine Entwicklung“ öffnen und an einer kleinen Aufgabe
  testen, wie sich markierter Code als Kontext mitgeben und der Diff direkt
  in der IDE prüfen lässt. Bei einem passenden Laufzeitfehler auch den
  IntelliJ-Debugger ausprobieren.
- [ ] Auf dem Feature-Branch die relevanten Projektdateien mit SonarQube for IDE
  analysieren, berechtigte Findings beheben und die betroffenen Dateien erneut
  prüfen.

## Menschliche Abnahmen

- [ ] Echte Mobilgeräte, Bildschirmtastatur, Zoom, Tastaturfokus und Screenreader.
- [ ] Verständlichkeit der deutschen und englischen Texte durch einen Menschen.

Anleitungen: [Manuelle Sonderprüfungen](docs/manual-tests/README.md).
Offene automatisierte Testaufgaben: [Testbedarf](docs/testbedarf.md).

Erledigte Aufgaben entfernen; aktuelle Funktionen in der Fachdokumentation beschreiben.
