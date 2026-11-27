# Syntax-Highlighting im Editor

Teil der [Editor- und Cosmos-Folgearbeiten](editor-und-cosmos-folgearbeiten.md#2-syntax-highlighting-im-cosmos-stil).
Stand **Vorschau, Nachrichtenanzeige und Markdown-Quellansicht umgesetzt
und gemeinsam abgenommen**. Prism hebt Codeblöcke mit den zehn vom Editor
unterstützten Sprachkennungen hervor. CodeMirror färbt Markdown- und
HTML-Syntax. Code innerhalb der Backticks bleibt in der Quellansicht
einfarbig. Die vorhandene serverseitige Konvertierung bleibt die Grundlage
für Vorschau und Versand.

Zwei Kombinationen aus vorhandenen Cosmos-Farben wurden rechnerisch
verglichen. Verwendet werden Himmelblau, Grün, Gelb, helles Violett und
Blaugrau. Die schwächste dieser Farben erreicht 6,09:1 auf der
Cosmos-Auswahlfläche. Die Variante mit dem dunkleren Violett erreichte
dort 3,95:1.

In „Formatiert“ bleiben Codeblöcke direkt bearbeitbar. Das geprüfte
HugeRTE-Plugin sperrt den Block mit `contenteditable="false"` und verwendet
einen eigenen Dialog zur Bearbeitung. Highlighting beim formatierten
Tippen würde eine eigene Integration für Cursor, Einrückung und Rückgängig
erfordern. Dieser Teil bleibt zurückgestellt.

Die automatisierte Prüfung der Sprachkennungen, unveränderter Zeichen und
der Unterscheidung zwischen Markdown, HTML und Code ist vorhanden.
Der [Testbedarf](../testbedarf.md#browser-tests) hält die Browserprüfung fest.

## 1. Codeblöcke in Vorschau und gesendeten Nachrichten

- **Priorität.** Codeblöcke zuerst in der Mitteilungsvorschau hervorheben.
  Die gemeinsame Textanzeige `CosmosFormattedText` dafür nutzen, damit
  Posteingang, Versandhistorie und Ticketverlauf dieselbe Darstellung erhalten.
- [Prism](https://prismjs.com/) mit vorhandenen Sprachkennungen wie `java`
  und `javascript` verwenden. Welche weiteren bereits unterstützten
  Sprachkennungen Prism in unserer Einbindung abdeckt, beim ersten Test prüfen.
  Blöcke ohne unterstützte Sprache bleiben lesbar in Monospace.
- Farben für Schlüsselwörter, Zeichenketten, Zahlen und Kommentare mit
  vorhandenen Cosmos-Farbwerten entwerfen. Zwei Varianten am gleichen
  Codebeispiel vergleichen und Lesbarkeit auf dunklen Flächen sowie bei
  Auswahl prüfen. Bei langen Zeilen muss der Block auch auf schmalen
  Bildschirmen innerhalb der Nachricht bedienbar bleiben.
- Code und Sprachkennung weiter im bestehenden Format speichern. Prism
  erzeugt die Hervorhebung bei der Anzeige. Die vorhandene serverseitige
  Inhaltsprüfung gilt weiterhin. Beim Kopieren müssen Code, Leerzeilen und
  Einrückung erhalten bleiben.

## 2. Codeblöcke in „Formatiert“ prüfen

- Das in unserer HugeRTE-Version vorhandene
  [Codeblock-Plugin](https://hugerte.org/docs/hugerte/1/codesample) in einem
  kleinen Testaufbau prüfen. Es bringt Prism mit. Ziel ist dasselbe
  Cosmos-Farbschema wie in der Vorschau.
- Den vorhandenen Weg über drei Backticks und das Einfügen ganzer Blöcke
  testen. Sprache, Cursor, Einrückung, Kopieren und Rückgängig müssen im
  normalen und maximierten Editor funktionieren. Codeblöcke werden weiterhin
  direkt im Feld bearbeitet.
- Die Hervorhebung hier übernehmen, wenn sie sich mit überschaubarem Aufwand
  in diesen Eingabeablauf einfügt. Andernfalls den konkreten Mehraufwand für
  die gemeinsame Entscheidung festhalten.

## 3. Markdown und HTML beim Tippen hervorheben

- [CodeMirror mit Markdown-Unterstützung](https://code.haverbeke.berlin/codemirror/lang-markdown)
  als Ersatz für die Vaadin-TextArea innerhalb der gemeinsamen Editoroberfläche
  prüfen. Überschriften, Listen, Formatierungszeichen und Links farblich
  hervorheben. HTML-Tags und Attribute bei Ausrichtungen und komplexen
  Tabellen ebenfalls mit einer Cosmos-Farbe unterscheidbar machen.
- Die Backticks und die Sprachkennung dürfen als Markdown-Syntax hervortreten.
  Der Inhalt zwischen den Backticks bleibt einfarbig, auch bei angegebener
  Sprache. Die fachliche Markdown-Konvertierung bleibt beim bestehenden
  Konverter.
- Beim Einbau Entwurf und Zeichenzähler, Cursor und Auswahl, Scrollen,
  Tastaturbedienung, Feldhilfe, Löschen, Größenänderung und Vollbild prüfen.
  Der Wechsel zwischen den Ansichten muss Text, Zeilenumbrüche, Einrückung
  und Sprachangabe erhalten.

## 4. Codeblock in der Werkzeugleiste

In „Formatiert“ steht neben dem Blockzitat ein Codeblock-Symbol. Es fügt
einen direkt bearbeitbaren Block ein und übernimmt markierten Text als
Klartext. Beim Umwandeln einer Auswahl oder beim ersten Einfügen in einen
leeren Block ermittelt das lokal geladene
[VS-Code-Modell](https://github.com/microsoft/vscode-languagedetection)
die wahrscheinlichste unterstützte Sprachkennung. Prism verwendet sie in
der Vorschau. In der Markdown-Quellansicht lässt sich die Sprache ändern.
Treffer für inzwischen bearbeiteten Code oder nach einem Ansichtswechsel
werden verworfen. Ohne verfügbares Modell bleibt der Block bearbeitbar.

Die Feldhilfe zeigt Codeblock und einfache Tabelle mit kurzen Beispielen
unter „Markdown“. Die Tabelle steht über „Zitat“, das Codeblock-Beispiel
am rechten Kartenrand. Die Einträge folgen innerhalb ihrer Abschnitte
der Reihenfolge beider Editorleisten. Unter „Werkzeuge“ erklärt die Feldhilfe
Auswahl, Einfügen und Spracherkennung sowie das Tabellenmenü und den HTML-Fall.
Die Java-Beispielmethode wurde mit dem Produktionsbundle als `java` erkannt.
Die gemeinsame Sichtung im Editor ist abgeschlossen.

## Prüfungen und gemeinsame Sichtung

- In einem Entwurf eine Markdown-Überschrift, einen ausgerichteten
  HTML-Absatz und einen Java-Codeblock kombinieren. In der Quellansicht
  müssen Markdown und HTML erkennbar sein. Der Java-Inhalt erhält seine
  Farben in der Vorschau und in der gesendeten Nachricht.
- Die Anzeige in Mitteilungsvorschau, Posteingang, Versandhistorie und
  Ticketverlauf abgleichen. Das Kopieren eines Blocks mit Sonderzeichen
  und Einrückung sowie den Rückfall bei fehlender Sprachunterstützung prüfen.
- Desktop und Smartphone gemeinsam sichten. In beiden Schreibansichten
  Normalgröße und Vollbild prüfen. Den vorhandenen automatisierten
  Moduswechsel- und Versandprüfungen gezielte Fälle für die jeweils
  umgesetzte Hervorhebung hinzufügen.
