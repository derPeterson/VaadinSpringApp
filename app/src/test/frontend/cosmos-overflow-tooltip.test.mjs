import assert from 'node:assert/strict';
import { test } from 'node:test';

test('dialog tooltip labels are keyboard reachable only while the text is clipped', async () => {
  let ready;
  const document = new EventTarget();
  document.fonts = { ready: new Promise(resolve => { ready = resolve; }) };
  globalThis.document = document;
  let observer;
  globalThis.ResizeObserver = class {
    constructor(update) {
      this.update = update;
      this.targets = [];
      observer = this;
    }
    observe(line) { this.targets.push(line); }
    disconnect() { this.targets = []; }
  };
  try {
    await import('../../main/frontend/cosmos-overflow-tooltip.js');
    const label = {
      clientWidth: 100,
      scrollWidth: 100,
      clientHeight: 15,
      scrollHeight: 15,
      removeAttribute(name) {
        assert.equal(name, 'tabindex');
        delete this.tabIndex;
      }
    };
    const dialog = {
      matches: () => true,
      querySelectorAll: () => [label],
      isConnected: true,
      opened: true
    };
    const overlay = Object.assign(new EventTarget(), { getRootNode: () => ({ host: dialog }) });
    document.dispatchEvent(new CustomEvent('vaadin-overlay-open', { detail: { overlay } }));
    assert.deepEqual(observer.targets, [label]);
    assert.equal(label.tabIndex, undefined);

    label.scrollWidth = 180;
    ready();
    await document.fonts.ready;
    assert.equal(label.tabIndex, 0);

    label.scrollWidth = 100;
    observer.update();
    assert.equal(label.tabIndex, undefined);
    label.scrollHeight = 30;
    observer.update();
    assert.equal(label.tabIndex, 0);

    overlay.dispatchEvent(new Event('vaadin-overlay-closed'));
    assert.deepEqual(observer.targets, []);
  } finally {
    delete globalThis.document;
    delete globalThis.ResizeObserver;
  }
});
