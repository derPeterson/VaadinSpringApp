import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import vm from 'node:vm';

const filename = fileURLToPath(new URL('../../main/frontend/cosmos-editor-code.js', import.meta.url));
const source = readFileSync(filename, 'utf8');
const window = {};
// Im Offline-Test liegen Moduswechsel bis zum Abschluss als unzugestellte Records vor.
class ModeMutationObserver {
  observe(surface) {
    this.surface = surface;
    this.initialRevision = surface.modeRevision;
  }

  takeRecords() {
    return this.surface?.modeRevision === this.initialRevision ? [] : [{ attributeName: 'data-editor-mode' }];
  }

  disconnect() {
    this.surface = null;
  }
}
vm.runInNewContext(source, { window, MutationObserver: ModeMutationObserver }, { filename });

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
    addCommand() {},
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

test('Enter opens a four-backtick fence and only a matching closing fence ends it', () => {
  const listeners = new Map();
  const flags = new Map();
  const paragraph = { textContent: '````java', childNodes: [] };
  const code = {
    textContent: '',
    childNodes: [],
    setAttribute: (attribute, value) => flags.set(attribute, value),
    getAttribute: attribute => flags.get(attribute),
    after(next) { this.following = next; }
  };
  let current = paragraph;
  let selected;
  const caret = {
    collapsed: true,
    startContainer: {},
    cloneRange: () => ({
      setEnd() {},
      setStart() {},
      toString: () => '',
      cloneContents: () => ({
        querySelectorAll: () => [],
        textContent: current.textContent
      })
    })
  };
  const editor = {
    on: (name, listener) => listeners.set(name, listener),
    addCommand() {},
    serializer: { addAttributeFilter() {} },
    getBody: () => ({ querySelectorAll: () => [] }),
    dom: {
      getParent: (_, tag) => tag === (current === code ? 'pre' : 'p') ? current : null,
      create: (tag, attributes) => tag === 'pre' ? Object.assign(code, { attributes }) : { tag },
      replace: newBlock => { current = newBlock; }
    },
    selection: { getRng: () => caret, setCursorLocation: node => { selected = node; } },
    undoManager: { transact: run => run() },
    nodeChanged() {}
  };
  window.cosmosConfigureEditorCode(editor);
  function pressEnter() {
    let prevented = false;
    listeners.get('keydown')({
      key: 'Enter',
      preventDefault: () => { prevented = true; },
      stopImmediatePropagation() {}
    });
    return prevented;
  }

  assert.equal(pressEnter(), true);
  assert.equal(selected, code);
  assert.equal(code.attributes.class, 'language-java');
  assert.equal(flags.get('data-cosmos-code-fence-length'), 4);
  code.textContent = 'int number = 42;\n```';
  assert.equal(pressEnter(), false);
  code.textContent = 'int number = 42;\n````';
  assert.equal(pressEnter(), true);
  assert.equal(code.textContent, 'int number = 42;');
  assert.equal(selected, code.following);
  assert.equal(selected.tag, 'p');
});

function configureToolbarEditor(selectedText = '', detectLanguages = async () => []) {
  const listeners = new Map();
  const commands = new Map();
  const attributes = new Map();
  const insertedBlock = {
    textContent: '',
    classList: new Set(),
    firstChild: {},
    getAttribute: name => attributes.get(name),
    setAttribute: (name, value) => attributes.set(name, value),
    removeAttribute: name => attributes.delete(name),
    replaceChildren: child => { insertedBlock.firstChild = child; }
  };
  const editorBody = {
    querySelectorAll: () => [],
    contains: node => insideCode && node === insertedBlock,
    querySelector: selector => {
      assert.equal(selector, 'pre[data-cosmos-new-code-block]');
      return insertedBlock;
    }
  };
  const changes = [];
  const surface = { dataset: { editorMode: 'formatted' }, modeRevision: 0 };
  let cursor;
  let insideCode = false;
  window.cosmosConfigureEditorCode({
    on: (type, handler) => listeners.set(type, handler),
    addCommand: (name, callback) => commands.set(name, callback),
    serializer: { addAttributeFilter() {} },
    getElement: () => ({ closest: () => surface }),
    getBody: () => editorBody,
    dom: {
      getParent: (_, selector) => insideCode && selector === 'pre' ? insertedBlock : null,
      create: (name, attributes) => ({ name, attributes })
    },
    selection: {
      getNode: () => ({}),
      isEditable: () => true,
      isCollapsed: () => !selectedText,
      getContent: ({ format }) => {
        assert.equal(format, 'text');
        return selectedText;
      },
      setCursorLocation: (node, offset) => { cursor = { node, offset }; }
    },
    insertContent: markup => {
      assert.match(markup, /^<pre data-cosmos-new-code-block="">/);
      attributes.set('data-cosmos-new-code-block', '');
      insideCode = true;
    },
    undoManager: { transact: action => action() },
    dispatch: event => changes.push(event),
    nodeChanged() {}
  }, detectLanguages);
  return {
    insertedBlock, changes,
    selectMode: mode => {
      surface.dataset.editorMode = mode;
      surface.modeRevision++;
    },
    insertBlock: commands.get('cosmosInsertCodeBlock'),
    cursor: () => cursor,
    paste: code => {
      let prevented = false;
      listeners.get('paste')({
        clipboardData: { getData: () => code },
        preventDefault: () => { prevented = true; }
      });
      return prevented;
    }
  };
}

const waitForDetection = () => new Promise(resolve => setImmediate(resolve));

test('Die Werkzeugleiste macht aus markiertem Text einen direkt bearbeitbaren Codeblock', async () => {
  // HugeRTE schützt die Einrückung im Absatz. Das Leerzeichen im String gehört zum Code.
  const selectedText = 'import java.util.List;\n\u00a0 String marker = "<\u00a0{$caret} >";\n```';
  const code = 'import java.util.List;\n  String marker = "<\u00a0{$caret} >";\n```';
  const editor = configureToolbarEditor(selectedText, async () => [{ languageId: 'java' }]);

  editor.insertBlock();

  assert.equal(editor.insertedBlock.textContent, code);
  assert.equal(editor.insertedBlock.getAttribute('data-cosmos-new-code-block'), undefined);
  assert.equal(editor.insertedBlock.getAttribute('data-cosmos-code-fence-length'), 4);
  const cursorAfterInsertion = editor.cursor();
  assert.deepEqual(editor.cursor(), { node: editor.insertedBlock.firstChild, offset: code.length });
  await waitForDetection();
  assert.deepEqual([...editor.insertedBlock.classList], ['language-java']);
  assert.deepEqual(editor.cursor(), cursorAfterInsertion);
  assert.deepEqual(editor.changes, ['change', 'change']);
});

test('Die Erkennung läuft beim ersten Einfügen im leeren Codeblock', async () => {
  const submissions = [];
  const editor = configureToolbarEditor('', async text => {
    submissions.push(text);
    return [{ languageId: 'py' }];
  });
  const clipboardText = 'def total(items):\r\n    return sum(items)\r\n';
  assert.equal(editor.paste(clipboardText), false);
  assert.deepEqual(submissions, []);

  editor.insertBlock();
  assert.equal(editor.insertedBlock.textContent, '');
  assert.deepEqual([...editor.insertedBlock.classList], []);
  assert.deepEqual(editor.cursor(), { node: editor.insertedBlock, offset: 0 });

  editor.insertedBlock.textContent = '\u00a0';
  assert.equal(editor.paste(clipboardText), true);
  assert.equal(editor.insertedBlock.textContent, 'def total(items):\n    return sum(items)\n');
  await waitForDetection();
  assert.deepEqual([...editor.insertedBlock.classList], ['language-python']);
  assert.equal(editor.paste('import java.util.List;'), false);
  assert.equal(submissions.length, 1);
  assert.deepEqual([...editor.insertedBlock.classList], ['language-python']);
});

test('Kurze Ausschnitte bleiben neutral und explizite Sprachen haben Vorrang', () => {
  const editor = configureToolbarEditor('var counter = 3');
  editor.insertBlock();
  assert.equal(editor.insertedBlock.textContent, 'var counter = 3');
  assert.deepEqual([...editor.insertedBlock.classList], []);

  const explicit = configureToolbarEditor();
  explicit.insertBlock();
  explicit.insertedBlock.classList.add('language-ruby');
  assert.equal(explicit.paste('def total(items):\n    return sum(items)'), false);
  assert.deepEqual([...explicit.insertedBlock.classList], ['language-ruby']);
});

test('Ein verspätetes Ergebnis verändert keinen inzwischen bearbeiteten Codeblock', async () => {
  const code = 'private static void run() {\n  execute();\n}';
  const pendingDetection = Promise.withResolvers();
  const editor = configureToolbarEditor(code, () => pendingDetection.promise);
  editor.insertBlock();
  editor.insertedBlock.textContent = 'Hier steht neuer Inhalt.';
  pendingDetection.resolve([{ languageId: 'java' }]);
  await waitForDetection();
  assert.deepEqual([...editor.insertedBlock.classList], []);
  assert.equal(editor.insertedBlock.textContent, 'Hier steht neuer Inhalt.');
});

test('Ein Ansichtswechsel verwirft die Erkennung auch nach Rückkehr zur ursprünglichen Ansicht', async () => {
  const pendingDetection = Promise.withResolvers();
  const editor = configureToolbarEditor(
    'private static void run() {\n  execute();\n}', () => pendingDetection.promise);
  editor.insertBlock();
  editor.selectMode('markdown');
  editor.selectMode('formatted');
  pendingDetection.resolve([{ languageId: 'java' }]);
  await waitForDetection();
  assert.deepEqual([...editor.insertedBlock.classList], []);
});

test('Das ausgelieferte VS-Code-Modell erkennt die Java-Methode unter den unterstützten Sprachen', async () => {
  const require = createRequire(import.meta.url);
  const modelFilename = fileURLToPath(new URL('../../main/frontend/cosmos-code-language.js', import.meta.url));
  const packageFilename = require.resolve('@vscode/vscode-languagedetection');
  const browserGlobals = { TextEncoder, TextDecoder, atob, performance, document: {} };
  browserGlobals.window = browserGlobals;
  // Das npm-Modul muss auch ohne Node.js-Nachladefunktion inferieren können.
  vm.runInNewContext(readFileSync(packageFilename, 'utf8'), browserGlobals, { filename: packageFilename });
  // Die Vite-Asset-URLs werden offline durch lokale Pfade zu denselben Paketdateien ersetzt.
  const modelSource = readFileSync(modelFilename, 'utf8').replace(/^import .*;\r?$/gm, '')
    .replace('export function', 'function');
  const detectLanguages = vm.runInNewContext(`${modelSource}\ndetectCodeLanguages`, {
    languageDetection: browserGlobals['vscode-languagedetection'],
    modelUrl: require.resolve('@vscode/vscode-languagedetection/model/model.json'),
    weightsUrl: require.resolve('@vscode/vscode-languagedetection/model/group1-shard1of1.bin'),
    fetch: async url => new Response(readFileSync(url))
  }, { filename: modelFilename });
  const method = [
    'private static void restoreDateFilter(',
    '    AdminDateTimeFilter filterField, LocalDateTime appliedValue) {',
    '  if (appliedValue == null) {',
    '    filterField.clear();',
    '  } else {',
    '    filterField.setValue(appliedValue);',
    '  }',
    '}'
  ].join('\n');
  let detection;
  const editor = configureToolbarEditor(method, code => {
    detection = detectLanguages(code);
    return detection;
  });
  editor.insertBlock();
  await detection;
  await waitForDetection();
  assert.deepEqual([...editor.insertedBlock.classList], ['language-java']);
  assert.equal(editor.insertedBlock.textContent, method);
});
