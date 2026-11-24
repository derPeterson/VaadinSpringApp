# Editor und Cosmos-Folgearbeiten

Stand **Vorbereitung für die gemeinsame Sichtung**. Der lokale Branch
`feature/editor-und-cosmos-folgearbeiten` ist vorgemerkt. Arbeitsbasis ist
`main` nach Release 0.4.0. Die fünf Pakete werden einzeln besprochen.
Danach festlegen, welche Pakete gemeinsam umgesetzt werden.

## 1. Bilder im Editor

Der [detaillierte Bildplan](bilder-im-editor.md) gehört zu diesem Paket.
Er beschreibt Upload, Speicherung, Alternativtext, die Darstellung in beiden
Schreibansichten und die Rechte beim Abruf in Vorschau, Postfach und Ticket.
Gemeinsam die erste Ausbaustufe, Dateigrenzen und die Lebensdauer verworfener
Entwürfe prüfen. Die vorgeschlagenen Werte im Detailplan dienen der Abstimmung.

## 2. Syntax-Highlighting im Cosmos-Stil

- Klären, ob das Highlighting Codeblöcke in „Formatiert“, Vorschau und Verlauf,
  die bearbeitbare Markdown-Quellansicht oder beides betreffen soll.
- Eignung der vorhandenen Sprachangaben prüfen. Eine Cosmos-Palette für dunkle
  Eingabe- und Anzeigeflächen mit Beispielen für Kontrast und Lesbarkeit vorbereiten.
- Aufwand für Eingabe, Kopieren und Moduswechsel bewerten. Inhalt, Einrückung
  und Sprachkennung müssen dabei erhalten bleiben.

## 3. Empfängerliste gesendeter Benachrichtigungen

- Prüfen, welche Empfängerdaten die Versandhistorie zum Versandzeitpunkt
  festhält und was bei umbenannten oder gelöschten Konten angezeigt werden kann.
- Die bestehende Empfängervorschau als Referenz für Liste, Avatargruppe,
  Suche und Darstellung auf schmalen Displays heranziehen.
- Zugriff, Umfang und mögliche Wiederverwendung der UI-Bausteine abstimmen.

## 4. Buttons und Beschriftungen

- Konkrete Stellen in Portal und Administration mit abweichender Schrift,
  Beschriftung, Iconposition oder Bedienzuständen sammeln.
- Pro Stelle den Kontext und den passenden bestehenden Cosmos-Standard benennen.
  Beabsichtigte Varianten mit ihrem Zweck festhalten.
- Vorschläge für DE und EN sowie Desktop und Smartphone gemeinsam sichten.

## 5. Projektskills

- Alle acht lokalen Projektskills einschließlich `java-lesbarkeit` und
  `stitch-entwurf` prüfen. Gliederung und Verweise mit AGENTS.md und der
  [Skill-Übersicht](../codex-skills.md) abgleichen.
- Die vorherige redaktionelle Überarbeitung erfasste sechs Skills. Die beiden
  übrigen waren bereits in der Skill-Übersicht verlinkt und werden bei der
  nächsten Sichtung ausdrücklich einbezogen.
- Freigaben, Abnahmen, Zwischencommits, Testumfang und Umgang mit offenen
  Punkten gegen die tatsächliche Zusammenarbeit prüfen.
- Pro Skill knapp festhalten, was angepasst werden soll oder bereits passt.
  Inhaltliche Regeländerungen gemeinsam beschließen.
