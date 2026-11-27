const moreFormattingButton =
  ':is([data-mce-name="cosmosmoreformatting"], [data-mce-name="cosmosmarkdownmoreformatting"])';

export function moreFormattingLeft(editorLeft, editorRight, buttonRight, toolbarWidth) {
  return Math.max(editorLeft, Math.min(editorRight, buttonRight) - toolbarWidth);
}

export function keepMoreFormattingInside(editor) {
  const frame = editor.getContainer();
  const ownerDocument = frame.ownerDocument;
  const editorDocument = editor.getDoc();
  let trigger;
  let toolbar;
  let pointerTrigger;

  const rememberOpeningMethod = event => {
    pointerTrigger = event.type === 'pointerdown' ? event.target.closest(moreFormattingButton) : null;
  };

  const closeToolbarBeforeEditing = event => {
    if (event.button !== 0 || !toolbar?.isConnected) return;
    // HugeRTE gibt bei der Schließung den Fokus an den Auslöser zurück. Beim
    // Schreiben muss das geschehen, bevor der Zeiger den Cursor im Text setzt.
    trigger.click();
  };

  const updatePosition = () => {
    if (!toolbar?.isConnected) return;
    const bounds = frame.getBoundingClientRect();
    const left = Math.max(0, Math.ceil(bounds.left));
    const right = Math.min(ownerDocument.documentElement.clientWidth, Math.floor(bounds.right));
    if (right <= left) return;

    const width = `${right - left}px`;
    if (toolbar.style.getPropertyValue('--cosmos-more-formatting-max-width') !== width) {
      toolbar.style.setProperty('--cosmos-more-formatting-max-width', width);
    }
    const toolbarBounds = toolbar.getBoundingClientRect();
    const targetLeft = moreFormattingLeft(left, right, trigger.getBoundingClientRect().right, toolbarBounds.width);
    const previousShift = Number.parseFloat(toolbar.style.getPropertyValue('--cosmos-more-formatting-shift')) || 0;
    const shift = previousShift + targetLeft - toolbarBounds.left;
    if (Math.abs(shift - previousShift) >= 0.5) {
      toolbar.style.setProperty('--cosmos-more-formatting-shift', `${shift}px`);
    }
  };
  const resizeObserver = new ResizeObserver(updatePosition);
  const positionObserver = new MutationObserver(updatePosition);
  const controlsObserver = new MutationObserver(() => {
    const openButton = frame.querySelector(moreFormattingButton + '[aria-controls]');
    const popup = ownerDocument.getElementById(openButton?.getAttribute('aria-controls') ?? '');
    const openToolbar = popup?.querySelector('.tox-toolbar__overflow');
    if (openToolbar === toolbar) return;
    positionObserver.disconnect();
    resizeObserver.disconnect();
    trigger = openButton;
    toolbar = openToolbar;
    if (!toolbar) return;

    if (trigger === pointerTrigger && toolbar.contains(ownerDocument.activeElement)) {
      trigger.focus({ preventScroll: true });
    }
    pointerTrigger = null;
    // HugeRTE setzt die vertikale Position und verknüpft das Menü über aria-controls.
    toolbar.classList.add('cosmos-editor-more-formatting');
    updatePosition();
    resizeObserver.observe(frame);
    resizeObserver.observe(toolbar);
    positionObserver.observe(toolbar, { attributes: true, attributeFilter: ['style'] });
  });
  frame.addEventListener('pointerdown', rememberOpeningMethod, true);
  frame.addEventListener('keydown', rememberOpeningMethod, true);
  editorDocument.addEventListener('pointerdown', closeToolbarBeforeEditing, true);
  controlsObserver.observe(frame, { subtree: true, attributes: true, attributeFilter: ['aria-controls'] });
  editor.on('remove', () => {
    frame.removeEventListener('pointerdown', rememberOpeningMethod, true);
    frame.removeEventListener('keydown', rememberOpeningMethod, true);
    editorDocument.removeEventListener('pointerdown', closeToolbarBeforeEditing, true);
    controlsObserver.disconnect();
    positionObserver.disconnect();
    resizeObserver.disconnect();
  });
}
