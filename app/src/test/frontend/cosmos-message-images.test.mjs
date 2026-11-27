import assert from 'node:assert/strict';
import { test } from 'node:test';
import { connectUploadQueue } from '../../main/frontend/cosmos-message-upload-queue.js';

globalThis.window = {};
globalThis.customElements = { whenDefined: async () => {} };
globalThis.requestAnimationFrame = setImmediate;
globalThis.cancelAnimationFrame = clearImmediate;
globalThis.MutationObserver = class { observe() {} disconnect() {} };

await import('../../main/frontend/cosmos-message-images.js');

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
