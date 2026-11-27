import assert from 'node:assert/strict';
import { test } from 'node:test';
import { connectUploadQueue } from '../../main/frontend/cosmos-message-upload-queue.js';

globalThis.window = {};
globalThis.customElements = { whenDefined: async () => {} };
globalThis.requestAnimationFrame = setImmediate;
globalThis.cancelAnimationFrame = clearImmediate;
globalThis.MutationObserver = class { observe() {} disconnect() {} };

await import('../../main/frontend/cosmos-message-images.js');

function domElement(nodeName, attributes = {}) {
  const styles = new Map();
  const element = Object.assign(new EventTarget(), {
    nodeName,
    dataset: {},
    children: [],
    style: {
      getPropertyValue: name => styles.get(name),
      setProperty: (name, value) => styles.set(name, value)
    },
    getAttribute: name => attributes[name] ?? null,
    setAttribute: (name, value) => { attributes[name] = value; },
    removeAttribute(name) {
      delete attributes[name];
      if (name === 'data-size') delete this.dataset.size;
    },
    append(...children) { this.children.push(...children); },
    remove() { this.removed = true; }
  });
  return Object.defineProperty(element, 'valueAsNumber', {
    get: () => element.value ? Number(element.value) : NaN
  });
}

test('the image-size controls apply exact presets and bounded custom values', async ({ mock }) => {
  const path = '/editor-bilder/22222222-2222-4222-8222-222222222222';
  const image = domElement('IMG', { src: path });
  const buttons = new Map();
  const shell = domElement('DIV');
  const trigger = { closest: () => shell };
  const listeners = new Map();
  const observed = [];
  globalThis.ResizeObserver = class {
    observe(element) { observed.push(element); }
    disconnect() { observed.push(null); }
  };
  const container = {
    clientWidth: 320,
    ownerDocument: {
      querySelector: () => trigger,
      createElement: tag => domElement(tag.toUpperCase())
    }
  };
  const editor = {
    id: 'editor',
    getContainer: () => container,
    selection: { getNode: () => image },
    undoManager: { transact: mock.fn(run => run()) },
    dom: { setStyle: (element, property, value) => element.style.setProperty(property, value) },
    on: (event, handle) => listeners.set(handle, event),
    off: (_, handle) => listeners.delete(handle),
    dispatch: mock.fn(),
    nodeChanged: () => {
      for (const [handle, event] of listeners) {
        if (event === 'NodeChange') handle();
      }
    },
    ui: { registry: { addToggleButton: (name, button) => buttons.set(name, button), addContextToolbar() {} } }
  };
  const texts = { imageSizeValue: 'Custom size', imageSizeLabel: 'Image size' };
  try {
    window.CosmosMessageImages.configureImageToolbar(editor, texts);
    const large = buttons.get('cosmosimagesizelarge');
    const custom = buttons.get('cosmosimagesizecustom');
    const largeApi = { setActive: mock.fn() };
    const customApi = { setActive: mock.fn() };
    const disposeLarge = large.onSetup(largeApi);
    const disposeCustom = custom.onSetup(customApi);
    await new Promise(setImmediate);

    const [controls] = shell.children;
    const [valueRow, range] = controls.children;
    const [label, percentage] = valueRow.children;
    const [number] = percentage.children;
    assert.equal(label.htmlFor, number.id);
    assert.equal(number.getAttribute('aria-label'), 'Custom size');
    assert.equal(number.value, '100.0');
    assert.equal(largeApi.setActive.mock.calls.at(-1).arguments[0], true);
    assert.equal(shell.style.getPropertyValue('--cosmos-message-image-size-width'), '320px');

    range.value = '37.4';
    range.dispatchEvent(new Event('input'));
    assert.equal(number.value, '37.4');
    assert.equal(image.dataset.size, undefined);
    range.dispatchEvent(new Event('change'));
    assert.equal(image.dataset.size, '37.4');
    assert.equal(image.style.getPropertyValue('max-width'), '37.4%');
    assert.equal(customApi.setActive.mock.calls.at(-1).arguments[0], true);

    number.value = '100.1';
    number.dispatchEvent(new Event('change'));
    assert.equal(number.value, '37.4');
    assert.equal(editor.undoManager.transact.mock.callCount(), 1);

    number.value = '50';
    const enter = Object.assign(new Event('keydown', { cancelable: true }), { key: 'Enter' });
    number.dispatchEvent(enter);
    assert.equal(enter.defaultPrevented, true);
    assert.equal(image.dataset.size, 'medium');
    assert.equal(image.style.getPropertyValue('max-width'), '');
    assert.equal(customApi.setActive.mock.calls.at(-1).arguments[0], false);

    large.onAction();
    assert.equal(image.dataset.size, undefined);
    assert.equal(number.value, '100.0');
    disposeCustom();
    disposeLarge();
    assert.deepEqual(observed, [container, null]);
    assert.equal(controls.removed, true);
    assert.equal(listeners.size, 0);
  } finally {
    delete globalThis.ResizeObserver;
  }
});

test('rendered images retain keyboard access and show their alternative when missing', () => {
  const path = '/editor-bilder/22222222-2222-4222-8222-222222222222';
  const image = Object.assign(domElement('IMG', { src: path }), {
    alt: 'Receipt',
    closest: () => true,
    replaceWith(replacement) { this.replacement = replacement; }
  });
  const link = domElement('A', { href: path });
  const foreignLink = domElement('A', { href: 'https://example.test/image.jpg' });
  const display = Object.assign(new EventTarget(), {
    querySelectorAll: selector => selector.startsWith('a') ? [link, foreignLink] : [image]
  });
  const opened = [];
  display.addEventListener('message-image-open', event => opened.push(event.detail.src));
  globalThis.document = { createElement: tag => domElement(tag.toUpperCase()) };
  try {
    window.CosmosMessageImages.connectDisplay(display, 'Image', 'Attachment unavailable.');
    window.CosmosMessageImages.connectDisplay(display, 'Image', 'Attachment unavailable.');
    assert.equal(image.getAttribute('role'), 'button');
    assert.equal(image.getAttribute('aria-label'), 'Receipt');
    assert.equal(image.tabIndex, 0);
    foreignLink.dispatchEvent(new Event('click'));
    image.dispatchEvent(Object.assign(new Event('keydown'), { key: 'Tab' }));
    assert.deepEqual(opened, []);
    link.dispatchEvent(new Event('click'));
    image.dispatchEvent(Object.assign(new Event('keydown'), { key: 'Enter' }));
    assert.deepEqual(opened, [path, path]);
    image.dispatchEvent(new Event('error'));
    assert.equal(image.replacement.textContent, 'Attachment unavailable. Receipt');
  } finally {
    delete globalThis.document;
  }
});

test('internal file downloads require an attachment response and release their temporary object URL', async ({ mock }) => {
  const downloadPath = '/editor-anhaenge/22222222-2222-4222-8222-222222222222';
  const click = mock.fn();
  const anchor = Object.assign(domElement('A'), { click });
  const host = domElement('DIV');
  globalThis.document = { createElement: () => anchor };
  const fetchFile = mock.method(globalThis, 'fetch');
  mock.method(URL, 'createObjectURL', () => 'blob:local-test');
  const revoke = mock.method(URL, 'revokeObjectURL', () => {});
  mock.timers.enable({ apis: ['setTimeout'] });
  const { download } = window.CosmosMessageImages;
  try {
    assert.equal(await download('https://example.test/editor-anhaenge/file', '', host), false);
    assert.equal(fetchFile.mock.callCount(), 0);

    fetchFile.mock.mockImplementation(async () => new Response('Log in again', { status: 200 }));
    assert.equal(await download(downloadPath, 'test.png', host), false);
    assert.equal(host.children.length, 0);

    fetchFile.mock.mockImplementation(async () => new Response(new Uint8Array([1, 2]), {
      headers: { 'content-type': 'image/png', 'content-disposition': 'attachment; filename="test.png"' }
    }));
    assert.equal(await download(downloadPath, null, host), true);
    assert.deepEqual(fetchFile.mock.calls.at(-1).arguments, [
      downloadPath, { credentials: 'same-origin', cache: 'no-store' }
    ]);
    assert.equal(anchor.download, 'image.png');
    assert.equal(anchor.href, 'blob:local-test');
    assert.equal(click.mock.callCount(), 1);
    assert.equal(anchor.removed, true);
    mock.timers.tick(1000);
    assert.deepEqual(revoke.mock.calls.at(-1).arguments, ['blob:local-test']);
  } finally {
    delete globalThis.document;
  }
});

test('clipboard upload waits for the current mode transfer and uses the remapped selection', async ({ mock }) => {
  const path = '/editor-bilder/22222222-2222-4222-8222-222222222222';
  const mode = { dataset: { editorMode: 'markdown' } };
  const source = {
    value: 'next words',
    rememberClipboardPosition: mock.fn(),
    clipboardSelection: () => ({ from: 0, to: 4 }),
    forgetClipboardPosition: mock.fn(),
    insertText: mock.fn()
  };
  const field = Object.assign(new EventTarget(), {
    hasAttribute: () => false,
    querySelector: selector => selector === 'cosmos-markdown-source' ? source : mode
  });
  const manager = Object.assign(new EventTarget(), {
    files: [],
    addFiles: mock.fn()
  });
  const dropZone = Object.assign(new EventTarget(), {
    localName: 'vaadin-upload-drop-zone',
    dataset: { uploadDraft: 'draft-one' },
    manager
  });
  const queue = { isConnected: false, querySelector: () => null };
  const { connect, recordModeTransfer, finishModeTransfer, insert } = window.CosmosMessageImages;
  await connect(field, dropZone, new EventTarget(), queue);
  const pastedImage = new File(['image'], '', { type: 'image/jpeg' });
  const paste = Object.assign(new Event('paste', { cancelable: true }), {
    clipboardData: { files: [new File(['document'], 'notes.txt', { type: 'text/plain' }), pastedImage] }
  });
  field.dispatchEvent(paste);
  assert.equal(paste.defaultPrevented, true);
  assert.deepEqual(source.rememberClipboardPosition.mock.calls[0].arguments, ['0']);
  const [file] = manager.addFiles.mock.calls[0].arguments[0];
  assert.equal(file.name, 'clipboard.jpg');

  const sendHeaders = mock.fn();
  manager.dispatchEvent(new CustomEvent('upload-request', {
    detail: { file, xhr: { setRequestHeader: sendHeaders } }
  }));
  assert.deepEqual(sendHeaders.mock.calls.map(call => call.arguments), [
    ['X-Message-Image-Draft', 'draft-one'],
    ['X-Message-Image-Inline', 'clipboard'],
    ['X-Message-Image-Clipboard-Position', '0']
  ]);

  const tabs = { closest: () => field };
  assert.equal(recordModeTransfer(tabs, 1), null);
  const [previousTransfer] = recordModeTransfer(tabs, 0);
  const [finalTransfer, markedSource, wasMarkdown] = recordModeTransfer(tabs, 1);
  assert.equal(wasMarkdown, true);
  insert(field, path, 'Receipt [front]', '0');
  finishModeTransfer(field, previousTransfer, false);
  assert.equal(source.insertText.mock.callCount(), 0);
  finishModeTransfer(field, finalTransfer, true, markedSource);
  assert.deepEqual(source.forgetClipboardPosition.mock.calls[0].arguments, ['0']);
  assert.deepEqual(source.rememberClipboardPosition.mock.calls[1].arguments, ['0', 0, 4]);
  assert.deepEqual(source.insertText.mock.calls[0].arguments, ['![Receipt \\[front\\]](' + path + ')', '0']);
});

test('inserting a file link puts the formatted-editor cursor outside the link', ({ mock }) => {
  const reference = '#attachment-22222222-2222-4222-8222-222222222222';
  const field = { querySelector: () => null };
  const handlers = new Map();
  const link = { nodeName: 'A', after: mock.fn() };
  const nextText = { nodeType: 3, textContent: 'Next words' };
  const endContainer = { childNodes: [link] };
  const newTextNode = mock.fn(value => ({ textContent: value, length: value.length }));
  const editor = {
    getElement: () => ({ closest: () => field }),
    getDoc: () => ({ createTextNode: newTextNode }),
    on: (name, handler) => handlers.set(name, handler),
    dom: {
      create: (tag, attrs) => ({
        get outerHTML() { return '<' + tag + ' href="' + attrs.href + '">' + this.textContent + '</' + tag + '>'; }
      }),
      getParent: () => null
    },
    selection: {
      getRng: () => ({ endContainer, endOffset: 1 }),
      getBookmark: () => 'at-end',
      moveToBookmark: mock.fn(),
      setCursorLocation: mock.fn()
    },
    focus: mock.fn(),
    nodeChanged: mock.fn(),
    insertContent: mock.fn(),
    dispatch: mock.fn()
  };
  globalThis.Node = { TEXT_NODE: 3 };
  try {
    const { configureEditor, insertLink } = window.CosmosMessageImages;
    configureEditor(editor);
    handlers.get('blur')();
    insertLink(field, '#wrong', 'Ignore');
    assert.equal(editor.insertContent.mock.callCount(), 0);
    insertLink(field, reference, 'Read this');
    assert.deepEqual(editor.selection.moveToBookmark.mock.calls[0].arguments, ['at-end']);
    assert.deepEqual(editor.insertContent.mock.calls[0].arguments, ['<a href="' + reference + '">Read this</a>']);
    const [addedSpace] = link.after.mock.calls[0].arguments;
    assert.equal(addedSpace.textContent, '\u00a0');
    assert.deepEqual(editor.selection.setCursorLocation.mock.calls[0].arguments, [addedSpace, 1]);

    link.nextSibling = nextText;
    insertLink(field, reference, 'Read again');
    assert.deepEqual(editor.selection.setCursorLocation.mock.calls[1].arguments, [nextText, 0]);
    assert.equal(newTextNode.mock.callCount(), 1);
    assert.equal(editor.nodeChanged.mock.callCount(), 2);
  } finally {
    delete globalThis.Node;
  }
});

test('dropping files in the formatted editor places only raster images at the drop position', async ({ mock }) => {
  const handlers = new Map();
  const field = Object.assign(new EventTarget(), {
    hasAttribute: () => false,
    querySelector: () => null
  });
  const dropNode = {};
  const range = { startContainer: dropNode, setStart: mock.fn(), collapse: mock.fn() };
  const editor = {
    getElement: () => ({ closest: () => field }),
    getDoc: () => ({
      caretPositionFromPoint: (x, y) => ({ offsetNode: dropNode, offset: x + y }),
      createRange: () => range
    }),
    getBody: () => ({ contains: node => node === dropNode }),
    selection: { setRng: mock.fn(), getBookmark: () => 'dropped' },
    on: (name, handler) => handlers.set(name, handler)
  };
  const manager = Object.assign(new EventTarget(), { files: [], addFiles: mock.fn() });
  const dropZone = Object.assign(new EventTarget(), {
    localName: 'vaadin-upload-drop-zone',
    dataset: { uploadDraft: 'drop-draft' },
    manager
  });
  const queue = { isConnected: false, querySelector: () => null };
  const { configureEditor, connect } = window.CosmosMessageImages;
  configureEditor(editor);
  await connect(field, dropZone, new EventTarget(), queue);
  const drop = handlers.get('drop');
  const image = new File(['image data'], 'ready.png', { type: 'image/png' });
  const text = new File(['test'], 'test.txt', { type: 'text/plain' });
  const transfer = {
    dataTransfer: { files: [image, text], types: ['Files'] },
    clientX: 5,
    clientY: 10,
    preventDefault: mock.fn(),
    stopImmediatePropagation: mock.fn()
  };
  drop({ dataTransfer: { types: ['text/plain'] } });
  assert.equal(manager.addFiles.mock.callCount(), 0);

  drop(transfer);
  assert.equal(transfer.preventDefault.mock.callCount(), 1);
  assert.deepEqual(range.setStart.mock.calls[0].arguments, [dropNode, 15]);
  assert.deepEqual(editor.selection.setRng.mock.calls[0].arguments, [range]);
  assert.deepEqual(manager.addFiles.mock.calls[0].arguments, [[image]]);

  const header = mock.fn();
  manager.dispatchEvent(new CustomEvent('upload-request', {
    detail: { file: image, xhr: { setRequestHeader: header } }
  }));
  assert.deepEqual(header.mock.calls.map(call => call.arguments), [
    ['X-Message-Image-Draft', 'drop-draft'],
    ['X-Message-Image-Inline', 'drop']
  ]);

  manager.disabled = true;
  drop(transfer);
  assert.equal(transfer.preventDefault.mock.callCount(), 2);
  assert.equal(manager.addFiles.mock.callCount(), 1);
});

test('keeps the original draft available across two reloads before restoration finishes', async ({ mock }) => {
  const storageKey = 'cosmos-attachment-draft:/admin:notification';
  const draftsInTab = new Map([[storageKey, 'retained-draft']]);
  const previousEditor = window.CosmosMessageImages;
  const component = { $server: { resumeDraft: mock.fn() } };
  globalThis.location = { pathname: '/admin' };
  globalThis.sessionStorage = {
    getItem: key => draftsInTab.get(key),
    setItem: (key, value) => draftsInTab.set(key, value)
  };
  mock.method(performance, 'getEntriesByType', () => [{ type: 'reload' }]);

  try {
    previousEditor.rememberDraft(component, 'notification', 'first-reload');
    assert.equal(draftsInTab.get(storageKey), 'retained-draft');

    await import('../../main/frontend/cosmos-message-images.js?new-document');
    const currentEditor = window.CosmosMessageImages;
    currentEditor.rememberDraft(component, 'notification', 'second-reload');
    assert.deepEqual(component.$server.resumeDraft.mock.calls.map(call => call.arguments), [
      ['first-reload', 'retained-draft'],
      ['second-reload', 'retained-draft']
    ]);
    assert.equal(draftsInTab.get(storageKey), 'retained-draft');

    currentEditor.rememberDraft(component, 'notification', 'second-reload');
    assert.equal(draftsInTab.get(storageKey), 'second-reload');
    assert.equal(component.$server.resumeDraft.mock.callCount(), 2);
  } finally {
    window.CosmosMessageImages = previousEditor;
    delete globalThis.location;
    delete globalThis.sessionStorage;
  }
});

test('reports a pasted image at the attachment limit and preserves ordinary paste', async () => {
  let attachmentLimitReached = true;
  const uploadedFiles = [];
  const uploadManager = Object.assign(new EventTarget(), {
    files: [],
    disabled: true,
    addFiles: files => uploadedFiles.push(...files)
  });
  const dropZone = Object.assign(new EventTarget(), { localName: 'vaadin-upload-drop-zone', manager: uploadManager });
  let limitNotifications = 0;
  dropZone.addEventListener('cosmos-upload-limit-reached', () => limitNotifications++);
  const editorField = Object.assign(new EventTarget(), {
    hasAttribute: name => name === 'data-attachment-limit-reached' && attachmentLimitReached,
    querySelector: () => null
  });
  const queue = { isConnected: false, querySelector: () => null };
  await window.CosmosMessageImages.connect(editorField, dropZone, new EventTarget(), queue);

  function paste(files) {
    const event = Object.assign(new Event('paste', { cancelable: true }), { clipboardData: { files } });
    editorField.dispatchEvent(event);
    return event.defaultPrevented;
  }

  const image = new File(['image data'], 'screenshot.png', { type: 'image/png' });
  assert.equal(paste([image]), true);
  assert.equal(paste([]), false);
  assert.equal(limitNotifications, 1);
  assert.deepEqual(uploadedFiles, []);

  attachmentLimitReached = false;
  uploadManager.disabled = false;
  assert.equal(paste([image]), true);
  assert.equal(limitNotifications, 1);
  assert.deepEqual(uploadedFiles, [image]);
});

test('opens for a transfer and closes only once all queued files are resolved', async () => {
  const uploadManager = Object.assign(new EventTarget(), { files: [] });
  const count = { textContent: '' };
  const attributes = new Set();
  const queue = {
    opened: false,
    isConnected: true,
    lang: 'de',
    hasAttribute: name => attributes.has(name),
    toggleAttribute: (name, enabled) => enabled ? attributes.add(name) : attributes.delete(name),
    querySelector: () => count,
    querySelectorAll: () => []
  };
  const disconnectQueue = connectUploadQueue(uploadManager, queue);
  async function refresh() {
    uploadManager.dispatchEvent(new Event('files-changed'));
    await new Promise(setImmediate);
  }

  await refresh();
  assert.equal(queue.opened, false);
  assert.equal(count.textContent, '(0)');
  queue.opened = true;
  await refresh();
  assert.equal(queue.opened, true);

  queue.opened = false;
  const uploadingFile = { complete: false };
  const waitingFile = { complete: false };
  uploadManager.files = [uploadingFile, waitingFile];
  uploadManager.dispatchEvent(new Event('upload-start'));
  await refresh();
  assert.equal(queue.opened, true);
  assert.equal(count.textContent, '(2)');

  uploadingFile.complete = true;
  waitingFile.error = 'Transfer interrupted';
  await refresh();
  assert.equal(queue.opened, true);
  assert.equal(count.textContent, '(1)');

  waitingFile.complete = true;
  await refresh();
  assert.equal(queue.opened, false);
  assert.equal(count.textContent, '(0)');

  const fastFile = { complete: false };
  uploadManager.files = [fastFile];
  uploadManager.dispatchEvent(new Event('upload-start'));
  fastFile.complete = true;
  await refresh();
  assert.equal(queue.opened, false);
  assert.equal(count.textContent, '(0)');
  disconnectQueue();
});

test('reports transport failures hidden in the current draft and keeps their rows retryable', async () => {
  const removedFiles = [];
  const manager = Object.assign(new EventTarget(), {
    files: [],
    removeFile: file => removedFiles.push(file)
  });
  const dropZone = Object.assign(new EventTarget(), {
    localName: 'vaadin-upload-drop-zone',
    manager,
    dataset: { uploadDraft: 'first-draft' }
  });
  const queue = { isConnected: false, opened: false, querySelector: () => null };
  const attachmentDetails = { opened: false };
  const notices = [];
  dropZone.addEventListener('cosmos-hidden-upload-failure', event => notices.push(event.detail));
  await window.CosmosMessageImages.connect(new EventTarget(), dropZone, new EventTarget(), queue, attachmentDetails);

  const file = {};
  const transport = { getResponseHeader: () => null, setRequestHeader() {} };
  manager.dispatchEvent(new CustomEvent('upload-request', { detail: { file, xhr: transport } }));
  manager.dispatchEvent(new CustomEvent('upload-error', { detail: { file, xhr: transport } }));
  assert.deepEqual(notices, ['first-draft']);
  assert.equal(attachmentDetails.opened, false);
  assert.equal(queue.opened, true);

  attachmentDetails.opened = true;
  queue.opened = false;
  manager.dispatchEvent(new CustomEvent('upload-error', { detail: { file, xhr: transport } }));
  assert.deepEqual(notices, ['first-draft']);
  assert.equal(queue.opened, true);

  attachmentDetails.opened = false;
  queue.opened = false;
  dropZone.dataset.uploadDraft = 'second-draft';
  manager.dispatchEvent(new CustomEvent('upload-error', { detail: { file, xhr: transport } }));
  assert.deepEqual(notices, ['first-draft']);
  assert.equal(queue.opened, false);

  const limitFile = {};
  const limited = { ...transport, getResponseHeader: () => 'true' };
  manager.dispatchEvent(new CustomEvent('upload-request', { detail: { file: limitFile, xhr: limited } }));
  manager.dispatchEvent(new CustomEvent('upload-error', { detail: { file: limitFile, xhr: limited } }));
  await new Promise(setImmediate);
  assert.deepEqual(notices, ['first-draft']);
  assert.deepEqual(removedFiles, [limitFile]);
});
