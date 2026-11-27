const compactButtonSelector = [
  'vaadin-button.cosmos-overlay-close',
  'vaadin-button.cosmos-icon-button',
  'vaadin-button.admin-user-pagination-arrow',
  '.cosmos-message-attachment-actions > vaadin-button:not(.cosmos-message-attachment-insert)',
  '.cosmos-message-read-attachments .cosmos-message-attachment-row > vaadin-button',
].join(', ');

document.addEventListener('pointerdown', event => {
  if (event.button !== 0) return;

  const button = event.composedPath().find(target =>
    target instanceof HTMLElement && target.matches(compactButtonSelector));

  // Ein Klick auf den bereits fokussierten Button löst keinen neuen Fokuswechsel aus.
  if (!button?.matches(':focus-within') || button.hasAttribute('data-cosmos-pointer-focus')) return;

  button.setAttribute('data-cosmos-pointer-focus', '');
  const listeners = new AbortController();
  const restoreFocusStyle = () => {
    button.removeAttribute('data-cosmos-pointer-focus');
    listeners.abort();
  };
  const options = { signal: listeners.signal };
  button.addEventListener('focus', restoreFocusStyle, options);
  button.addEventListener('blur', restoreFocusStyle, options);
  button.addEventListener('keydown', restoreFocusStyle, { ...options, capture: true });
}, { capture: true });
