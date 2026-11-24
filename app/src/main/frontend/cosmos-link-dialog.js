function findLinkDialog(editor, editorSurface) {
  const expectedTitle = editor.translate('Insert/Edit Link');
  const dialogs = editorSurface.getRootNode().querySelectorAll('.tox-dialog');
  return Array.from(dialogs).findLast(dialog =>
    dialog.getClientRects().length > 0 &&
    dialog.querySelector('.tox-dialog__title')?.textContent.trim() === expectedTitle
  );
}

function addClearButton(input, fieldName, fieldLabel, placeholder, dialogApi, editorSurface) {
  const field = input.closest('.tox-control-wrap') ?? input.closest('.tox-form__group');
  if (!field || field.classList.contains('cosmos-link-field')) return;

  input.placeholder = placeholder;
  field.classList.add('cosmos-link-field');

  const clearButton = document.createElement('vaadin-button');
  clearButton.className = 'cosmos-icon-button cosmos-link-field-clear';
  clearButton.setAttribute('theme', 'tertiary');
  clearButton.setAttribute('aria-label', `${editorSurface.dataset.linkClearLabel}: ${fieldLabel}`);
  const clearIcon = document.createElement('vaadin-icon');
  clearIcon.setAttribute('src', editorSurface.dataset.linkClearIcon);
  clearIcon.setAttribute('aria-hidden', 'true');
  clearButton.append(clearIcon);

  clearButton.addEventListener('keydown', event => {
    if (event.key === 'Enter' || event.key === ' ') event.stopPropagation();
  });
  clearButton.addEventListener('click', event => {
    event.stopPropagation();
    const clearedValue = fieldName === 'url' ? { value: '' } : '';
    dialogApi.setData({ [fieldName]: clearedValue });
    input.focus();
  });
  field.append(clearButton);
}

function moveAfterSelectedLink(editor) {
  const selection = editor.selection;
  if (selection.isCollapsed()) return;
  const link = editor.dom.getParent(selection.getNode(), 'a[href]', editor.getBody());
  if (!link || selection.getContent({ format: 'text' }) !== link.textContent) {
    return;
  }

  const caret = editor.dom.createRng();
  caret.setStartAfter(link);
  caret.collapse(true);
  selection.setRng(caret);
  editor.nodeChanged();
}

function moveAfterLinkDialogSave(editor, dialogApi) {
  const moveCaret = () => moveAfterSelectedLink(editor);
  const stopAfterDialog = ({ dialog }) => {
    if (dialog !== dialogApi) return;
    editor.off('CloseWindow', stopAfterDialog);
    // HugeRTE übernimmt den gespeicherten Link asynchron nach dem Schließen.
    setTimeout(() => editor.off('BeforeAddUndo', moveCaret), 0);
  };
  editor.on('BeforeAddUndo', moveCaret);
  editor.on('CloseWindow', stopAfterDialog);
}

function findTypedLink(text, closingCharacter) {
  if (closingCharacter === ']') {
    // Die Kurzform besteht aus Raute und derselben positiven Ticketnummer wie auf dem Server.
    const ticket = /(?<!\\)\[(#[1-9][0-9]{0,18})\]$/.exec(text);
    return ticket && { offset: ticket.index, label: ticket[1], target: ticket[1] };
  }

  // Ein einfacher Markdown-Link hat eine Beschriftung und ein Ziel ohne Leerzeichen oder Klammern.
  const link = /(?<![\\!])\[([^\[\]\r\n]+)\]\(([^\s()<>]+)\)$/.exec(text);
  if (!link || !link[1].trim()) return null;

  const [, label, target] = link;
  // Erlaubt sind positive Ticketnummern oder dieselben externen Protokolle wie auf dem Server.
  if (!/^#[1-9][0-9]{0,18}$/.test(target) && !/^(?:https?:\/\/|mailto:)/i.test(target)) return null;
  if (!target.startsWith('#') && !URL.canParse(target)) return null;

  return { offset: link.index, label, target };
}

function convertTypedLink(editor, event) {
  const closingCharacter = event.data?.at(-1);
  if (event.isComposing || event.inputType !== 'insertText' ||
    (closingCharacter !== ']' && closingCharacter !== ')')) return;

  const range = editor.selection.getRng();
  const text = range.startContainer;
  if (!range.collapsed || text.nodeType !== Node.TEXT_NODE || text.parentElement?.closest('a, pre, code')) return;

  const link = findTypedLink(text.data.slice(0, range.startOffset), closingCharacter);
  if (!link) return;

  editor.undoManager.transact(() => {
    const replacement = range.cloneRange();
    replacement.setStart(text, link.offset);
    editor.selection.setRng(replacement);
    editor.insertContent(editor.dom.createHTML('a', { href: link.target }, editor.dom.encode(link.label)));
    moveAfterSelectedLink(editor);
  });
}

// Linkdialog und Ticket-Kurzschreibweise an den vorhandenen Editor anbinden.
window.cosmosConfigureEditorLinks = function (editor) {
  const editorSurface = editor.getElement().closest('.cosmos-rich-editor-control');
  if (!editorSurface) return;

  editor.on('input', event => convertTypedLink(editor, event));
  editor.on('OpenWindow', ({ dialog: dialogApi }) => {
    const values = dialogApi.getData?.();
    if (typeof values?.url?.value !== 'string') return;

    const dialog = findLinkDialog(editor, editorSurface);
    if (!dialog) return;
    moveAfterLinkDialogSave(editor, dialogApi);

    const fields = {
      [editor.translate('URL')]: ['url', editorSurface.dataset.linkUrlPrompt],
      [editor.translate('Text to display')]: ['text', editorSurface.dataset.linkTextPrompt],
      [editor.translate('Title')]: ['title', editorSurface.dataset.linkTitlePrompt]
    };
    for (const field of dialog.querySelectorAll('.tox-form__group')) {
      const input = field.querySelector('input.tox-textfield');
      const fieldLabel = field.querySelector('.tox-label')?.textContent.trim();
      const fieldConfig = Object.hasOwn(fields, fieldLabel) ? fields[fieldLabel] : null;
      if (!input || !fieldConfig) continue;

      const [fieldName, placeholder] = fieldConfig;
      addClearButton(input, fieldName, fieldLabel, placeholder, dialogApi, editorSurface);
    }
  });
};
