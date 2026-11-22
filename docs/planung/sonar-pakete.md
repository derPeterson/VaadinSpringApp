# Sonar-Bereinigung für 0.2.3

Der Scan von `fceecfba` auf `main` meldet 32 offene Findings und ein rotes Quality
Gate. Die Bereinigung erfolgt auf `feature/sonar-release-0.2.3`.

- Meldungsanzeige, Release-Notizen und Dashboard prüfen. Parser- und UI-Verträge
  mit gezielten JUnit-Fällen absichern.
- Lange Browserfälle in fachlich benannte Prüfschritte gliedern und eindeutige
  Assertions verwenden. Die Browser-Gesamtrunde läuft auf dem Release-Kandidaten.
- Vaadin-Basisklasse, Konstruktorabhängigkeiten und verzögerte Empfängerauflösung
  fachlich beurteilen. Begründete Sonar-Entscheidungen direkt am Finding dokumentieren.
- Code lokal nach `main` übernehmen. Behebungen und Gate mit dem zugeordneten
  Nachscan bestätigen.
