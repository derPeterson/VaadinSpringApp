import { ensureSyntaxTree, syntaxTree } from '@codemirror/language';

const inlineMarkers = { bold: '**', italic: '*', strikethrough: '~~', monospace: '`' };
const formatMarks = new Map([
  ['Emphasis', 'EmphasisMark'],
  ['StrongEmphasis', 'EmphasisMark'],
  ['Strikethrough', 'StrikethroughMark'],
  ['InlineCode', 'CodeMark']
]);
const blockPrefix = /^( {0,3})(?:#{1,6}(?:[ \t]+|$)|[-+*][ \t]+|\d{1,9}[.)][ \t]+|>[ \t]?)/;

function parsedSource(state) {
  return ensureSyntaxTree(state, state.doc.length, 25) ?? syntaxTree(state);
}

function isInsideLiteralBlock(tree, position) {
  for (let node = tree.resolveInner(position, 1); node; node = node.parent) {
    if (['FencedCode', 'CodeBlock', 'HTMLBlock', 'Table'].includes(node.name)) return true;
  }
  return false;
}

function replacement(from, to, insert, anchor, head = anchor) {
  return { changes: { from, to, insert }, selection: { anchor, head } };
}

function inlineFormat(state, format) {
  const { from, to } = state.selection.main;
  const selected = state.sliceDoc(from, to);
  let marker = inlineMarkers[format];
  if (format === 'monospace') {
    marker = '`'.repeat(1 + Math.max(0, ...(selected.match(/`+/g) ?? []).map(run => run.length)));
  }
  if (!selected) return replacement(from, to, marker.repeat(2), from + marker.length);
  if (!selected.trim()) return null;

  // Leerraum am Absatzrand liegt außerhalb der Inline-Markierung.
  const leading = selected.match(/^\s*/)[0].length;
  const trailing = selected.length - selected.trimEnd().length;
  const contentFrom = from + leading;
  const contentTo = to - trailing;
  const content = state.sliceDoc(contentFrom, contentTo);
  if (format !== 'monospace' && /\n[ \t]*\n/.test(content)) return null;
  const needsPadding = format === 'monospace' && /^`|`$/.test(content);
  const open = marker + (needsPadding ? ' ' : '');
  const close = (needsPadding ? ' ' : '') + marker;
  return replacement(
    contentFrom, contentTo, open + content + close, contentFrom + open.length, contentFrom + open.length + content.length
  );
}

function prefixLines(state, format) {
  const { from, to } = state.selection.main;
  const firstLine = state.doc.lineAt(from);
  const lastLine = state.doc.lineAt(to > from ? to - 1 : to);
  const tree = parsedSource(state);
  const changes = [];
  let number = 0;
  for (let lineNumber = firstLine.number; lineNumber <= lastLine.number; lineNumber += 1) {
    const line = state.doc.line(lineNumber);
    if (isInsideLiteralBlock(tree, line.from)) continue;
    if (!line.text.trim() && firstLine.number !== lastLine.number) continue;
    const previous = line.text.match(blockPrefix);
    const indent = previous?.[1].length ?? 0;
    let prefix = '';
    if (format === 'bullet') prefix = '- ';
    else if (format === 'numbered') prefix = `${++number}. `;
    else if (format === 'quote') prefix = '> ';
    else if (typeof format === 'number') prefix = '#'.repeat(format) + ' ';
    if (!previous && !prefix) continue;
    changes.push({ from: line.from + indent, to: line.from + (previous?.[0].length ?? 0), insert: prefix });
  }
  if (!changes.length) return null;
  const edits = state.changes(changes);
  return {
    changes: edits,
    selection: {
      anchor: edits.mapPos(state.selection.main.anchor, 1),
      head: edits.mapPos(state.selection.main.head, 1)
    }
  };
}

function insertBlock(state, block, cursorOffset, replaceSelection = true) {
  const { from, to } = state.selection.main;
  const end = replaceSelection ? to : from;
  const before = state.sliceDoc(0, from);
  const after = state.sliceDoc(end);
  const leading = before.trim() && !/\n[ \t]*\n$/.test(before) ? (before.endsWith('\n') ? '\n' : '\n\n') : '';
  const trailing = after.trim() && !/^\n[ \t]*\n/.test(after) ? (after.startsWith('\n') ? '\n' : '\n\n') : '';
  return replacement(from, end, leading + block + trailing, from + leading.length + cursorOffset);
}

function insertCodeBlock(state) {
  const { from, to } = state.selection.main;
  const content = state.sliceDoc(from, to);
  const longestRun = Math.max(2, ...(content.match(/`+/g) ?? []).map(run => run.length));
  const fence = '`'.repeat(longestRun + 1);
  return insertBlock(state, `${fence}\n${content}\n${fence}`, fence.length + 1);
}

function insertLink(state) {
  const { from, to } = state.selection.main;
  const label = state.sliceDoc(from, to).replace(/[\\[\]]/g, '\\$&').replace(/\n/g, ' ');
  const insert = `[${label}]()`;
  return replacement(from, to, insert, from + (label ? label.length + 3 : 1));
}

function clearFormatting(state) {
  const { from, to } = state.selection.main;
  if (from === to) return null;
  const changes = [];
  parsedSource(state).iterate({
    enter({ name, node }) {
      const markName = formatMarks.get(name);
      if (!markName || node.to <= from || node.from >= to) return;
      const marks = node.getChildren(markName);
      if (marks.length !== 2 || from > marks[0].to || to < marks[1].from) return;
      changes.push(...marks.map(mark => ({ from: mark.from, to: mark.to })));
    }
  });
  if (!changes.length) return null;
  const edits = state.changes(changes);
  return { changes: edits, selection: { anchor: edits.mapPos(from), head: edits.mapPos(to) } };
}

export function markdownTableAtSelection(state) {
  const { from } = state.selection.main;
  const tree = parsedSource(state);
  for (const side of [-1, 1]) {
    for (let node = tree.resolveInner(from, side); node; node = node.parent) {
      if (node.name === 'Table' && node.parent?.name === 'Document') return node;
    }
  }
  return null;
}

function tableCells(state, row) {
  const cells = [];
  let from = row.from;
  const delimiters = row.getChildren('TableDelimiter');
  for (const delimiter of delimiters) {
    cells.push({ from, value: state.sliceDoc(from, delimiter.from).trim() });
    from = delimiter.to;
  }
  cells.push({ from, value: state.sliceDoc(from, row.to).trim() });
  // Äußere Pipes sind optional. Innere leere Abschnitte sind echte Zellen.
  if (delimiters.length && !cells[0].value) cells.shift();
  if (delimiters.length && !cells.at(-1)?.value) cells.pop();
  return cells;
}

export function selectedTableCells(state, axis) {
  const selected = readTable(state);
  if (!selected) return null;
  const { header, separators, rows, rowIndex, columnIndex } = selected;
  return axis === 'row'
    ? (rowIndex < 0 ? header : rows[rowIndex])
    : [header[columnIndex], separators[columnIndex], ...rows.map(row => row[columnIndex])];
}

function readTable(state) {
  const table = markdownTableAtSelection(state);
  if (!table) return null;

  const headerNode = table.getChild('TableHeader');
  const separatorNode = table.getChild('TableDelimiter');
  const body = table.getChildren('TableRow');
  if (!headerNode || !separatorNode) return null;
  const header = tableCells(state, headerNode).map(cell => cell.value);
  // Der Parser kennt maskierte Pipes innerhalb von Zellen. Nur die Trennzeile enthält reine Trenner.
  const separators = state.sliceDoc(separatorNode.from, separatorNode.to).split('|')
    .map(part => part.trim()).filter(Boolean);
  if (!header.length || separators.length !== header.length) return null;
  const rows = body.map(row => tableCells(state, row).map(cell => cell.value));
  if (rows.some(row => row.length > header.length)) return null;
  for (const row of rows) {
    while (row.length < header.length) row.push('');
  }

  const caret = state.selection.main.from;
  const rowIndex = body.findIndex(row => caret >= row.from && caret <= row.to);
  const caretRow = rowIndex < 0 && caret > headerNode.to ? headerNode.from : caret;
  const currentCells = tableCells(state, body[rowIndex] ?? headerNode);
  const columnIndex = Math.max(0, currentCells.findLastIndex(cell => cell.from <= caretRow));
  return { table, header, separators, rows, rowIndex, columnIndex };
}

export function canEditMarkdownTable(state, action, clipboard) {
  const selected = readTable(state);
  if (!selected) return false;
  const { header, rows, rowIndex } = selected;
  if (['deleteRow', 'cutRow', 'rowBefore', 'pasteRowBefore'].includes(action) && rowIndex < 0) return false;
  if (['deleteColumn', 'cutColumn'].includes(action) && header.length < 2) return false;
  if (action.startsWith('pasteRow')) return clipboard?.row?.length === header.length;
  if (action.startsWith('pasteColumn')) return clipboard?.column?.length === rows.length + 2;
  return true;
}

export function editMarkdownTable(state, action, clipboard) {
  const table = markdownTableAtSelection(state);
  if (!table) return null;
  if (action === 'deleteTable') return replacement(table.from, table.to, '', table.from);
  const data = readTable(state);
  if (!data) return null;
  const { header, separators, rows, rowIndex, columnIndex } = data;
  let targetRow = rowIndex + 1;
  let targetColumn = columnIndex;
  if (action === 'deleteRow') {
    rows.splice(rowIndex, 1);
    targetRow = Math.min(targetRow, rows.length);
  } else if (action === 'rowBefore' || action === 'rowAfter' || action.startsWith('pasteRow')) {
    const insertionRow = rowIndex + (action.endsWith('After') ? 1 : 0);
    const cells = action.startsWith('pasteRow') ? clipboard.row : Array(header.length).fill('');
    rows.splice(insertionRow, 0, cells);
    targetRow = insertionRow + 1;
  } else if (action === 'deleteColumn') {
    for (const row of [header, separators, ...rows]) row.splice(columnIndex, 1);
    targetColumn = Math.min(targetColumn, header.length - 1);
  } else {
    const insertionColumn = columnIndex + (action.endsWith('After') ? 1 : 0);
    const cells = action.startsWith('pasteColumn') ? clipboard.column : ['', '---', ...rows.map(() => '')];
    [header, separators, ...rows].forEach((row, index) => row.splice(insertionColumn, 0, cells[index]));
    targetColumn = insertionColumn;
  }

  const sourceRows = [header, separators, ...rows];
  const formattedRows = sourceRows.map(row => `| ${row.join(' | ')} |`);
  const targetIndex = targetRow === 0 ? 0 : targetRow + 1;
  const beforeRow = formattedRows.slice(0, targetIndex).reduce((length, line) => length + line.length + 1, 0);
  const beforeCell = sourceRows[targetIndex].slice(0, targetColumn)
    .reduce((length, cell) => length + cell.length + 3, 2);
  return replacement(table.from, table.to, formattedRows.join('\n'), table.from + beforeRow + beforeCell);
}

export function markdownToolEdit(state, tool, option) {
  if (Object.hasOwn(inlineMarkers, tool)) return inlineFormat(state, tool);
  switch (tool) {
    case 'blocks': return prefixLines(state, option);
    case 'bullet':
    case 'numbered':
    case 'quote': return prefixLines(state, tool);
    case 'link': return insertLink(state);
    case 'codeblock': return insertCodeBlock(state);
    case 'table': return insertBlock(state, '|  |  |\n| --- | --- |\n|  |  |', 2, false);
    case 'clear': return clearFormatting(state);
    default: return null;
  }
}
