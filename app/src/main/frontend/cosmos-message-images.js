// Nur kanonische interne Bildpfade werden von HugeRTE als Bild geladen.
const imagePath = /^\/editor-bilder\/[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/;
const fields = new WeakMap();
const inlineUploads = new WeakSet();

function stateFor(field) {
  if (!fields.has(field)) fields.set(field, {});
  return fields.get(field);
}

function pasteImage(field, event) {
  const state = stateFor(field);
  const file = Array.from(event.clipboardData?.files ?? []).find(
    candidate => ['image/png', 'image/jpeg'].includes(candidate.type)
  );
  if (!file || !state.upload || state.upload.disabled) return;
  event.preventDefault();
  event.stopImmediatePropagation();
  if (state.editor?.hasFocus()) state.bookmark = state.editor.selection.getBookmark(2, true);
  const filename = file.type === 'image/png' ? 'clipboard.png' : 'clipboard.jpg';
  const uploadFile = file.name ? file : new File([file], filename, { type: file.type });
  inlineUploads.add(uploadFile);
  state.upload.uploadFiles(uploadFile);
}

function connect(field, upload) {
  const state = stateFor(field);
  if (state.upload === upload) return;
  state.upload = upload;
  // Die Upload-Reihenfolge bestimmt auch bei gleichnamigen Dateien die Listenreihenfolge.
  upload.maxConcurrentUploads = 1;
  if (!state.uploadConnected) {
    field.addEventListener('paste', event => pasteImage(field, event), true);
    state.uploadConnected = true;
  }
  upload.addEventListener('upload-request', event => {
    if (inlineUploads.has(event.detail.file)) {
      event.detail.xhr.setRequestHeader('X-Message-Image-Inline', 'true');
    }
  });
}

function choose(field) {
  const { upload } = stateFor(field);
  if (upload && !upload.disabled) {
    upload.querySelector('.cosmos-message-image-choose')?.click();
  }
}

async function download(src, filename) {
  if (!imagePath.test(src)) return false;
  try {
    const response = await fetch(src + '?download=true', {
      credentials: 'same-origin',
      cache: 'no-store'
    });
    const contentType = response.headers.get('content-type');
    if (!response.ok || !['image/png', 'image/jpeg'].includes(contentType)) return false;
    const url = URL.createObjectURL(await response.blob());
    const link = document.createElement('a');
    link.href = url;
    link.download = filename || (contentType === 'image/png' ? 'image.png' : 'image.jpg');
    document.body.append(link);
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
  editor.on('PastePreProcess', removeForeignPastedImages);
}

function insert(field, src, alternative) {
  if (!imagePath.test(src)) return;
  const editorControl = field.querySelector('.cosmos-rich-editor-control');
  if (editorControl?.dataset.editorMode === 'markdown') {
    const source = field.querySelector('cosmos-markdown-source');
    const escaped = alternative.replace(/[\\[\]]/g, '\\$&');
    source?.insertText('![' + escaped + '](' + src + ')');
    return;
  }
  const { editor, bookmark } = stateFor(field);
  if (!editor) return;
  editor.focus();
  if (bookmark) editor.selection.moveToBookmark(bookmark);
  editor.insertContent(editor.dom.createHTML('img', { src, alt: alternative }));
  editor.dispatch('change');
}

function connectDisplay(container, attachmentLabel, unavailableLabel) {
  for (const image of container.querySelectorAll('img[src^="/editor-bilder/"]')) {
    const src = image.getAttribute('src');
    if (!imagePath.test(src) || image.dataset.messageImageBound) continue;
    image.dataset.messageImageBound = 'true';
    const onError = () => {
      const replacement = document.createElement('span');
      replacement.className = 'cosmos-message-image-unavailable';
      replacement.textContent = unavailableLabel;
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

window.CosmosMessageImages = { configureEditor, connect, choose, insert, connectDisplay, download };
