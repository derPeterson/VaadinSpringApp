# Sonar-Nacharbeit für Release 0.5.0

Ausgangsstand `ef184b8e` auf `main`, Sonar-Analyse `1e6f81e7-5592-4606-97bc-f87e778766a2`.
Das Quality Gate meldet 50 Beanstandungen und 49,5 % Abdeckung im neuen Code bei
geforderten 80 %. Insgesamt sind 52 Findings offen. Die Duplikatgrenze ist erfüllt.

- **Codebefunde.** Transaktionsverträge und Synchronisation in Upload und Tickets
  zuerst prüfen. Danach die übrigen Befunde in Editor, Mitteilungen, Einstellungen
  und Prüfcode beheben. Der zweite Nachscan von `9b98e75c` meldet einen
  verbliebenen Hinweis im Prüfcode und keine Bugs. Der betroffene Test
  verwendet jetzt eine separat angelegte Attrappe für den Upload-Request.
- **Testabdeckung.** Die größten messbaren Lücken im neuen Code nach Funktion
  priorisieren. Vorhandene JUnit- und Frontendtests gezielt ergänzen. Tests sollen
  beobachtbare Ergebnisse einschließlich Fehlerfällen prüfen. Neue Fälle decken
  Downloadberechtigungen, manuelle Bereinigung, Markdown-Werkzeuge, Bildgröße
  und den Ansichtswechsel während eines Uploads ab. Die Abdeckung des neuen Codes
  ist auf 79,3 % gestiegen. Ergänzte Prüfungen für fehlgeschlagene Uploads,
  Benachrichtigungsvorschau und Markdown-Menüs decken weitere Abläufe ab.
- **Release-Nachweis.** Nach lokalem Merge den unveränderten Kandidaten auf
  `main` analysieren. Das Release setzt das bestandene Quality Gate sowie
  vollständige Browserprüfungen in DE und EN auf demselben Image voraus.
