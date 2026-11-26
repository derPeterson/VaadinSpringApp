import assert from 'node:assert/strict';
import { test } from 'node:test';
import { connectUploadQueue } from '../../main/frontend/cosmos-message-upload-queue.js';

globalThis.window = {};
globalThis.customElements = { whenDefined: async () => {} };
globalThis.requestAnimationFrame = setImmediate;
globalThis.cancelAnimationFrame = clearImmediate;
globalThis.MutationObserver = class { observe() {} disconnect() {} };

await import('../../main/frontend/cosmos-message-images.js');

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
