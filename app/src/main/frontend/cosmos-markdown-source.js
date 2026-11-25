import { defaultKeymap, history, historyKeymap, redo } from '@codemirror/commands';
import { Compartment, EditorSelection, EditorState } from '@codemirror/state';
import { EditorView, keymap, placeholder } from '@codemirror/view';
import { markdownSourceHighlighting, markdownSourceLanguage } from './cosmos-markdown-language.js';

class CosmosMarkdownSource extends HTMLElement {
  static observedAttributes = ['aria-label', 'placeholder', 'readonly', 'disabled', 'invalid', 'data-error-message'];

  #value = '';
  #view;
  #inputSettings = new Compartment();
  #errorMessage;
  #clipboardPositions = new Map();

  connectedCallback() {
    if (this.#view) return;
    // Im Vaadin-Slot liegt der Editor weiter im Dokument. Dort sitzen Stile und Textauswahl.
    this.#view = new EditorView({ state: this.#state(), parent: this, root: this.getRootNode() });
    this.#errorMessage = this.ownerDocument.createElement('div');
    this.#errorMessage.className = 'cosmos-markdown-error';
    this.#errorMessage.setAttribute('role', 'status');
    this.append(this.#errorMessage);
    this.#updateError();
  }

  disconnectedCallback() {
    this.#view?.destroy();
    this.#view = undefined;
    this.#errorMessage?.remove();
    this.#clipboardPositions.clear();
  }

  attributeChangedCallback() {
    if (!this.#view) return;
    this.#view.dispatch({ effects: this.#inputSettings.reconfigure(this.#settings()) });
    this.#updateError();
  }

  get value() {
    return this.#value;
  }

  set value(value) {
    const source = value ?? '';
    if (source === this.#value) return;
    this.#value = source;
    this.#clipboardPositions.clear();
    if (this.#view) {
      const position = Math.min(this.#view.state.selection.main.head, source.length);
      // Ein vom Server geladener Entwurf bekommt eine eigene Rückgängig-Historie.
      this.#view.setState(this.#state(EditorSelection.single(position)));
    }
  }

  focus() {
    this.#view?.requestMeasure();
    this.#view?.focus();
  }

  rememberClipboardPosition(id, from, to) {
    const view = this.#view;
    if (!view || view.state.readOnly) return;
    const start = from ?? view.state.selection.main.from;
    const end = to ?? view.state.selection.main.to;
    this.#clipboardPositions.set(id, { from: start, to: end, selectedText: view.state.sliceDoc(start, end) });
  }

  clipboardSelection(id) {
    const position = this.#clipboardPositions.get(id);
    if (!position) return;
    const { from, to, selectedText } = position;
    // Wurde die alte Auswahl verändert, daneben einfügen und die neue Eingabe behalten.
    return { from, to: selectedText === this.#view.state.sliceDoc(from, to) ? to : from };
  }

  forgetClipboardPosition(id) {
    this.#clipboardPositions.delete(id);
  }

  insertText(text, clipboardId) {
    const view = this.#view;
    const position = this.clipboardSelection(clipboardId);
    this.#clipboardPositions.delete(clipboardId);
    if (!view || view.state.readOnly) return;
    if (position) {
      const { from, to } = position;
      const active = view.state.selection.main;
      const stillAtPastePosition = view.hasFocus && active.from === from && active.to === to;
      view.dispatch({
        changes: { from, to, insert: text },
        selection: stillAtPastePosition ? EditorSelection.single(from + text.length) : undefined,
        scrollIntoView: stillAtPastePosition,
        userEvent: 'input.attachment'
      });
      return;
    }
    if (clipboardId != null) return;
    view.dispatch(view.state.replaceSelection(text), { scrollIntoView: true });
    this.focus();
  }

  #state(selection) {
    return EditorState.create({
      doc: this.#value,
      selection,
      extensions: [
        markdownSourceLanguage,
        markdownSourceHighlighting,
        EditorView.lineWrapping,
        history(),
        keymap.of([
          { key: 'Mod-Shift-z', run: redo, preventDefault: true },
          ...defaultKeymap,
          ...historyKeymap
        ]),
        this.#inputSettings.of(this.#settings()),
        EditorView.updateListener.of(update => {
          if (!update.docChanged) return;
          this.#updateClipboardPositions(update);
          this.#value = update.state.doc.toString();
          this.dispatchEvent(new CustomEvent('value-changed'));
        })
      ]
    });
  }

  #updateClipboardPositions(update) {
    // Mehrere Bilder an derselben Stelle folgen der Reihenfolge ihrer Uploads.
    const insertingAttachment = update.transactions.some(transaction => transaction.isUserEvent('input.attachment'));
    for (const position of this.#clipboardPositions.values()) {
      const empty = position.from === position.to;
      position.from = update.changes.mapPos(position.from, insertingAttachment ? 1 : -1);
      position.to = empty ? position.from : update.changes.mapPos(position.to, 1);
    }
  }

  #settings() {
    const editable = !this.hasAttribute('readonly') && !this.hasAttribute('disabled');
    const attributes = {
      'aria-label': this.getAttribute('aria-label') ?? '',
      'aria-placeholder': this.getAttribute('placeholder') ?? '',
      'aria-invalid': String(this.hasAttribute('invalid')),
      'aria-readonly': String(!editable),
      spellcheck: 'false'
    };
    return [
      EditorState.readOnly.of(!editable),
      EditorView.editable.of(editable),
      EditorView.contentAttributes.of(attributes),
      placeholder(this.getAttribute('placeholder') ?? '')
    ];
  }

  #updateError() {
    const invalid = this.hasAttribute('invalid');
    this.#errorMessage.hidden = !invalid;
    this.#errorMessage.textContent = invalid ? this.dataset.errorMessage : '';
  }
}

customElements.define('cosmos-markdown-source', CosmosMarkdownSource);
