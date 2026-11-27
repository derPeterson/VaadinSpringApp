import { formattedPositions, markdownPositions, markFormattedPositions, markTextPositions } from './cosmos-editor-positions.js';
import { connectUploadQueue } from './cosmos-message-upload-queue.js';

// Nur kanonische interne Bildpfade werden von HugeRTE als Bild geladen.
const imagePath = /^\/editor-bilder\/[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/;
const downloadPath = /^\/editor-anhaenge\/[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/;
const attachmentReference = /^#attachment-[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/;
const fields = new WeakMap();
const inlineUploads = new WeakMap();
const restoredDraftScopes = new Set();

function rememberDraft(component, scope, draftId) {
  const key = 'cosmos-attachment-draft:' + location.pathname + ':' + scope;
  try {
    const previousDraftId = sessionStorage.getItem(key);
    // Beim Öffnen eines neuen Tabs kann der Browser sessionStorage kopieren.
    // Nur ein Neuladen desselben Dokuments darf den bisherigen Platz wiederverwenden.
    const isReload = performance.getEntriesByType('navigation')[0]?.type === 'reload';
    if (isReload && previousDraftId && previousDraftId !== draftId && !restoredDraftScopes.has(key)) {
      restoredDraftScopes.add(key);
      // Die vorige Kennung bleibt bis zur Antwort erhalten, auch wenn erneut F5 gedrückt wird.
      component.$server.resumeDraft(draftId, previousDraftId);
      return;
    }
    restoredDraftScopes.add(key);
    sessionStorage.setItem(key, draftId);
  } catch {
    // Bei gesperrtem Browserspeicher bleibt der Editor in dieser Ansicht nutzbar.
  }
}

function stateFor(field) {
  if (!fields.has(field)) fields.set(field, {});
  return fields.get(field);
}

function isRasterImage(file) {
  return file.type === 'image/png' || file.type === 'image/jpeg';
}

function startUploadSelection(dropZone) {
  dropZone.dispatchEvent(new CustomEvent('cosmos-upload-selection'));
}

function rememberClipboardInsertion(field, state) {
  const id = String(state.nextClipboardId ?? 0);
  state.nextClipboardId = Number(id) + 1;
  const markdown = field.querySelector('.cosmos-rich-editor-control')?.dataset.editorMode === 'markdown';
  const source = markdown ? field.querySelector('cosmos-markdown-source') : null;
  const editor = markdown ? null : state.editor;
  const range = editor?.selection.getRng().cloneRange();
  source?.rememberClipboardPosition(id);
  state.clipboardInsertions ??= new Map();
  state.clipboardInsertions.set(id, { source, editor, range, selectedText: range?.toString() });
  return id;
}

function takeClipboardInsertion(state, id) {
  const insertion = state.clipboardInsertions?.get(id);
  state.clipboardInsertions?.delete(id);
  return insertion;
}

function recordModeTransfer(tabs, selected) {
  if (selected !== 0 && selected !== 1) return null;
  const field = tabs.closest('.cosmos-rich-editor');
  const state = fields.get(field);
  const markdown = field?.querySelector('.cosmos-rich-editor-control')?.dataset.editorMode === 'markdown';
  if (!state?.clipboardInsertions?.size || (!state.modeTransfer && (selected === 1) === markdown)) return null;

  const source = markdown ? field.querySelector('cosmos-markdown-source') : null;
  const anchors = new Map();
  const boundaries = [];
  const mark = position => {
    // Die zufällige Markierung lebt nur in der Kopie für die Konvertierung.
    const marker = '\uE000' + crypto.randomUUID().replaceAll('-', '') + '\uE001';
    boundaries.push({ ...position, marker });
    return marker;
  };

  for (const [id, insertion] of state.clipboardInsertions) {
    if (markdown) {
      const selection = source?.clipboardSelection(id);
      if (!selection) continue;
      const { from, to } = selection;
      anchors.set(id, [mark({ offset: from }), from === to ? null : mark({ offset: to })]);
    } else {
      const { editor, range, selectedText } = insertion;
      if (editor !== state.editor || !range || !editor.getBody().contains(range.commonAncestorContainer)) continue;
      const start = mark({ node: range.startContainer, offset: range.startOffset });
      const end = range.collapsed || range.toString() !== selectedText ? null
        : mark({ node: range.endContainer, offset: range.endOffset });
      anchors.set(id, [start, end]);
    }
  }

  const transferId = crypto.randomUUID();
  let marked = null;
  if (boundaries.length) {
    marked = markdown ? markTextPositions(source.value, boundaries)
      : markFormattedPositions(state.editor, boundaries);
  }
  state.modeTransfer = { transferId, anchors, queuedImages: state.modeTransfer?.queuedImages ?? [] };
  return [transferId, marked, markdown];
}

function finishModeTransfer(field, transferId, remap, marked) {
  const state = stateFor(field);
  const transfer = state.modeTransfer;
  if (transfer?.transferId !== transferId) return;
  if (remap) {
    const markdown = field.querySelector('.cosmos-rich-editor-control').dataset.editorMode === 'markdown';
    const source = markdown ? field.querySelector('cosmos-markdown-source') : null;
    const markers = [...transfer.anchors.values()].flat().filter(Boolean);
    let positions = new Map();
    if (typeof marked === 'string') {
      positions = markdown ? markdownPositions(marked, source.value, markers)
        : formattedPositions(state.editor, marked, markers);
    }
    for (const [id, insertion] of state.clipboardInsertions) {
      insertion.source?.forgetClipboardPosition(id);
      state.clipboardInsertions.set(id, {});
      const [start, end] = transfer.anchors.get(id) ?? [];
      const from = positions.get(start);
      const to = positions.get(end) ?? from;
      if (from === undefined) continue;

      if (markdown) {
        source.rememberClipboardPosition(id, from, to);
        state.clipboardInsertions.set(id, { source });
      } else {
        const editor = state.editor;
        const range = editor.getDoc().createRange();
        range.setStart(from.node, from.offset);
        range.setEnd(to.node, to.offset);
        state.clipboardInsertions.set(id, { editor, range, selectedText: range.toString() });
      }
    }
  }

  state.modeTransfer = null;
  // Ein Upload kann zwischen Tab-Auswahl und Eintreffen des konvertierten Entwurfs enden.
  for (const [src, alternative, id] of transfer.queuedImages) insert(field, src, alternative, id);
}

function rejectImageAtAttachmentLimit(field, state) {
  if (!field.hasAttribute('data-attachment-limit-reached')) return false;
  state.dropZone.dispatchEvent(new Event('cosmos-upload-limit-reached'));
  return true;
}

function pasteImage(field, event) {
  const state = stateFor(field);
  const file = Array.from(event.clipboardData?.files ?? []).find(isRasterImage);
  if (!file || !state.upload) return;
  const limitReached = rejectImageAtAttachmentLimit(field, state);
  if (!limitReached && state.upload.disabled) return;
  event.preventDefault();
  event.stopImmediatePropagation();
  if (limitReached) return;
  if (state.editor?.hasFocus()) state.bookmark = state.editor.selection.getBookmark(2, true);
  const filename = file.type === 'image/png' ? 'clipboard.png' : 'clipboard.jpg';
  const uploadFile = file.name ? file : new File([file], filename, { type: file.type });
  inlineUploads.set(uploadFile, { kind: 'clipboard', clipboardId: rememberClipboardInsertion(field, state) });
  startUploadSelection(state.dropZone);
  state.upload.addFiles([uploadFile]);
}

function dropImageFiles(field, event) {
  if (!event.dataTransfer?.types.includes('Files')) return;
  // Dateien sollen im Eingabefeld nicht die Seite verlassen oder als lokale URL erscheinen.
  event.preventDefault();
  event.stopImmediatePropagation();
  const files = Array.from(event.dataTransfer.files).filter(isRasterImage);
  const state = stateFor(field);
  if (!files.length || !state.editor || !state.upload) return;
  if (rejectImageAtAttachmentLimit(field, state) || state.upload.disabled) return;

  const editorDocument = state.editor.getDoc();
  const position = editorDocument.caretPositionFromPoint?.(event.clientX, event.clientY);
  const range = position
    ? editorDocument.createRange()
    : editorDocument.caretRangeFromPoint?.(event.clientX, event.clientY);
  if (position && range) {
    range.setStart(position.offsetNode, position.offset);
    range.collapse(true);
  }
  if (range && state.editor.getBody().contains(range.startContainer)) {
    state.editor.selection.setRng(range);
  }
  state.bookmark = state.editor.selection.getBookmark(2, true);
  for (const file of files) inlineUploads.set(file, { kind: 'drop' });
  startUploadSelection(state.dropZone);
  state.upload.addFiles(files);
}

async function connect(field, dropZone, chooseButton, queue, attachmentDetails) {
  await customElements.whenDefined(dropZone.localName);
  await new Promise(resolve => requestAnimationFrame(resolve));
  const upload = dropZone.manager;
  const state = stateFor(field);
  if (!upload || state.upload === upload) return;
  state.uploadListeners?.abort();
  state.disconnectUploadQueue?.();
  state.uploadListeners = new AbortController();
  const { signal } = state.uploadListeners;
  state.upload = upload;
  state.dropZone = dropZone;
  state.chooseButton = chooseButton;
  const completedUploads = new WeakSet();
  const uploadDraftIds = new WeakMap();
  // Die Upload-Reihenfolge bestimmt auch bei gleichnamigen Dateien die Listenreihenfolge.
  upload.maxConcurrentUploads = 1;
  if (!state.uploadConnected) {
    field.addEventListener('paste', event => pasteImage(field, event), true);
    state.uploadConnected = true;
  }
  dropZone.addEventListener('drop', event => {
    if (event.dataTransfer?.types.includes('Files') && !upload.disabled) {
      startUploadSelection(dropZone);
    }
  }, { capture: true, signal });
  chooseButton.addEventListener('click', () => startUploadSelection(dropZone), { signal });
  upload.addEventListener('upload-start', () => dropZone.dispatchEvent(new Event('upload-start')), { signal });
  upload.addEventListener('upload-success', event => {
    const { file } = event.detail;
    // Die Zeile kann bereits verschwinden, bevor der Server das Bild im Editor einsetzt.
    completedUploads.add(file);
    queueMicrotask(() => {
      if (!signal.aborted) upload.removeFile(file);
    });
  }, { signal });
  upload.addEventListener('upload-error', event => {
    const { file, xhr } = event.detail;
    if (xhr.getResponseHeader('X-Cosmos-Upload-Limit') === 'true') {
      // Für fachliche Limits zeigt der Server eine Meldung mit der passenden Abhilfe.
      queueMicrotask(() => {
        if (!signal.aborted) upload.removeFile(file);
      });
      return;
    }
    const failedDraftId = uploadDraftIds.get(file);
    if (failedDraftId && failedDraftId === dropZone.dataset.uploadDraft) {
      queue.opened = true;
      if (!attachmentDetails.opened) {
        dropZone.dispatchEvent(new CustomEvent('cosmos-hidden-upload-failure', { detail: failedDraftId }));
      }
    }
  }, { signal });
  upload.addEventListener('upload-request', event => {
    const { file, xhr } = event.detail;
    const draftId = dropZone.dataset.uploadDraft;
    uploadDraftIds.set(file, draftId);
    xhr.setRequestHeader('X-Message-Image-Draft', draftId);
    const placement = inlineUploads.get(file);
    if (placement) {
      xhr.setRequestHeader('X-Message-Image-Inline', placement.kind);
      if (placement.clipboardId !== undefined) {
        xhr.setRequestHeader('X-Message-Image-Clipboard-Position', placement.clipboardId);
      }
    }
  }, { signal });
  for (const eventName of ['file-reject', 'file-remove', 'upload-abort']) {
    upload.addEventListener(eventName, event => {
      const { file } = event.detail;
      if (completedUploads.has(file)) return;
      const id = inlineUploads.get(file)?.clipboardId;
      if (id !== undefined) {
        takeClipboardInsertion(state, id)?.source?.forgetClipboardPosition(id);
      }
    }, { signal });
  }
  state.disconnectUploadQueue = connectUploadQueue(upload, queue);
}

function choose(field) {
  const { upload, chooseButton } = stateFor(field);
  if (upload && !upload.disabled) {
    chooseButton.click();
  }
}

async function download(src, filename, host = document.body) {
  if (!downloadPath.test(src)) return false;
  try {
    const response = await fetch(src, {
      credentials: 'same-origin',
      cache: 'no-store'
    });
    const contentType = response.headers.get('content-type');
    if (!response.ok || !response.headers.get('content-disposition')?.startsWith('attachment;')) {
      return false;
    }
    const url = URL.createObjectURL(await response.blob());
    const link = document.createElement('a');
    link.href = url;
    link.download = filename || (contentType === 'image/png' ? 'image.png' : 'image.jpg');
    host.append(link);
    try {
      link.click();
    } finally {
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    }
    return true;
  } catch {
    return false;
  }
}

function removeForeignPastedImages(event) {
  const pasted = document.createElement('template');
  pasted.innerHTML = event.content;
  for (const source of pasted.content.querySelectorAll('picture source, source[srcset]')) {
    source.remove();
  }
  for (const image of pasted.content.querySelectorAll('img')) {
    if (!imagePath.test(image.getAttribute('src') ?? '')) {
      image.remove();
    } else {
      image.removeAttribute('srcset');
    }
  }
  event.content = pasted.innerHTML;
}

function configureEditor(editor) {
  const field = editor.getElement().closest('.cosmos-rich-editor');
  if (!field) return;
  const state = stateFor(field);
  state.editor = editor;
  state.bookmark = null;
  editor.on('blur', () => { state.bookmark = editor.selection.getBookmark(2, true); });
  editor.on('paste', event => pasteImage(field, event), true);
  editor.on('dragover', event => {
    if (event.dataTransfer?.types.includes('Files')) event.preventDefault();
  }, true);
  editor.on('drop', event => dropImageFiles(field, event), true);
  editor.on('PastePreProcess', removeForeignPastedImages);
}

function configureImageToolbar(editor, texts) {
  const isMessageImage = element =>
    element?.nodeName === 'IMG' && imagePath.test(element.getAttribute('src') ?? '');
  const presets = new Map([['small', 25], ['medium', 50], ['large', 100]]);
  const imageSize = image => image.dataset.size || 'large';
  const percent = image => presets.get(imageSize(image)) ?? Number(imageSize(image));
  const resize = size => {
    const image = editor.selection.getNode();
    if (!isMessageImage(image) || imageSize(image) === size) return;
    editor.undoManager.transact(() => {
      if (size === 'large') {
        image.removeAttribute('data-size');
      } else {
        image.dataset.size = size;
      }
      if (presets.has(size)) {
        editor.dom.setStyle(image, 'max-width', '');
      } else {
        editor.dom.setStyle(image, 'max-width', size + '%');
      }
    });
    editor.nodeChanged();
    editor.dispatch('change');
  };
  const buttonNames = [];
  for (const [size, label] of [
    ['small', texts.imageSizeSmall],
    ['medium', texts.imageSizeMedium],
    ['large', texts.imageSizeLarge]
  ]) {
    const buttonName = 'cosmosimagesize' + size;
    buttonNames.push(buttonName);
    editor.ui.registry.addToggleButton(buttonName, {
      text: label,
      onAction: () => resize(size),
      onSetup: api => {
        const update = () => {
          const image = editor.selection.getNode();
          api.setActive(isMessageImage(image) && imageSize(image) === size);
        };
        editor.on('NodeChange', update);
        update();
        return () => editor.off('NodeChange', update);
      }
    });
  }
  const customButton = 'cosmosimagesizecustom';
  let numericSize;
  editor.ui.registry.addToggleButton(customButton, {
    text: texts.imageSizeCustom,
    onAction: () => numericSize?.focus(),
    onSetup: api => {
      const editorContainer = editor.getContainer();
      const document = editorContainer.ownerDocument;
      const controls = document.createElement('div');
      controls.className = 'cosmos-message-image-size-controls';
      const range = document.createElement('input');
      const number = document.createElement('input');
      numericSize = number;
      range.type = 'range';
      number.type = 'number';
      number.inputMode = 'decimal';
      number.id = editor.id + '-image-size';
      for (const input of [range, number]) {
        input.min = '1';
        input.max = '100';
        input.step = '0.1';
        input.setAttribute('aria-label', texts.imageSizeValue);
      }
      const valueRow = document.createElement('div');
      valueRow.className = 'cosmos-message-image-size-value';
      const label = document.createElement('label');
      label.htmlFor = number.id;
      label.textContent = texts.imageSizeLabel;
      const percentageField = document.createElement('div');
      percentageField.className = 'cosmos-message-image-size-percentage';
      const unit = document.createElement('span');
      unit.textContent = '%';
      unit.setAttribute('aria-hidden', 'true');
      percentageField.append(number, unit);
      valueRow.append(label, percentageField);
      const bounds = document.createElement('div');
      bounds.className = 'cosmos-message-image-size-bounds';
      bounds.setAttribute('aria-hidden', 'true');
      for (const value of [range.min, range.max]) {
        const limit = document.createElement('span');
        limit.textContent = value + ' %';
        bounds.append(limit);
      }
      controls.append(valueRow, range, bounds);

      const updateRangeFill = () => {
        const percentage = 100 * (range.valueAsNumber - Number(range.min)) / (Number(range.max) - Number(range.min));
        range.style.setProperty('--cosmos-message-image-size-fill', percentage + '%');
      };
      const update = () => {
        const image = editor.selection.getNode();
        if (!isMessageImage(image)) return;
        api.setActive(!presets.has(imageSize(image)));
        range.value = String(percent(image));
        number.value = percent(image).toFixed(1);
        updateRangeFill();
      };
      const apply = value => {
        if (Number.isFinite(value) && value >= 1 && value <= 100) {
          const rounded = Math.round(value * 10) / 10;
          const preset = [...presets].find(([, size]) => size === rounded);
          resize(preset?.[0] ?? rounded.toFixed(1));
        }
        update();
      };
      range.addEventListener('input', () => {
        number.value = range.valueAsNumber.toFixed(1);
        updateRangeFill();
      });
      range.addEventListener('change', () => apply(range.valueAsNumber));
      number.addEventListener('change', () => apply(number.valueAsNumber));
      number.addEventListener('keydown', event => {
        if (event.key !== 'Enter') return;
        event.preventDefault();
        event.stopPropagation();
        apply(number.valueAsNumber);
      });
      // Die Kontextleiste wird erst nach onSetup in den Editor-Overlaybereich eingehängt.
      let resizeObserver;
      const frame = requestAnimationFrame(() => {
        const trigger = document.querySelector('[data-mce-name="' + customButton + '"]');
        const dialog = trigger?.closest('.tox-pop__dialog');
        if (!dialog) return;
        dialog.append(controls);
        update();
        const fitToEditor = () => {
          const width = editorContainer.clientWidth + 'px';
          const widthProperty = '--cosmos-message-image-size-width';
          if (dialog.style.getPropertyValue(widthProperty) === width) return;
          dialog.style.setProperty(widthProperty, width);
          // HugeRTE richtet die Leiste mit der vollständigen Eingabe neu aus.
          editor.dispatch('ResizeEditor');
        };
        fitToEditor();
        resizeObserver = new ResizeObserver(fitToEditor);
        resizeObserver.observe(editorContainer);
      });
      editor.on('NodeChange', update);
      return () => {
        cancelAnimationFrame(frame);
        resizeObserver?.disconnect();
        editor.off('NodeChange', update);
        controls.remove();
        if (numericSize === number) numericSize = null;
      };
    }
  });
  buttonNames.push(customButton);
  editor.ui.registry.addContextToolbar('cosmosimagesizes', {
    predicate: isMessageImage,
    position: 'node',
    scope: 'node',
    items: buttonNames.join(' ')
  });
}

function insertAtCursor(field, markdown, htmlForEditor, clipboardId, afterInsert) {
  const state = stateFor(field);
  const clipboard = takeClipboardInsertion(state, clipboardId);
  const editorControl = field.querySelector('.cosmos-rich-editor-control');
  if (editorControl?.dataset.editorMode === 'markdown') {
    const source = field.querySelector('cosmos-markdown-source');
    if (clipboardId == null || clipboard?.source === source) source?.insertText(markdown, clipboardId);
    return;
  }
  clipboard?.source?.forgetClipboardPosition(clipboardId);
  const { editor, bookmark } = state;
  if (!editor) return;
  const originalRange = clipboard?.editor === editor ? clipboard.range : null;
  if (originalRange && editor.getBody().contains(originalRange.commonAncestorContainer)) {
    if (originalRange.toString() !== clipboard.selectedText) originalRange.collapse(true);
    insertClipboardAtRange(editor, originalRange, htmlForEditor(editor), state.clipboardInsertions);
    state.bookmark = editor.selection.getBookmark(2, true);
    return;
  }
  if (clipboardId != null) return;
  editor.focus();
  if (bookmark) editor.selection.moveToBookmark(bookmark);
  editor.insertContent(htmlForEditor(editor));
  afterInsert?.(editor);
  state.bookmark = editor.selection.getBookmark(2, true);
  editor.dispatch('change');
}

function sameSelection(first, second) {
  return first.startContainer === second.startContainer && first.startOffset === second.startOffset
    && first.endContainer === second.endContainer && first.endOffset === second.endOffset;
}

function insertClipboardAtRange(editor, originalRange, html, pendingInsertions) {
  const activeRange = editor.selection.getRng().cloneRange();
  const activeElement = document.activeElement;
  const caretMoved = !sameSelection(activeRange, originalRange);
  const samePosition = [...pendingInsertions.values()].filter(insertion =>
    insertion.editor === editor && insertion.range && sameSelection(insertion.range, originalRange)
  );
  editor.focus();
  editor.selection.setRng(originalRange);
  editor.insertContent(html);
  for (const insertion of samePosition) {
    insertion.range = editor.selection.getRng().cloneRange();
    insertion.selectedText = '';
  }
  if (caretMoved && editor.getBody().contains(activeRange.commonAncestorContainer)) {
    editor.selection.setRng(activeRange);
  }
  if (activeElement !== editor.iframeElement && activeElement !== document.body) {
    activeElement?.focus({ preventScroll: true });
  }
  editor.dispatch('change');
}

function markdownLabel(label) {
  return label.replace(/[\\[\]]/g, '\\$&');
}

function insert(field, src, alternative, clipboardId) {
  if (!imagePath.test(src)) return;
  const transfer = stateFor(field).modeTransfer;
  if (clipboardId != null && transfer) {
    transfer.queuedImages.push([src, alternative, clipboardId]);
    return;
  }
  insertAtCursor(field, '![' + markdownLabel(alternative) + '](' + src + ')',
    editor => editor.dom.createHTML('img', { src, alt: alternative }), clipboardId);
}

function insertLink(field, reference, label) {
  if (!attachmentReference.test(reference)) return;
  insertAtCursor(field, '[' + markdownLabel(label) + '](' + reference + ')', editor => {
    const link = editor.dom.create('a', { href: reference });
    link.textContent = label;
    return link.outerHTML;
  }, undefined, leaveInsertedLink);
}

function leaveInsertedLink(editor) {
  const range = editor.selection.getRng();
  const previousNode = range.endContainer.childNodes[range.endOffset - 1];
  const link = editor.dom.getParent(range.endContainer, 'a[href]')
    ?? (previousNode?.nodeName === 'A' ? previousNode : null);
  if (!link) return;

  const next = link.nextSibling;
  if (next?.nodeType === Node.TEXT_NODE && next.textContent) {
    editor.selection.setCursorLocation(next, 0);
  } else {
    // Ein Textknoten hält den Cursor auch am Absatzende außerhalb des Links.
    const space = editor.getDoc().createTextNode('\u00a0');
    link.after(space);
    editor.selection.setCursorLocation(space, space.length);
  }
  editor.nodeChanged();
}

function connectDisplay(container, attachmentLabel, unavailableLabel) {
  for (const link of container.querySelectorAll('a[data-message-image-link]')) {
    const src = link.getAttribute('href');
    if (!imagePath.test(src ?? '') || link.dataset.messageImageBound) continue;
    link.dataset.messageImageBound = 'true';
    link.addEventListener('click', event => {
      event.preventDefault();
      container.dispatchEvent(new CustomEvent('message-image-open', { detail: { src } }));
    });
  }

  for (const image of container.querySelectorAll('img[src^="/editor-bilder/"]')) {
    const src = image.getAttribute('src');
    if (!imagePath.test(src) || image.dataset.messageImageBound) continue;
    image.dataset.messageImageBound = 'true';
    const onError = () => {
      const replacement = document.createElement('span');
      replacement.className = 'cosmos-message-image-unavailable';
      const description = image.alt.trim();
      replacement.textContent = description && description !== attachmentLabel
        ? unavailableLabel + ' ' + description
        : unavailableLabel;
      image.replaceWith(replacement);
    };
    image.addEventListener('error', onError, { once: true });
    if (image.complete && image.naturalWidth === 0) onError();

    if (!image.closest('.cosmos-formatted-text')) continue;
    image.tabIndex = 0;
    image.setAttribute('role', 'button');
    image.setAttribute('aria-label', image.alt || attachmentLabel);
    const open = event => {
      event.preventDefault();
      container.dispatchEvent(new CustomEvent('message-image-open', { detail: { src } }));
    };
    image.addEventListener('click', open);
    image.addEventListener('keydown', event => {
      if (event.key === 'Enter' || event.key === ' ') open(event);
    });
  }
}

window.CosmosMessageImages = {
  configureEditor, configureImageToolbar, connect, choose, insert, insertLink, connectDisplay, download,
  recordModeTransfer, finishModeTransfer, rememberDraft
};
