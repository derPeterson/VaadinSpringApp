import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import vm from 'node:vm';

const source = readFileSync(new URL('../../main/frontend/cosmos-editor-help.js', import.meta.url), 'utf8');
const fullscreenSource = readFileSync(new URL('../../main/frontend/cosmos-editor-fullscreen.js', import.meta.url), 'utf8');

test('Info-Schaltfläche öffnet die Feldhilfe und wechselt zur Tastaturhilfe', () => {
  const calls = [];
  const editorSurface = { dataset: {
    formatHelpTitle: 'Formatierungshilfe',
    formatHelpIntro: 'Kurzformen eingeben.',
    formatHelpSpace: 'danach Leertaste',
    formatHelpLinks: 'Tickets und Webseiten verlinken.',
    formatHelpTools: 'Ausrichtung wählen.\nTabelle einfügen.',
    formatHelpKeyboard: 'Tastaturhilfe'
  } };
  let openHelp;
  let formatDialog;
  let keyboardTab;
  const editor = {
    getElement: () => ({ closest: () => editorSurface }),
    hasPlugin: name => name === 'fullscreen',
    options: { get: () => 'de' },
    plugins: { help: { addTab: tab => { keyboardTab = tab; } } },
    ui: { registry: { addButton: (_, button) => { openHelp = button.onAction; } } },
    translate: value => value,
    dom: { encode: value => value.replaceAll('>', '&gt;') },
    windowManager: { open: config => { formatDialog = config; } },
    execCommand: command => calls.push(command)
  };
  vm.runInNewContext(source.replace("import 'hugerte';", ''), { window: {
    navigator: { platform: 'Win32' },
    hugerte: { PluginManager: { add: (_, plugin) => plugin(editor) } }
  } });

  openHelp();
  assert.equal(formatDialog.title, 'Formatierungshilfe');
  assert.match(formatDialog.body.items[0].html, /\[Ticketdetails\]\(#10001\)/);
  assert.equal(keyboardTab.name, 'cosmosshortcuts');
  assert.equal(keyboardTab.items[0].cells.find(([action]) => action === 'Bold')[1], 'Strg + B');
  assert.equal(keyboardTab.items[0].cells.find(([action]) => action === 'Fullscreen')[1], 'Strg + Umschalt + F');

  formatDialog.onAction({ close: () => calls.push('close') }, { name: 'keyboard-help' });
  assert.deepEqual(calls, ['close', 'mceHelp']);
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
    getContainer: () => ({ addEventListener: (_, listener, capture) => {
      assert.equal(capture, true);
      toolbarKeydown = listener;
    } }),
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
