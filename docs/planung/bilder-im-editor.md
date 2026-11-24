# Bilder im Editor

[Nächste separate Umsetzung](../../TODO.md#nächste-umsetzung) nach Abschluss des
allgemeinen Ticketsystems. Stand **Vorgemerkt, Umsetzung und Abnahme offen**.
Basis ist der gemeinsame Editor für „Formatiert“ und „Markdown“.

## Erste Ausbaustufe

- Ein Bild vom Gerät als PNG oder JPEG auswählen, einen Alternativtext eingeben
  und es an der Cursorposition einsetzen. In „Formatiert“ erscheint das Bild,
  in Markdown ein Bildverweis wie `![Fehlermeldung beim Anmelden](/editor-bilder/<id>)`.
  Alternativtext, Position und Bildidentität bleiben beim Wechsel erhalten.
- Dieselbe Funktion beim Verfassen von Admin-Mitteilungen, bei der bestehenden
  Anfrageerstellung und in Ticketantworten verwenden. Interne Admin-Notizen
  folgen den bestehenden Regeln für interne Nachrichten.
- Die Mitteilungsvorschau, den Posteingang, die Versandhistorie und den
  Ticketverlauf anbinden. Bilder skalieren bis zur Inhaltsbreite und behalten
  ihr Seitenverhältnis. Der Editor bleibt im Normal- und Vollbild bedienbar.
  Die Bildfunktion betrifft Inhalte innerhalb der Anwendung.
- Für die erste Stufe sind lokale Dateien, einfache Inline-Anzeige und ein
  Alternativtext vorgesehen. Zwischenablage, direkte externe Bildadressen,
  weitere Dateiformate, Zuschnitt und eine Galerie bleiben mögliche Ausbaustufen.

Vorgeschlagene Startwerte sind **drei Bilder pro Nachricht**, **5 MiB pro
Upload**, **höchstens 8192 Pixel pro Eingabekante und 20 Megapixel**,
**1920 Pixel auf der längsten gespeicherten Kante** sowie **2 MiB je
verarbeitetem Bild**. Dazu kommen zunächst **20 MiB für gleichzeitig offene
Bilduploads pro Konto** und **24 Stunden** Ablauffrist für unveröffentlichte
Bilder. Beide Grenzen gelten auch bei mehreren Tabs.
Alternativtext ist erforderlich und auf 160 Zeichen begrenzt. Der bestehende
Nachrichtentext bleibt Pflicht. Bilddaten und Alternativtext laufen über ihre
eigenen Grenzen und verändern den Zähler für den Nachrichtentext nicht.
Diese Werte sind Vorschläge für die Abstimmung.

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

- Eine Bildaktion in der vorhandenen HugeRTE-Werkzeugleiste und einen
  Cosmos-Dialog mit nativem Vaadin-Upload, Bildvorschau, Feld für Alternativtext,
  „Einfügen“ und „Abbrechen“ vorsehen. Den dokumentierten UploadHandler der
  eingesetzten Vaadin-Reihe 25.3 und vorhandene Dialogbausteine verwenden.
  HugeRTE bringt eine Bildfunktion mit. Die passende Einfüge- und
  Fokusübergabe mit der Projektversion zuerst in einem kleinen Durchstich
  prüfen. Die Fachregeln liegen auf dem Server.
  [Vaadin Upload](https://vaadin.com/docs/latest/components/upload/file-handling)
  · [HugeRTE](https://hugerte.org/)
- Den Cursor beim Öffnen merken und nach Einfügen oder Abbrechen wieder
  in die Eingabe zurückkehren. Dialog und Upload auch bei maximiertem Editor
  erreichen. Ein fehlgeschlagener Upload lässt den bisherigen Entwurf
  weiterbearbeiten. Vorschau und Absenden warten bei einem laufenden Upload.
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
  gehören. Bild und Alt-Text fließen in die Vorschauprüfung ein. Hinzufügen,
  Entfernen oder Austausch machen eine zuvor geprüfte Vorschau veraltet.
  Ein reiner Moduswechsel mit gleichem Inhalt erhält die Freigabe.
- Die Bilder erst beim erfolgreichen Senden, Anlegen oder Antworten in
  derselben Datenbanktransaktion an genau die entstandene Nachricht hängen.
  Ein Fehlschlag lässt den Entwurf samt Bildern zur Korrektur bestehen.
  Wiederholter Mitteilungsversand verwendet den bisherigen Anforderungsschlüssel
  und erzeugt keine zweite Nachricht oder Bildkopie. Gleichzeitige
  Übernahme, Löschung und Bereinigung müssen konsistent bleiben.
  Nur weiterhin referenzierte Dateien übernehmen. Übrige Dateien mit dem
  abgeschlossenen Entwurf bereinigen.
- Die vorhandene formatierte Anzeige an allen genannten Stellen verwenden.
  Für einen im aktuellen Zusammenhang fehlenden Bildabruf den Alternativtext
  als Rückfall erhalten. Ein Bild erscheint erst im Detail der Nachricht,
  damit Listen, Glocke und Zähler weiterhin ohne Bilddaten arbeiten können.

### 4. Bildabruf, Rechte und Lebensdauer

| Zustand | Wer darf das Bild abrufen? | Wann wird es entfernt? |
| --- | --- | --- |
| Entwurf | Aktuell berechtigte Anmeldung für genau diesen Entwurf | Beim endgültigen Verwerfen oder nach Ablauf. Entfernen im Text hebt die Referenz auf. Die Datei bleibt nur bis zur Entwurfsbereinigung verfügbar, damit Rückgängig funktioniert. |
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
- **Gezielte Browserfälle nach Freigabe.** Admin-Mitteilung mit PNG hochladen,
  Modus wechseln, Alternativtext ändern, erneut prüfen und beim Empfänger
  ansehen. Im Ticket mit JPEG auf schmalem Bildschirm und im Vollbild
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
Für das Vorhaben bei seinem Start einen eigenen Feature-Branch anlegen.

Grobe Schätzung für die vollständige erste Stufe mit Tests **zwei bis drei
Arbeitstage**. Der erste Durchstich ist etwa ein halber Tag. Die größte
Unsicherheit ist die zuverlässige Cursor- und Dialogübergabe in HugeRTE
im Vollbild. Der größte Anteil steckt in der Zuordnung, den Rechten und
den Tests für den Lebenszyklus der Bilder.
