# Offener Testbedarf

## Browser-Tests

- **Upload-Konfiguration und Entwürfe.** Bestehende Editor-Suite erneut ausführen.
  Die Feldhilfen nennen einheitliche MB-Regeln und 1 bis 10 offene Entwürfe
  (EDITOR-13). Die Zwischenablage-Fälle geben ihre Entwurfsplätze anschließend
  wieder frei (EDITOR-06). Gleichnamige Bilder und Dateien erhalten ab dem
  zweiten Upload Zusätze ab `(1)` (EDITOR-04, EDITOR-05 und EDITOR-09).
  Die Bildminiatur füllt den anklickbaren Bereich vollständig aus und öffnet
  das ausgewählte Bild (EDITOR-04).
  Der direkte Einfügebutton steht nur bei Bildern. Dateilinks lassen sich über
  das Drei-Punkte-Menü einfügen und behalten den angezeigten Dateinamen als
  Vorschlag. „Beschreibung bearbeiten“ öffnet auch bei Bildern den Dialog
  mit dem Eingabefeld für den Alternativtext (EDITOR-04, EDITOR-05).
  Zu große Dateien melden sich bei Auswahl und Drag-and-drop mit „Fehlgeschlagen“
  und ihrem Dateilimit. Übertragungsfehler bleiben an der Upload-Zeile (EDITOR-08).
  Dieselbe Prüfung erfasst die Trennlinie, den manuell geöffneten Leerzustand,
  das automatische Öffnen beim Upload und das Einklappen mit Erfolgsmeldung
  beim letzten erfolgreichen Transfer. Bei einer Auswahl aus zulässiger und
  zu großer Datei bleibt die Limitmeldung beim erfolgreichen Upload sichtbar.
  Das äußere Panel startet geschlossen und bleibt beim Einfügen und bei Uploads
  in seiner gewählten Stellung. Die gespeicherten Anhänge starten aufgeklappt
  und behalten die manuelle Stellung. Der Zähler aktualisiert sich auch
  eingeklappt. Beim Öffnen erscheint entweder die Leermeldung oder die Liste.
  Bei einem Übertragungsfehler im geschlossenen Panel führt „Anhänge öffnen“
  in der Notification zur fehlgeschlagenen Datei. Im geöffneten Panel erscheint
  der Fehler an der Datei, und der Upload lässt sich wiederholen (EDITOR-08).
  Mit den Abständen der Dateikarten bleiben im mobilen Vollbild drei Anhänge vollständig
  sichtbar und der vierte ist durch Scrollen erreichbar (EDITOR-14). Die Suite
  prüft auch die Fehlermeldung bei
  vollem Entwurf für Strg+V in beiden Ansichten und Drag-and-drop in „Formatiert“.
  Serverseitig abgelehnte Bilder melden entsprechend ihr Bildlimit (EDITOR-09,
  EDITOR-12).
  Im offenen Entwurf werden Datei- und Mengenlimits aus einem zweiten Tab ohne
  Neuladen wirksam (EDITOR-15). Versandvorschau, Posteingang und Glocken-Overlay
  halten eingebettete Bilder und Textvorschau auseinander (EDITOR-04, EDITOR-09).
  Der Entwurfsspeicher-Tab zeigt den internen Freigabevermerk, und der Link im
  Bereinigungsverlauf öffnet das zugehörige Ticket (EDITOR-10).
  Wartet auf den nächsten freigegebenen Browserlauf.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).

## JUnit-Tests

Derzeit sind keine JUnit-Ergänzungen offen.
