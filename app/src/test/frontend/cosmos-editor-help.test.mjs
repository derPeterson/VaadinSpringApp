import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import vm from 'node:vm';

const source = readFileSync(new URL('../../main/frontend/cosmos-editor-tools.js', import.meta.url), 'utf8');
const fullscreenSource = readFileSync(new URL('../../main/frontend/cosmos-editor-fullscreen.js', import.meta.url), 'utf8');

test('Info und Alt+0 öffnen das Vaadin-Seitenpanel mit passendem Schwerpunkt', () => {
  const calls = [];
  const buttons = new Map();
  const editorSurface = {
    dataset: { formatHelpTitle: 'Formatierungshilfe', formatHelpKeyboard: 'Tastaturhilfe' },
    closest: () => ({ $server: { openFormatHelp: (...args) => calls.push(args) } })
  };
  let openKeyboardHelp;
  const addButton = (name, button) => buttons.set(name, button);
  const editor = {
    getElement: () => ({ closest: () => editorSurface }),
    ui: { registry: { addButton, addToggleButton: addButton } },
    translate: value => value,
    addShortcut: (key, _, action) => {
      assert.equal(key, 'Alt+0');
      openKeyboardHelp = action;
    },
    execCommand: (...args) => calls.push(args),
  };
  vm.runInNewContext(source.replace(/^import .*;\r?\n/gm, ''), { window: {
    navigator: { platform: 'Win32' },
    hugerte: { PluginManager: { add: (_, plugin) => plugin(editor) } }
  } });

  buttons.get('cosmosformathelp').onAction();
  openKeyboardHelp();
  buttons.get('cosmosfullscreen').onAction();
  buttons.get('cosmosmonospace').onAction();
  assert.equal(buttons.get('cosmosfullscreen').text, undefined);

  assert.deepEqual(calls, [
    [false, false], [true, false], ['mceFullScreen'],
    ['mceToggleFormat', false, 'code']
  ]);
});

test('Escape beendet Vollbild vor dem Shortcut zum Leeren des Entwurfs', () => {
  let fullscreen = true;
  let editorKeydown;
  let toolbarKeydown;
  const calls = [];
  const editor = {
    plugins: { fullscreen: { isFullscreen: () => fullscreen } },
    on: (_, listener, prepend) => {
      assert.equal(prepend, true);
      editorKeydown = listener;
    },
    getContainer: () => ({
      querySelector: () => null,
      closest: () => null,
      addEventListener: (_, listener, capture) => {
        assert.equal(capture, true);
        toolbarKeydown = listener;
      }
    }),
    execCommand: command => {
      calls.push(command);
      fullscreen = false;
    }
  };
  const context = { window: {} };
  vm.runInNewContext(fullscreenSource, context);
  context.window.cosmosConfigureEditorFullscreen(editor);

  function pressEscape(listener, repeat = false) {
    const event = {
      key: 'Escape',
      repeat,
      preventDefault() { this.defaultPrevented = true; },
      stopImmediatePropagation() { this.stopped = true; }
    };
    listener(event);
    return event;
  }

  const escape = pressEscape(editorKeydown);
  assert.equal(escape.defaultPrevented, true);
  assert.equal(escape.stopped, true);
  assert.equal(pressEscape(toolbarKeydown, true).stopped, true);
  assert.equal(pressEscape(toolbarKeydown).stopped, undefined);
  assert.deepEqual(calls, ['mceFullScreen']);
});

test('Das Vollbild-X sitzt in der Schreibfläche und folgt dem Entwurf', () => {
  let fullscreen = false;
  let content = 'Nachricht';
  let focused = false;
  let clear;
  const events = new Map();
  const clearButton = {
    setAttribute() {},
    append() {},
    addEventListener: (_, listener) => { clear = listener; }
  };
  const editingArea = { append: button => assert.equal(button, clearButton) };
  const editor = {
    getContainer: () => ({
      querySelector: selector => selector === '.tox-edit-area' ? editingArea : null,
      closest: () => null,
      addEventListener() {}
    }),
    getElement: () => ({ closest: () => ({ dataset: { linkClearLabel: 'Text leeren', linkClearIcon: 'icons/lucide/x.svg' } }) }),
    getBody() {},
    plugins: { fullscreen: { isFullscreen: () => fullscreen } },
    mode: { isReadOnly: () => false },
    dom: { isEmpty: () => !content },
    on: (names, listener) => names.split(' ').forEach(name => events.set(name, listener)),
    undoManager: { transact: callback => callback() },
    setContent: value => {
      content = value;
      events.get('SetContent')();
    },
    focus: () => { focused = true; }
  };
  const document = { createElement: tag => tag === 'vaadin-button' ? clearButton : { setAttribute() {} } };
  const context = { window: {}, document };
  vm.runInNewContext(fullscreenSource, context);
  context.window.cosmosConfigureEditorFullscreen(editor);

  assert.equal(clearButton.hidden, true);
  fullscreen = true;
  events.get('FullscreenStateChanged')();
  assert.equal(clearButton.hidden, false);
  clear();
  assert.equal(content, '');
  assert.equal(focused, true);
  assert.equal(clearButton.hidden, true);
  content = 'Neuer Entwurf';
  events.get('input')();
  assert.equal(clearButton.hidden, false);
  fullscreen = false;
  events.get('FullscreenStateChanged')();
  assert.equal(clearButton.hidden, true);
});

test('Das Vollbild reicht bis zur sichtbaren Kartenkante', () => {
  const card = { getBoundingClientRect: () => ({ right: 948 }) };
  const viewport = { clientWidth: 1018 };
  const styles = new Map();
  const events = new Map();
  const observed = new Set();
  let resize;
  const editorContainer = {
    closest: () => card,
    ownerDocument: { documentElement: viewport },
    getBoundingClientRect: () => ({ left: 4 }),
    style: { setProperty: (...args) => styles.set(...args), removeProperty: key => styles.delete(key) },
    querySelector: () => null,
    addEventListener() {}
  };
  const editor = {
    getContainer: () => editorContainer,
    on: (name, listener) => events.set(name, listener)
  };
  const context = { window: {}, ResizeObserver: class {
    constructor(callback) { resize = callback; }
    observe(element) { observed.add(element); }
    disconnect() { observed.clear(); }
  } };
  vm.runInNewContext(fullscreenSource, context);
  context.window.cosmosConfigureEditorFullscreen(editor);

  events.get('FullscreenStateChanged')({ state: true });
  assert.equal(styles.get('--cosmos-rich-editor-fullscreen-width'), '944px');
  assert.deepEqual([...observed], [card, viewport]);
  viewport.clientWidth = 900;
  resize();
  assert.equal(styles.get('--cosmos-rich-editor-fullscreen-width'), '896px');
  events.get('FullscreenStateChanged')({ state: false });
  assert.equal(styles.has('--cosmos-rich-editor-fullscreen-width'), false);
  assert.equal(observed.size, 0);
});
