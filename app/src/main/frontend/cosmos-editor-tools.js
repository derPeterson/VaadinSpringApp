import 'hugerte';
import './cosmos-editor-code.js';

// Diese Formate bleiben auch in der gespeicherten Nachricht erhalten.
window.cosmosEditorTextPatterns = [
  { start: '**', end: '**', format: 'bold' },
  { start: '*', end: '*', format: 'italic' },
  { start: '~~', end: '~~', format: 'strikethrough' },
  { start: '##', format: 'h2', trigger: 'space' },
  { start: '###', format: 'h3', trigger: 'space' },
  { start: '####', format: 'h4', trigger: 'space' },
  { start: '1.', cmd: 'InsertOrderedList', trigger: 'space' },
  { start: '-', cmd: 'InsertUnorderedList', trigger: 'space' },
  { start: '*', cmd: 'InsertUnorderedList', trigger: 'space' },
  { start: '>', cmd: 'mceBlockQuote', trigger: 'space' }
];

window.hugerte.PluginManager.add('cosmoseditortools', editor => {
  const surface = editor.getElement().closest('.cosmos-rich-editor-control');
  const field = surface.closest('.cosmos-rich-editor');
  const texts = surface.dataset;
  const openHelp = shortcuts => field.$server.openFormatHelp(
    shortcuts, window.navigator.platform.startsWith('Mac')
  );
  const registry = editor.ui.registry;
  registry.addButton('cosmosformathelp', {
    icon: 'info',
    tooltip: texts.formatHelpTitle,
    onAction: () => openHelp(false)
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
});
