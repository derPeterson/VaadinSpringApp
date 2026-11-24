# Editor und Cosmos-Folgearbeiten

Stand **Pakete 1 bis 3 zur Umsetzung freigegeben**. Arbeitsbranch ist
`feature/editor-und-cosmos-folgearbeiten` auf Basis von Release 0.4.0
mit anschließendem Snapshot. Die Empfängerhistorie kann unabhängig
vom Editor bearbeitet werden. Für die Arbeiten am Editor zuerst den
Bildablauf für eine Mitteilung absichern und das Syntax-Highlighting
in getrennten Schritten ergänzen. Punkte 4 und 5 stehen zur
gemeinsamen Besprechung aus.

## 1. Bilder im Editor

Der [detaillierte Bildplan](bilder-im-editor.md) gehört zu diesem Paket.
Er beschreibt Upload, Speicherung, Alternativtext, die Darstellung in beiden
Schreibansichten und die Rechte beim Abruf in Vorschau, Postfach und Ticket.
Dateiauswahl, Einfügen aus der Zwischenablage, Nachrichten ohne Text
sowie eine Großansicht gehören zur ersten Stufe.

## 2. Syntax-Highlighting im Cosmos-Stil

Der [Detailplan für Syntax-Highlighting](syntax-highlighting-im-editor.md)
beginnt mit Codeblöcken in Vorschau und gesendeten Nachrichten.
Die Hervorhebung in „Formatiert“ hängt davon ab, wie gut das vorhandene
HugeRTE-Plugin mit der Eingabe zusammenspielt. In einem eigenen Schritt
folgen Markdown-Syntax und eingebettetes HTML in der Quellansicht.

## 3. Empfängerliste gesendeter Benachrichtigungen

Stand **Umgesetzt, gemeinsame Sichtung offen**. Die JUnit-Prüfungen
decken den wiederverwendeten Suchdialog auf Deutsch und Englisch, die
Zuordnung je Mitteilung und den Umgang mit umbenannten, gelöschten und
fremden Konten ab. Der [Browser-Nachtest](../testbedarf.md#browser-tests)
steht aus.

- In „Eigene gesendete Benachrichtigungen“ die bisherige Empfängerzahl
  durch eine kompakte Avatargruppe mit zwei oder drei Avataren und
  bei Bedarf `+N` ersetzen. Die gesamte Gruppe per Klick, Tipp oder
  Tastatur öffnen können.
- Die Empfängerliste aus der Vorschau wiederverwenden. Sie zeigt die
  ursprüngliche Gesamtzahl und bietet eine Suche nach Name und E-Mail.
  Der Zugriff folgt den bestehenden Rechten für die eigene Versandhistorie.
- Die beim Versand gespeicherten Kontozuordnungen verwenden. Bestehende
  Konten erscheinen mit aktuellem Namen und aktueller E-Mail-Adresse.
  Bei gelöschten Konten bleibt die ursprüngliche Gesamtzahl erhalten.
  Die Liste zeigt zusätzlich beispielsweise „1 Empfänger nicht mehr
  verfügbar“.
- Auf Desktop und Smartphone prüfen, dass die Gruppe in die Versandzeile
  passt und jede Mitteilung ihre eigene Empfängerliste öffnet. Die Suche
  und die Anzeige nach Umbenennung oder Löschung eines Kontos prüfen.

## 4. Buttons und Beschriftungen

Stand **Für die gemeinsame Sichtung zurückgestellt**. Der Benutzer sammelt
zuerst konkrete Stellen in Portal und Administration. Danach besprechen
und bearbeiten wir sie einzeln.

- Je nach Stelle Schrift, Beschriftung, Iconposition oder Bedienzustände
  gemeinsam prüfen.
- Pro Stelle den Kontext und den passenden bestehenden Cosmos-Standard benennen.
  Beabsichtigte Varianten mit ihrem Zweck festhalten.
- Vorschläge für DE und EN sowie Desktop und Smartphone gemeinsam sichten.

## 5. Projektskills

Stand **Bestandsaufnahme abgeschlossen, gemeinsame Besprechung offen**.

Die [Analyse der acht Projektskills](projektskills-analyse.md) beschreibt
Einsatz, Zusammenspiel, Erfahrungen aus dem Projekt und Änderungsvorschläge
pro Skill. Sie erklärt auch, welche Aufgabe unser Stitch-Skill neben dem
installierten Plugin hat. Die Vorschläge besprechen wir bei Bedarf gemeinsam.
