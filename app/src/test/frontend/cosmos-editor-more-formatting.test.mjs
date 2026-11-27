import assert from 'node:assert/strict';
import { test } from 'node:test';
import { keepMoreFormattingInside, moreFormattingLeft } from '../../main/frontend/cosmos-editor-more-formatting.js';

test('the formatting menu aligns inside the editor and restores focus only for pointer opening', ({ mock }) => {
  const effects = [];
  function observer() {
    return class {
      constructor(callback) {
        effects.push(this);
        this.update = callback;
        this.observe = mock.fn();
        this.disconnect = mock.fn();
      }
    };
  }
  globalThis.ResizeObserver = observer();
  globalThis.MutationObserver = observer();
  const css = new Map();
  const toolbar = {
    isConnected: true,
    style: {
      getPropertyValue: name => css.get(name),
      setProperty: (name, value) => css.set(name, value)
    },
    classList: { add: mock.fn() },
    getBoundingClientRect: () => ({ left: 220, width: 160 }),
    contains: () => true
  };
  const trigger = {
    getAttribute: () => 'tools',
    getBoundingClientRect: () => ({ right: 280 }),
    focus: mock.fn(),
    click: mock.fn()
  };
  let opened = false;
  const frameEvents = new Map();
  const frame = {
    getBoundingClientRect: () => ({ left: 90, right: 300 }),
    querySelector: () => opened ? trigger : null,
    addEventListener: (event, listener) => frameEvents.set(event, listener),
    removeEventListener: (event, listener) => {
      assert.equal(frameEvents.get(event), listener);
      frameEvents.delete(event);
    },
    ownerDocument: {
      documentElement: { clientWidth: 290 },
      activeElement: {},
      getElementById: id => id === 'tools' ? { querySelector: () => toolbar } : null
    }
  };
  const writerEvents = new Map();
  const writer = {
    addEventListener: (event, listener, capture) => writerEvents.set(event, { listener, capture }),
    removeEventListener: (event, listener, capture) => {
      assert.deepEqual(writerEvents.get(event), { listener, capture });
      writerEvents.delete(event);
    }
  };
  const pointerInEditor = button => writerEvents.get('pointerdown')?.listener({ button });
  let remove;
  const editor = {
    getContainer: () => frame,
    getDoc: () => writer,
    on: (name, listener) => { if (name === 'remove') remove = listener; }
  };
  try {
    keepMoreFormattingInside(editor);
    const [resize, positions, controls] = effects;
    frameEvents.get('pointerdown')({ type: 'pointerdown', target: { closest: () => trigger } });
    opened = true;
    controls.update();

    assert.equal(css.get('--cosmos-more-formatting-max-width'), '200px');
    assert.equal(css.get('--cosmos-more-formatting-shift'), '-100px');
    assert.deepEqual(trigger.focus.mock.calls[0].arguments, [{ preventScroll: true }]);
    assert.deepEqual(resize.observe.mock.calls.map(call => call.arguments[0]), [frame, toolbar]);
    assert.equal(positions.observe.mock.calls[0].arguments[0], toolbar);

    pointerInEditor(2);
    assert.equal(trigger.click.mock.callCount(), 0);
    pointerInEditor(0);
    assert.equal(trigger.click.mock.callCount(), 1);

    opened = false;
    controls.update();
    pointerInEditor(0);
    assert.equal(trigger.click.mock.callCount(), 1);

    frameEvents.get('keydown')({ type: 'keydown' });
    opened = true;
    controls.update();
    assert.equal(trigger.focus.mock.callCount(), 1);
    remove();
    assert.equal(frameEvents.size, 0);
    pointerInEditor(0);
    assert.equal(trigger.click.mock.callCount(), 1);
    assert.equal(controls.disconnect.mock.callCount(), 1);
  } finally {
    delete globalThis.ResizeObserver;
    delete globalThis.MutationObserver;
  }
});

test('Das Menü endet am rechten Rand des Drei-Punkte-Buttons', () => {
  assert.equal(moreFormattingLeft(120, 700, 688, 296), 392);
});

test('Das Menü bleibt im Editor, wenn links vom Button zu wenig Platz ist', () => {
  assert.equal(moreFormattingLeft(120, 420, 170, 296), 120);
});

test('Der sichtbare Editorrand begrenzt das Menü auch bei einem teilweise verdeckten Button', () => {
  assert.equal(moreFormattingLeft(120, 420, 440, 296), 124);
});
