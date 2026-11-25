export function markTextPositions(text, positions) {
  for (const { offset, marker } of positions.sort((left, right) => right.offset - left.offset)) {
    text = text.slice(0, offset) + marker + text.slice(offset);
  }
  return text;
}

function readMarkers(text, markers) {
  const matches = [];
  for (const marker of markers) {
    const index = text.indexOf(marker);
    if (index >= 0) matches.push({ index, marker });
  }
  matches.sort((left, right) => left.index - right.index);

  let clean = '';
  let cursor = 0;
  const offsets = new Map();
  for (const { index, marker } of matches) {
    clean += text.slice(cursor, index);
    offsets.set(marker, clean.length);
    cursor = index + marker.length;
  }
  return { clean: clean + text.slice(cursor), offsets };
}

export function markdownPositions(marked, markdown, markers) {
  const { clean, offsets } = readMarkers(marked, markers);
  if (clean === markdown) return offsets;

  // Eine Markierung innerhalb der Markdown-Syntax kann das Konvertierungsergebnis verändern.
  // Nur zusätzlich erhaltene Leerzeichen am Zeilenende dürfen dabei verschwinden.
  const markedLines = clean.split('\n');
  const lines = markdown.split('\n');
  if (markedLines.length !== lines.length
      || markedLines.some((line, index) => line.trimEnd() !== lines[index].trimEnd())) return new Map();

  const sorted = [...offsets.entries()].sort((left, right) => left[1] - right[1]);
  let line = 0;
  let beforeMarkedLine = 0;
  let beforeLine = 0;
  for (const [marker, offset] of sorted) {
    while (offset > beforeMarkedLine + markedLines[line].length) {
      beforeMarkedLine += markedLines[line].length + 1;
      beforeLine += lines[line].length + 1;
      line++;
    }
    offsets.set(marker, beforeLine + Math.min(offset - beforeMarkedLine, lines[line].length));
  }
  return offsets;
}

function correspondingNode(root, clone, node, children) {
  const path = [];
  while (node !== root) {
    path.push(Array.from(children(node.parentNode)).indexOf(node));
    node = node.parentNode;
  }
  for (const index of path.reverse()) {
    clone = clone && children(clone)[index];
  }
  return clone;
}

export function markFormattedPositions(editor, positions) {
  const body = editor.getBody();
  const copy = body.cloneNode(true);
  const insertions = positions.map(({ node, offset, marker }) => {
    const copyNode = correspondingNode(body, copy, node, parent => parent.childNodes);
    const range = copy.ownerDocument.createRange();
    range.setStart(copyNode, offset);
    range.collapse(true);
    return { range, marker };
  });
  for (const { range, marker } of insertions) {
    range.insertNode(copy.ownerDocument.createTextNode(marker));
  }
  return editor.serializer.serialize(copy, { getInner: true });
}

function rangeBoundaryInEditor(body, copy, node, offset) {
  const copyParent = node.parentNode;
  const parent = correspondingNode(copy, body, copyParent, element => element.children);
  if (!parent || (copyParent !== copy && parent.nodeName !== copyParent.nodeName)
      || parent.textContent !== copyParent.textContent) return;

  if (!node.data.length) {
    // Ein leerer Textknoten markiert eine Grenze, etwa direkt vor oder nach einem Bild.
    const siblings = Array.from(copyParent.childNodes).slice(0, Array.from(copyParent.childNodes).indexOf(node));
    const childrenBefore = siblings.filter(child => child.nodeType === Node.ELEMENT_NODE).length;
    const adjacent = parent.children[childrenBefore];
    const index = adjacent ? Array.from(parent.childNodes).indexOf(adjacent) : parent.childNodes.length;
    return { node: parent, offset: index };
  }

  const prefix = copy.ownerDocument.createRange();
  prefix.setStart(copyParent, 0);
  prefix.setEnd(node, offset);
  let remaining = prefix.toString().length;
  const walker = body.ownerDocument.createTreeWalker(parent, NodeFilter.SHOW_TEXT);
  while (walker.nextNode()) {
    const text = walker.currentNode;
    if (remaining < text.length || (remaining === text.length && offset !== 0)) {
      return { node: text, offset: remaining };
    }
    remaining -= text.length;
  }
  if (remaining === 0) return { node: parent, offset: parent.childNodes.length };
}

export function formattedPositions(editor, markedHtml, markers) {
  const body = editor.getBody();
  const template = body.ownerDocument.createElement('template');
  template.innerHTML = markedHtml;
  const copy = template.content;
  const walker = body.ownerDocument.createTreeWalker(copy, NodeFilter.SHOW_TEXT);
  const markedBoundaries = new Map();
  while (walker.nextNode()) {
    const node = walker.currentNode;
    const { clean, offsets } = readMarkers(node.data, markers);
    node.data = clean;
    for (const [marker, offset] of offsets) markedBoundaries.set(marker, { node, offset });
  }
  const positions = new Map();
  for (const [marker, { node, offset }] of markedBoundaries) {
    const boundary = rangeBoundaryInEditor(body, copy, node, offset);
    if (boundary) positions.set(marker, boundary);
  }
  return positions;
}
