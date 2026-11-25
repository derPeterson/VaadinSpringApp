import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import vm from 'node:vm';

const filename = fileURLToPath(new URL('../../main/frontend/cosmos-editor-code.js', import.meta.url));
const source = readFileSync(filename, 'utf8');
const window = {};
vm.runInNewContext(source, { window }, { filename });

test('Die Monospace-Kurzform greift bei einfachen Backticks, aber nicht in Codeblöcken', () => {
  const patterns = (text, inCode = false) => window.cosmosEditorInlineCodePatterns({
    text,
    block: { closest: () => inCode }
  });

  assert.equal(patterns('Ein `Beispiel`')[0].format, 'code');
  assert.equal(patterns('```java\nint count = 3;\n```').length, 0);
  assert.equal(patterns('Ein `Beispiel`', true).length, 0);
});

test('Ein eingefügter Markdown-Codeblock behält Sprache, Zeilen und literalen Code', () => {
  const listeners = new Map();
  let created;
  let inserted = false;
  window.cosmosConfigureEditorCode({
    on: (type, handler) => listeners.set(type, handler),
    serializer: { addAttributeFilter() {} },
    dom: {
      getParent: () => null,
      create: (tag, attributes) => (created = { tag, attributes, outerHTML: '<pre></pre>' })
    },
    getBody: () => ({ querySelectorAll: () => [] }),
    selection: { getNode: () => ({}) },
    insertContent: () => { inserted = true; }
  });
  let prevented = false;
  listeners.get('paste')({
    clipboardData: { getData: () => '```java\r\nif (a < b) {\r\n  run();\r\n}\r\n```' },
    preventDefault: () => { prevented = true; }
  });

  assert.equal(prevented, true);
  assert.equal(inserted, true);
  assert.equal(created.tag, 'pre');
  assert.equal(created.attributes.class, 'language-java');
  assert.equal(created.textContent, 'if (a < b) {\n  run();\n}');
});
