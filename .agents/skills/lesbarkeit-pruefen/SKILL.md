---
name: lesbarkeit-pruefen
description: "Java, eigenes JavaScript und CSS in VaadinSpringApp gezielt oder projektweit auf Lesbarkeit prüfen und auf Auftrag überarbeiten. Für ausdrückliche Lesbarkeitsprüfungen und Lesbarkeitsumbauten verwenden. Normale Änderungsreviews wenden den Codestil direkt auf die geänderten Dateien an."
---

# Lesbarkeit prüfen

## Umfang bestimmen

- Die im Auftrag genannten Dateien, Klassen, Pakete oder Funktionen prüfen.
  Ein Sprachauftrag wie „Prüfe die Java-Lesbarkeit“ begrenzt den Umfang auf diese
  Sprache, „Frontend-Lesbarkeit“ umfasst eigenes JavaScript und CSS. Betroffene
  Aufrufer und Styles bei Bedarf zum Verständnis mitlesen.
- Bei projektweitem Auftrag die versionierten Quellen und zugehörigen Tests in
  den beauftragten Sprachen sichten. Ohne Spracheinschränkung gehören Java,
  eigenes JavaScript und CSS dazu. Java liegt in `app`, `shared` und
  `browser-tests`. Abhängigkeiten und generierte Quellen auslassen. Bei
  Unterbrechungen gesichtete und verbleibende Bereiche im Arbeitsstand festhalten.

## Gemeinsame Prüfung

Einen konkreten Ablauf vom Einstieg bis zum sichtbaren Ergebnis verfolgen. Auf
verständliche Namen, zusammenhängende Arbeitsschritte, erkennbare Zuständigkeiten
und Kommentare zu Gründen oder Verträgen achten. Pro Befund die Fundstelle, das
Verständnisproblem und eine gezielte Verbesserung nennen. Ein reiner Prüfauftrag
endet mit diesen Vorschlägen.

### Java

Den [Java-Codestil](../../../docs/entwicklung.md#codestil) anwenden. Einstiege,
Aufrufer und Methodengrenzen prüfen. Jede Methode im Prüfbereich einschließlich
kurzer Methoden im Zusammenhang lesen. Die [Gliederung in Blöcke](../../../docs/entwicklung.md#gliederung-in-blöcke)
als eigenen Prüfschritt anwenden und fehlende Absätze zwischen Arbeitsschritten
benennen. Die Beispiele aus den Konto- und Sicherheitsansichten in der
Entwicklungsanleitung illustrieren diese Prüfung.

### JavaScript

Den [JavaScript-Codestil](../../../docs/entwicklung.md#javascript-lesbar-schreiben)
anwenden. Zuständigkeit für Zustand, Ereignisse und deren Aufräumen sowie die
Reihenfolge von Fokus, DOM- und asynchronen Änderungen verfolgen. Aufrufer aus
Vaadin und vorhandene Frontendtests im betroffenen Ablauf berücksichtigen.

### CSS

Den [CSS-Codestil](../../../docs/entwicklung.md#css-lesbar-schreiben) anwenden.
Zuständige Datei, Selektoren, Tokens, Zustände und Bildschirmgrößen prüfen.
Auswirkungen von Kaskade, Spezifität und Ladereihenfolge vor einem Umbau klären.

## Überarbeiten

- Nur Stellen ändern, an denen die Überarbeitung das Lesen erleichtert.
  Fallunterscheidungen, Reihenfolge, Seiteneffekte und bestehende Verträge beim
  Prüfen des Diffs nachvollziehen. Erfordert ein Vorschlag eine fachliche Änderung
  oder einen grundlegenden Umbau, ihn gesondert zur Entscheidung nennen und die
  unabhängigen Stellen weiterbearbeiten.
- Die [vorgeschriebenen Stilprüfungen](../../../AGENTS.md#formatierung-und-stilprüfungen)
  für geänderte Dateien ausführen. Bei umgegliederten Abläufen vorhandene passende
  Tests gezielt nutzen. Browserläufe, Sonar und Git-Abschlüsse folgen ihrem Auftrag.
- Gesichteten Umfang, aussagekräftige Vorher-nachher-Stellen, ausgeführte Prüfungen
  und offene Entscheidungen nennen.
