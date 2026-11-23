import 'hugerte';

// Nur Formate anbieten, die auch in der gespeicherten Nachricht erhalten bleiben.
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

function modifierKeys(editor) {
  const isGerman = editor.options.get('language') === 'de';
  const isMac = window.navigator.platform.startsWith('Mac');
  return {
    primary: isMac ? '⌘' : (isGerman ? 'Strg' : 'Ctrl'),
    shift: isGerman ? 'Umschalt' : 'Shift',
    alt: isMac ? '⌥' : 'Alt'
  };
}

function openFormatHelp(editor, texts) {
  const translate = label => editor.translate(label);
  const encode = value => editor.dom.encode(value);
  const example = value => `<code>${encode(value)}</code>`;
  const { primary, shift } = modifierKeys(editor);
  const key = value => `<kbd>${encode(primary)} + ${encode(value)}</kbd>`;
  const rows = [
    ['Bold', `${example('**Text**')} · ${key('B')}`],
    ['Italic', `${example('*Text*')} · ${key('I')}`],
    ['Underline', key('U')],
    ['Strikethrough', example('~~Text~~')],
    ['Headings', `${example('##')}, ${example('###')}, ${example('####')} · ${encode(texts.formatHelpSpace)}`],
    ['Bullet list', `${example('-')} · ${encode(texts.formatHelpSpace)}`],
    ['Numbered list', `${example('1.')} · ${encode(texts.formatHelpSpace)}`],
    ['Blockquote', `${example('>')} · ${encode(texts.formatHelpSpace)}`],
    ['Insert/edit link', key('K')],
    ['Undo', key('Z')],
    ['Redo', key(`${shift} + Z`)]
  ];
  const instructions = rows.map(([tool, value]) =>
    `<div><dt>${encode(translate(tool))}</dt><dd>${value}</dd></div>`
  ).join('');
  const toolbarInstructions = texts.formatHelpTools.split('\n').map(step =>
    `<li>${encode(step)}</li>`
  ).join('');

  editor.windowManager.open({
    title: texts.formatHelpTitle,
    size: 'normal',
    body: {
      type: 'panel',
      items: [{
        type: 'htmlpanel',
        html: `<div class="cosmos-editor-format-help">
          <p>${encode(texts.formatHelpIntro)}</p>
          <dl>${instructions}</dl>
          <p>${encode(texts.formatHelpLinks)}<br>
            ${example('[#10001]')} · ${example('[Ticketdetails](#10001)')}<br>
            ${example('[Website](https://example.org)')}
          </p>
          <section>
            <strong>${encode(translate('Tools'))}</strong>
            <ul>${toolbarInstructions}</ul>
          </section>
        </div>`
      }]
    },
    buttons: [
      { type: 'custom', name: 'keyboard-help', text: texts.formatHelpKeyboard },
      { type: 'cancel', name: 'close', text: 'Close', primary: true }
    ],
    onAction: (dialog, { name }) => {
      if (name === 'keyboard-help') {
        dialog.close();
        editor.execCommand('mceHelp');
      }
    }
  });
}

function registerKeyboardHelp(editor, title) {
  const { primary, shift, alt } = modifierKeys(editor);
  const shortcuts = [
    ['Bold', `${primary} + B`],
    ['Italic', `${primary} + I`],
    ['Underline', `${primary} + U`],
    ['Select all', `${primary} + A`],
    ['Undo', `${primary} + Z`],
    ['Redo', `${primary} + ${shift} + Z`],
    ['Insert/edit link', `${primary} + K`],
    ['Focus to toolbar', `${alt} + F10`],
    ['Open help dialog', `${alt} + 0`]
  ];
  if (editor.hasPlugin('fullscreen')) {
    shortcuts.push(['Fullscreen', `${primary} + ${shift} + F`]);
  }
  editor.plugins.help.addTab({
    name: 'cosmosshortcuts',
    title,
    items: [{
      type: 'table',
      header: ['Action', 'Shortcut'],
      cells: shortcuts
    }]
  });
}

window.hugerte.PluginManager.add('cosmosformathelp', editor => {
  const texts = editor.getElement().closest('.cosmos-rich-editor-control').dataset;
  registerKeyboardHelp(editor, texts.formatHelpKeyboard);
  editor.ui.registry.addButton('cosmosformathelp', {
    icon: 'info',
    tooltip: texts.formatHelpTitle || editor.translate('Help'),
    onAction: () => openFormatHelp(editor, texts)
  });
});
