import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import vm from 'node:vm';

const filename = fileURLToPath(new URL('../../main/frontend/cosmos-link-dialog.js', import.meta.url));
const source = readFileSync(filename, 'utf8');

function editorFixture() {
  const callbacks = new Map();
  const deferred = [];
  const contents = [];
  const page = { closest: () => null };
  const selectedLink = { textContent: '#10001' };
  const selectedRange = {
    collapsed: true,
    startOffset: 0,
    startContainer: { nodeType: 3, data: '', parentElement: page },
    cloneRange() {
      return {
        startOffset: this.startOffset,
        endOffset: this.startOffset,
        setStart(_, offset) { this.startOffset = offset; }
      };
    }
  };
  const changedRanges = [];
  const dialog = {
    getClientRects: () => [true],
    querySelector: () => ({ textContent: 'Insert/Edit Link' }),
    querySelectorAll: () => []
  };
  const surface = { dataset: {}, getRootNode: () => ({ querySelectorAll: () => [dialog] }) };
  const editor = {
    getElement: () => ({ closest: () => surface }),
    getBody: () => page,
    translate: text => text,
    on: (event, callback) => callbacks.set(event, callback),
    off: (event, callback) => { if (callbacks.get(event) === callback) callbacks.delete(event); },
    nodeChanged() {},
    dom: {
      getParent: node => node === selectedLink ? selectedLink : null,
      createRng: () => ({ setStartAfter(link) { this.after = link; }, collapse() {} }),
      encode: value => value.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;'),
      createHTML: (tag, { href }, value) => `<${tag} href="${href}">${value}</${tag}>`
    },
    selection: {
      getRng: () => selectedRange,
      setRng: range => changedRanges.push(range),
      isCollapsed: () => selectedRange.collapsed,
      getNode: () => selectedLink,
      getContent: () => selectedLink.textContent
    },
    insertContent: html => contents.push(html),
    undoManager: { transact: callback => callback() }
  };
  const context = { window: {}, Node: { TEXT_NODE: 3 }, URL, setTimeout: callback => deferred.push(callback) };
  vm.runInNewContext(source, context, { filename });
  context.window.cosmosConfigureEditorLinks(editor);
  return { callbacks, deferred, contents, selectedRange, selectedLink, changedRanges };
}

test('Ein Markdown-Ticketlink ersetzt nur den Ausdruck vor dem Cursor', () => {
  const fixture = editorFixture();
  fixture.selectedRange.startContainer.data = 'Siehe [#10001](#10001) wegen der Antwort';
  fixture.selectedRange.startOffset = 'Siehe [#10001](#10001)'.length;
  fixture.callbacks.get('input')({ inputType: 'insertText', data: ')' });

  assert.deepEqual(fixture.contents, ['<a href="#10001">#10001</a>']);
  assert.equal(fixture.changedRanges[0].startOffset, 'Siehe '.length);
  assert.equal(fixture.changedRanges[0].endOffset, 'Siehe [#10001](#10001)'.length);
});

test('Eine Ticketnummer in Klammern braucht ein Linkziel', () => {
  const fixture = editorFixture();
  fixture.selectedRange.startContainer.data = '[#10001]';
  fixture.selectedRange.startOffset = '[#10001]'.length;
  fixture.callbacks.get('input')({ inputType: 'insertText', data: ']' });

  assert.deepEqual(fixture.contents, []);
});

test('Markdown-Links verwenden eine eigene Beschriftung für Tickets und externe URLs', () => {
  const fixture = editorFixture();
  for (const value of ['[<Details>](#10001)', '[Website](https://example.org)']) {
    fixture.selectedRange.startContainer.data = value;
    fixture.selectedRange.startOffset = value.length;
    fixture.callbacks.get('input')({ inputType: 'insertText', data: ')' });
  }

  assert.deepEqual(fixture.contents, [
    '<a href="#10001">&lt;Details&gt;</a>', '<a href="https://example.org">Website</a>'
  ]);
});

test('Fehlerhafte, maskierte und nicht unterstützte Markdown-Links bleiben Text', () => {
  const fixture = editorFixture();
  for (const value of ['[Link](#0)', '[Link](example.org)', '[Link](https://)',
    '\\[Link](#10001)', '![Bild](https://example.org)', '[ ](#10001)']) {
    fixture.selectedRange.startContainer.data = value;
    fixture.selectedRange.startOffset = value.length;
    fixture.callbacks.get('input')({ inputType: 'insertText', data: ')' });
  }
  fixture.selectedRange.startContainer.data = '[Link](#10001)';
  fixture.selectedRange.startContainer.parentElement = { closest: () => fixture.selectedLink };
  fixture.selectedRange.startOffset = '[Link](#10001)'.length;
  fixture.callbacks.get('input')({ inputType: 'insertText', data: ')' });

  assert.deepEqual(fixture.contents, []);
});

test('Nach dem Linkdialog wird die Linkauswahl aufgehoben und der Listener entfernt', () => {
  const fixture = editorFixture();
  const dialog = { getData: () => ({ url: { value: '#10001' } }) };
  fixture.callbacks.get('OpenWindow')({ dialog });
  fixture.callbacks.get('CloseWindow')({ dialog });
  fixture.selectedRange.collapsed = false;
  fixture.callbacks.get('BeforeAddUndo')();

  assert.equal(fixture.changedRanges.at(-1).after, fixture.selectedLink);
  fixture.deferred.forEach(callback => callback());
  assert.equal(fixture.callbacks.has('BeforeAddUndo'), false);
});
