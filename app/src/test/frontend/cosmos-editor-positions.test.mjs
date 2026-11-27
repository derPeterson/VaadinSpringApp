import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  formattedPositions, markdownPositions, markFormattedPositions, markTextPositions
} from '../../main/frontend/cosmos-editor-positions.js';

function positionDocument() {
  function text(data) {
    return {
      nodeType: 3,
      data,
      get length() { return this.data.length; },
      get textContent() { return this.data; },
      cloneNode: () => text(data)
    };
  }
  function element(nodeName, ...childNodes) {
    const parent = {
      nodeName,
      nodeType: 1,
      ownerDocument: document,
      childNodes,
      get children() { return this.childNodes.filter(child => child.nodeType === 1); },
      get textContent() { return this.childNodes.map(child => child.textContent).join(''); },
      cloneNode: () => element(nodeName, ...parent.childNodes.map(child => child.cloneNode()))
    };
    childNodes.forEach(child => { child.parentNode = parent; });
    return parent;
  }
  function textNodes(root) {
    return root.nodeType === 3 ? [root] : root.childNodes.flatMap(textNodes);
  }
  const document = {
    figure: null,
    createTextNode: text,
    createElement: tag => {
      assert.equal(tag, 'template');
      return { set innerHTML(_) { this.content = document.figure; } };
    },
    createTreeWalker(root) {
      const nodes = textNodes(root);
      let current = -1;
      return {
        nextNode: () => ++current < nodes.length,
        get currentNode() { return nodes[current]; }
      };
    },
    createRange() {
      let start;
      let startOffset;
      let end;
      let endOffset;
      return {
        setStart(node, offset) { start = node; startOffset = offset; },
        setEnd(node, offset) { end = node; endOffset = offset; },
        collapse(atStart) { assert.equal(atStart, true); },
        toString() {
          let prefix = '';
          for (const node of textNodes(start)) {
            if (node === end) return prefix + node.data.slice(0, endOffset);
            prefix += node.data;
          }
          return prefix;
        },
        insertNode(node) {
          const parent = start.parentNode;
          const index = parent.childNodes.indexOf(start);
          parent.childNodes.splice(index, 1, text(start.data.slice(0, startOffset)), node, text(start.data.slice(startOffset)));
        }
      };
    }
  };
  return { document, element, text };
}

test('formatted position markers are written to a copy of nested rich text', () => {
  const { element, text } = positionDocument();
  const value = text('plain content');
  const body = element('BODY', element('P', element('STRONG', value)));
  const editor = {
    getBody: () => body,
    serializer: {
      serialize(copy, options) {
        assert.equal(options.getInner, true);
        return copy.textContent;
      }
    }
  };
  assert.equal(markFormattedPositions(editor, [{ node: value, offset: 6, marker: 'Marker' }]), 'plain Markercontent');
  assert.equal(body.textContent, 'plain content');
});

test('formatted positions restore an image boundary and a nested cursor after conversion', () => {
  const { document, element, text } = positionDocument();
  const bold = text('bold part');
  const picture = element('IMG');
  const paragraph = element('P', text('first'), picture, element('STRONG', bold));
  const body = element('BODY', paragraph);
  document.figure = element('FRAGMENT', element('P',
    text('first'), text('BeforeImage'), element('IMG'), element('STRONG', text('bold InsideBoldpart'))
  ));
  globalThis.Node = { ELEMENT_NODE: 1 };
  globalThis.NodeFilter = { SHOW_TEXT: 4 };
  try {
    const editor = { getBody: () => body };
    const positions = formattedPositions(editor, '<p>marked fixture</p>', ['BeforeImage', 'InsideBold']);
    assert.deepEqual(positions.get('BeforeImage'), { node: paragraph, offset: 1 });
    assert.deepEqual(positions.get('InsideBold'), { node: bold, offset: 5 });

    bold.data = 'changed while switching modes';
    document.figure = element('FRAGMENT', element('P', text('first'), element('IMG'),
      element('STRONG', text('bold InsideBoldpart'))));
    assert.equal(formattedPositions(editor, '<p>previous fixture</p>', ['InsideBold']).size, 0);
  } finally {
    delete globalThis.Node;
    delete globalThis.NodeFilter;
  }
});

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
