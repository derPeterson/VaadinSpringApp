---
name: aenderungen-pruefen
description: "Den uncommittierten Stand von VaadinSpringApp vor einem Zwischencommit prüfen, klare Befunde im Auftrag beheben und eine deutsche Commit-Message liefern. Auch bei 'Gib mir eine Commit-Message' verwenden. Bei beauftragtem Commit den geprüften Umfang committen. Reine Textwünsche, Beispiele und Arbeiten an dieser Anleitung lösen keinen Review aus."
---

# Änderungen prüfen

## Auftrag und Ergebnis

| Auftrag | Umfang |
| --- | --- |
| „Nur die Commit-Message“ | Eine deutsche Message aus dem vereinbarten Stand ableiten. |
| „Gib mir eine Commit-Message“ oder „Review mit Commit-Message“ | Den Stand wie unten beschrieben prüfen und die Message liefern. |
| „Review und committe“ | Den Stand prüfen und den vereinbarten Umfang mit der deutschen Message committen. |

Eine ausdrückliche Commit-Freigabe für das aktuelle Arbeitspaket gilt auch für
seinen Review. Einschränkungen im aktuellen Auftrag haben Vorrang. „Nur die
Commit-Message“, „nur lesen“, „nur diese Dateien“ und „keine weiteren Tests“
begrenzen jeweils die Arbeit. Offene oder bereits vorliegende Prüfnachweise benennen.

## 1. Tatsächlichen Zwischenstand prüfen

- `README.md` und `AGENTS.md` beachten. Git-Branch, Arbeitsstand und Umfang prüfen.
  Standard ist der vollständige uncommittierte Änderungsstand: gestagte/ungestagte
  Änderungen sowie relevante neue nicht ignorierte Dateien. Geheimnisse und
  generierte Daten gemäß Projektregeln auslassen, fremde Änderungen erhalten.
- Bei eingeschränktem Umfang nur die genannten Dateien oder den vereinbarten
  gestagten Stand prüfen. Index und Arbeitsbaum bis zum Commit-Auftrag getrennt halten.
- Den Diff und nötige betroffene Aufrufer/Verträge lesen. Bei einer Featurearbeit
  den freigegebenen aktuellen Umfang berücksichtigen. Der Zwischencommit muss
  nicht das gesamte Feature abschließen; aktive Pläne nicht voreilig löschen.
- Wenn nichts geändert ist, das sagen. Keine Änderung oder Commit-Message erfinden.
  Bei mehreren unabhängigen Themen sinnvolle getrennte Commit-Vorschläge nennen,
  ohne selbst Dateien oder Index umzuräumen.

## 2. Bewusster zweiter Blick

- Verhalten und Fehlerfälle hinterfragen: Berechtigungen, Eingabegrenzen,
  Transaktionen, Nebenwirkungen und relevante Sicherheits-/Sitzungsverträge.
  Sonar- oder Vollscans sind nicht automatisch Teil dieses Reviews.
- Alle geänderten Java-Klassen und eigenen JavaScript- und CSS-Dateien einzeln
  auf Lesbarkeit prüfen. Die in [AGENTS.md](../../../AGENTS.md#5-lesbarkeit-und-codestil)
  verlinkten Sprachregeln anwenden: in Java Namen, Typen und Kontrollfluss, bei
  JavaScript Zustand und Ereignisse, in CSS Selektoren, Kaskade und Zuständigkeit.
  Befunde auf den beauftragten Umfang begrenzen.
- Kommentare/Javadoc ergänzen, wenn sie wichtige Voraussetzungen, Rückgabewerte,
  Seiteneffekte, Fehlerfälle oder besondere Verträge erklären. Selbsterklärenden
  Code nicht mit formelhaften Kommentaren wiederholen. Keine starren Methoden-
  längen, künstlichen Hilfsmethoden oder allgemeinen Stilumbauten erzwingen.

### Build, Regressionen und Dokumentation

- Bei Modul-/Buildänderungen den Root-Reactor und betroffene Verbraucher prüfen:
  Anwendung/Frontend unter `app/`, Shared-JAR und Browser-Testcode unter ihren Modulen.
  Stilprüfung zentral mit `-N`; generierte `target/`-Verzeichnisse einschließlich
  `coverage-report/target/` müssen ignoriert bleiben. Bei Coverageänderungen den
  gemeinsamen Prüfer samt Offline-Regressionen verwenden, nicht Sonar automatisch starten.
- Prüfen, ob passende Regressionen existieren und Dokumentation, Übersetzungen,
  Ressourcen und aktive Aufgaben zum tatsächlichen Verhalten passen. Auf den
  Änderungsumfang fokussieren, keine zusätzliche Projektbereinigung eröffnen.
- Bei fachlich abgeschlossenen Funktionen die DE-/EN-Einträge unter `Unreleased`
  in `CHANGELOG.md` auf Vollständigkeit und Nutzereffekt prüfen. Kosmetik und interne
  Wartung aus den Benutzerneuigkeiten heraushalten; kein automatischer Release.

## 3. Kleine Korrekturen und passende Nachweise

- Überschaubare fachlich klare Fehler, wichtige Dokumentationslücken und sinnvolle
  Lesbarkeitsverbesserungen im Umfang direkt beheben. Bei fremden Änderungen nicht
  unbesehen Inhalte überschreiben. Größere Umbauten, neue Funktionen oder grundlegende
  Vertragsentscheidungen gezielt mit dem Benutzer klären.
- Eine unbeantwortete größere Frage bleibt offen; unabhängige Teile können geprüft
  werden. Bekannte wesentliche Probleme vor dem Commit-Vorschlag nennen und den
  Zwischenstand nicht als bedenkenlos fertig ausgeben.

### Prüfbelege und offener Testbedarf

- Bereits erfolgreiche Prüfungen am unveränderten Stand berücksichtigen. Nach
  eigenen Korrekturen vorgeschriebene Formatierungs-/Stilschritte und erforderliche
  gezielte Regressionen ausführen. Keine vollständige QA nach jeder Commit-Anfrage.
- Bei geändertem CSS die Prettier-/Stylelint-Nachweise gemäß den
  [zentralen Prüfvorgaben](../../../AGENTS.md#5-lesbarkeit-und-codestil) prüfen;
  nach eigenen CSS-Korrekturen erneut ausführen.
- Stand der Testbelege prüfen: getestet wurde der tatsächlich ausgeführte Quellstand,
  nicht automatisch ein nur teilweise gestagter Index. Liegt eine Korrektur noch
  ungestagt oder außerhalb des gewählten Umfangs, dies ausdrücklich sagen; nichts
  heimlich nachstagen oder in der Message als bereits enthalten ausgeben.
- Sinnvolle noch nicht geprüfte automatisierte Lücken nach `docs/testbedarf.md`
  übernehmen. Browserrunden nur bei entsprechender Freigabe; weder sie noch die
  große Testrunde automatisch starten. Keine echten Mails oder Entwicklerdaten verwenden.
- Abschließend den eigenen finalen Diff und `git diff --check` prüfen. Nach einer
  weiteren Rückmeldung den Vorschlag auf die tatsächlich neue Version abstimmen.

## 4. Commit und Rückmeldung

- Bei beauftragtem Commit zuerst vorhandene gestagte Änderungen mit dem Auftrag
  abgleichen. Nur den geprüften Umfang stagen. Ist nur der Indexstand beauftragt,
  ihn mit `git diff --cached` prüfen. Liegt der gesamte Index im Auftrag, für
  den Commit keine Pfade übergeben. Ein Commit mit Pfadangaben kann den Inhalt
  der Arbeitsdatei einschließlich ungestagter Änderungen übernehmen.
- Fremde Änderungen und ihren Indexzustand erhalten. Falls der vorgesehene Commit
  fremde Änderungen mitnehmen würde, das Hindernis vorab klären. Abschließend
  den vorgesehenen Commit-Diff sowie `git diff --cached --check` prüfen.
  Nach dem Commit das Ergebnis und den verbleibenden Arbeitsstand verifizieren.

- Kurz erklären, was sich fachlich geändert hat, welche zusätzlichen Korrekturen
  dieser Review ergab und welche Prüfungen tatsächlich ausgeführt/vorhanden sind.
  Offene Fragen, Risiken und nicht ausgeführte Tests klar nennen. Ohne Ausführung
  keinen erfolgreichen Test behaupten.
- Zum Schluss eine kopierbare deutsche Commit-Message für den gewählten finalen
  Umfang liefern, gemäß Projektregel in abgeschlossener Form. Keine Pläne oder
  noch nicht enthaltenen Änderungen als fertige Arbeit beschreiben.
- Keinen zusätzlichen Review-Bericht, Plan oder datierte MD-Datei anlegen. Erkannte
  offene Testarbeit bleibt allein in der zentralen Testbedarfsliste.
- Ein aktives Feature kann nach dem Zwischencommit auf demselben Branch weitergehen.
