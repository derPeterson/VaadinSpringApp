export function updateOverflowTooltipTabStop(text) {
  const isClipped = text.clientWidth > 0 &&
    (text.scrollWidth > text.clientWidth || text.scrollHeight > text.clientHeight);
  if (isClipped) {
    text.tabIndex = 0;
  } else {
    text.removeAttribute('tabindex');
  }
}

document.addEventListener('vaadin-overlay-open', event => {
  const overlay = event.detail?.overlay;
  const dialog = overlay?.getRootNode().host;
  if (!dialog?.matches('vaadin-confirm-dialog, vaadin-dialog')) return;

  const lines = dialog.querySelectorAll('.cosmos-overflow-tooltip');
  if (!lines.length) return;

  const update = () => lines.forEach(line => updateOverflowTooltipTabStop(line));
  const resizeObserver = new ResizeObserver(() => {
    if (dialog.isConnected) {
      update();
    } else {
      resizeObserver.disconnect();
    }
  });
  update();
  lines.forEach(line => resizeObserver.observe(line));
  void document.fonts.ready.then(() => {
    if (dialog.isConnected && dialog.opened) update();
  });
  overlay.addEventListener('vaadin-overlay-closed', () => resizeObserver.disconnect(), { once: true });
});
