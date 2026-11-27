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

function findClippingAncestors(panel) {
  const ancestors = [];
  const clipsContent = /^(auto|scroll|hidden|clip)$/;
  for (let element = panel; element;) {
    // Vaadins Detailbereich kann den Panelinhalt über einen Shadow-DOM-Slot aufnehmen.
    element = element.assignedSlot ?? element.parentElement ?? element.getRootNode().host;
    if (!element || element === document.body || element === document.documentElement) break;
    const { overflowX, overflowY } = getComputedStyle(element);
    const clipX = clipsContent.test(overflowX);
    const clipY = clipsContent.test(overflowY);
    if (clipX || clipY) ancestors.push({ element, clipX, clipY });
  }
  return ancestors;
}

function innerBounds(element) {
  const bounds = element.getBoundingClientRect();
  const left = bounds.left + element.clientLeft;
  const top = bounds.top + element.clientTop;
  return { left, top, right: left + element.clientWidth, bottom: top + element.clientHeight };
}

window.cosmosConfigureEditorFullscreen = function (editor) {
  const container = editor.getContainer();
  const surface = editor.getElement().closest('.cosmos-rich-editor-control');
  const field = surface.closest('.cosmos-rich-editor');
  const editingArea = container.querySelector('.tox-edit-area');
  const markdownSurface = surface.querySelector('.cosmos-rich-editor-markdown-surface');
  const workspace = field.closest('.cosmos-editor-workspace');
  const attachmentSummary = workspace?.querySelector('.cosmos-message-attachments-details > vaadin-details-summary');
  const fullscreenFrame = workspace ?? surface;
  const panel = surface.closest('.cosmos-panel-card, vaadin-card.cosmos-native-card') ?? field;
  const pageHeader = panel.closest('.cosmos-page-frame')?.querySelector(':scope > .cosmos-frame-header');
  const viewport = window.visualViewport;
  const viewportObserver = new ResizeObserver(updateFullscreenBounds);
  const stopWritingArea = trackWritingArea(surface, editingArea);
  let clippingAncestors = [];
  let workspaceEditorHeight = null;

  function isFullscreen() {
    return surface.hasAttribute('data-editor-fullscreen');
  }

  function updateFullscreenBounds() {
    if (!isFullscreen()) return;
    const panelBounds = innerBounds(panel);
    const viewportLeft = viewport?.offsetLeft ?? 0;
    const viewportTop = viewport?.offsetTop ?? 0;
    let left = Math.max(panelBounds.left, viewportLeft);
    let top = Math.max(panelBounds.top, viewportTop, pageHeader?.getBoundingClientRect().bottom ?? viewportTop);
    let right = Math.min(panelBounds.right, viewportLeft + (viewport?.width ?? document.documentElement.clientWidth));
    let bottom = Math.min(panelBounds.bottom, viewportTop + (viewport?.height ?? window.innerHeight));
    for (const { element, clipX, clipY } of clippingAncestors) {
      const bounds = innerBounds(element);
      if (clipX) {
        left = Math.max(left, bounds.left);
        right = Math.min(right, bounds.right);
      }
      if (clipY) {
        top = Math.max(top, bounds.top);
        bottom = Math.min(bottom, bounds.bottom);
      }
    }
    const height = Math.max(0, bottom - top);
    fullscreenFrame.style.setProperty('--cosmos-editor-fullscreen-left', `${left - panelBounds.left}px`);
    fullscreenFrame.style.setProperty('--cosmos-editor-fullscreen-top', `${top - panelBounds.top}px`);
    fullscreenFrame.style.setProperty('--cosmos-editor-fullscreen-width', `${Math.max(0, right - left)}px`);
    fullscreenFrame.style.setProperty('--cosmos-editor-fullscreen-height', `${height}px`);
    if (workspace && workspaceEditorHeight === null) {
      workspaceEditorHeight = height;
      fullscreenFrame.style.setProperty('--cosmos-editor-fullscreen-content-height', `${workspaceEditorHeight}px`);
    }
    if (attachmentSummary) {
      const summaryHeight = attachmentSummary.getBoundingClientRect().height;
      fullscreenFrame.style.setProperty('--cosmos-editor-workspace-attachment-summary-height', `${summaryHeight}px`);
    }
  }

  function resizeFullscreen() {
    // Die sichtbare Höhe des Panels ändert sich beim Scrollen. Nur eine neue
    // Fenstergröße darf die Höhe der maximierten Schreibfläche neu bestimmen.
    workspaceEditorHeight = null;
    updateFullscreenBounds();
  }

  function stopFullscreen() {
    surface.removeAttribute('data-editor-fullscreen');
    panel.removeAttribute('data-editor-fullscreen-panel');
    workspace?.removeAttribute('data-editor-fullscreen-workspace');
    workspace?.parentElement?.style.removeProperty('--cosmos-editor-workspace-normal-height');
    workspace?.style.removeProperty('--cosmos-editor-fullscreen-content-height');
    workspaceEditorHeight = null;
    field.style.removeProperty('--cosmos-editor-normal-height');
    viewportObserver.disconnect();
    for (const { element } of clippingAncestors) {
      element.removeEventListener('scroll', updateFullscreenBounds);
    }
    clippingAncestors = [];
    viewport?.removeEventListener('resize', resizeFullscreen);
    viewport?.removeEventListener('scroll', updateFullscreenBounds);
    window.removeEventListener('resize', resizeFullscreen);
    window.removeEventListener('scroll', updateFullscreenBounds);
  }

  editor.addCommand('mceFullScreen', () => {
    const expanded = !isFullscreen();
    if (expanded) {
      if (workspace) {
        const height = workspace.getBoundingClientRect().height;
        workspace.parentElement.style.setProperty('--cosmos-editor-workspace-normal-height', `${height}px`);
        fullscreenFrame.style.setProperty(
          '--cosmos-editor-workspace-minimum-height', `${surface.getBoundingClientRect().height}px`
        );
        workspace.setAttribute('data-editor-fullscreen-workspace', '');
        if (attachmentSummary) viewportObserver.observe(attachmentSummary);
      } else {
        field.style.setProperty('--cosmos-editor-normal-height', `${surface.getBoundingClientRect().height}px`);
      }
      panel.setAttribute('data-editor-fullscreen-panel', '');
      surface.setAttribute('data-editor-fullscreen', '');
      clippingAncestors = findClippingAncestors(panel);
      viewportObserver.observe(panel);
      if (pageHeader) viewportObserver.observe(pageHeader);
      for (const { element } of clippingAncestors) {
        viewportObserver.observe(element);
        element.addEventListener('scroll', updateFullscreenBounds, { passive: true });
      }
      updateFullscreenBounds();
      viewport?.addEventListener('resize', resizeFullscreen);
      viewport?.addEventListener('scroll', updateFullscreenBounds);
      window.addEventListener('resize', resizeFullscreen);
      window.addEventListener('scroll', updateFullscreenBounds, { passive: true });
    } else {
      stopFullscreen();
    }
    editor.dispatch('FullscreenStateChanged', { state: expanded });
  });

  const closeFullscreenOnEscape = event => {
    if (event.key !== 'Escape' || event.defaultPrevented || event.isComposing) return;
    if (!event.repeat && !isFullscreen()) return;
    // Beim geöffneten Anhangsmenü kann der Fokus noch auf dessen Auslöser stehen.
    if (workspace?.querySelector('.cosmos-message-attachment-popover[opened]')) return;
    event.preventDefault();
    event.stopImmediatePropagation();
    if (!event.repeat) editor.execCommand('mceFullScreen');
  };
  // Vor dem Vaadin-Shortcut zum Leeren behandeln.
  editor.on('keydown', closeFullscreenOnEscape, true);
  surface.addEventListener('keydown', closeFullscreenOnEscape, true);
  workspace?.addEventListener('keydown', closeFullscreenOnEscape);

  const updateWritingMode = () => {
    const markdown = surface.dataset.editorMode === 'markdown';
    editor.iframeElement.inert = markdown;
    const htmlTools = '[data-mce-name="underline"], [data-mce-name^="align"]';
    for (const button of container.querySelectorAll(htmlTools)) {
      button.inert = markdown;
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
    } else if (event.altKey && event.key === 'F10') {
      event.preventDefault();
      container.querySelector('[data-mce-name="cosmosmarkdownblocks"]')?.focus();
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
    workspace?.removeEventListener('keydown', closeFullscreenOnEscape);
    markdownSurface.removeEventListener('keydown', markdownShortcuts);
  });
};
