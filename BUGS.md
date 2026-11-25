# Offene Fehler

- **Ansichtswechsel während eines Bild-Uploads verliert den Einfügeort.**
  In einem von drei Absätzen ein Zwischenablagebild einfügen, dessen
  Übertragung noch läuft. Zwischen „Formatiert“ und „Markdown“ wechseln
  und im letzten Absatz weiterschreiben. Das Bild erscheint genau einmal,
  aber am neuen Cursor im letzten Absatz. Es soll am ursprünglichen Ort
  eingefügt werden, während der Schreibcursor im letzten Absatz bleibt.
  Beide Wechselrichtungen sind im Browser reproduziert. Die vorhandenen
  Einfügepositionen gehören jeweils zum Dokument ihrer Ansicht. Beim
  Konvertieren fehlt eine Zuordnung, die auch nach weiteren Eingaben und
  bei mehreren gleichzeitig wartenden Bildern stabil bleibt.

Die bewussten Grenzen der Google-Ersteinrichtung stehen in der
[Sicherheitsdokumentation](docs/externe-anmeldung.md#google-bestätigung-und-geschützte-ersteinrichtung).
Prüfergebnisse stehen im [aktuellen Prüfstand](docs/status.md);
offene automatisierte Ergänzungen im [Testbedarf](docs/testbedarf.md).
