---
name: stitch-entwurf
description: "Eine konkrete Vaadin-Seite als Ausgangspunkt für Google Stitch verwenden und Entwürfe zur gemeinsamen Sichtung aufbereiten. Für ausdrücklich gewünschte Stitch-Entwürfe, nicht für reine CSS-Korrekturen oder eine bereits freigegebene Vaadin-Übernahme."
---

# Stitch-Entwurf

## 1. Die Vaadin-Ausgangsansicht erfassen

- README, AGENTS, [Theme-Anleitung](../../../docs/theme.md) und aktiven Featureplan
  lesen. Zielseite, Aufrufer, Pflichtfelder, Zustände und Berechtigungen prüfen.
  Änderungen und Anzahl der Varianten aus dem Auftrag ableiten.
- Die isolierte Vaadin-Ansicht mit synthetischen Daten in den benötigten Zustand
  bringen. Mit SingleFile temporäres HTML erfassen und lokal prüfen, ob
  Komponenten, Schriften und Styles vollständig gerendert sind. Für
  Anwendungsstarts und Browserprüfungen gelten die Projektfreigaben.

## 2. Die Vorlage an Stitch übergeben

- Verfügbare Werkzeuge und Canvas-Zugriff gemäß der
  [Stitch-Einrichtung](../../../docs/codex-skills.md#stitch-für-entwürfe) prüfen.
  Bei fehlendem Zugriff die unabhängige Vorbereitung fortsetzen. Einen nötigen
  Wechsel zur Webseitensteuerung begründen und vorher abstimmen.
- Vor Upload, Generierung oder Bearbeitung das Zielprojekt und gegebenenfalls
  die Zielseite mit dem Auftrag abgleichen.
- Vor dem Upload auch versteckte Inhalte, Tooltips, Formularwerte und Links
  auf sensible Daten prüfen. Der Stitch-Auftrag umfasst die Übermittlung
  synthetischer Gestaltungsdaten. Echte Konto- und Konfigurationsdaten auslassen.
- Mit dem HTML die relevanten Cosmos-Vorgaben übergeben, etwa dunkler Hintergrund,
  vorhandene Tokens, Inter, Service-Logo, Panels, Bedienelemente, Dialoge und
  ausdrücklich gesetzte Lucide-Icons. Maße und Farben aus Theme-Anleitung und
  CSS übernehmen. Der gewünschte Spielraum soll zu unterscheidbaren Varianten
  führen. Bestehende Funktionen erhalten und zusätzliche Muster kennzeichnen.

## 3. Die gerenderten Varianten vergleichen

- Entwurfsbilder herunterladen und ansehen. Desktop, schmale Darstellung und
  relevante Zustände gezielt beurteilen. Prüfen, ob die Entwürfe im richtigen
  Projekt vorliegen. Bei Bedarf die unveränderten exportierten Entwürfe wie in
  der [Stitch-Einrichtung](../../../docs/codex-skills.md#stitch-für-entwürfe) ablegen.
- Die tatsächlichen Stitch-Varianten mit direkten Links zeigen. Unterschiede,
  einen begründeten Favoriten und die tatsächlich gesichteten Zustände nennen.
  Exportierte Varianten und Ausgangsansicht temporär für die Sichtung aufbereiten.

## 4. Auswahl und Übernahme festhalten

- Die Auswahl und offene Entscheidungen im aktiven Plan festhalten.
- Erst auf Übernahmeauftrag die gewählte Variante in Vaadin einarbeiten.
  Globale Themeänderungen gesondert abstimmen. Für die Übernahme die bestehenden
  Vaadin- und Cosmos-Bausteine verwenden.
