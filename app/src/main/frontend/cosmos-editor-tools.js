import 'hugerte';
import './cosmos-editor-code.js';
import './cosmos-message-images.js';
import { keepMoreFormattingInside } from './cosmos-editor-more-formatting.js';
import { registerMarkdownToolbar } from './cosmos-markdown-toolbar.js';

// Diese Formate bleiben auch in der gespeicherten Nachricht erhalten.
window.cosmosEditorTextPatterns = [
  { start: '**', end: '**', format: 'bold' },
  { start: '*', end: '*', format: 'italic' },
  { start: '~~', end: '~~', format: 'strikethrough' },
  { start: '#', format: 'h1', trigger: 'space' },
  { start: '##', format: 'h2', trigger: 'space' },
  { start: '###', format: 'h3', trigger: 'space' },
  { start: '####', format: 'h4', trigger: 'space' },
  { start: '#####', format: 'h5', trigger: 'space' },
  { start: '######', format: 'h6', trigger: 'space' },
  { start: '1.', cmd: 'InsertOrderedList', trigger: 'space' },
  { start: '-', cmd: 'InsertUnorderedList', trigger: 'space' },
  { start: '*', cmd: 'InsertUnorderedList', trigger: 'space' },
  { start: '>', cmd: 'mceBlockQuote', trigger: 'space' }
];

function configureTableMenus(editor) {
  const registry = editor.ui.registry;
  const { buttons, menuItems, contextMenus } = registry.getAll();
  if (!buttons.table) return;

  const tableActions = 'cell row column | deletetable';
  const tableContextMenu = contextMenus.table;
  const columnMenu = menuItems.column;
  registry.addMenuButton('table', {
    ...buttons.table,
    fetch: callback => callback(`inserttable | ${tableActions}`)
  });
  registry.addContextMenu('table', {
    update: element => tableContextMenu.update(element) ? tableActions : ''
  });

  registry.addToggleMenuItem('cosmosheadercell', {
    text: 'Header cell',
    icon: 'table-top-header',
    onSetup: api => {
      api.setActive(editor.queryCommandValue('mceTableCellType') === 'th');
      return menuItems.tablecellprops.onSetup(api);
    },
    onAction: () => {
      const type = editor.queryCommandValue('mceTableCellType') === 'th' ? 'td' : 'th';
      editor.execCommand('mceTableCellType', false, { type });
    }
  });
  registry.addToggleMenuItem('cosmosfooterrow', {
    text: 'Footer',
    icon: 'table-row-properties',
    onSetup: api => {
      api.setActive(editor.queryCommandValue('mceTableRowType') === 'footer');
      return menuItems.tablerowprops.onSetup(api);
    },
    onAction: () => {
      const type = editor.queryCommandValue('mceTableRowType') === 'footer' ? 'body' : 'footer';
      editor.execCommand('mceTableRowType', false, { type });
    }
  });
  registry.addNestedMenuItem('cell', {
    ...menuItems.cell,
    getSubmenuItems: () => 'cosmosheadercell tablemergecells tablesplitcells'
  });
  registry.addNestedMenuItem('row', {
    ...menuItems.row,
    getSubmenuItems: () => 'tablerowheader cosmosfooterrow | tableinsertrowbefore tableinsertrowafter tabledeleterow | tablecutrow tablecopyrow tablepasterowbefore tablepasterowafter'
  });
  registry.addNestedMenuItem('column', {
    ...columnMenu,
    getSubmenuItems: () => `tablecolheader | ${columnMenu.getSubmenuItems()}`
  });
}

window.hugerte.PluginManager.add('cosmoseditortools', editor => {
  const surface = editor.getElement().closest('.cosmos-rich-editor-control');
  const field = surface.closest('.cosmos-rich-editor');
  const texts = surface.dataset;
  const openHelp = shortcuts => field.$server.openFormatHelp(
    shortcuts, window.navigator.platform.startsWith('Mac')
  );
  const registry = editor.ui.registry;
  // Der Vaadin-Adapter übernimmt Eingaben und change, aber keine eigenständigen Undo-/Redo-Ereignisse.
  editor.on('Undo Redo', () => editor.dispatch('change'));
  registerMarkdownToolbar(editor, surface);
  registry.addGroupToolbarButton('cosmosmoreformatting', {
    icon: 'more-drawer',
    tooltip: texts.moreFormattingLabel,
    items: 'bullist numlist | alignleft aligncenter alignright | link table | blockquote cosmoscodeblock'
  });
  registry.addGroupToolbarButton('cosmosmarkdownmoreformatting', {
    icon: 'more-drawer',
    tooltip: texts.moreFormattingLabel,
    items: 'cosmosmarkdownbullet cosmosmarkdownnumbered | cosmosmarkdownlink cosmosmarkdowntable | cosmosmarkdownquote cosmosmarkdowncodeblock'
  });
  editor.on('init', () => keepMoreFormattingInside(editor));
  // Das Tabellen-Plugin wird in der Editorkonfiguration zuerst geladen.
  configureTableMenus(editor);
  if (field.hasAttribute('data-image-attachments')) {
    window.CosmosMessageImages.configureImageToolbar(editor, texts);
  }
  registry.addButton('cosmosformathelp', {
    icon: 'info',
    tooltip: texts.formatHelpTitle,
    onAction: () => openHelp(false)
  });
  registry.addButton('cosmosattachimage', {
    icon: 'image',
    tooltip: texts.imageAttachLabel,
    onAction: () => window.CosmosMessageImages.choose(field),
    onSetup: api => {
      const update = () => api.setEnabled(!field.hasAttribute('data-attachment-limit-reached'));
      const observer = new MutationObserver(update);
      observer.observe(field, { attributes: true, attributeFilter: ['data-attachment-limit-reached'] });
      update();
      return () => observer.disconnect();
    }
  });
  editor.addShortcut('Alt+0', texts.formatHelpKeyboard, () => openHelp(true));

  const fullscreenTitle = editor.translate('Fullscreen');
  editor.addShortcut('Meta+Shift+F', fullscreenTitle, () => editor.execCommand('mceFullScreen'));
  registry.addButton('cosmosfullscreen', {
    icon: 'fullscreen',
    tooltip: fullscreenTitle,
    onAction: () => editor.execCommand('mceFullScreen'),
    onSetup: api => {
      const update = ({ state }) => {
        const title = state ? texts.fullscreenExit : fullscreenTitle;
        api.setTooltip(title);
        editor.getContainer().querySelector('[data-mce-name="cosmosfullscreen"]')?.setAttribute('aria-label', title);
      };
      editor.on('FullscreenStateChanged', update);
      return () => editor.off('FullscreenStateChanged', update);
    }
  });
  registry.addToggleButton('cosmosmonospace', {
    icon: 'sourcecode',
    tooltip: texts.monospaceLabel,
    onAction: () => editor.execCommand('mceToggleFormat', false, 'code'),
    onSetup: api => {
      const update = () => {
        api.setActive(editor.formatter.match('code'));
        api.setEnabled(editor.selection.isEditable());
      };
      editor.on('init NodeChange', update);
      if (editor.initialized) update();
      return () => editor.off('init NodeChange', update);
    }
  });
  registry.addButton('cosmoscodeblock', {
    icon: 'code-sample',
    tooltip: texts.codeBlockLabel,
    onAction: () => editor.execCommand('cosmosInsertCodeBlock')
  });
});
