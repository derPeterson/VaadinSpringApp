# Bilder im Editor

Teil der [nächsten Umsetzung](editor-und-cosmos-folgearbeiten.md#1-bilder-im-editor).
Stand **Umgesetzt, gemeinsame Sichtung offen**. Die
vorhandenen Editoransichten akzeptieren Bildanhänge und die Zwischenablage.
Vorschau, Posteingang, Versandhistorie und Ticketverlauf zeigen Bilder
entsprechend der Leserechte. Gezielte JUnit- und H2-Tests prüfen die
Bildgrenzen sowie Entwurfszuordnung, Veröffentlichung, Rollback, Zugriff
und Löschung. Unter „Bild-Uploads“ sind beide Upload-Limits getrennt
von 1 bis 20 MiB konfigurierbar. Der Standardwert beträgt jeweils 5 MiB.
Die Browserprüfung steht im [Testbedarf](../testbedarf.md#browser-tests).
Basis ist der gemeinsame Editor für „Formatiert“ und „Markdown“.

## Erste Ausbaustufe

- PNG und JPEG als Anhänge der konkreten Mitteilung oder Ticketnachricht
  behandeln. Die Dateiauswahl legt das Bild in die Anhangsliste unter dem
  Editor. Aus der Liste lässt es sich an der Cursorposition in den Text
  setzen. `Strg+V` aus der Zwischenablage hängt ein Bild an und platziert
  es direkt am Cursor.
- In „Formatiert“ erscheint das eingesetzte Bild, in Markdown ein
  Bildverweis wie `![Fehlermeldung beim Anmelden](/editor-bilder/<id>)`.
  Alternativtext, Position und Bildidentität bleiben beim Wechsel erhalten.
  Entfernen im Text lässt das Bild als Anhang verfügbar. Löschen in der
  Anhangsliste entfernt auch die Platzierungen im Entwurf.
- Eine Nachricht darf nur aus einem Bildanhang bestehen. Text oder
  mindestens ein gültiger Anhang genügen als Nachrichteninhalt.
  Die Bildbeschreibung ist freiwillig. „Bildanhang“ ist die neutrale
  Beschriftung. Bei einem Ladefehler erscheint „Bild konnte nicht geladen werden“.
- Dieselbe Funktion beim Verfassen von Admin-Mitteilungen, bei der bestehenden
  Anfrageerstellung und in Ticketantworten verwenden. Interne Admin-Notizen
  folgen den bestehenden Regeln für interne Nachrichten.
- Die Mitteilungsvorschau, den Posteingang, die Versandhistorie und den
  Ticketverlauf anbinden. Bilder skalieren bis zur Inhaltsbreite und behalten
  ihr Seitenverhältnis. Nicht im Text platzierte Bilder erscheinen unter
  der Nachricht. Ein Klick, Tipp oder eine Tastaturaktion öffnet aus der
  Vorschau oder Nachricht die Großansicht. Im Editor dient der Klick zur
  Auswahl. Der Editor bleibt im Normal- und Vollbild bedienbar.

Startwerte sind **drei Bilder pro Nachricht**, **5 MiB pro
Upload**, **höchstens 8192 Pixel pro Eingabekante und 20 Megapixel**,
**1920 Pixel auf der längsten gespeicherten Kante** sowie **2 MiB je
verarbeitetem Bild**. Dazu kommen zunächst **20 MiB für gleichzeitig offene
Bilduploads pro Konto** und **24 Stunden** Ablauffrist für unveröffentlichte
Bilder. Beide Grenzen gelten auch bei mehreren Tabs.
Die Bildbeschreibung ist auf 160 Zeichen begrenzt. Bilddaten und
Bildbeschreibung zählen getrennt vom Nachrichtentext. In der bestehenden
Konfiguration gibt es einen Abschnitt „Bild-Uploads“ mit getrennten
Upload-Limits für Nachrichtenbilder und Avatare. Die bisherigen
Avatar-Anforderungen an Dateitypen und Ausgabegröße bleiben maßgeblich.

## Umsetzung

### 1. Bildprüfung und Speicherung

- Das vorhandene Profilbildverfahren auf gemeinsam nutzbare Bildprüfung
  untersuchen. Die Prüfung des tatsächlichen PNG-/JPEG-Formats und der Abmessungen
  vor dem vollständigen Dekodieren wiederverwenden, soweit der Vertrag passt.
  Nachrichtenbilder erhalten eigene Ausgabegrößen und dürfen transparent bleiben.
- Den Datenstrom serverseitig begrenzen. Bild beim Dekodieren prüfen und neu
  speichern, JPEG-Orientierung beim Verarbeiten berücksichtigen und
  Originaldatei sowie unnötige Metadaten verwerfen. Unlesbare oder zu große
  Ergebnisse mit einer verständlichen Meldung ablehnen.
- Eine eigene Bildtabelle im aktuellen H2-Schema und das passende JPA-Modell
  anlegen. Bild-ID, geprüfter Typ, Abmessungen, Erstellzeit und vorbereitete
  Bilddaten speichern. Im Nachrichtentext steht nur der kanonische Verweis.
  Die Bildbytes werden erst beim Bildabruf geladen.
- Jedes Bild ist genau einem Entwurf, einer Mitteilung oder einer einzelnen
  Ticketnachricht zugeordnet. Fremdschlüssel und passende Bedingungen für
  diese Zustände sichern die Zuordnung und das Löschen mit dem jeweiligen
  Nachrichtendatensatz. Ein Entwurf erhält eine serverseitig vergebene
  Kennung und ist an die Anmeldung und den konkreten Editorentwurf gebunden.
  Zwei Vorgänge oder Browser-Tabs dürfen einander keine Uploads zuordnen.

### 2. Upload im gemeinsamen Editor und Markdown

- Eine Bildaktion in der gemeinsamen Editoroberfläche und einen
  Cosmos-Dialog mit nativem Vaadin-Upload, Bildvorschau und optionalem
  Feld für die Bildbeschreibung vorsehen. Die Anhangsliste bietet
  Einfügen am Cursor, Bearbeiten und Löschen. Den dokumentierten UploadHandler der
  eingesetzten Vaadin-Reihe 25.3 und vorhandene Dialogbausteine verwenden.
  HugeRTE bringt eine Bildfunktion mit. Die passende Einfüge- und
  Fokusübergabe mit der Projektversion zuerst in einem kleinen Durchstich
  prüfen. Die Fachregeln liegen auf dem Server.
  [Vaadin Upload](https://vaadin.com/docs/latest/components/upload/file-handling)
  · [HugeRTE](https://hugerte.org/)
- Den Cursor beim Öffnen merken und nach Einfügen oder Abbrechen wieder
  in die Eingabe zurückkehren. Bilder aus der Zwischenablage an denselben
  geprüften Upload-Ablauf übergeben. Dialog und Upload auch bei maximiertem
  Editor erreichen. Ein fehlgeschlagener Upload lässt den bisherigen
  Entwurf weiterbearbeiten. Vorschau und Absenden warten bei einem laufenden Upload.
- `RichTextContent` und `RichTextMarkdown` gemeinsam erweitern. Nur
  kanonische Bildreferenzen der Anwendung und einen sicheren Alternativtext
  durchlassen. URLs außerhalb dieses Formats, eingebettete Bilddaten und
  fremde Bildattribute beim Einfügen und Anzeigen abweisen. Der Browser
  darf eingefügtes HTML mit fremden Bildquellen auch im Editor nicht vorab
  laden. Eigentum und Entwurfszuordnung bei der Servervalidierung prüfen.
- In Markdown den Alternativtext bearbeiten und den gesamten Bildverweis
  löschen können. In „Formatiert“ ein Bild auswählen, den Alternativtext
  ändern und das Bild entfernen können. Die Feldhilfe zeigt ein kurzes
  Beispiel in Deutsch und Englisch. Ein Moduswechsel lädt das Bild aus
  derselben Datei und löst keinen zweiten Upload aus.

### 3. Vorschau, Versand und Ticketverlauf

- Die vorhandenen Versand- und Ticketservices verwenden. Vor der Vorschau
  und erneut beim Speichern prüfen, ob alle Referenzen zum aktuellen Entwurf
  gehören. Anhangsliste, Bild und Alt-Text fließen in die Vorschauprüfung ein. Hinzufügen,
  Entfernen oder Austausch machen eine zuvor geprüfte Vorschau veraltet.
  Ein reiner Moduswechsel mit gleichem Inhalt erhält die Freigabe.
- Die Bilder erst beim erfolgreichen Senden, Anlegen oder Antworten in
  derselben Datenbanktransaktion an genau die entstandene Nachricht hängen.
  Ein Fehlschlag lässt den Entwurf samt Bildern zur Korrektur bestehen.
  Wiederholter Mitteilungsversand verwendet den bisherigen Anforderungsschlüssel
  und erzeugt keine zweite Nachricht oder Bildkopie. Gleichzeitige
  Übernahme, Löschung und Bereinigung müssen konsistent bleiben.
  Alle Bilder aus der aktuellen Anhangsliste übernehmen, einschließlich
  solcher ohne Platzierung im Text. Übrige Dateien mit dem abgeschlossenen
  Entwurf bereinigen.
- Die vorhandene formatierte Anzeige an allen genannten Stellen verwenden.
  Für einen im aktuellen Zusammenhang fehlenden Bildabruf den Alternativtext
  als Rückfall erhalten. Ein Bild erscheint erst im Detail der Nachricht,
  damit Listen, Glocke und Zähler weiterhin ohne Bilddaten arbeiten können.

### 4. Bildabruf, Rechte und Lebensdauer

| Zustand | Wer darf das Bild abrufen? | Wann wird es entfernt? |
| --- | --- | --- |
| Entwurf | Aktuell berechtigte Anmeldung für genau diesen Entwurf | Löschen aus der Anhangsliste, endgültiges Verwerfen oder Ablauf des Entwurfs. Entfernen im Text hebt nur die Platzierung auf. |
| Mitteilung | Empfänger mit aktuell sichtbarem Posteingangseintrag und Absender mit Zugriff auf seine Versandhistorie | Wenn die bestehende Bereinigung die Mitteilung endgültig löscht. Ausblenden im Posteingang wirkt nur für den betreffenden Empfänger. |
| Ticketnachricht | Personen, die diese konkrete Nachricht gemäß Ticketregeln lesen dürfen. Interne Notizen sind nur über den berechtigten Adminzugriff sichtbar. | Zusammen mit der Ticketnachricht. Das Schließen des Tickets erhält die Bilder im Verlauf. |

- Die Bildroute bleibt anwendungseigen. Jeder Abruf überprüft Anmeldung,
  aktuelle Rechte, Wartung und die Zuordnung anhand des Elternobjekts.
  Der Bildlink ist nur eine Kennung. Fehlende und fremde Bilder liefern
  dieselbe neutrale Antwort. Nur den geprüften Bildtyp ausliefern sowie
  privaten Cache-Schutz und `nosniff` setzen.
- Das Umschalten zwischen Ticketentwürfen verhält sich wie bei Textentwürfen.
  Abbrechen des Bilddialogs räumt dessen unbenutzten Upload auf. Die
  Ablaufbereinigung entfernt hängen gebliebene Entwürfe nach Fristablauf.
  Versand und Bereinigung prüfen den Entwurfszustand unmittelbar vor der
  Übernahme bzw. Löschung, damit veröffentlichte Bilder erhalten bleiben.
- Kontolöschung und die bestehende Mitteilungsbereinigung mitprüfen.
  Eine bereits gesendete Nachricht kann nach den bestehenden Regeln für
  Empfänger sichtbar bleiben. Die Bilddatei folgt dabei der Nachricht,
  während offene Bildentwürfe des gelöschten Kontos entfallen.

## Prüfungen und Abnahme

- **JUnit und isolierte Datenbank.** Format-, Byte-, Abmessungs- und
  Mengenlimits, korrekte Neucodierung, Markdown-Rundweg mit Alternativtext,
  Eigentums- und Zugriffsregeln, Abbruch, Fristablauf sowie fehlgeschlagener
  und wiederholter Versand. Fremde Entwürfe, fremde Nachrichten, interne
  Notizen aus Antragstellersicht und entzogene Zugriffe ausdrücklich prüfen.
- **Gezielte Browserfälle nach Freigabe.** PNG als Anhang hochladen und
  einen Screenshot aus der Zwischenablage einsetzen. Modus wechseln,
  Bildbeschreibung ändern, erneut prüfen und beim Empfänger vergrößern.
  Eine reine Bildnachricht und das Entfernen einer Platzierung prüfen.
  Im Ticket mit JPEG auf schmalem Bildschirm und im Vollbild
  arbeiten. Für Antragsteller sichtbare Antwort und interne Notiz getrennt prüfen,
  einschließlich Abruf mit dem falschen Konto. Abbruch und fehlerhaften
  Upload in einem der vorhandenen Abläufe abdecken. Dauerhafte Prüfungen bei
  der Umsetzung mit dem [Testbedarf](../testbedarf.md) abgleichen.
- **Gemeinsame Sichtung.** Dialog, Fokus, Rückmeldung und Bilddarstellung auf
  Desktop und Smartphone ansehen. Mitteilung, Anfrageerstellung, Antworten
  im Portal und in der Administration sowie interne Admin-Notizen bieten
  den gleichen Bildablauf. Die Zugriffsprüfung gilt auch bei einer direkt
  aufgerufenen Bildadresse.

## Reihenfolge und Aufwand

Zuerst lokalen Upload und Markdown-Wechsel im geschützten Entwurf für eine
Admin-Mitteilung verbinden. Danach die Rechte für gesendete Bilder,
endgültige Speicherung und Bereinigung ergänzen. Anschließend den Ablauf auf
Tickets übertragen und prüfen.
Die Schritte erfolgen auf dem vorhandenen Branch
`feature/editor-und-cosmos-folgearbeiten`.

Grobe Schätzung für die vollständige erste Stufe mit Tests **zwei bis drei
Arbeitstage**. Der erste Durchstich ist etwa ein halber Tag. Die größte
Unsicherheit ist die zuverlässige Cursor- und Dialogübergabe in HugeRTE
im Vollbild. Der größte Anteil steckt in der Zuordnung, den Rechten und
den Tests für den Lebenszyklus der Bilder.
