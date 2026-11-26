---
name: browser-erkundungen
description: "VaadinSpringApp auf ausdrücklichen Auftrag eigenständig im Browser erkunden. Geltungsbereich und Zeitrahmen aus dem Auftrag übernehmen, ungewöhnliche Bedienabläufe ausprobieren und Funktionsfehler, Usability sowie Cosmos-Design vergleichen. Auch für ‚Erkunde die Anwendung im Browser‘ und für gezielte Erkundungen einzelner Ansichten verwenden."
---

# Browser-Erkundungen

## Umfang und Ende festlegen

- Ohne Bereichsvorgabe aus den verfügbaren Anwendungsbereichen zufällig eine
  Auswahl treffen und die gewählten Bereiche festhalten. Die Reihenfolge
  anhand der Beobachtungen anpassen und weitere Bereiche wählen, wenn sich
  die bisherigen erschöpft haben.
- Bei einem ganzen Bereich seine Unterbereiche erfassen. „Erkunde die
  Konfiguration“ umfasst die Konfigurationsgruppen. „Erkunde das Ticketsystem“
  umfasst die verfügbaren Tickettypen und ihre Rollen. Bei „Erkunde die
  Upload-Konfiguration“ oder einem angegebenen Tickettyp dort bleiben.
- Bei fester Dauer das vereinbarte Zeitfenster nutzen. Bei wenig Zeit weniger
  Abläufe vollständig prüfen und die noch offenen Varianten benennen. Bei
  „bis ich mich zurückmelde“ bis zur Rückmeldung weiterarbeiten. Bei „bis das
  Kontingent endet“ das verfügbare Kontingent zwischen Prüfgruppen berücksichtigen.
  Ohne Zeitvorgabe oder bei einem offenen Zeitrahmen ist ein Abschluss möglich,
  sobald keine sinnvollen neuen Varianten mehr vorhanden sind. Bereits geprüfte
  Abläufe nur bei Nachtests oder bei einer neuen Kombination wiederholen.

## Die Anwendung eigenständig bedienen

Vor dem Start die [Testanleitung](../../../docs/tests.md), die
[Projektregeln](../../../AGENTS.md#9-tests-und-ausführungsfreigaben) und die
[Browser-Testanleitung](../../../browser-tests/README.md#isolation) beachten.
Die ausdrücklich beauftragte Erkundung umfasst die direkte Browserbedienung im
vereinbarten Umfang. Erstellung und Prüfung dieses Skills lösen keinen Lauf aus.
Eigene isolierte Anwendungsdaten, Testkonten und Dienste verwenden. Den lokalen
Ablageort aus `browser-tests/local.properties` für Nachweise verwenden.

1. Den erwarteten Ablauf einmal durchspielen. Danach Eingaben, Abfolge,
   Rollen, Fensterbreiten und Zustand variieren. Aus einer Beobachtung
   jeweils eine nächste Frage für die Browserbedienung ableiten.
2. Realistische Grenz- und Fehlerfälle ausprobieren. Beispiele sind das
   Wechseln des Tabs während einer Aktion, zwei parallele Entwürfe, ein
   Wiederholungsversuch nach unterbrochener Übertragung, Rückkehr aus einem
   Dialog, Werte am Limit und derselbe Vorgang mit einer anderen Testrolle.
   Den Ablauf bis zum beobachtbaren Ergebnis verfolgen, etwa die Anzeige
   beim Empfänger oder einen erneuten Upload nach der Bereinigung.
3. Auf unnötige Klickwege, schwer auffindbare Aktionen und unklare Texte
   achten. Lesbarkeit, Karten, Buttons und Dialoge mit einem vorhandenen
   Cosmos-Gegenstück bei gleicher Fensterbreite vergleichen. Für einen
   sichtbaren Fund nach Möglichkeit Aufnahmen der beiden Ansichten sichern.

Vorhandene Tests und bekannte Fehler dienen als Ausgangspunkte. Die große
Testrunde, wiederholbare Browser-Suites und vollständige Regressionen haben
ihre eigenen Aufträge und Freigaben.

## Funde und Übergabe

- Bestätigte Fehler mit Ausgangszustand, Schritten, Erwartung und beobachteter
  Auswirkung festhalten. Klare Fehler im vereinbarten Änderungsumfang beheben
  und den konkreten Ablauf nochmals prüfen. Offene bestätigte Fehler gehören
  in [BUGS.md](../../../BUGS.md), fehlende automatisierte Prüfungen in den
  [Testbedarf](../../../docs/testbedarf.md). Bei grundsätzlichen Fragen zu
  Ablauf oder Gestaltung einen bebilderten Vorschlag vorlegen.
- Beginn und Ende mit Zeitzone, Grund für das Ende, geprüfte Kombinationen,
  bestätigte Fehler, behobene und nachgeprüfte Fehler, Usability- und
  Designvorschläge sowie offene Varianten berichten. Wiederholungen als
  Nachtest ausweisen. Zeiten für Korrekturen und Erkundung unterscheiden.
  Eine angeforderte Markdown-Zusammenfassung bei den vereinbarten Nachweisen
  ablegen. Den Prüfstand der großen Testrunde dabei erhalten.
