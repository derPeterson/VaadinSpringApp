# Versionierung und lokale Releases

## Version und Entwicklungsstand

Root, App, Shared, Browsermodul und Coverage-Berichtsmodul führen dieselbe
Projektversion. App behält den Spring-Boot-Parent; interne Abhängigkeiten verwenden
`${project.version}`. Der Release-Helfer ändert die Projektversionen gemeinsam,
ohne Bibliotheksversionen zu ersetzen.

- `0.1.0-SNAPSHOT`: beweglicher Entwicklungsstand vor dem ersten Release.
- `0.1.0`: erster bewusst geprüfter lokaler Entwicklungsrelease, keine Zusage eines
  stabilen öffentlichen Betriebs. Historische Commits erhalten keine erfundenen Releases.
- `0.1.1-SNAPSHOT`: folgende kleine Entwicklungslinie. Fehlerkorrekturen erhöhen
  die Patch-Stelle; neue Funktionen bzw. Vertragsänderungen bewusst als Minor
  einordnen. `1.0.0` oder spätere Major-Sprünge werden ausdrücklich entschieden.

`prepare` entfernt den Snapshotzusatz der bereits gewählten Entwicklungslinie;
es erhöht nicht ungefragt die Versionsbasis. Für einen bewusst freigegebenen
Minor-/Major-Schritt zuerst die Projektversionen aller fünf POMs gemeinsam auf
den gewünschten Snapshot setzen, prüfen und separat committen. Bibliotheksversionen
bleiben dabei unverändert. Danach die Vorschau und den normalen Release-Ablauf verwenden.

Ein Commit ist keine neue Releaseversion. Maven-Snapshots erhalten erst beim
Veröffentlichen in ein entsprechendes Maven-Repository Zeitstempel/Buildnummer;
lokal genügen Projektversion und Git-Revision. Jenkins und öffentliches Hosting
sind keine Voraussetzung und werden durch einen lokalen Release nicht eingerichtet.

## Notizen und Artefakt

[CHANGELOG.md](../CHANGELOG.md) ist die eine redaktionelle Quelle. Oben steht
`## [Unreleased]`, darunter jeweils `### DE` und `### EN`. Releaseabschnitte heißen
`## [X.Y.Z] - YYYY-MM-DD`. Beide Sprachen beschreiben dieselben wesentlichen
Verbesserungen, Fehlerkorrekturen und größeren technischen Arbeitspakete. Bei
fachlicher Abnahme ergänzen und beim Review prüfen. Leere unveröffentlichte
Sprachabschnitte sind erlaubt. Veröffentlichte Notizen brauchen Inhalt in beiden
Sprachen.

Größere technische Arbeitspakete wie die Optimierung der Browser-Test-Suite unter
`#### Technische Änderungen` (DE) und `#### Technical changes` (EN) zusammenfassen.
Der Technikabschnitt steht am Ende des jeweiligen Sprachabschnitts. Gibt es
Portalnotizen, stehen sie in beiden Sprachen vor den technischen Änderungen.
Bei einem rein technischen Release genügt der Technikabschnitt in beiden Sprachen.
Kleine Aufräumarbeiten, kosmetische Korrekturen und einzelne Umstellungen bleiben
in der Git-Historie.

Für „Was ist neu?“ übernimmt der Build die Datei in den Classpath. Innerhalb
der Sprachabschnitte beginnen redaktionelle Titel mit `#### `. Unterabschnitte
wie `Highlights` und `Weitere Verbesserungen` beziehungsweise
`Further improvements` verwenden `##### `. Bei einer Ausgabe mit beiden Abschnitten
ergibt jeder mit `- ` begonnene Aufzählungspunkt unter Highlights eine Karte.
Für einen Kartentitel den Punkt mit einem fett formatierten Titel auf einer eigenen
Zeile beginnen. Dahinter in beiden Sprachen denselben `nav-icon`-Kommentar
ergänzen. Er verwendet das Icon des SideNav-Eintrags oder das vorhandene
Seitensymbol des Bereichs, etwa
`- **Empfänger schneller finden** <!-- nav-icon: BELL -->`.
Der Name stammt aus `AppIcon`. Fehlt die Zuordnung, erscheint die Karte ohne Icon.
Weitere Verbesserungen ebenfalls mit `- ` beginnen. Das Portal nummeriert diese
Punkte. Fortsetzungszeilen um zwei Leerzeichen einrücken. Kurze Sätze im
Changelog bleiben in beiden Darstellungen gut lesbar. Ein optionaler
Screenshot mit Beispieldaten liegt unter `app/src/main/resources/META-INF/resources/images/release-notes/`.
Die beiden Sprachabschnitte können dieselbe Bilddatei mit passendem Alternativtext
über `/images/release-notes/` referenzieren.

Release-Builds berücksichtigen datierte Ausgaben bis einschließlich ihrer eigenen
Version. Die öffentlichen Notizen des Releases erscheinen dadurch bereits im
Kandidaten-JAR, das vor dem Tag geprüft und anschließend unverändert aufbewahrt
wird. Snapshot-Builds berücksichtigen nur kleinere Versionen. `Unreleased` bleibt
in beiden Fällen ausgeblendet. Das Portal verwendet in beiden Sprachen den Inhalt
vor dem Technikabschnitt. Rein technische Releases werden in „Was ist neu?“
übersprungen. Oben bleibt die jüngste Ausgabe mit Portalnotizen sichtbar.

Administrative Einträge in den Highlights oder weiteren Verbesserungen in
beiden Sprachen am Ende der ersten Listenzeile mit `<!-- audience: admin -->`
kennzeichnen. Bei einem Highlight steht der Kommentar hinter der vorhandenen
Nav-Icon-Zuordnung. Titel und Einleitungen gemischter Ausgaben müssen auch
mit den allgemeinen Einträgen allein verständlich bleiben.

Unter `##### Hinweise zum Betrieb` und `##### Operational notes` stehen
Auswirkungen auf Administration oder Betrieb. Der Abschnitt folgt den weiteren
Verbesserungen und ist Admins sowie Superadmins vorbehalten. Allgemeine Nutzer
sehen die vorangehenden Abschnitte mit ihren sichtbaren Einträgen. Wenn für eine
Zielgruppe keine sichtbaren Einträge vorhanden sind, entfällt die Ausgabe für
diese Zielgruppe. Dieselbe Auswahl gilt im Archiv und beim Download.

Jede sichtbare Ausgabe lässt sich in der eingestellten Portalsprache als
Markdown-Datei herunterladen. Bei der aktuellen Version steht der Button rechts
im Kopf, bei älteren Ausgaben rechts unter den Notizen im aufgeklappten Eintrag.
Die Datei enthält Titel, Version, Datum und dieselben Portalnotizen wie die Seite.

Das ausführbare JAR liegt versionsunabhängig unter `app/target/app.jar`.
`META-INF/build-info.properties` im gepackten Spring-Boot-JAR enthält Projektversion,
Git-Revision und Dirty-Zustand. Spring Boots bereits verwaltetes Git-Plugin
liefert lokal ausschließlich Commit-ID und Dirty-Zustand; keine Autoren- oder
Remoteangaben. Normale lokale Builds benötigen den Repository-Kontext.
Es entsteht kein neuer öffentlicher Info-Endpunkt.

Docker erhält die Herkunft über die Buildargumente `APP_SOURCE_REVISION` und
`APP_SOURCE_DIRTY`. Der isolierte Browserrunner setzt sie selbst aus seinem
Quellstand. Andere Compose-Builds können diese Umgebungswerte bewusst übergeben;
ohne Angaben bleiben sie unbekannt/dirty. `.git` und private Einstellungen werden
nicht in den Docker-Kontext aufgenommen. Herkunftsmetadaten sind keine Garantie
gegen absichtlich gefälschte Buildparameter.

## Befehle

Python aus der Projektumgebung verwenden. Die Befehle laufen im Root:

```powershell
.\.venv\Scripts\python.exe scripts/release/release.py preview
# Beispiel: nächster Patch aus 0.1.1-SNAPSHOT, mit gepflegten Unreleased-Notizen.
.\.venv\Scripts\python.exe scripts/release/release.py prepare --version 0.1.1
# Kandidaten-Diff prüfen und bewusst committen, danach bauen und vollständig prüfen.
.\.venv\Scripts\python.exe scripts/release/release.py verify
.\.venv\Scripts\python.exe scripts/release/release.py tag
.\.venv\Scripts\python.exe scripts/release/release.py next
# Die folgende Snapshotänderung separat committen.
```

`preview` schreibt nichts. `prepare` benötigt einen sauberen, passenden Snapshot
und verschiebt dessen zweisprachige Notizen in einen datierten Kandidatenabschnitt;
es erzeugt noch keinen Tag und keinen Commit. `verify` liest das JAR und vergleicht
Version und Revision mit dem sauberen Kandidaten. `tag` erfordert zusätzlich die
belegte QA und erzeugt einen annotierten `vX.Y.Z`-Tag. Bestehende Tags,
abweichende archivierte Artefakte und Manifeste werden nicht überschrieben.
Nach Fehlern den tatsächlichen Zustand prüfen: Ein vorbereitetes Artefakt allein
ist noch kein erfolgreicher Release.

Das geprüfte JAR und `manifest.json` liegen anschließend im ignorierten lokalen
`.codex/releases/X.Y.Z/`. Das Manifest ordnet Version, Commit, SHA-256 und QA zu.
Diese ausdrücklich aufbewahrten Release-Artefakte sind keine temporären Browserbelege;
keine automatische Löschung. `next` funktioniert nur direkt am getaggten Stand und
stellt alle Projekt-POMs auf den folgenden Patch-Snapshot um.

## QA-Freigabe

Der bestehende [QA-Zustand](../.agents/skills/grosse-testrunde/references/zustand.md)
bleibt die einzige Quelle für den Prüfstand. Der Agent trägt nach tatsächlich
erfolgreichen Prüfungen zusätzlich `last_success.release_qualification` ein:

| Feld | Nachweis |
| --- | --- |
| `version`, `commit`, `sha256` | Exakt das geprüfte Kandidaten-JAR und seine Revision |
| `checks` | `junit`, `frontend`, `offline`, `coverage`, `browser_de`, `browser_en` jeweils `passed` |
| `quality_gate`, `sonar_revision` | `OK` und identische Kandidatenrevision für den Sonar-Nachweis |
| `browser_image_de`, `browser_image_en` | Identische Docker-Image-ID beider Sprachläufe |

Außerdem muss `last_success.phase` `complete`, dessen `commit` identisch mit dem
Kandidaten und `current` leer (`null`) sein.
Der Helfer bewertet keine fachliche Testabdeckung und ersetzt keinen Testlauf.
Er verhindert, dass versehentlich die QA eines anderen Artefakts zum Taggen genügt.
Die zugrunde liegenden Reports und Zahlen prüft der Release-Ablauf; eine erfundene
JSON-Freigabe wäre kein gültiger Nachweis.

Wartende Bugs oder notwendige Tests nicht für einen grünen Abschluss aus den Listen
löschen. Ein Git-Rollback setzt keine Datenbank zurück. Bis zum Livebetrieb gelten
unser aktuelles Schema und austauschbare Testdaten.

### Beispiel aus Release 0.4.0

Der Kandidat war Commit `3415e039`. Die deutsche und englische Browserrunde liefen
auf demselben Image dieses Stands. Die zugehörige Sonar-Analyse bestätigte das
grüne Quality Gate für `3415e039`. Der Release-Ablauf ordnete die Prüfsumme des
geprüften JARs derselben Revision zu. Erst mit diesen zusammengehörigen Nachweisen
wurde der Kandidat als `v0.4.0` getaggt. Für einen neuen Kandidaten müssen die
entsprechenden Nachweise wieder zum tatsächlichen Stand passen.

## Gezielte Helfertests

```powershell
.\.venv\Scripts\python.exe -m unittest discover -s scripts/release -p 'test_*.py' -v
```

Eigene temporäre Git-Repositories und synthetische JARs prüfen Vorschau,
Modulversionen, beide Sprachen, falsche Metadaten, fehlende oder veraltete QA,
unveränderliche Tags/Artefakte und den nächsten Patch. Die Helfertests starten
weder Portal noch Docker und veröffentlichen nichts.
