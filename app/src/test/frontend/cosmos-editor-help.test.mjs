import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import vm from 'node:vm';

const filename = fileURLToPath(new URL('../../main/frontend/cosmos-editor-tools.js', import.meta.url));
const fullscreenFilename = fileURLToPath(new URL('../../main/frontend/cosmos-editor-fullscreen.js', import.meta.url));
const toolbarFilename = fileURLToPath(new URL('../../main/frontend/cosmos-markdown-toolbar.js', import.meta.url));
// Die Importe werden separat getestet. Leerzeilen erhalten die Zuordnung im Coverage-Bericht.
const source = readFileSync(filename, 'utf8').replace(/^import .*;$/gm, '');
const fullscreenSource = readFileSync(fullscreenFilename, 'utf8');
const toolbarSource = readFileSync(toolbarFilename, 'utf8').replace('export function', 'function');
const registerMarkdownToolbar = vm.runInNewContext(
  `${toolbarSource}\nregisterMarkdownToolbar;`, {}, { filename: toolbarFilename }
);

test('Markdown menus expose table actions only in a table and respect clipboard availability', () => {
  const menus = new Map();
  const actions = [];
  let inTable = false;
  let canPaste = false;
  const markdown = Object.assign(new EventTarget(), {
    canUseTool: () => true,
    isInTable: () => inTable,
    canUseTableAction: action => action !== 'pasteRowBefore' || canPaste,
    applyTool: (...parameters) => actions.push(parameters)
  });
  const editor = { ui: { registry: {
    addButton() {},
    addMenuButton: (name, menu) => menus.set(name, menu)
  } } };
  registerMarkdownToolbar(editor, { querySelector: () => markdown, dataset: {} });
  const table = menus.get('cosmosmarkdowntable');
  table.fetch(items => {
    assert.equal(items.length, 1);
    items[0].onAction();
  });

  inTable = true;
  table.fetch(items => {
    const row = items.find(item => item.text === 'Row');
    const column = items.find(item => item.text === 'Column');
    const paste = row.getSubmenuItems().find(item => item.text === 'Paste row before');
    paste.onSetup({ setEnabled: enabled => assert.equal(enabled, false) });
    canPaste = true;
    paste.onSetup({ setEnabled: enabled => assert.equal(enabled, true) });
    paste.onAction();
    column.getSubmenuItems().find(item => item.text === 'Delete column').onAction();
  });
  const blocks = menus.get('cosmosmarkdownblocks');
  blocks.fetch(items => items.find(item => item.text === 'Heading 3').onAction());
  assert.deepEqual(actions, [
    ['table', 'insert'], ['table', 'pasteRowBefore'], ['table', 'deleteColumn'], ['blocks', 3]
  ]);
});

test('Info und Alt+0 öffnen das Vaadin-Seitenpanel mit passendem Schwerpunkt', () => {
  const calls = [];
  const buttons = new Map();
  const markdownActions = [];
  const field = {
    hasAttribute: () => false,
    $server: { openFormatHelp: (...args) => calls.push(args) }
  };
  const editorSurface = {
    dataset: { formatHelpTitle: 'Formatierungshilfe', formatHelpKeyboard: 'Tastaturhilfe' },
    closest: () => field,
    querySelector: () => ({ applyTool: tool => markdownActions.push(tool) })
  };
  let openKeyboardHelp;
  const addButton = (name, button) => buttons.set(name, button);
  const editor = {
    getElement: () => ({ closest: () => editorSurface }),
    ui: { registry: {
      addButton, addToggleButton: addButton, addMenuButton: addButton, addGroupToolbarButton: addButton,
      getAll: () => ({ buttons: {} })
    } },
    translate: value => value,
    on() {},
    addShortcut: (key, _, action) => {
      if (key === 'Alt+0') openKeyboardHelp = action;
    },
    execCommand: (...args) => calls.push(args),
  };
  vm.runInNewContext(source, { registerMarkdownToolbar, window: {
    navigator: { platform: 'Win32' },
    hugerte: { PluginManager: { add: (_, plugin) => plugin(editor) } }
  } }, { filename });

  buttons.get('cosmosformathelp').onAction();
  openKeyboardHelp();
  buttons.get('cosmosfullscreen').onAction();
  buttons.get('cosmosmonospace').onAction();
  buttons.get('cosmoscodeblock').onAction();
  buttons.get('cosmosmarkdownbold').onAction();
  assert.equal(buttons.get('cosmosfullscreen').text, undefined);
  assert.deepEqual(markdownActions, ['bold']);

  assert.deepEqual(calls, [
    [false, false], [true, false], ['mceFullScreen'],
    ['mceToggleFormat', false, 'code'], ['cosmosInsertCodeBlock']
  ]);
});

test('Tabellenmenüs bieten Strukturaktionen und Kopfzellen an', () => {
  const commands = [];
  let insideTable = true;
  let cellType = 'td';
  let rowType = 'body';
  const buttons = { table: {} };
  const menuItems = {
    cell: {}, row: {}, column: { getSubmenuItems: () => 'tabledeletecolumn' },
    tablecellprops: { onSetup: api => api.setEnabled(insideTable) },
    tablerowprops: { onSetup: api => api.setEnabled(insideTable) }
  };
  const contextMenus = { table: { update: () => insideTable ? 'tableprops' : '' } };
  const registry = {
    getAll: () => ({ buttons, menuItems, contextMenus }),
    addMenuButton: (name, spec) => { buttons[name] = spec; },
    addContextMenu: (name, spec) => { contextMenus[name] = spec; },
    addNestedMenuItem: (name, spec) => { menuItems[name] = spec; },
    addToggleMenuItem: (name, spec) => { menuItems[name] = spec; },
    addButton() {},
    addGroupToolbarButton() {},
    addToggleButton() {}
  };
  const field = { hasAttribute: () => false };
  const editorSurface = { dataset: {}, closest: () => field, querySelector: () => ({}) };
  const editor = {
    ui: { registry },
    getElement: () => ({ closest: () => editorSurface }),
    translate: value => value,
    on() {},
    addShortcut() {},
    queryCommandValue: name => name === 'mceTableCellType' ? cellType : rowType,
    execCommand: (name, _, { type }) => {
      commands.push(name);
      if (name === 'mceTableCellType') cellType = type;
      else rowType = type;
    }
  };
  vm.runInNewContext(source, { registerMarkdownToolbar, window: {
    hugerte: { PluginManager: { add: (_, plugin) => plugin(editor) } }
  } }, { filename });

  const visibleMenus = [contextMenus.table.update(), ...['cell', 'row', 'column'].map(name =>
    menuItems[name].getSubmenuItems())];
  buttons.table.fetch(items => visibleMenus.push(items));
  assert.doesNotMatch(visibleMenus.join(' '), /table(?:cell|row)?props/);
  assert.match(visibleMenus.join(' '), /inserttable/);
  assert.match(menuItems.row.getSubmenuItems(), /tablerowheader cosmosfooterrow/);
  assert.match(menuItems.column.getSubmenuItems(), /tablecolheader/);
  assert.match(menuItems.cell.getSubmenuItems(), /tablemergecells tablesplitcells/);

  const headerCell = menuItems.cosmosheadercell;
  headerCell.onAction();
  headerCell.onSetup({ setActive: active => assert.equal(active, true), setEnabled() {} });
  assert.equal(cellType, 'th');
  headerCell.onAction();
  assert.equal(cellType, 'td');
  const footerRow = menuItems.cosmosfooterrow;
  footerRow.onAction();
  assert.equal(rowType, 'footer');
  footerRow.onAction();
  assert.equal(rowType, 'body');
  assert.deepEqual(commands, ['mceTableCellType', 'mceTableCellType', 'mceTableRowType', 'mceTableRowType']);
  insideTable = false;
  assert.equal(contextMenus.table.update(), '');
});

function configureFullscreen({ panelTop = 100, scrollPort, visualViewport, withWorkspace = false } = {}) {
  const attributes = new Set();
  const styles = new Map();
  const commands = new Map();
  const events = new Map();
  const surfaceEvents = new Map();
  const markdownEvents = new Map();
  const viewportEvents = new Map();
  const normalStyles = new Map();
  const workspace = withWorkspace ? {
    parentElement: { style: { setProperty() {}, removeProperty() {} } },
    style: {
      setProperty: (key, value) => styles.set(key, value),
      removeProperty: key => styles.delete(key)
    },
    setAttribute() {},
    removeAttribute() {},
    getBoundingClientRect: () => ({ height: 300 }),
    querySelector: () => null,
    addEventListener() {},
    removeEventListener() {}
  } : null;
  const field = {
    closest: () => workspace,
    style: {
      setProperty: (key, value) => normalStyles.set(key, value),
      removeProperty: key => normalStyles.delete(key)
    }
  };
  const viewport = { clientWidth: 1018 };
  const panelAttributes = new Set();
  const header = { getBoundingClientRect: () => ({ bottom: 64 }) };
  const card = {
    parentElement: scrollPort,
    getRootNode: () => ({}),
    closest: () => ({ querySelector: () => header }),
    getBoundingClientRect: () => ({ left: 310, top: panelTop }),
    clientLeft: 1,
    clientTop: 1,
    clientWidth: 636,
    clientHeight: 500,
    setAttribute: name => panelAttributes.add(name),
    removeAttribute: name => panelAttributes.delete(name)
  };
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
    window: {
      innerHeight: 850, visualViewport,
      addEventListener: (name, listener) => viewportEvents.set(name, listener),
      removeEventListener: name => viewportEvents.delete(name)
    },
    document: { documentElement: viewport },
    getComputedStyle: element => element,
    ResizeObserver: class { observe() {} disconnect() {} },
    MutationObserver: class { observe() {} disconnect() {} }
  };
  vm.runInNewContext(fullscreenSource, context, { filename: fullscreenFilename });
  context.window.cosmosConfigureEditorFullscreen(editor);
  return {
    editor, events, styles, attributes, normalStyles, panelAttributes, viewportEvents,
    setPanelTop: top => { panelTop = top; }
  };
}

test('Scrollen verkleinert im Vollbild nur den Ausschnitt und nicht den Editor', () => {
  const { editor, styles, setPanelTop, viewportEvents } = configureFullscreen({ withWorkspace: true });
  editor.execCommand('mceFullScreen');
  assert.equal(styles.get('--cosmos-editor-fullscreen-content-height'), '500px');

  setPanelTop(-100);
  viewportEvents.get('scroll')();
  assert.equal(styles.get('--cosmos-editor-fullscreen-height'), '337px');
  assert.equal(styles.get('--cosmos-editor-fullscreen-content-height'), '500px');

  editor.execCommand('mceFullScreen');
  assert.equal(styles.has('--cosmos-editor-fullscreen-content-height'), false);
});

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

test('Der maximierte Editor füllt das Panel und reserviert die normale Höhe', () => {
  const { editor, styles, normalStyles, panelAttributes } = configureFullscreen();

  assert.equal(styles.get('--cosmos-editor-input-top'), '40px');
  assert.equal(styles.get('--cosmos-editor-input-height'), '150px');
  editor.execCommand('mceFullScreen');
  assert.equal(styles.get('--cosmos-editor-fullscreen-left'), '0px');
  assert.equal(styles.get('--cosmos-editor-fullscreen-top'), '0px');
  assert.equal(styles.get('--cosmos-editor-fullscreen-width'), '636px');
  assert.equal(styles.get('--cosmos-editor-fullscreen-height'), '500px');
  assert.equal(normalStyles.get('--cosmos-editor-normal-height'), '240px');
  assert.equal(panelAttributes.has('data-editor-fullscreen-panel'), true);

  editor.execCommand('mceFullScreen');

  assert.equal(normalStyles.has('--cosmos-editor-normal-height'), false);
  assert.equal(panelAttributes.has('data-editor-fullscreen-panel'), false);
});

test('Ein teilweise sichtbares Panel vergrößert sich unterhalb des Seitenkopfs im Scrollbereich', () => {
  const listeners = new Map();
  let scrollPortTop = 40;
  const scrollPort = {
    getBoundingClientRect: () => ({ left: 320, top: scrollPortTop }),
    clientWidth: 570, clientHeight: 290, clientLeft: 0, clientTop: 0,
    overflowX: 'hidden', overflowY: 'auto',
    getRootNode: () => ({}),
    addEventListener: (name, listener) => listeners.set(name, listener),
    removeEventListener: name => listeners.delete(name)
  };
  const visualViewport = {
    offsetLeft: 0, offsetTop: 0, width: 1018, height: 280,
    addEventListener() {}, removeEventListener() {}
  };
  const { editor, styles } = configureFullscreen({ panelTop: -50, scrollPort, visualViewport });
  editor.execCommand('mceFullScreen');

  assert.equal(styles.get('--cosmos-editor-fullscreen-left'), '9px');
  assert.equal(styles.get('--cosmos-editor-fullscreen-top'), '113px');
  assert.equal(styles.get('--cosmos-editor-fullscreen-width'), '570px');
  assert.equal(styles.get('--cosmos-editor-fullscreen-height'), '216px');
  scrollPortTop = 80;
  listeners.get('scroll')();
  assert.equal(styles.get('--cosmos-editor-fullscreen-top'), '129px');
  assert.equal(styles.get('--cosmos-editor-fullscreen-height'), '200px');
  editor.execCommand('mceFullScreen');
  assert.equal(listeners.size, 0);
});
