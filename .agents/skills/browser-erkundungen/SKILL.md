---
name: browser-erkundungen
description: "VaadinSpringApp auf ausdrücklichen Auftrag eigenständig im Browser erkunden. Im vereinbarten Bereich und Zeitrahmen aus erreichbaren Zuständen, Aktionen und Eingaben systematisch Bedienfolgen erzeugen und ausführen. Neue Funktionsfehler, Usability-Probleme und Abweichungen vom Cosmos-Design finden. Für appweite und gezielte Erkundungen verwenden."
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

### Fälle erzeugen und automatisch ausführen

1. Die Oberfläche im beauftragten Bereich beobachten und erreichbare Aktionen
   und Zustände erfassen. Nach jedem Testschritt neu erkennen, welche Elemente
   sichtbar oder bedienbar werden. Einen Zustand anhand fachlich relevanter
   Merkmale unterscheiden, etwa Ansicht, Eingaben, Rolle, Auswahl und laufende
   Vorgänge. Flüchtige Werte wie Uhrzeiten aus dieser Einordnung auslassen.
2. Aus diesem Bestand selbst Kombinationen erzeugen. Aus Feldern und Regeln
   sinnvolle Eingabeklassen ableiten, etwa leer, gültig, genau an einer Grenze
   sowie knapp darunter und darüber. Für kleine Variantenmengen alle sinnvollen
   Kombinationen ausführen. Bei großen Mengen zunächst jede erreichbare Aktion
   und jede Grenzklasse abdecken, danach Ausprägungen verschiedener Merkmale
   paarweise kombinieren. Anschließend längere Folgen mit Abbruch, Wiederholung,
   anderer Reihenfolge oder Wechsel zwischen Ansichten, Rollen oder Tabs erzeugen,
   soweit diese erreichbar sind.
3. Die Folgen mit temporärer Browsersteuerung in wiederholbaren Gruppen
   ausführen. Neue Zustände und Aktionen in die weitere Erkundung aufnehmen.
   Unbesuchte Übergänge und auffällige Zustände bevorzugen. Bei großen
   Variantenmengen die Reihenfolge mit einem protokollierten Startwert streuen.
   Vergleichbare Folgen vom selben definierten Ausgangszustand aus starten.
4. Nach relevanten Schritten sichtbare Rückmeldung, Ergebnis und weiteren
   Zustand mit dem Fachvertrag abgleichen. Auch ohne beschriebenen Einzelfall
   prüfen, ob eine Aktion genau einmal wirkt, eine Ablehnung oder ein Abbruch
   die übrigen Eingaben erhält und unterschiedliche Wege zur gleichen Aktion
   dasselbe fachliche Ergebnis liefern. Den Endzustand bei Bedarf an einer
   weiteren Stelle prüfen, etwa nach erneutem Öffnen oder in der Gegenansicht.
   Auffällige Folgen aus demselben Ausgangszustand wiederholen und bis zur
   kleinsten reproduzierbaren Folge kürzen.
5. Bei der Bedienung auch unnötige Klickwege, schwer auffindbare Aktionen und
   unklare Texte erfassen. Sichtbare Abweichungen mit einem vorhandenen
   Cosmos-Gegenstück bei gleicher Fensterbreite vergleichen und möglichst
   belegen.

Bekannte Fehler gezielt nachtesten. Die Erkundungsabdeckung entsteht aus
den im aktuellen Lauf entdeckten Zuständen und Aktionen. Temporäre Folgen nur
als Laufnachweis ablegen. Dauerhafte Browserfälle, vollständige Regressionen
und die große Testrunde haben ihre eigenen Aufträge und Freigaben.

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
  Erreichte Zustände, geprüfte Übergänge und Grenzklassen benennen. Bei Funden
  Eingabevariante, Ausgangszustand, Soll, Beobachtung und gegebenenfalls den
  Startwert protokollieren. Ungeprüfte Kombinationen als offen ausweisen.
  Eine angeforderte Markdown-Zusammenfassung bei den vereinbarten Nachweisen
  ablegen. Den Prüfstand der großen Testrunde dabei erhalten.
