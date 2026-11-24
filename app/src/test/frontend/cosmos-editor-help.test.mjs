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
      if (key === 'Alt+0') openKeyboardHelp = action;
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

function configureFullscreen() {
  const attributes = new Set();
  const styles = new Map();
  const commands = new Map();
  const events = new Map();
  const surfaceEvents = new Map();
  const markdownEvents = new Map();
  const normalStyles = new Map();
  const field = {
    style: {
      setProperty: (key, value) => normalStyles.set(key, value),
      removeProperty: key => normalStyles.delete(key)
    }
  };
  const viewport = { clientWidth: 1018 };
  const card = { getBoundingClientRect: () => ({ right: 948 }) };
  const surface = {
    closest: selector => selector === '.cosmos-rich-editor' ? field : card,
    querySelector: () => ({
      addEventListener: (name, listener) => markdownEvents.set(name, listener),
      removeEventListener: name => markdownEvents.delete(name)
    }),
    getBoundingClientRect: () => ({ top: 10, left: 20, height: 240 }),
    style: { setProperty: (key, value) => styles.set(key, value) },
    dataset: {},
    hasAttribute: attribute => attributes.has(attribute),
    setAttribute: attribute => attributes.add(attribute),
    removeAttribute: attribute => attributes.delete(attribute),
    addEventListener: (name, listener) => surfaceEvents.set(name, listener),
    removeEventListener: name => surfaceEvents.delete(name)
  };
  const editingArea = {
    getBoundingClientRect: () => ({ top: 50, left: 21, width: 500, height: 150 })
  };
  const editor = {
    iframeElement: {},
    getContainer: () => ({
      querySelector: () => editingArea,
      querySelectorAll: () => []
    }),
    getElement: () => ({ closest: () => surface }),
    on: (name, listener) => events.set(name, listener),
    addCommand: (name, command) => commands.set(name, command),
    execCommand: name => commands.get(name)(),
    dispatch() {}
  };
  const context = {
    window: { innerHeight: 850, addEventListener() {}, removeEventListener() {} },
    document: { documentElement: viewport },
    ResizeObserver: class { observe() {} disconnect() {} },
    MutationObserver: class { observe() {} disconnect() {} }
  };
  vm.runInNewContext(fullscreenSource, context);
  context.window.cosmosConfigureEditorFullscreen(editor);
  return { editor, events, styles, attributes, normalStyles };
}

test('Escape beendet den gemeinsamen Vollbildmodus ohne den normalen Leeren-Shortcut', () => {
  const { editor, events, attributes } = configureFullscreen();
  editor.execCommand('mceFullScreen');
  const event = {
    key: 'Escape',
    preventDefault() { this.defaultPrevented = true; },
    stopImmediatePropagation() { this.stopped = true; }
  };

  events.get('keydown')(event);

  assert.equal(event.defaultPrevented, true);
  assert.equal(event.stopped, true);
  assert.equal(attributes.has('data-editor-fullscreen'), false);
});

test('Der gemeinsame Vollbildrahmen reicht bis zur Kartenkante und reserviert die normale Höhe', () => {
  const { editor, styles, normalStyles } = configureFullscreen();

  assert.equal(styles.get('--cosmos-editor-input-top'), '40px');
  assert.equal(styles.get('--cosmos-editor-input-height'), '150px');
  editor.execCommand('mceFullScreen');
  assert.equal(styles.get('--cosmos-editor-fullscreen-width'), '948px');
  assert.equal(styles.get('--cosmos-editor-fullscreen-height'), '850px');
  assert.equal(normalStyles.get('--cosmos-editor-normal-height'), '240px');

  editor.execCommand('mceFullScreen');

  assert.equal(normalStyles.has('--cosmos-editor-normal-height'), false);
});
