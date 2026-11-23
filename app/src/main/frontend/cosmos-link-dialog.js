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

// Über HugeRTE geöffneten Linkdialog ergänzen. Speichern und Linkprüfung bleiben beim Add-on.
window.cosmosCustomizeLinkDialog = function (editor) {
  const editorSurface = editor.getElement().closest('.cosmos-rich-editor-control');
  if (!editorSurface) return;

  editor.on('OpenWindow', ({ dialog: dialogApi }) => {
    const values = dialogApi.getData?.();
    if (typeof values?.url?.value !== 'string') return;

    const dialog = findLinkDialog(editor, editorSurface);
    if (!dialog) return;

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
