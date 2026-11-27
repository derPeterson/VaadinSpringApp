import assert from 'node:assert/strict';
import { test } from 'node:test';
import { moreFormattingLeft } from '../../main/frontend/cosmos-editor-more-formatting.js';

test('Das Menü endet am rechten Rand des Drei-Punkte-Buttons', () => {
  assert.equal(moreFormattingLeft(120, 700, 688, 296), 392);
});

test('Das Menü bleibt im Editor, wenn links vom Button zu wenig Platz ist', () => {
  assert.equal(moreFormattingLeft(120, 420, 170, 296), 120);
});

test('Der sichtbare Editorrand begrenzt das Menü auch bei einem teilweise verdeckten Button', () => {
  assert.equal(moreFormattingLeft(120, 420, 440, 296), 124);
});
