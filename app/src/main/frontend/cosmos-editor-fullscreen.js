function addFullscreenClearButton(editor, editorContainer) {
  const editingArea = editorContainer.querySelector('.tox-edit-area');
  if (!editingArea) return;

  const { linkClearLabel, linkClearIcon } = editor.getElement().closest('.cosmos-rich-editor-control').dataset;
  const clearButton = document.createElement('vaadin-button');
  clearButton.className = 'cosmos-icon-button cosmos-rich-editor-clear cosmos-rich-editor-fullscreen-clear';
  clearButton.setAttribute('theme', 'tertiary');
  clearButton.setAttribute('aria-label', linkClearLabel);
  const clearIcon = document.createElement('vaadin-icon');
  clearIcon.setAttribute('src', linkClearIcon);
  clearIcon.setAttribute('aria-hidden', 'true');
  clearButton.append(clearIcon);
  editingArea.append(clearButton);

  const updateVisibility = () => {
    clearButton.hidden = !editor.plugins.fullscreen.isFullscreen() || editor.mode.isReadOnly()
      || editor.dom.isEmpty(editor.getBody());
  };
  editor.on('FullscreenStateChanged input change SetContent Undo Redo SwitchMode', updateVisibility);
  clearButton.addEventListener('click', () => {
    if (clearButton.hidden) return;
    editor.undoManager.transact(() => editor.setContent(''));
    editor.focus();
  });
  updateVisibility();
}

function fitFullscreenToCard(editor, editorContainer) {
  const card = editorContainer.closest('.cosmos-panel-card, vaadin-card.cosmos-native-card');
  if (!card) return;

  const widthProperty = '--cosmos-rich-editor-fullscreen-width';
  const viewport = editorContainer.ownerDocument.documentElement;
  const updateWidth = () => {
    const rightEdge = Math.min(card.getBoundingClientRect().right, viewport.clientWidth);
    const availableWidth = rightEdge - editorContainer.getBoundingClientRect().left;
    if (availableWidth > 0) {
      editorContainer.style.setProperty(widthProperty, `${availableWidth}px`);
    }
  };
  const observer = new ResizeObserver(updateWidth);
  const stop = () => {
    observer.disconnect();
    editorContainer.style.removeProperty(widthProperty);
  };
  editor.on('FullscreenStateChanged', ({ state }) => {
    if (state) {
      updateWidth();
      observer.observe(card);
      observer.observe(viewport);
    } else {
      stop();
    }
  });
  editor.on('remove', stop);
}

window.cosmosConfigureEditorFullscreen = function (editor) {
  const closeFullscreenOnEscape = event => {
    if (event.key !== 'Escape' || event.defaultPrevented || event.isComposing) return;
    if (!event.repeat && !editor.plugins.fullscreen.isFullscreen()) return;

    event.preventDefault();
    event.stopImmediatePropagation();
    if (!event.repeat) {
      editor.execCommand('mceFullScreen');
    }
  };

  // Vor der Weitergabe an den Vaadin-Shortcut zum Leeren behandeln.
  editor.on('keydown', closeFullscreenOnEscape, true);
  const editorContainer = editor.getContainer();
  editorContainer.addEventListener('keydown', closeFullscreenOnEscape, true);
  addFullscreenClearButton(editor, editorContainer);
  fitFullscreenToCard(editor, editorContainer);
};
