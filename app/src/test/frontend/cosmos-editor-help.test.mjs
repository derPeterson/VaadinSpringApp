import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import vm from 'node:vm';

const source = readFileSync(new URL('../../main/frontend/cosmos-editor-help.js', import.meta.url), 'utf8');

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

  formatDialog.onAction({ close: () => calls.push('close') }, { name: 'keyboard-help' });
  assert.deepEqual(calls, ['close', 'mceHelp']);
});
