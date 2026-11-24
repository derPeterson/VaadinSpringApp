function trackWritingArea(surface, editingArea) {
  const update = () => {
    const frame = surface.getBoundingClientRect();
    const input = editingArea.getBoundingClientRect();
    surface.style.setProperty('--cosmos-editor-input-top', `${input.top - frame.top}px`);
    surface.style.setProperty('--cosmos-editor-input-left', `${input.left - frame.left}px`);
    surface.style.setProperty('--cosmos-editor-input-width', `${input.width}px`);
    surface.style.setProperty('--cosmos-editor-input-height', `${input.height}px`);
  };
  const observer = new ResizeObserver(update);
  observer.observe(editingArea);
  observer.observe(surface);
  update();
  return () => observer.disconnect();
}

window.cosmosConfigureEditorFullscreen = function (editor) {
  const container = editor.getContainer();
  const surface = editor.getElement().closest('.cosmos-rich-editor-control');
  const field = surface.closest('.cosmos-rich-editor');
  const editingArea = container.querySelector('.tox-edit-area');
  const markdownSurface = surface.querySelector('.cosmos-rich-editor-markdown-surface');
  const card = surface.closest('.cosmos-panel-card, vaadin-card.cosmos-native-card');
  const viewport = window.visualViewport;
  const viewportObserver = new ResizeObserver(updateFullscreenBounds);
  const stopWritingArea = trackWritingArea(surface, editingArea);

  function isFullscreen() {
    return surface.hasAttribute('data-editor-fullscreen');
  }

  function updateFullscreenBounds() {
    if (!isFullscreen()) return;
    const left = viewport?.offsetLeft ?? 0;
    const top = viewport?.offsetTop ?? 0;
    const viewportWidth = viewport?.width ?? document.documentElement.clientWidth;
    const right = card?.getBoundingClientRect().right ?? left + viewportWidth;
    surface.style.setProperty('--cosmos-editor-fullscreen-left', `${left}px`);
    surface.style.setProperty('--cosmos-editor-fullscreen-top', `${top}px`);
    surface.style.setProperty('--cosmos-editor-fullscreen-width', `${Math.min(viewportWidth, right - left)}px`);
    surface.style.setProperty('--cosmos-editor-fullscreen-height', `${viewport?.height ?? window.innerHeight}px`);
  }

  function stopFullscreen() {
    surface.removeAttribute('data-editor-fullscreen');
    field.style.removeProperty('--cosmos-editor-normal-height');
    viewportObserver.disconnect();
    viewport?.removeEventListener('resize', updateFullscreenBounds);
    viewport?.removeEventListener('scroll', updateFullscreenBounds);
    window.removeEventListener('resize', updateFullscreenBounds);
  }

  editor.addCommand('mceFullScreen', () => {
    const expanded = !isFullscreen();
    if (expanded) {
      field.style.setProperty('--cosmos-editor-normal-height', `${surface.getBoundingClientRect().height}px`);
      surface.setAttribute('data-editor-fullscreen', '');
      updateFullscreenBounds();
      if (card) viewportObserver.observe(card);
      viewport?.addEventListener('resize', updateFullscreenBounds);
      viewport?.addEventListener('scroll', updateFullscreenBounds);
      window.addEventListener('resize', updateFullscreenBounds);
    } else {
      stopFullscreen();
    }
    editor.dispatch('FullscreenStateChanged', { state: expanded });
  });

  const closeFullscreenOnEscape = event => {
    if (event.key !== 'Escape' || event.defaultPrevented || event.isComposing) return;
    if (!event.repeat && !isFullscreen()) return;
    event.preventDefault();
    event.stopImmediatePropagation();
    if (!event.repeat) editor.execCommand('mceFullScreen');
  };
  // Vor dem Vaadin-Shortcut zum Leeren behandeln.
  editor.on('keydown', closeFullscreenOnEscape, true);
  surface.addEventListener('keydown', closeFullscreenOnEscape, true);

  const updateWritingMode = () => {
    const markdown = surface.dataset.editorMode === 'markdown';
    editor.iframeElement.inert = markdown;
    for (const toolbarGroup of container.querySelectorAll('.tox-toolbar__group')) {
      if (!toolbarGroup.querySelector('[data-mce-name="cosmosformathelp"]')) {
        toolbarGroup.inert = markdown;
      }
    }
  };
  const modeObserver = new MutationObserver(updateWritingMode);
  modeObserver.observe(surface, { attributes: true, attributeFilter: ['data-editor-mode'] });
  updateWritingMode();

  const markdownShortcuts = event => {
    if (event.isComposing || event.repeat) return;
    if (event.altKey && event.key === '0') {
      event.preventDefault();
      field.$server.openFormatHelp(true, window.navigator.platform.startsWith('Mac'));
    } else if ((event.ctrlKey || event.metaKey) && event.shiftKey && event.code === 'KeyF') {
      event.preventDefault();
      editor.execCommand('mceFullScreen');
    }
  };
  markdownSurface.addEventListener('keydown', markdownShortcuts);
  editor.on('remove', () => {
    stopWritingArea();
    stopFullscreen();
    modeObserver.disconnect();
    surface.removeEventListener('keydown', closeFullscreenOnEscape, true);
    markdownSurface.removeEventListener('keydown', markdownShortcuts);
  });
};
