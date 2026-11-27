const bytesPerKilobyte = 1024;
const bytesPerMegabyte = bytesPerKilobyte * bytesPerKilobyte;

function formatSize(bytes, numberFormat) {
  if (bytes >= bytesPerMegabyte) return `${numberFormat.format(bytes / bytesPerMegabyte)} MB`;
  if (bytes >= bytesPerKilobyte) return `${numberFormat.format(bytes / bytesPerKilobyte)} kB`;
  return `${numberFormat.format(bytes)} B`;
}

export function connectUploadQueue(manager, queue) {
  const count = queue.querySelector('.cosmos-message-upload-queue-count');
  let frame;

  function refreshQueue() {
    frame = undefined;
    if (!queue.isConnected) {
      return;
    }
    const pending = manager.files.filter(file => !file.complete);
    const hasPending = pending.length > 0;
    if (queue.hasAttribute('data-files') !== hasPending) {
      queue.opened = hasPending;
      queue.toggleAttribute('data-files', hasPending);
    }
    count.textContent = `(${pending.length})`;

    const numberFormat = new Intl.NumberFormat(queue.lang, { maximumFractionDigits: 1 });
    for (const row of queue.querySelectorAll('vaadin-upload-file')) {
      const file = row.file;
      if (!file || file.complete) continue;
      row.toggleAttribute('data-image', /\.(png|jpe?g)$/i.test(file.name));
      row.toggleAttribute('data-queued', file.held);
      row.dataset.progressLabel = file.held ? queue.dataset.queued : `${file.progress ?? 0} %`;
      const status = file.held ? queue.dataset.queueStatus : queue.dataset.uploading;
      const size = formatSize(file.size, numberFormat);
      row.status = file.error ? size : `${size} · ${status}`;
    }
  }

  function scheduleRefresh() {
    if (frame !== undefined) {
      return;
    }
    // Die native Dateiliste aktualisiert ihre Zeilen beim selben Manager-Ereignis.
    frame = requestAnimationFrame(refreshQueue);
  }

  function openOnTransfer() {
    // Auch ein Transfer zwischen zwei Frames muss beim Abschluss wieder einklappen.
    queue.toggleAttribute('data-files', true);
    queue.opened = true;
    scheduleRefresh();
  }

  manager.addEventListener('upload-start', openOnTransfer);
  manager.addEventListener('files-changed', scheduleRefresh);
  const labels = new MutationObserver(scheduleRefresh);
  labels.observe(queue, { attributes: true, attributeFilter: ['lang', 'data-queued', 'data-queue-status', 'data-uploading'] });
  scheduleRefresh();
  return () => {
    manager.removeEventListener('upload-start', openOnTransfer);
    manager.removeEventListener('files-changed', scheduleRefresh);
    labels.disconnect();
    if (frame !== undefined) cancelAnimationFrame(frame);
  };
}
