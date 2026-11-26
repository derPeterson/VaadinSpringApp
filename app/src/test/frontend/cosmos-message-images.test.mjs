import assert from 'node:assert/strict';
import { test } from 'node:test';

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
