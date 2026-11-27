# Sonar-Nacharbeit für Release 0.5.0

Ausgangsstand `ef184b8e` auf `main`, Sonar-Analyse `1e6f81e7-5592-4606-97bc-f87e778766a2`.
Das Quality Gate meldet 50 Beanstandungen und 49,5 % Abdeckung im neuen Code bei
geforderten 80 %. Insgesamt sind 52 Findings offen. Die Duplikatgrenze ist erfüllt.

- **Codebefunde.** Transaktionsverträge und Synchronisation in Upload und Tickets
  zuerst prüfen. Danach die übrigen Befunde in Editor, Mitteilungen, Einstellungen
  und Prüfcode beheben. Der Nachscan von `83430b56` meldet 8 offene Befunde
  und keine Bugs. Die verbleibenden Hinweise betreffen Methodenaufteilung,
  Vergleiche für Bilddaten und Tests.
- **Testabdeckung.** Die größten messbaren Lücken im neuen Code nach Funktion
  priorisieren. Vorhandene JUnit- und Frontendtests gezielt ergänzen. Tests sollen
  beobachtbare Ergebnisse einschließlich Fehlerfällen prüfen. Neue Fälle decken
  Downloadberechtigungen, manuelle Bereinigung, Markdown-Werkzeuge, Bildgröße
  und den Ansichtswechsel während eines Uploads ab. Die Abdeckung des neuen Codes
  ist auf 64,6 % gestiegen. Bis 80 % fehlen vor allem Abläufe zum Bearbeiten und
  Anzeigen von Anhängen sowie Fehlerfälle und weitere Zustände des Editors.
- **Release-Nachweis.** Nach lokalem Merge den unveränderten Kandidaten auf
  `main` analysieren. Das Release setzt das bestandene Quality Gate sowie
  vollständige Browserprüfungen in DE und EN auf demselben Image voraus.
