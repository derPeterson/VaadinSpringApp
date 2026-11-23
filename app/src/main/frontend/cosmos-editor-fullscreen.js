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
  editor.getContainer().addEventListener('keydown', closeFullscreenOnEscape, true);
};
