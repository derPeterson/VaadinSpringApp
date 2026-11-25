import assert from 'node:assert/strict';
import { test } from 'node:test';
import { markdownPositions, markTextPositions } from '../../main/frontend/cosmos-editor-positions.js';

test('Mehrere wartende Positionen am selben Ort bleiben nach der Konvertierung erhalten', () => {
  const source = 'Erste Zeile\n\nNächste Zeile';
  const marked = markTextPositions(source, [
    { offset: 11, marker: 'MarkerEins' },
    { offset: 11, marker: 'MarkerZwei' },
    { offset: source.length, marker: 'MarkerDrei' }
  ]);
  const offsets = markdownPositions(marked, source, ['MarkerEins', 'MarkerZwei', 'MarkerDrei']);
  assert.equal(offsets.get('MarkerEins'), 11);
  assert.equal(offsets.get('MarkerZwei'), 11);
  assert.equal(offsets.get('MarkerDrei'), source.length);
});

test('Ein weggefallenes Leerzeichen am Zeilenende verschiebt die Folgepositionen korrekt', () => {
  const marked = 'Erste Zeile MarkerEins\n\nNächste MarkerZweiZeile';
  const source = 'Erste Zeile\n\nNächste Zeile';
  const markers = ['MarkerEins', 'MarkerZwei'];
  const offsets = markdownPositions(marked, source, markers);
  assert.equal(offsets.get('MarkerEins'), 'Erste Zeile'.length);
  assert.equal(offsets.get('MarkerZwei'), source.indexOf('Zeile', 11));
  assert.equal(markdownPositions(marked, '**' + source + '**', markers).size, 0);
});
