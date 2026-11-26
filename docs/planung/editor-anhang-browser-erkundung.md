# Browsererkundung zu Editor und Anhängen

| Zeitpunkt | Ortszeit am 25. November 2026 |
| --- | --- |
| Beginn | 04:14:02 Uhr MEZ |
| Ende | 06:14:16 Uhr MEZ |
| Dauer | 2 Stunden und 14 Sekunden |

Die Zeiten gelten für Europe/Berlin (UTC+01:00). Die Anwendung und die
Konten waren isoliert. Geprüft wurde mit Playwright Chromium sowie
separaten Profilen in installiertem Chrome und Edge. Einrichtung,
Korrekturen und gezielte Nachtests gehören zur jeweils eigenen Phase.

Die Erkundung ergab 123 unterschiedliche Abläufe mit auswertbaren
Beobachtungen. Das lokale Journal enthält 189 Versuche, davon
147 mit auswertbarem Ergebnis. Darin sind auch Wiederholungen zur
Eingrenzung enthalten. Nicht auswertbare Versuche fließen in die
123 Abläufe nicht ein.

15 Befunde wurden bestätigt. Zwei davon kamen aus deinen Hinweisen,
13 fielen in der Erkundung auf. Für 14 Befunde waren die Korrekturen
im ersten Nachtest nachgewiesen. Die Sprachkennzeichnung blieb zu diesem
Zeitpunkt offen. Ihr Nachtest steht in der Fortsetzung. Cursor und
Quellflächengröße teilten eine Ursache.

## Beobachtungen während der Erkundung

- **Cursor beim Alternativtext.** In der Markdown-Quelle nach dem Wechsel
  auf die erste Zeile eines eingefügten Bildes klicken. Hinter `![`
  mehrere Zeichen tippen. Das erste Zeichen blieb im Alternativtext,
  der Cursor sprang vor den Bildverweis und der restliche Text landete
  dort. Im Dialog „Bildbeschreibung bearbeiten“ blieben dieselben
  Eingaben an der richtigen Position.
- **Quelltext über der Fußleiste.** Langes Markdown mit Titel, HTML und
  Java-Code auf 390 px öffnen. Normal und maximiert ragte der Text über
  die Schreibfläche und die beiden Modusschalter. Beim Fokus erschien
  am Markdown-Text eine helle Umrandung. CodeMirror hatte seine
  Grundstile und die Auswahlbehandlung dem Shadow DOM des
  Vaadin-Feldes zugeordnet. Der Editor selbst liegt im Dokument.
  Die testweise korrigierte Zuordnung hielt den Cursor im Alternativtext
  und begrenzte den Scrollbereich oberhalb der Fußleiste. Der korrigierte
  Stand verwendet dieselbe Zuordnung.
- **Breite der Anhangsleiste.** In der Verwaltung endete die Liste am
  Desktop und Tablet rund 52 px vor der rechten Editorkante. Sie nutzte
  nur die erste Spalte des Rasters für Eingabe und Zeichenzähler.
  Bei 320 px brach ein langer Dateiname so oft um, dass die ersten
  sichtbaren Teile der Zeile weder den Namen noch beide Aktionen zeigten.
  Mit voller Breite und einer kompakteren Zeile waren beide Aktionen
  in der ersten Ansicht erreichbar.
- **Verweigerter Abruf eines Ticketanhangs.** Der Dateiabruf aus einem
  fremden Testkonto lieferte für den ZIP-Anhang im Wiederherstellungsticket
  HTTP 500 ohne Dateidaten. Die Antragstellerin und die Verwaltung konnten
  dieselbe Datei herunterladen. Ein nicht freigegebenes PDF einer
  Benachrichtigung lieferte wie erwartet HTTP 404. Dieselbe Abweichung
  trat bei einer internen Notiz auf. Der PDF-Download funktionierte für
  den berechtigten Bearbeiter. Die anfragende Person sah die Notiz
  regulär nicht und erhielt beim direkten Abruf ebenso wie das dritte
  Konto HTTP 500 ohne Dateidaten.
- **Linktext für Dateiversionen.** Die Liste unterscheidet gleichnamige
  Dateien einschließlich tatsächlich vergebener Dateinamen mit Nummer.
  Die Downloads enthielten die jeweils ausgewählten Daten. Für
  `Protokoll.txt` und `Protokoll (3).txt` schlug der Linkdialog jedoch
  denselben Linktext `Protokoll.txt` vor.
- **Unbegrenzte Anhangsanzahl.** Nach dem Speichern von null scheiterten in
  einem neuen Entwurf die ersten beiden Dateien mit HTTP 500, auch bei
  drei Einzelauswahlen mit Abstand. Ab dem dritten Upload wurden gültige
  Dateien übernommen. Die Oberfläche zeigte die fehlgeschlagenen Uploads
  nicht an. Dieselbe Viererauswahl war bei einem festen Limit von vier
  vollständig erfolgreich. Die Browsersteuerung auf ein festes Limit
  zu setzen, während der Serverwert null blieb, änderte den Befund nicht.
  In Vaadin 25.3.5 lehnt die native serverseitige Upload-Komponente den
  eingetragenen Wert −1 als Obergrenze ab, obwohl die Browserkomponente
  ihn für unbegrenzte Uploads verwendet.
- **Rückfall bei einem fehlenden Bild.** Ein Inline-Bild ließ sich per
  Eingabetaste öffnen und als Original betrachten. Bei einem gezielt
  ausgelösten HTTP 404 verschwand das Bild wie vorgesehen. Der weiterhin
  in der Vorschau hinterlegte Alternativtext fehlte in der Ersatzanzeige.
- **Sichtbarkeit eines Uploadfehlers.** Wird über das Werkzeugleistensymbol
  nur eine ungültige Datei ausgewählt, bleibt die Fehlermeldung hinter der
  geschlossenen Anhangsleiste. Eine gültige Datei aus derselben Auswahl
  verdeckt die Fehlermeldung zu der anderen Datei, weil ihr Uploadstart
  den Status löscht. Das betraf auch den Serverfehler zu einer Datei
  mit ungültigem PDF-Inhalt neben einer gültigen ZIP-Datei. Ein
  simuliertes HTTP 503 für eine gültige Datei blieb ebenfalls ohne
  Meldung. Der Entwurf blieb erhalten und derselbe Upload war nach
  Wiederherstellung der Verbindung möglich.
- **Dateiaktion bei vollem Anhangslimit.** Die deaktivierte Upload-Komponente
  verhinderte weitere Anhänge wie vorgesehen. Im Vollbild sah die
  Dateiaktion trotzdem verfügbar aus und reagierte beim Antippen nicht.
- **Meldung zum Speicherbudget.** Nachdem das Konto mit offenen Entwürfen
  das Budget erreicht hatte, zeigte die Anwendung den allgemeinen Hinweis
  zu erlaubten Dateiformaten und Einzelgrößen. Der Grund der Ablehnung
  war damit für die gültige Textdatei nicht erkennbar.
- **Anhangsmenü schließt sich beim Warten.** Auf dem Smartphone öffnete
  sich das Drei-Punkte-Menü, verschwand aber nach kurzer Zeit ohne eine
  weitere Eingabe. Im 15-Sekunden-Lauf wurde die zugehörige Listenzeile
  im Abstand von fünf Sekunden ausgetauscht. Die Mitteilungsverwaltung
  prüft in diesem Takt den Wartungszustand und setzt bei jeder Abfrage
  den Aktivzustand des Formulars. Vaadin 25.3.5 baut den Renderer der
  `VirtualList` bei diesem Aufruf neu auf.
- **Tastaturfokus nach der Feldhilfe.** Nach `Alt+0` und „Schließen“
  gelangten Tastendrücke zum formatierten Editor, erzeugten aber keinen
  Text. Auch nach Ende der Schließanimation war ein erneuter Fokus
  nötig. Mit der öffentlichen Fokusfunktion des Editors ließ sich an
  derselben Stelle weiterschreiben. Die Markdown-Ansicht nahm den Text
  bereits direkt wieder an.
- **Wiederholen in Markdown unter Windows.** `Strg+Umschalt+Z` stellte
  einen rückgängig gemachten Schritt nicht wieder her. `Strg+Y` wirkte.
  CodeMirror belegt die beiden Kürzel je nach System. Die Feldhilfe
  zeigt `Strg+Umschalt+Z` an.
- **Rückmeldung zu einem übernommenen Bildverweis.** Ein Bildverweis aus
  einem anderen Entwurf stoppte die Vorschau wie vorgesehen. Die Meldung
  erklärte eine vermeintlich nicht verfügbare Benachrichtigungsfunktion
  und empfahl Neuladen. Ein Hinweis zu dem unzulässigen Verweis hätte die
  Korrektur erklärt. Nach Entfernen des Verweises war die Vorschau mitsamt
  der eigenen PDF-Datei ohne Neuladen nutzbar.

### Sprachkennzeichnung der Wiederherstellungshilfe

„Deutsch“ und „Englisch“ übersetzen die Seite, den Editor und die
Bedienelemente. In der deutschen Auswahl bleibt das nächste wirksame
`lang`-Attribut für die Überschrift `en`. Das blieb nach DE → EN → DE
reproduzierbar. Hilfsmittel erhalten dadurch für deutschen Text die
falsche Sprachangabe. Der Befund ist im Fehlerregister erfasst.

## Geprüfte Kombinationen

- PNG und JPEG gemeinsam direkt im
  formatierten Editor abgelegt und in derselben Reihenfolge angezeigt.
  Beim Ablegen von PDF und ZIP über der Liste wurde der letzte freie
  Platz belegt und das Limit erklärt. Das Löschen eines platzierten
  JPEG entfernte seine Markdown-Referenz. Die Feldhilfe blieb auf 320 px
  im Vollbild erreichbar.
- Ein PDF ohne Nachrichtentext war in Vorschau, Posteingang und
  Versanddetails herunterladbar. Auf dem Smartphone öffnete ein Tipp auf
  die Avatargruppe die Suche für die zugehörige Mitteilung.
- Im eingeschränkten Wiederherstellungsflow ging ein Zwischenablagebild
  als alleiniger Anfrageinhalt durch. Eine Antwort mit ZIP-Verweis und
  Java-Code blieb im Ticket sichtbar. Mit der im Browser korrigierten
  Dokumentwurzel blieben vier eingegebene Leerzeichen im Code erhalten.
- Die Verwaltung speicherte das gemeinsame Mengenlimit eins. Im neuen
  Entwurf befüllte eine Textdatei den einzigen Platz. Ein bereits
  geöffneter Entwurf zeigte zuvor noch seine vorherige Einstellung.
  Eine Textdatei mit genau 5 MiB war hoch- und herunterladbar. Bei einem
  Bildlimit von 6 MiB lehnte der Server dieselbe Datei mit einem weiteren
  Byte ab. Nach Löschen der großen Datei war der Upload wieder verfügbar.
- Die Eingabe im Bildbeschreibungsdialog blieb auch nach einem Wechsel
  zurück zu „Formatiert“ stabil. Das Löschsymbol leerte den Wert, die
  erneute Eingabe blieb vollständig erhalten. Der gespeicherte Text
  erschien anschließend an der Platzierung und in der Markdown-Quelle.
- Der Download per Doppelklick lieferte das PDF mit Originalnamen und
  den erwarteten Daten. Doppelklick auf das JPEG zeigte das Original
  in der Großansicht. Eine Tabelle mit Bild sowie Dateiverweise im
  Blockzitat und der nummerierten Liste überstanden den Moduswechsel
  und waren in der Vorschau nutzbar.
- Beim Wechsel zwischen zwei Vorgängen blieben die Anhänge beim
  jeweiligen Entwurf. Ein interner Vermerk blieb auch nach der Rückkehr
  intern. Eine neue öffentliche Antwort wurde während der eigenen Eingabe
  angezeigt, ohne Text und Datei des anfragenden Kontos zu verlieren.
  Nach dem Schließen des Vorgangs blieb die gesendete Datei abrufbar.
- Die Wiederherstellungshilfe erhielt Text und Anhang beim Wechsel zwischen
  Deutsch und Englisch. Ein synthetisches PNG mit 2,1 MB Eingabedaten
  wurde jeweils bei 3 MiB akzeptiert und bei 1 MiB abgelehnt, unabhängig
  von der Einstellung für die jeweils andere Bildart.
- Nach dem Löschen einer Mitteilung aus dem persönlichen Postfach lieferte
  ihr ehemaliger Anhang dem Empfänger HTTP 404. Die Versandhistorie des
  Absenders lieferte weiterhin dasselbe PDF. Beim Wechsel des Vorgangs
  während eines verzögerten Uploads gelangte die Datei in keinen anderen
  Entwurf. Ein neuer Versuch im ursprünglichen Vorgang gelang.
- Per emulierter Fingergeste ließ sich der native Ziehgriff auf 390 px in
  „Formatiert“ und „Markdown“ benutzen. Beide Änderungen um je 90 px
  blieben beim Moduswechsel erhalten. Im Vollbild passten sich die
  Schreibfläche und die rechten Werkzeuge an eine Vergrößerung bis 130 % an.
- Java-Code war im Ticket farbig, in der Markdown-Quelle blieb der
  Codeinhalt neutral. Bei der simulierten Kopieraktion blieben die vier
  Leerzeichen sowie Umlaute, spitze Klammern und kaufmännisches Und
  unverändert. Ein Block mit unbekannter Sprache blieb im Ticket neutral.
- Nach 30 Minuten und 19 Sekunden ohne offene Tabs war die normale
  Testsitzung abgelaufen. Die Hilfe führte zur Anmeldung, der alte
  Dateilink zur Startseite. Es wurde keine Datei ausgeliefert. Bei einem
  getrennten offenen Entwurf blieb die Eingabe über 20 Minuten und
  19 Sekunden erhalten. Nach einer Änderung war die Vorschau mit beiden
  ursprünglichen Anhängen nutzbar.
- In der Wartungsphase blieb der offene Mitteilungsentwurf erhalten und
  die Vorschauaktion war gesperrt. Die anfragende Person konnte den
  Ticketanhang nach Ende der Wartung wieder abrufen. Die Verwaltung
  behielt ihren Zugriff.
- Bei zwölf Anhängen ließ sich bis zum letzten Eintrag scrollen und
  genau diese Datei entfernen. Das während eines anderen Stapels auf
  zwei gesenkte Limit ließ nur die ersten zwei Dateien zu und erklärte
  die Ablehnung der übrigen.
- Nach Abbruch einer langsam übertragenen Datei waren Text und
  Dateiauswahl weiter nutzbar. Ein Bild aus einem verzögerten
  Zwischenablage-Upload wurde auch nach einem Moduswechsel genau einmal
  eingefügt. In einer veröffentlichten Mitteilung erhielten beide
  ausgewählten Testkonten das Inline-Bild und die zwei Anhänge.
- Beim Löschen einer mehrfach verlinkten Datei blieben die beiden
  Linktexte als normaler Text stehen. Die gespeicherte Adresse lieferte
  danach HTTP 404. Ein begrenzender Speicherstand gab nach dem Löschen
  eines anderen Anhangs den Upload im zweiten Entwurf wieder frei.
- Ein gedrosselter Download von 4 MiB dauerte 31 Sekunden. Die Antwort
  ließ sich währenddessen weiterschreiben und die Datei war vollständig.
  Der Wechsel zwischen Hoch- und Querformat ließ Quelle und Anhang im
  maximierten Editor erhalten.

## Nachprüfungen der Korrekturen

Korrekturen und gezielte Nachprüfungen liefen von 06:14:36 bis 06:38:20 Uhr
MEZ. Die neun interaktiven Browsernachprüfungen verwendeten das neu gebaute Image
`sha256:4c9776c896eaaec24d0f095875df027bb8fac3ef991ad416244a34b54aa9f660`.
Der automatisierte Editorlauf lief auf diesem Image mit **5 von 5 Fällen
auf Deutsch und 5 von 5 auf Englisch** durch.
Die Avatargruppe bestand auf demselben Image mit **2 von 2 Fällen je Sprache**.
Der Fall im Versandarchiv tippte die Gruppe in einem Browserkontext mit
emuliertem Touch an und prüfte die Suche für die ausgewählte Mitteilung.

| Prüffall | Beobachtetes Ergebnis am neuen Stand |
| --- | --- |
| Markdown auf 320 px | Alle Zeichen blieben im Alternativtext. Die normal große und die maximierte Schreibfläche scrollten vollständig oberhalb der Fußleiste. „Formatiert“ übernahm den Text. |
| Tastaturhilfe und Wiederholen | Nach `Alt+0` und Schließen war sofortiges Weiterschreiben möglich. Der dauerhafte Editorfall prüfte `Strg+Umschalt+Z` nach einer Änderung im Alternativtext. |
| Breite und Menü | Die Anhangsleiste reichte bis zur rechten Editorkante. Ein langer Dateiname ließ beide Aktionen erreichbar. Das Menü blieb über ein Wartungsintervall hinaus offen und öffnete anschließend den Beschreibungsdialog. |
| Unbegrenzte Anzahl und Dateinamen | Der dauerhafte Browserfall lud vier gültige Dateien zusammen hoch und erhielt bei der zweiten gleichnamigen Datei den nummerierten Linktext. |
| Ablehnung und Transfer | Die ungültige Datei öffnete den Anhangsbereich mit einer Meldung. Die Meldung blieb mit einer gültigen Datei aus derselben Auswahl sichtbar. Nach simuliertem HTTP 503 erschien eine Transfermeldung. Der erneute Upload gelang. |
| Dateiaktion und Speicherbudget | Bei voller Anzahl war die Dateiaktion auch im Vollbild deaktiviert. Löschen schaltete sie wieder frei. Vier Dateien mit je 5 MiB erreichten das Entwurfsbudget. Die nächste Datei erhielt einen konkreten Speicherhinweis und ließ sich nach Löschen hochladen. |
| Bildersatz und fremder Entwurfsverweis | Die Ersatzanzeige zeigte den Alternativtext. Ein Verweis aus einem anderen Entwurf stoppte die Vorschau mit einem Hinweis zu Anhängen. Die eigene PDF-Datei blieb nach der Korrektur in der Vorschau verfügbar. |
| Ticketrechte | GET und HEAD lieferten für berechtigte Sitzungen HTTP 200. Das fremde Konto erhielt HTTP 404 für die öffentliche ZIP-Datei. Bei internen PDF- und Bildanhängen erhielten auch Antragsteller HTTP 404, während der Verwaltungszugriff funktionierte. |

Im ersten Aufbau des Browser-Images fiel ein bestehender 2FA-Test aus,
weil seine Test-UI vor dem Ende verloren ging. Die Testinstanz hält
die UI jetzt bis zum Abbau. Die vier gezielten Fälle und der folgende
Imageaufbau liefen erfolgreich.

Der Produktionsbuild mit den 212 gezielten JUnit-Prüfungen der Anwendung
und die 51 Prüfungen der Browserauswahl waren erfolgreich. Die noch offenen
automatisierten Varianten stehen im [Testbedarf](../testbedarf.md#browser-tests).

Das lokale Journal liegt unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-2f4d9187/observations.json`.
Die Einzelnachweise für den korrigierten Stand stehen unter
`D:/VaadinSpringApp/browser-runs/editor-erkundung-6e71f0c4/observations.json`.

## Ertrag der Erkundung

Die schnelle Standardabfolge beim Upload und in der Vorschau hatte im
gezielten Browserlauf funktioniert. Im längeren Gebrauch schloss eine
Statusabfrage das Aktionsmenü. Ein schneller Test konnte noch vor dem
Schließen klicken. Mehrere Zeichen pro Eingabe, längere Dateinamen und
schmale Browserfenster machten weitere sichtbare Probleme erkennbar.
Die Fälle mit einem geänderten Limit und einem Wechsel in einen anderen
Vorgang zeigten, welche Entwurfsdaten in solchen Zwischenzuständen erhalten
blieben. Das war sowohl für die Bedienung als auch für die Datenzuordnung
aussagekräftig.

Ein vergleichbares Prüffenster lohnt sich bei Änderungen, die Eingabe,
Fokus, Upload und mehrere Ansichten verbinden. Gezielte Browserfälle
halten die wichtigsten dieser Verträge nach der Korrektur dauerhaft fest.
Die Touch-Gesten wurden im Browser emuliert. Die Dateiauswahl und
Zwischenablageaktionen verwendeten synthetische Dateien. Ein physisches
Smartphone und dessen Systemdialoge waren nicht Teil dieses Laufs.

## Fortsetzung am Vormittag

Die Fortsetzung begann um **09:32:38 Uhr MEZ** und endete um
**11:17:05 Uhr MEZ**. Die sechs Browserabschnitte dauerten insgesamt
**1 Stunde, 11 Minuten und 11 Sekunden**, einschließlich der beobachteten
Pausen im offenen Editor. Build- und Korrekturzeiten zwischen den Abschnitten
zählen nicht dazu. 151 von 176 protokollierten Versuchen ergaben
auswertbare Beobachtungen. Die Zahl umfasst Nachprüfungen und Wiederholungen.

Vier neue Befunde wurden korrigiert und nachgeprüft. Sie betrafen Codeblöcke,
verzögerte Zwischenablagebilder innerhalb derselben Ansicht, nummerierte
Listen und Rückgängig/Wiederholen beim Wechsel zu Markdown. Auch die zuvor
offene Sprachkennzeichnung einer einzelnen Seite ist korrigiert. Zwei
Befunde bleiben offen. Sie betreffen einen laufenden Upload beim
Ansichtswechsel und den Sprachwechsel zwischen zwei Tabs derselben Sitzung.

Die erste Browserphase der Fortsetzung lief von **09:32:38 bis 09:44:19 Uhr MEZ**
mit neu angelegten, isolierten Testkonten. Von 70 protokollierten Versuchen
ergaben 59 Beobachtungen. Darunter sind Wiederholungen, die einen anderen
Browserzustand oder den Auslöser geprüft haben.

- Alle sechs Überschriften, Grundformatierungen, Ausrichtungen, Listen,
  Zitate und Linkziele blieben im Rundweg zwischen „Formatiert“ und Markdown
  erhalten. Eine Tabelle mit einfacher Kopfzeile wurde als Markdown exportiert.
  Verbundene Kopfzellen mit Zitat und Link blieben als HTML erhalten.
- HTML, JavaScript, CSS, PHP, Ruby, Python, Java, C, C# und C++ wurden in
  der Vorschau eingefärbt. Zwei Blöcke ohne bekannte Sprache blieben
  einfarbig in Monospace. Die Quelle färbte Überschriften, HTML und Links.
  Der Java-Inhalt in der Quelle blieb einfarbig.
- Bei 320 px blieben Fußleiste, Vollbild und Feldhilfe bedienbar. Nach
  `Alt+0` war Weiterschreiben möglich. Escape führte zum kleineren Feld
  zurück und behielt den Entwurf.
- PDF, ZIP und JPEG ließen sich gemeinsam aus Markdown anhängen. Der
  Zähler ging nach bestätigtem Löschen von drei auf zwei zurück. Die
  Bildbeschreibung und die Größenwahl erreichten den Posteingang.
  Der PDF-Download aus der Nachricht hatte den Originaldateinamen und
  stimmte bytegenau. Im Wiederherstellungsticket blieb ein TXT-Anhang
  neben farbigem Code und einer Tabelle erhalten.
- Zwei Befunde wurden reproduziert. Die öffentliche Startseite und
  die Wiederherstellungshilfe behielten `lang=en` auch mit deutscher
  Überschrift. Ein mit vier Backticks begonnener Codeblock verlor bei
  der Eingabe von drei Backticks die Zeichen und beendete den Block.
  Nachtests am korrigierten Stand laufen.

Die Messung und das Journal liegen unter
`D:/VaadinSpringApp/browser-runs/editor-erkundung-8e1be0fb/continuation-timing.json`
und `D:/VaadinSpringApp/browser-runs/editor-erkundung-8e1be0fb/continuation.json`.

Die zweite Browserphase lief von **09:50:42 bis 10:01:24 Uhr MEZ**.
21 der 22 protokollierten Versuche ergaben auswertbare Beobachtungen.

- Die Seitensprache folgte auf der Startseite und in der eingeschränkten
  Wiederherstellungshilfe beiden Sprachwechseln und blieb nach Neuladen korrekt.
  Der 2FA-Browserfall mit Wechsel in beide Richtungen bestand auf Deutsch
  und Englisch. Der Fehler ist im Fehlerregister geschlossen.
- Vier öffnende Backticks ließen drei Backticks im Inhalt stehen. Nach
  Rückgängig und Wiederholen war die gemerkte Länge noch verloren. Die
  Korrektur wurde auf den Zustand in der Rückgängig-Historie erweitert.
- Getrennt geprüft wurden das Einfügen und Löschen von Zeilen und Spalten,
  Zeilen- und Zellüberschriften, eine Fußzeile, Kopieren und Einfügen einer
  Zeile sowie das Verbinden und erneute Aufteilen einer Zelle nach dem
  Markdown-Rundweg. Escape schloss Menüs und Linkdialog im Vollbild, und
  ein zweites Escape kehrte zum normal großen Editor zurück.
- `Alt+F10` und Tab erreichten die Werkzeuggruppen. Nach Escape ging die
  Texteingabe am vorherigen Cursor weiter. Strg+B, Strg+I und Strg+U ließen
  sich kombinieren und anschließend mit „Formatierung entfernen“ lösen.
  Die Vorschau akzeptierte 4.000 Zeichen. Bei 4.001 war das Feld ungültig
  und die Sendeaktion blieb geschlossen.
- Ein 1.200 px breites Bild wurde mit 240, 480 und 832 px dargestellt.
  Die mittlere Größe blieb im Markdown und in der Vorschau erhalten.
- Ein verzögerter Upload aus der Zwischenablage offenbarte eine Lücke
  in beiden Schreibansichten. Wer nach dem Einfügen weiter unten schrieb,
  fand das Bild in Markdown an der neuen Stelle. „Formatiert“ setzte das
  Bild an die ursprüngliche Stelle, versetzte aber den aktuellen Cursor
  zurück. Die Korrektur markiert den Einfügeort pro Upload und hält den
  aktuellen Schreibcursor. Der Nachtest folgt am nächsten Build.

Nachweise stehen unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-5a5d28df/continuation.json`.

Die dritte Browserphase lief von **10:08:22 bis 10:14:30 Uhr MEZ**.
12 der 19 protokollierten Versuche ergaben auswertbare Beobachtungen.

- Nach dem verzögerten Upload blieb das Bild in beiden Ansichten am
  ursprünglichen Ort. Weiterschreiben erfolgte in der neuen Zeile. Bereits
  ersetzter Auswahltext blieb erhalten. Auch beim Wechsel ins Titelfeld
  blieb dessen Eingabefokus erhalten. Der neue gezielte Browserfall bestand
  auf Deutsch und Englisch.
- Nach Rückgängig und Wiederholen blieben die kürzeren Backticks und die
  Einrückung im Code. Im aus Markdown geladenen Block konnte eine letzte
  Zeile mit wörtlichen Backticks beim nächsten Enter noch verschwinden.
  Die Korrektur berücksichtigt die Zeile am Cursor und die im geladenen
  Code vorhandenen Backticks.
- Zwei Bilddateien erreichten per Drag-and-drop den Text in derselben
  Reihenfolge. Ein PDF landete in der Anhangsliste. Zwei nacheinander
  eingefügte Zwischenablagebilder am selben Punkt behielten ihre Reihenfolge
  in Markdown. Im formatierten Editor war sie nach der Cursor-Korrektur
  vertauscht. Die verbliebene Einfügeposition wird dort jetzt nach dem
  ersten Bild fortgeschrieben. Der Nachtest folgt.
- Im installierten Chrome und Edge blieb die lange Markdown-Quelle bei
  320 px bis zur letzten Zeile scrollbar. Die Fußleiste blieb frei.

Nachweise stehen unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-86793928/continuation.json`.

Die vierte Browserphase lief von **10:20:43 bis 10:35:21 Uhr MEZ**.
28 der 30 protokollierten Versuche ergaben auswertbare Beobachtungen.
Der nach den Upload- und Codekorrekturen gebaute Stand bestand den
Editorlauf mit **6 von 6 Fällen auf Deutsch und
6 von 6 auf Englisch**. Beide Läufe verwendeten dasselbe Image
`sha256:cdb6e6b794433af084b17b0db5f90fa1204caf43beca4ef812a18253bfe6fe96`.
Der lokale Produktionsbuild mit 73 gezielten JUnit-Prüfungen, alle 39
Frontend-Offlinetests und die 51 Prüfungen der Browserauswahl waren grün.

- Beim ersten Enter nach dem Wechsel aus Markdown blieb eine letzte Zeile
  mit wörtlichen Backticks erhalten. Nach Rückgängig und Wiederholen
  blieben sowohl kürzere Backticks als auch die Einrückung im Codeblock.
- Zwei wartende Zwischenablagebilder erschienen in beiden Ansichten in
  Eingabereihenfolge. Nach einem simulierten Transferabbruch blieb der
  Text erhalten und der nächste Versuch legte genau einen Anhang an.
- In zwei Tabs derselben Testsitzung blieb das Bild dem einen Entwurf
  und das PDF dem anderen zugeordnet. Eine Tabelle mit 20 Spalten
  ließ sich in einer 320 px breiten Vorschau innerhalb des Panels scrollen.
  Im mobilen Ticket blieben Zitat, Link, Unterstreichung, Ausrichtung
  und gefärbter Python-Code gemeinsam erhalten. Die Browserauswahl
  bewahrte Einrückung, Sonderzeichen und die innere Leerzeile.
- Nach 10 Minuten und 28 Sekunden ohne Eingaben im ersten Tab blieb
  sein Entwurf mit einem Bild erhalten. Der zweite Tab hatte weiterhin
  zwei Dateien. Ein zusätzlicher Sprachwechsel in derselben Sitzung
  ließ allerdings die neue Vorschau im ersten Tab `Attachments · 1`
  anzeigen, während Überschrift und `lang` deutsch blieben. In zwei
  frisch geöffneten Tabs war derselbe Effekt reproduzierbar. Der Entwurf
  selbst blieb erhalten. Der Befund ist offen.
- **Offen:** Beim Ansichtswechsel während eines wartenden Bild-Uploads
  erscheint das Bild einmalig am neuen Schreibcursor. Beide Richtungen
  sind reproduziert und im Fehlerregister erfasst. Während die
  Schreibansicht gleich bleibt, sind Einfügeort und Schreibcursor abgesichert.
- Beim Variieren der Standardformatierungen blieb eine verschachtelte
  Hervorhebung ebenso erhalten wie ein Link mit eigenen Klammern und
  Titel. Die Umwandlung einer nummerierten Liste mit Startwert drei
  setzte die sichtbare Nummerierung dagegen wieder auf eins. Die
  Korrektur dieser Umwandlung wird gezielt geprüft.

Das Journal liegt unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-ee8da512/continuation.json`.

Die fünfte Browserphase lief von **10:43:09 bis 10:48:35 Uhr MEZ**.
24 der 25 protokollierten Versuche ergaben auswertbare Beobachtungen.

- Die korrigierte Nummerierung begann in Markdown, im formatierten Editor
  und in der Vorschau bei drei. Null und eine Unterliste ab sieben blieben
  im Rundweg erhalten. Ungültige Startwerte fielen auf eins zurück. Der
  Produktionsbuild mit 74 gezielten JUnit-Prüfungen bestand. Der Editorlauf
  bestand auf diesem Stand mit je sechs Fällen auf Deutsch und Englisch.
- Rückgängig nach einem eingefügten Bild entfernte nur die Platzierung.
  Der Anhangszähler blieb bei eins. Wiederholen setzte dasselbe Bild zurück.
  Nach bestätigtem Löschen des Anhangs verschwanden beide Platzierungen.
  Rückgängig holte den entfernten Dateiverweis nicht zurück.
- Ein offener Wiederherstellungsentwurf blieb nach 4 Minuten und
  22 Sekunden ohne Eingaben unverändert im Vollbild. Der gespeicherte
  Beitrag enthielt weiterhin das PDF, die Liste ab drei und gefärbten Code.
- Ein erneutes Rückgängig im formatierten Editor stellte Fett und Kursiv
  sichtbar wieder her. In der Markdown-Quelle fehlten sie trotzdem. Bei
  der nächsten Texteingabe gingen beide Markierungen tatsächlich verloren.
  Mit der im Testbrowser ergänzten Weitergabe des Undo-/Redo-Signals
  blieben Quelltext, anschließende Eingabe und Wiederholen konsistent.
  Der folgende Build übernahm die Änderung. Sein Nachtest steht unten.

Das Journal liegt unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-f0bf0a67/continuation.json`.

Die sechste Browserphase lief von **10:54:31 bis 11:17:05 Uhr MEZ**.
7 der 10 protokollierten Versuche ergaben auswertbare Beobachtungen. Der Nachtest
am zuletzt gebauten Stand bestätigte Fett und Kursiv im Markdown nach
Rückgängig. Anschließendes Weiterschreiben behielt beide Markierungen.
Wiederholen brachte die erneut gesetzte Formatierung ebenfalls in die
Quelle. Das Vollbild und der Rückfokus aus der Tastaturhilfe funktionierten
auch mit geänderter Quelle.

Der eingeschränkt angemeldete Wiederherstellungsentwurf blieb mindestens
20 Minuten ohne Eingaben im Vollbild geöffnet. Danach ließ er sich ergänzen
und speichern. Im Ticket blieben der farbige Python-Code, die Liste ab drei
und das PDF erhalten. Der Download hatte denselben Namen und Inhalt wie
die ursprüngliche Testdatei.

Der Editorlauf bestand mit **6 von 6 Fällen auf Deutsch und 6 von 6 auf
Englisch** auf demselben Image
`sha256:b71b8ec06d25f703fdf3446d51291e6ec15fb061786c758678078cb264382970`.
Der Produktionsbuild mit 74 gezielten JUnit-Tests sowie Spotless und
Checkstyle waren erfolgreich. 39 Frontend-Offlinetests und 51 Prüfungen
der Browserauswahl bestanden ebenfalls.

Das Journal liegt unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-dc401dd6/continuation.json`.

## Erkundung nach den Folgearbeiten

Beginn **25.11.2026, 19:04:06 Uhr MEZ**. Die zweite Browserphase begann um
**19:16:53 Uhr MEZ** am neu gebauten Stand mit der Korrektur für leere
Tabellenzellen. Die Erkundung verwendet Chromium und eigene lokale
Testdaten. Die Abläufe wurden direkt in der Anwendung ausgeführt.

- **Verlauf.** Im leeren formatierten Editor waren Rückgängig und
  Wiederholen sichtbar gedämpft und deaktiviert. Nach Eingabe, Rückgängig
  und Wiederholen wechselten die Zustände passend zum Verlauf. In Markdown
  wurden `****` eingefügt und das folgende Wort stand zwischen den Sternchen.
- **Markdown.** Überschrift, Aufzählung aus mehreren markierten Zeilen,
  Tabellenvorlage und die Tastenkürzel für Fett wurden bedient. „Formatierung
  entfernen“ ließ den markierten Text stehen. Neu eingefügte Tabellen mit
  leeren Zellen ließen sich zuerst nicht erweitern. Nach der Korrektur
  einer leeren Zelle eine Datenzeile hinzugefügt, kopiert und eingefügt.
  Die formatierte Ansicht zeigte die drei resultierenden Datenzeilen.
- **Anhangsliste.** Am Desktop hatten drei Zeilen 228 px sichtbare Höhe
  und 228 px Inhalt. Der vierte Anhang erhöhte nur den Inhalt auf 304 px.
  Bei 390 px Fensterbreite passten drei Zeilen mit zusammen 324 px in die
  Liste. Die sichtbare Dateiauswahl nahm mehrere Dateien an.
- **Maximieren.** Auf 390 px blieben die Anhänge aufklappbar. Die
  Schreibfläche war bei geöffneten Anhängen zunächst kleiner als in
  Normalgröße. Nach der Korrektur bot sie in der beobachteten Ansicht
  geöffnet 183 px, geschlossen 519 px und nach Escape wieder 144 px.
- **Übertragung.** Bei gedrosselter Verbindung übertrug der Browser eine
  Datei und stellte zwei weitere zurück. Die dritte kam während der
  laufenden Übertragung hinzu. Im deutschen Tab waren die Vaadin-Texte
  „Queued“ und „Connecting“ sichtbar. Die Statusübersetzungen sind ergänzt.
- **Dialoge und Vorschau.** Die Miniatur im Bild-Löschdialog war 36 px
  hoch und lag innerhalb der Metadatenkarte. Abbrechen ließ den Anhang
  bestehen. Die Lightbox ließ sich per Escape und Klick neben das Bild
  schließen. In der Benachrichtigungsvorschau waren Bild und Tabelle sichtbar.
  Der Menürahmen pro Aktion und die aufgehellte Fläche in der Lightbox
  wurden im Browser als Kaskadeneffekte erkannt.

Die dritte Browserphase lief von **19:31:47 bis 19:39:09 Uhr MEZ**.

- **Upload-Status und Menü.** Bei einer aktiven und zwei wartenden
  Übertragungen zeigten die Einträge „Wartet“ und „noch 00:00:16“. Die
  normalen Menüaktionen hatten keinen Rahmen. Die rote Löschaktion blieb
  durch eine Linie abgesetzt. Die Lightbox hatte eine transparente Fläche
  und den ovalen Schließbutton. Escape schloss sie.
- **Datei löschen und herunterladen.** Die Metadatenkarte war 72 px hoch.
  Der Dialoginhalt passte ohne Scrollen. Abbrechen behielt die Datei. Der
  Doppelklick lud sie unter ihrem Originalnamen herunter, Bestätigen
  entfernte sie aus der Liste.
- **Vorschau und Versand.** Ein Bild wurde nach einer Tabelle in die
  Markdown-Quelle eingefügt und blieb beim Wechsel außerhalb der Tabelle.
  Das Linkwerkzeug setzte die Markdown-Klammern. Der eingegebene Link und
  der Codeblock erschienen zusammen mit Bild und Tabelle in der Vorschau.
  Der Versand an die beiden isolierten Testkonten erzeugte den Eintrag
  unter „Gesendete Benachrichtigungen“ und leerte den Entwurf.
- **Escape bei Anhangsmenü im maximierten Editor.** Bei 390 px Breite
  verkleinerte Escape den Editor, während das geöffnete Menü stehen blieb.
  Der Editor überlässt Escape jetzt dem geöffneten Anhangsmenü.

Die vierte Browserphase lief von **19:40:38 bis 19:42:16 Uhr MEZ**.

- **Escape-Nachtest.** Escape schloss das Anhangsmenü sowohl mit Fokus
  auf dem Auslöser als auch mit Fokus auf einer Aktion. Der Editor blieb
  maximiert. Danach kehrte der Fokus zum Menüauslöser zurück und ein
  weiterer Tastendruck verkleinerte den Editor. Escape in der Lightbox
  schloss das Bild und erhielt das Vollbild des Editors.
- **Hochformat in der Lightbox.** Direkt im frischen Entwurf wurde ein
  Bild mit 400 × 1.200 px bei 390 × 844 px Fenstergröße abgeschnitten.
  Die Größenbegrenzung wurde erst mit der formatierten Leseansicht geladen.
  Sie steht jetzt bei den Lightbox-Regeln und wird auch im reinen
  Entwurf geladen.

Die fünfte Browserphase lief von **19:43:54 bis 19:56:22 Uhr MEZ**.

- **Lightbox-Nachtest.** Im frischen Entwurf bei 390 × 844 px blieben
  das Hochformatbild mit 243 × 728 px und das Querformatbild mit
  342 × 114 px vollständig sichtbar. Das Seitenverhältnis stimmte bei
  beiden. Klick neben das Bild schloss die Lightbox.
- **Zwischenablage und Ansichtswechsel.** Ein Bild-Upload per Strg+V
  wurde in beiden Richtungen beim Wechsel der Editoransicht aufgehalten.
  Nach Freigabe erschien das Bild jeweils zwischen den vorgesehenen
  Textteilen. Der von Hand eingetippte Alt-Text „Portal-Ansicht“ blieb
  zusammen und stand in „Formatiert“ am Bild.
- **Englisch, Tabellen und Feldhilfe.** Die Kontosprache wurde im selben
  Anwendungsstand gewechselt. Eine kopierte Markdown-Tabellenspalte ließ
  sich einfügen, löschen und per Undo zurückholen. „Formatted“ zeigte
  anschließend die drei erwarteten Spalten. Alt+0 scrollte im maximierten
  Markdown zur Tastaturhilfe, Schließen gab den Fokus an die Quelle zurück.
- **Höhe und Löschen.** Nach Ziehen von 244 auf 317 px blieb die Schreibhöhe
  nach Ansichtswechsel und Rückkehr aus dem Vollbild bei 317 px. Das
  Lösch-X behielt seine Abstände zur Schreibfläche und verschwand nach
  dem Leeren. Der Bildbeschreibungsdialog änderte den Alt-Text im
  Editor. Beim Löschen verschwanden Listenzeile und Bild aus dem Entwurf.
- **Dateien in der Ablage.** Vier Dateien ließen sich gemeinsam in die
  Ablage ziehen. Die Liste blieb bei drei sichtbaren Zeilen scrollbar.
  Ein Doppelklick auf das ZIP startete den Download mit Originalnamen.
- **Dateiversion und Link.** Zwei Dateien mit gleichem Namen und anderem
  Inhalt erschienen als `Wartung.txt` und `Wartung (2).txt`. Der Link
  auf die zweite Datei und ein Ticketlink blieben beim Wechsel erhalten.
  Das Löschen der zweiten Datei entfernte ihren Link und behielt die
  erste Datei, den Linktext und den Ticketlink. Der Download der zweiten
  Version hatte den Originalnamen und nach SHA-256 den Inhalt der zweiten
  Testdatei.
- **Mengenlimit und Fensterwechsel.** Mit Limit drei waren `0 of 3`,
  `3 of 3` und nach Löschen `2 of 3` sichtbar. Bei erreichtem Limit war
  die Auswahl gesperrt und danach wieder nutzbar. Beim Wechsel von
  390 × 844 auf 844 × 390 px blieben Text und Anhangsmenü im maximierten
  Editor erreichbar.
- **Wiederherstellungsanfrage.** Eine Anfrage mit Text, eingebettetem Bild
  und Textdatei ließ sich über Markdown erstellen. Das erzeugte Testticket
  `#10001` zeigte die Nachricht mit Bildvorschau.
- **Markdown-Formate.** Kursiv, Durchgestrichen, Monospace, nummerierte
  Liste, Zitat, Überschrift 6 und Rückkehr zum Absatz wurden als Quelle
  und formatiert geprüft. Unterstreichen und Ausrichtung blieben in
  Markdown deaktiviert.
- **Codeblock aus eingefügtem Java-Text.** Strg+V übernahm die Methode
  zunächst als normalen Absatztext. Nach Auswahl und Klick auf Codeblock
  erkannte der Editor Java. Geschützte Leerzeichen der Absatzeinrückung
  führten beim Wechsel jedoch zu einem HTML-Block. Das Werkzeug wandelt
  diese führenden Leerzeichen jetzt beim Erstellen in übliche
  Einrückung um.

Die sechste Browserphase lief von **19:57:50 bis 20:36:47 Uhr MEZ**.

- **Java-Codeblock-Nachtest.** Strg+V außerhalb eines Blocks blieb eine
  normale Texteingabe. Das Codeblock-Werkzeug erkannte Java, die Quelle
  enthielt `` ```java `` mit der ursprünglichen Breite der Einrückung.
  Nach dem Wechsel zurück blieben die Sprache und der Code erhalten.
- **320 px Smartphonebreite.** Drei Anhangszeilen passten mit 324 px Höhe
  ohne Scrollleiste in ihre Liste. Der maximierte Arbeitsbereich passte
  in das Panel. Sein Anhangsmenü blieb innerhalb des Fensters und ließ
  sich vor dem Vollbild per Escape schließen. Mit vier Anhängen wuchs
  der Inhalt auf 432 px. Nach Scrollen und Löschen des vierten sprang
  die Liste auf 324 px ohne Scrollleiste zurück.
- **Englischer Nachtest am selben Build.** Das Fett-Werkzeug erzeugte
  `**Release**`. Undo nahm die Texteingabe zurück und ließ `****`
  stehen. Redo stellte das Wort zwischen den Sternchen wieder her.
  Alt+F10 fokussierte die Absatzwahl. Enter öffnete das Menü und Escape
  schloss es bei unverändertem Quelltext.
- **Vorschau während eines Uploads.** Der Klick auf die Vorschau meldete
  „Wait for the upload to finish.“ Nach Abschluss waren der unveränderte
  Entwurf und beide Dateien in der Vorschau sichtbar.
- **Fortsetzen nach einer Pause.** Der maximierte Markdown-Entwurf blieb
  von 20:03:48 bis 20:07:37 Uhr MEZ geöffnet. Danach waren Text und beide
  Anhänge noch da. Der ergänzte Absatz erschien beim Wechsel zu
  „Formatted“. Das Vollbild ließ sich danach normal verlassen.
- **Breiter Desktop.** Bei 2.320 × 1.276 px füllte das Vollbild die
  Innenbreite des Benachrichtigungspanels aus. Der Seitenkopf blieb frei.
  Feldhilfe und Lösch-X blieben rechts im Editor sichtbar.
- **Wartenden Upload abbrechen.** Das X entfernte die zweite Datei aus
  der Warteschlange. Die aktive erste Datei wurde fertig übertragen und
  blieb unten in der scrollbaren Liste erreichbar. Die entfernte Datei
  erschien dort nicht.

### Ergebnis der Prüfungen

Das Erkundungsfenster endete am **25.11.2026 um 20:36:47 Uhr MEZ** und
umfasst auch Builds und Pausen. 29 Prüfgruppen sind einschließlich der
Nachprüfungen protokolliert. Acht
bestätigte Befunde wurden korrigiert und am Browser nachgeprüft. Sie
betrafen leere Tabellenzellen, die verfügbare Schreibfläche auf dem
Smartphone, deutsche Upload-Statustexte, die Einzelrahmen im Anhangsmenü,
die Fläche hinter der Lightbox, Escape bei geöffnetem Anhangsmenü,
abgeschnittene Hochformate und die Markdown-Ausgabe von Java-Codeblöcken.

Der letzte Produktionsbuild lief mit 44 bestandenen gezielten JUnit-Tests.
Die CSS- und Java-Stilprüfungen waren erfolgreich. Die Browsererkundung
wurde direkt auf Deutsch und Englisch ausgeführt. Offene automatisierte
Prüfungen stehen im [Testbedarf](../testbedarf.md#browser-tests).

## Entwurfsbudget und Bereinigungsassistent

Der direkte Vergleich im isolierten Browser lief am **26.11.2026 von
03:05:22 bis 03:05:44 Uhr MEZ**. Ein vorausgehender Lauf von 02:59:46 bis
03:00:17 Uhr bestätigte den Upload und die ersten Aufnahmen. Der Mobiltest
brauchte einen erneuten Lauf mit einem Klick direkt auf den Schalter.

- Im selben Entwurf wurden drei TXT-Dateien mit jeweils 25.000.000 Bytes
  vollständig hochgeladen. Die Liste zeigte drei von drei Anhängen.
- Bei 1.440 und 390 px wurden Assistent und Bestätigung jeweils mit der
  E-Mail-Queue verglichen. Abbrechen ließ den Entwurf bestehen.
- Am Smartphone zeigte die Sofortbereinigung die Warnung. Der Lauf entfernte
  alle drei Anhänge und erschien mit Anzahl und freigegebenem Speicher im
  Verlauf.
- Die Gegenüberstellung zeigte Unterschiede bei Kartenabständen und Status-Badge.
  Der Upload-Assistent verwendet für diese Elemente jetzt dieselben CSS-Regeln
  wie die E-Mail-Queue. Die abschließende Sichtung ist Teil des Nachtests.

Vergleichsaufnahmen und der Beleg für 75 MB liegen im lokalen Laufordner
`bereinigung-sichtung-c73c77fd`.

### Nachtest mit Anwendungsneustart

Die Prüfung lief am **26.11.2026 von 03:29:11 bis 03:29:52 Uhr MEZ** mit einer
eigenen Testdatenbank. Zuerst wurde eine Mitteilung mit TXT-Anhang gesendet.
Anschließend belegten drei offene Tabs die drei Entwurfsplätze. Der vierte
Upload wurde abgewiesen. Nach dem Neustart war die Mitteilung im Postfach
verfügbar und die heruntergeladene Datei stimmte bytegenau mit der Testdatei
überein. Ein neuer Entwurf zeigte null Anhänge und nahm die nächste Datei an.
Der Beleg liegt im Laufordner `entwurf-neustart-a5a4eee4`.

### Uploadgrenzen und großes JPEG

Die Prüfung lief am **26.11.2026 von 03:32:06 bis 03:32:37 Uhr MEZ**.
Sie umfasste neun Prüfgruppen. Die Konfiguration wies 0 und 101 MB sowie
21 Anhänge zurück, akzeptierte 1 und 100 MB sowie 1 und 20 Anhänge und
setzte leere Felder auf die vorgesehenen Standardwerte zurück.

Ein JPEG mit 44.827.310 Byte wurde bei niedrigen Dateigrenzen abgelehnt.
Mit 100 MB war dasselbe Bild im Nachrichtenentwurf vorhanden und ließ
sich als Profilbild speichern. Eine Mehrfachauswahl von 21 Dateien ergab
genau 20 Anhänge. Der Laufordner heißt `upload-grenzen-55d1e1e2`.

## Erkundung von Entwurfsspeicher und Antragsablauf

Die erste Runde begann am **26.11.2026 um 03:37:50 Uhr MEZ**. Ein PNG mit
1.892.027 Bytes wurde beim Einfügen abgelehnt. Die Verarbeitung machte aus
dem RGB-Bild eine größere ARGB-Datei. Für Bilder ohne Transparenz bleibt
das RGB-Format erhalten. Bei Bedarf verkleinert der Editor PNG und JPEG
weiter proportional bis zum bestehenden Speicherlimit. Ein gezielter
JUnit-Test prüft zusätzlich ein detailreiches PNG mit Transparenz.

Der erfolgreiche Nachtest lief von **03:43:33 bis 03:44:10 Uhr MEZ**.
Er umfasst folgende acht Prüfgruppen einschließlich des Nachtests.

1. Die Karten der E-Mail-Queue und des Upload-Assistenten waren bei
   1.440 px Fensterbreite jeweils 894 px breit, bei 390 px jeweils 324 px.
2. Drei parallele Tabs konnten unabhängig hochladen, auch das zuvor
   abgelehnte PNG. Der vierte Editor blieb zum Schreiben benutzbar.
3. Die rote Limitmeldung blieb beim Wechsel in einen weiteren Tab sichtbar.
4. Eine geleerte Benutzerauswahl sprang auf alle Konten zurück und
   schaltete die Sofortbereinigung aus.
5. Abbrechen des Antragsdialogs ließ Entwurf und Limitmeldung bestehen.
6. Der zweite Antrag für dasselbe Konto wurde als Duplikat erkannt.
7. Die Bereinigung aus dem Ticket aktualisierte die noch geöffneten
   Entwürfe. Der nächste Upload gelang und der Markdown-Text blieb erhalten.
8. Verlauf und Postfach zeigten Konto, Ticket und Abschlussmeldung.

Aufnahmen und Dialogvergleich liegen im Laufordner
`editor-nachterkundung-1d4dad84`.

### Manuelle Bereinigung für einzelne und mehrere Konten

Der Lauf mit zwei getrennten Benutzerkonten und einem Superadmin lief am
**26.11.2026 von 03:45:29 bis 03:45:55 Uhr MEZ**. Er umfasste sechs Prüfgruppen.

1. Zwei Konten konnten parallel in getrennten Browserkontexten hochladen.
2. Die Mehrfachauswahl war bei 390 px bedienbar. Leeren sprang auf alle
   Benutzer zurück und schaltete die Sofortbereinigung aus.
3. Der reguläre Lauf für alle ließ die frischen Anhänge beider Konten bestehen.
4. Bei der Sofortbereinigung war der Warnhinweis auf das ausgewählte Konto bezogen.
5. Der Lauf entfernte nur dessen Anhang. Die betroffene Ansicht wurde direkt
   aktualisiert, der zweite Entwurf behielt seinen Anhang.
6. Die Sofortbereinigung für alle entfernte den verbliebenen Anhang. Ein neuer
   Upload gelang danach.

Die Aufnahme der Mehrfachauswahl liegt im Laufordner
`bereinigung-kontoumfang-d786382c`.

### Vollbild und Anhänge in drei schmalen Ansichten

Der erfolgreiche Lauf bei 390 px lief am **26.11.2026 von 04:00:44 bis
04:01:06 Uhr MEZ**. Die Aufnahmen liegen in
`editor-vollbild-kombinationen-5674df4b`. Drei Prüfgruppen wurden ausgeführt.

1. In der Mitteilung blieben drei Anhangszeilen vollständig sichtbar,
   die vierte war durch Scrollen erreichbar. Escape schloss zuerst das
   Menü und beim zweiten Drücken das Vollbild. Markdown blieb erhalten.
2. In der Wiederherstellungsanfrage ließ sich ein Hochformatbild im
   maximierten Editor einfügen. Nach dem Verkleinern konnte der Benutzer
   weiterschreiben und die Anfrage mitsamt Bild absenden.
3. Die Verwaltung konnte in der maximierten Markdown-Ansicht auf dieselbe
   Anfrage mit einem Bild antworten. Der Antragsteller sah das geladene
   Bild ohne erneute Navigation im Nachrichtenverlauf.

### Entwurfsplatz durch Löschen und Absenden freigeben

Der erfolgreiche Lauf mit einem Entwurfsplatz lief am **26.11.2026 von
04:03:40 bis 04:03:55 Uhr MEZ**. Der erste Tab belegte den Platz. Der zweite
Tab zeigte beim Upload die Meldung für einen belegten Platz. Nach dem Löschen
des letzten Anhangs konnte derselbe zweite Tab die Datei hochladen. Nach dem
Absenden dieser Mitteilung nahm der erste Tab die Datei erneut an. Der Beleg
für die drei Prüfgruppen liegt in `editor-entwurfsplatz-freigabe-5ca04c54`.

### Ablauf der Aufbewahrungsfrist

Der Lauf mit jeweils einer Minute für Prüfintervall und Aufbewahrung lief
am **26.11.2026 von 04:02:50 bis 04:04:53 Uhr MEZ**. Der reguläre manuelle
Lauf ließ den frischen Anhang bestehen. Nach Ablauf der Frist entfernte
die Automatik die Datei und aktualisierte den geöffneten Editor. Der Text
blieb erhalten, der Lauf erschien im Verlauf und ein erneuter Upload war
möglich. Die drei Prüfgruppen samt Aufnahme liegen in
`editor-automatische-bereinigung-f9ffa431`.

### Upload während der Sofortbereinigung

Der Lauf begann am **26.11.2026 um 04:05:03 Uhr MEZ** und endete um
**04:05:15 Uhr MEZ**. Ein zweiter Transfer wartete vor dem Absenden der
Dateidaten. Die Sofortbereinigung entfernte den bereits gespeicherten Anhang
und aktualisierte den geöffneten Editor. Nachdem der Transfer weiterlief,
erschien ausschließlich der danach gespeicherte Anhang. Die drei Prüfgruppen
stehen im lokalen Lauf `editor-upload-waehrend-bereinigung-e5e4bb93`.

### Tastaturbedienung an der Dateigrenze

Der direkte Lauf lief am **26.11.2026 von 04:06:28 bis 04:06:40 Uhr
MEZ**. Die Dateiauswahl öffnete sich mit Enter. In der Anhangsliste erschienen
Bytes, kB und MB. Eine TXT-Datei mit genau 25.000.000 Bytes wurde übernommen,
eine mit 25.000.001 Bytes mit einem Hinweis auf 25 MB abgelehnt. In Markdown
setzte „Fett“ ohne Auswahl den Cursor zwischen die Sternchen. Einmal
„Rückgängig“ entfernte genau die eingefügten Zeichen. Die drei Prüfgruppen
stehen in `editor-tastatur-dateigrenze-f745a751`.

### Codeblock und Rückgängig

Der Nachtest lief am **26.11.2026 von 04:15:30 bis 04:15:41 Uhr MEZ**. In
einem frischen Editor ließ sich ein leerer Codeblock mit einem Schritt
entfernen. Bei markiertem Java-Code nahm der erste Schritt die automatisch
erkannte Sprache zurück. Der zweite stellte den Text vor der Umwandlung
wieder her. „Wiederholen“ stellte den Codeblock wieder her. Der lokale Lauf
heißt `editor-codeblock-rueckgaengig-a8c38aed`.

### Reihenfolge zweier Bilder beim Ansichtswechsel

Der Nachtest lief am **26.11.2026 von 04:20:26 bis 04:20:42 Uhr MEZ**. Zwei
PNG-Dateien mit 41 und 77 Pixeln Bildbreite wurden nacheinander an derselben
Stelle aus der Zwischenablage eingefügt, während der erste Transfer noch
wartete. Beim Wechsel in beide Richtungen blieben beide Bilder in dieser
Reihenfolge. Der Text im folgenden Absatz blieb ebenfalls erhalten. Die zwei
Prüfgruppen stehen in `editor-reihenfolge-doppelupload-3487cce7`.

### Ergebnis der Nacht-Erkundung

Das Erkundungsfenster aus Punkt 9 begann am **26.11.2026 um 03:37:50 Uhr MEZ**
und endete mit dem Nachtest für die Bildreihenfolge um **04:20:42 Uhr MEZ**.
Darin lagen 33 auswertbare Prüfgruppen
einschließlich gezielter Nachprüfungen und der Wartezeit auf den
automatischen Lauf. Die Erkundung endete nach den vorgesehenen Rollen,
Ansichten und Grenzfällen sowie den daraus abgeleiteten Kombinationen.

Im direkten Erkundungslauf fiel das abgelehnte, detailreiche PNG auf. Es ließ
sich nach der Korrektur im selben Szenario hochladen. Die parallelen
gezielten Nachtests bestätigten weitere Korrekturen am lesbaren Freigabehinweis,
am ausgegebenen Bildgrößenlimit und am Einfügeort zweier verzögert hochgeladener
Bilder. Die separate automatische Editor-Suite prüft den Prozess mit festen
Regressionen. Die gemeinsame Sichtung des Upload-Assistenten und seines
Bestätigungsdialogs bleibt im Umsetzungsplan.
