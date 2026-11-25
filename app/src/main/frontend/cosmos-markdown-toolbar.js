const buttons = [
  ['undo', 'undo', 'Undo'],
  ['redo', 'redo', 'Redo'],
  ['bold', 'bold', 'Bold'],
  ['italic', 'italic', 'Italic'],
  ['strikethrough', 'strike-through', 'Strikethrough'],
  ['monospace', 'sourcecode', ''],
  ['clear', 'remove-formatting', 'Clear formatting'],
  ['bullet', 'unordered-list', 'Bullet list'],
  ['numbered', 'ordered-list', 'Numbered list'],
  ['link', 'link', 'Insert/edit link'],
  ['quote', 'quote', 'Blockquote'],
  ['codeblock', 'code-sample', '']
];

const tableActions = [
  ['rowBefore', 'Insert row before', 'table-insert-row-above'],
  ['rowAfter', 'Insert row after', 'table-insert-row-after'],
  ['deleteRow', 'Delete row', 'table-delete-row'],
  ['cutRow', 'Cut row', 'cut-row'],
  ['copyRow', 'Copy row', 'duplicate-row'],
  ['pasteRowBefore', 'Paste row before', 'paste-row-before'],
  ['pasteRowAfter', 'Paste row after', 'paste-row-after'],
  ['columnBefore', 'Insert column before', 'table-insert-column-before'],
  ['columnAfter', 'Insert column after', 'table-insert-column-after'],
  ['deleteColumn', 'Delete column', 'table-delete-column'],
  ['cutColumn', 'Cut column', 'cut-column'],
  ['copyColumn', 'Copy column', 'duplicate-column'],
  ['pasteColumnBefore', 'Paste column before', 'paste-column-before'],
  ['pasteColumnAfter', 'Paste column after', 'paste-column-after'],
  ['deleteTable', 'Delete table', 'table-delete-table']
];

export function registerMarkdownToolbar(editor, surface) {
  const source = surface.querySelector('cosmos-markdown-source');
  const registry = editor.ui.registry;
  const setupAvailability = tool => api => {
    const update = () => api.setEnabled(source.canUseTool(tool));
    source.addEventListener('cosmos-markdown-tools-changed', update);
    update();
    return () => source.removeEventListener('cosmos-markdown-tools-changed', update);
  };

  for (const [tool, icon, label] of buttons) {
    const tooltip = tool === 'monospace' ? surface.dataset.monospaceLabel
      : tool === 'codeblock' ? surface.dataset.codeBlockLabel : label;
    registry.addButton('cosmosmarkdown' + tool, {
      icon,
      tooltip,
      onAction: () => source.applyTool(tool),
      onSetup: setupAvailability(tool)
    });
  }

  const menuItem = (tool, option, title, icon) => ({
    type: 'menuitem',
    text: title,
    icon,
    onAction: () => source.applyTool(tool, option),
    onSetup: api => {
      if (tool === 'table') api.setEnabled(source.canUseTableAction(option));
      return () => {};
    }
  });
  const tableMenu = (text, selector) => ({
    type: 'nestedmenuitem',
    text,
    getSubmenuItems: () => tableActions.filter(([action]) => selector(action))
      .map(([action, title, icon]) => menuItem('table', action, title, icon))
  });
  registry.addMenuButton('cosmosmarkdownblocks', {
    text: 'Paragraph',
    tooltip: 'Blocks',
    onSetup: setupAvailability('blocks'),
    fetch: callback => callback([
      menuItem('blocks', 'paragraph', 'Paragraph'),
      ...Array.from({ length: 6 }, (_, index) => menuItem('blocks', index + 1, `Heading ${index + 1}`))
    ])
  });
  registry.addMenuButton('cosmosmarkdowntable', {
    icon: 'table',
    tooltip: 'Table',
    onSetup: setupAvailability('table'),
    fetch: callback => {
      const items = [menuItem('table', 'insert', 'Insert table', 'table')];
      if (source.isInTable()) {
        items.push(
          { type: 'separator' },
          tableMenu('Row', action => action.toLowerCase().includes('row')),
          tableMenu('Column', action => action.toLowerCase().includes('column')),
          menuItem('table', 'deleteTable', 'Delete table', 'table-delete-table')
        );
      }
      callback(items);
    }
  });
}
