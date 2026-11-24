---
name: release-erstellen
description: "Einen ausdrücklich gewünschten lokalen VaadinSpringApp-Release vorbereiten, prüfen, taggen und auf den nächsten Snapshot weiterstellen. Nicht bei Zwischencommits, bloßen Versionsfragen, Skill-Erstellung oder automatischer Featureabnahme starten."
---

# Release erstellen

README, AGENTS, BUGS, docs/testbedarf.md, docs/status.md und die
[Release-Anleitung](../../../docs/releases.md) lesen. Tatsächlichen Branch,
sauberen Arbeitsstand und vorhandene `vX.Y.Z`-Tags prüfen. Fremde Änderungen erhalten.

## Umfang und Vorschau

Der ausdrückliche Release-Auftrag erlaubt die nötigen eigenen lokalen
Kandidaten-/Snapshotcommits und einen neuen annotierten Release-Tag. Keine Tags
verschieben oder ersetzen. Push, Registry-Veröffentlichung, Deployment und Änderungen
an bestehenden Daten sind gesonderte Aufträge. Ein Releaseauftrag allein ersetzt
keine fachliche Abnahme und erlaubt nicht automatisch die große Browserrunde.

1. `scripts/release/release.py preview` ausführen. Letzten echten Release,
   unveröffentlichte funktionale Änderungen und abgeschlossene Featurepläne gemeinsam
   beurteilen; Commitzahl und Layoutkorrekturen bestimmen keine Versionsnummer.
2. Vorgeschlagene Version und Begründung nennen. Explizite Versionswünsche beachten;
   bei einem neuen wesentlichen Kompatibilitätsbruch die Entscheidung erfragen.
   Nach dem ersten `0.1.0` kleine Korrekturen als Patch behandeln.
   Weicht die gewählte Versionsbasis vom aktuellen Snapshot ab, zuerst die
   Projektversionen aller fünf POMs gemeinsam auf diesen Snapshot setzen, prüfen
   und separat committen. Keine Bibliotheksversionen ändern; danach erneut die
   Vorschau prüfen. `prepare` erhöht die Basis nicht selbst.
3. Vor `prepare` die DE-/EN-Notizen unter `Unreleased` prüfen. Vorgesehene
   Highlight-Karten müssen in beiden Sprachen dieselben Neuerungen beschreiben
   und dem [Format der Notizen](../../../docs/releases.md#notizen-und-artefakt) folgen.
   Für jede vorgesehene Icon-Zuordnung die `nav-icon`-Namen in beiden Sprachen
   mit dem `AppIcon` der betroffenen Seitennavigation oder Ansicht abgleichen.
   Die administrativen Einträge und Hinweise zum Betrieb zwischen DE und EN
   abgleichen. Prüfen, dass gemischte Ausgaben auch für gewöhnliche Portalnutzer
   einen verständlichen Titel und eine passende Einleitung haben.
   Danach bei passendem sauberen Snapshotstand `prepare --version X.Y.Z` ausführen.
   Der Helfer aktualisiert alle Projekt-POMs und DE-/EN-Notizen; er committet nicht.
   Den tatsächlichen Diff reviewen und den Kandidaten lokal committen.

## Prüfung und Markierung

### Prüfnachweise dem Kandidaten zuordnen

Schon vor dem Kandidatenbuild die [QA-Freigabe](../../../docs/releases.md#qa-freigabe)
als Prüfliste verwenden. Kandidatencommit und JAR-Prüfsumme zuordnen, die beiden
Browserläufe am selben Image belegen und das Quality Gate der Sonar-Analyse
für genau diese Revision nachweisen.

4. Den Kandidaten mit dem Root-Reactor und den vorgesehenen Prüfungen absichern.
   Vorhandene erfolgreiche Belege übernehmen, wenn sie zum Kandidaten gehören.
   Fehlende oder veraltete Nachweise für den tatsächlichen Stand nachholen.
   Falls eine nötige Gesamt-QA nicht freigegeben ist, die fehlende Freigabe
   benennen. Den vorhandenen Runner verwenden.

### Artefakt, Tag und Snapshot

5. `verify` prüft das ausführbare JAR auf Version, saubere Git-Revision und SHA-256.
   Den Nachweis gemäß [QA-Freigabe](../../../docs/releases.md#qa-freigabe)
   erst nach tatsächlich erfolgreichen Prüfungen eintragen.
   `verify` allein bestätigt keine bestandenen Tests.
6. Erst dann `tag` ausführen.
   Genau das geprüfte JAR wird lokal aufbewahrt und seine
   Revision annotiert markiert. Tag, Commit, SHA-256 und Manifest nachlesen.
   Bei Teilerfolg prüfen, ob nur das Artefakt vorbereitet oder der Tag schon erzeugt
   wurde; keine fremden Dateien löschen und keinen bestehenden Tag überschreiben.
7. Direkt am getaggten Stand `next` ausführen und die nächste Patch-Snapshotversion
   separat committen. Der Release bleibt unverändert wiederherstellbar.

Erledigte Featurepläne und Testeinträge erst nach den jeweiligen Nachweisen entfernen.
Dokumentationsabschluss und nächster Snapshot dürfen nach dem getesteten Releasecommit
folgen; nicht behaupten, dass dieser neue Entwicklungsstand bereits dieselbe QA hatte.
Kurz Version, Tag, Artefakt/Prüfsumme, wirkliche Prüfungen und verbleibende Grenzen nennen.
