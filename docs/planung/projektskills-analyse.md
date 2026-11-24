# Analyse der acht Projektskills

Teil der [Editor- und Cosmos-Folgearbeiten](editor-und-cosmos-folgearbeiten.md#5-projektskills).
Die Bestandsaufnahme hält den Stand vor der Überarbeitung und die Gründe für
die späteren Änderungen fest. Der Featureplan zeigt den aktuellen Paketstatus.
Die geltenden Auftragsgrenzen stehen in [AGENTS.md](../../AGENTS.md) und in der
[Skill-Übersicht](../codex-skills.md).

## Ausgangslage

Der Commit `95593544` gliederte sechs der acht Projektskills redaktionell.
`java-lesbarkeit` und `stitch-entwurf` waren vor diesem Commit bereits in
„Arbeiten mit Codex“ verlinkt und hatten eigene Zwischenüberschriften. Beide
fehlten in der Änderungsliste. Der Commit dokumentiert keinen Grund für diese
Auswahl.

**Empfehlung.** Alle acht behalten. Die Abläufe haben unterschiedliche Zwecke
und wurden in der Projektarbeit gebraucht. Der größte Nutzen liegt in einer
klaren Übergabe zwischen Review, Merge, Tests, Sonar und Release. Bei
Java-Lesbarkeit und Stitch geht es vor allem um lesbarere Gliederung.

## 1. Umsetzung starten

- **Wann er greift.** Für einen neuen Feature-Auftrag und seine normalen
  Folgeaufträge. Er legt den Feature-Branch und den Plan an, hält die
  Freigaben pro Paket fest und führt bis zur fachlichen Abnahme.
- **Was sich bewährt hat.** Beim Ticketsystem und Editor waren Zwischenstände
  und Sichtungen getrennt. Deine Rückmeldung zum vorschnellen Aufräumen wurde in
  `9a804a22` aufgenommen. Erledigte Pakete, Prüfergebnisse und ausstehende
  Benutzerabnahmen bleiben während einer laufenden Umsetzung sichtbar.
- **Vorschlag.** In der Anleitung einmal kurz zeigen, wie ein Paketstatus
  mit Ergebnis, Prüfnachweis und offener Abnahme aussieht. Bei Änderungen
  an Agenten-Anleitungen die betroffenen Skills namentlich festhalten.
  Testlücken gehören weiterhin in die gemeinsame Testbedarfsliste.
  [Skill](../../.agents/skills/umsetzung-starten/SKILL.md)

## 2. Änderungen prüfen

- **Wann er greift.** Beim Review des aktuellen Änderungsstands.
  Im Projekt löst auch „Gib mir eine Commit-Message“ den begrenzten Review
  aus. Ausdrücklich reine Textwünsche haben Vorrang. Für den Review zählen
  der tatsächliche Diff, die berührten Fachverträge und die Lesbarkeit der
  geänderten Klassen.
- **Was sich bewährt hat.** Beim Editor konnten wir nach einzelnen Abnahmen
  einen überschaubaren Stand prüfen und committen. Die Tests richteten sich
  nach der konkreten Änderung und deinem Auftrag.
- **Vorschlag.** Die Einstiegssätze für „Nur Commit-Message“, „Review mit
  Message“ und „Review und committe“ direkt nebeneinander aufnehmen.
  Beim dritten Auftrag folgt der ausdrücklich beauftragte Commit nach dem
  Review. Umfang und nötige Prüfungen kommen aus dem jeweiligen Auftrag,
  beispielsweise bei deiner Vorgabe „keine weiteren Tests“.
  [Skill](../../.agents/skills/aenderungen-pruefen/SKILL.md)

## 3. Java-Lesbarkeit

- **Wann er greift.** Für eine ausdrücklich gewünschte Lesbarkeitsprüfung
  ganzer Klassen, Pakete oder Abläufe. Bei einem reinen Prüfauftrag liefert
  er Fundstellen und Vorschläge. Eine beauftragte Überarbeitung umfasst den
  benannten Code und seine bestehenden Aufrufer und Verträge.
- **Was sich bewährt hat.** `6f3edddb` ist ein Beispiel für die gezielte
  Gliederung von Konto- und Sicherheitsansichten. Die Lesbarkeitsprüfung
  der geänderten Klassen bei einem regulären Review ist bereits über
  AGENTS.md und den Review-Ablauf abgedeckt.
- **Vorschlag.** Den Unterschied im Umfang direkt am Anfang erklären. Die
  vorhandenen Schritte nach Einstieg, Aufrufern, Methodengrenzen und
  Kontrollfluss gliedern. Die Entwicklungsanleitung bleibt die gemeinsame
  Quelle für Codestil und Beispiele.
  [Gemeinsamer Lesbarkeitsskill](../../.agents/skills/lesbarkeit-pruefen/SKILL.md)

## 4. Stitch-Entwurf

- **Wann er greift.** Wenn ausdrücklich ein Entwurf oder Varianten aus
  Google Stitch gewünscht sind. Unser Skill beschreibt die gerenderte
  Vaadin-Ansicht als Ausgangspunkt, synthetische Beispieldaten, die
  Vorgaben des Cosmos-Themes und die gemeinsame Bewertung fertiger Entwürfe.
- **Was sich bewährt hat.** Die drei Dashboard-Entwürfe in `fd3a3113`
  und die Varianten für die Editor-Feldhilfe gaben uns konkrete Ansichten
  zur Auswahl. Die Übernahme in Vaadin ist ein eigener beauftragter Schritt.
- **Zusammenspiel.** `stitch-entwurf` ist unser Projektskill.
  Das installierte Google-Paket `stitch-design` enthält allgemeine
  Anleitungen für Generierung, Varianten, HTML und Designsysteme.
  Stitch-MCP und CLI stellen Projektzugriff und Aktionen bereit. Die
  Projektdokumentation beschreibt die Einrichtung und den Zugang.
- **Vorschlag.** Den eigenen Skill nach Ausgangsansicht, Übergabe,
  Variantenvergleich und Auswahl gliedern. Installation, Anmeldung und
  technische Werkzeugdetails an einer Stelle in der Projektdokumentation
  erklären. Die herstellereigenen Skills weiterhin für ihre konkreten
  Arbeitsschritte verwenden.
  [Skill](../../.agents/skills/stitch-entwurf/SKILL.md) · [Stitch-Einrichtung](../codex-skills.md#stitch-für-entwürfe)

## 5. Branch lokal mergen

- **Wann er greift.** Beim ausdrücklich beauftragten lokalen Merge.
  Der Ablauf prüft Quelle und Ziel, bereinigt das abgeschlossene Feature
  und prüft Build, JUnit und den isolierten Start auf dem Zielbranch.
- **Was sich bewährt hat.** Bei der Integration vor `0.4.0` wurde der
  tatsächliche Zielstand gebaut und der isolierte Start bis zur
  Betriebsbereitschaft geprüft. Die Integration und der spätere Release
  hatten dadurch jeweils einen überprüfbaren Nachweis.
- **Vorschlag.** Die Grenze beim Bereinigungscommit klarer fassen. Heute
  sieht der Skill bei nötigen Abschlussänderungen einen Zwischenhalt vor.
  Besprechen, ob wir bei einem bereits ausdrücklich beauftragten Review,
  Bereinigungscommit und Merge den Ablauf durchgängig beschreiben.
  Die Prüfung fremder Änderungen und des sauberen Stands bleibt dafür
  Voraussetzung.
  [Skill](../../.agents/skills/branch-lokal-mergen/SKILL.md)

## 6. Große Testrunde

- **Wann er greift.** Bei einer beauftragten Gesamtprüfung. Sie führt
  Testbedarf und bekannte Fehler mit den tatsächlich geänderten Abläufen
  zusammen. Dazu gehören der vollständige Reactor, Frontend- und
  Offlineprüfungen sowie die Browser-Vollrunde auf Deutsch und Englisch.
- **Was sich bewährt hat.** Vor `0.4.0` bestanden je 291 Browserfälle an
  derselben Image-ID. Der Prüfstand dokumentiert die Ergebnisse pro
  Sprache und den zugehörigen Kandidaten.
- **Vorschlag.** Den Nachweis für eine spätere Release-Freigabe direkt am
  Abschluss nennen. Bereits passende Ergebnisse lassen sich übernehmen,
  wenn sie zum geprüften Kandidaten gehören. Bei unterbrochenen Läufen
  zuerst eigenen Runner, Prüfnachweise und noch offene Schritte prüfen.
  Umfangreiche Sonar-Findings zur fachlichen Entscheidung an den
  Sonar-Ablauf übergeben.
  [Skill](../../.agents/skills/grosse-testrunde/SKILL.md) · [Prüfstand 0.4.0](../status.md)

## 7. Sonar bereinigen

- **Wann er greift.** Je nach Auftrag für Analyse und Planung, ein
  konkretes Finding-Paket oder die vollständige Bereinigung. Der
  Nachscan ordnet die Ergebnisse dem tatsächlich geprüften Commit zu.
- **Was sich bewährt hat.** Vor `0.4.0` wurden Findings im Code behoben.
  Die JavaScript-Messung wurde nach Korrektur der Pfadzuordnung erkannt.
  Zusätzliche Feldhilfe-Tests sicherten eine zuvor ungetestete Funktion ab.
  Der Nachscan bestätigte das grüne Quality Gate.
- **Vorschlag.** Den aktuellen Umfang im Skill ausdrücklich benennen.
  Sonar analysiert Java, eigenes JavaScript und Cosmos-CSS. Die
  Testabdeckung kommt aus JaCoCo für Java und LCOV für JavaScript.
  Die technische Anleitung bleibt die Quelle für Pfade und Befehle.
  Gate, offene Findings und gegebenenfalls bestehende Ausnahmen weiterhin
  getrennt ausweisen.
  [Skill](../../.agents/skills/sonar-bereinigen/SKILL.md) · [Scanner-Ablauf](../entwicklung.md#sonarqube-und-codex)

## 8. Release erstellen

- **Wann er greift.** Für einen ausdrücklich gewünschten lokalen Release.
  Er bereitet Version und zweisprachige Notizen vor und bindet den
  annotierten Tag an das geprüfte JAR und dessen Quellrevision. Danach
  folgt der nächste Snapshot.
- **Was sich bewährt hat.** Bei `0.4.0` gehörten JUnit und Frontend,
  beide Browserläufe und das grüne Sonar-Gate zum selben Kandidaten.
  Das lokale Manifest hielt die Git-Revision und die Prüfsumme des
  aufbewahrten JARs fest.
- **Vorschlag.** Früher im Skill auf die Übergabe der Prüfnachweise
  verweisen. Vor dem Tag müssen Commit, JAR-Prüfsumme, Sonar-Revision
  und die gemeinsame Browser-Image-ID der QA-Freigabe entsprechen.
  Passende Belege übernehmen und fehlende oder nach Änderungen veraltete
  Prüfungen für den tatsächlichen Kandidaten nachholen.
  [Skill](../../.agents/skills/release-erstellen/SKILL.md) · [QA-Freigabe](../releases.md#qa-freigabe)

## Themen für die gemeinsame Besprechung

1. Redaktionelle Gliederung von Java-Lesbarkeit und Stitch und den aktuellen
   Scanumfang im Sonar-Skill abgleichen.
2. Die Auftragsformulierungen für Review, Commit und anschließenden Merge
   festlegen. Dabei klären, wann ein bereits beauftragter Ablauf
   durchgängig weitergehen kann.
3. Die Übergabe zwischen großer Testrunde, Sonar und Release mit einem
   kurzen Beispiel aus `0.4.0` verständlicher machen. Nach der Besprechung
   die beschlossenen Änderungen an den betroffenen Skills einzeln vermerken.
