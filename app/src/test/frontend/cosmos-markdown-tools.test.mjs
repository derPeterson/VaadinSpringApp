import assert from 'node:assert/strict';
import { test } from 'node:test';
import { EditorState } from '@codemirror/state';
import { markdownSourceLanguage } from '../../main/frontend/cosmos-markdown-language.js';
import {
  canEditMarkdownTable,
  editMarkdownTable,
  markdownToolEdit,
  selectedTableCells
} from '../../main/frontend/cosmos-markdown-tools.js';

function source(doc, anchor, head = anchor) {
  return EditorState.create({
    doc,
    selection: { anchor, head },
    extensions: [markdownSourceLanguage]
  });
}

function applyTool(state, tool, option) {
  const edit = markdownToolEdit(state, tool, option);
  assert.ok(edit);
  return state.update(edit).state;
}

test('keeps paragraph whitespace outside inline formatting and the selection in place', () => {
  const input = 'Before  selected text \t\nAfter';
  const state = source(input, 6, input.indexOf('After'));
  const bold = applyTool(state, 'bold');
  assert.equal(bold.doc.toString(), 'Before  **selected text** \t\nAfter');
  assert.equal(bold.sliceDoc(bold.selection.main.from, bold.selection.main.to), 'selected text');
  assert.equal(markdownToolEdit(source(' \t', 0, 2), 'italic'), null);
  assert.equal(markdownToolEdit(source('one\n\ntwo', 0, 8), 'bold'), null);
});

test('uses a delimiter wider than the backticks in inline and fenced code', () => {
  const inline = '`code`';
  assert.equal(applyTool(source(inline, 0, inline.length), 'monospace').doc.toString(), '`` `code` ``');
  const block = '```original';
  assert.equal(applyTool(source(block, 0, block.length), 'codeblock').doc.toString(), '````\n```original\n````');
});

test('replaces Markdown block prefixes and skips fenced text', () => {
  const doc = '## Heading\n\n- Text\n\n```\n# literal\n```';
  const quoted = applyTool(source(doc, 0, doc.length), 'quote');
  assert.equal(quoted.doc.toString(), '> Heading\n\n> Text\n\n```\n# literal\n```');
  const lines = 'One\nTwo';
  assert.equal(applyTool(source(lines, 0, lines.length), 'numbered').doc.toString(), '1. One\n2. Two');
});

test('escapes link labels and leaves the cursor at the editable target', () => {
  const label = 'a [b]';
  const state = applyTool(source(label, 0, label.length), 'link');
  assert.equal(state.doc.toString(), '[a \\[b\\]]()');
  assert.equal(state.selection.main.head, state.doc.length - 1);
});

test('clears only marks enclosing the selected formatted text', () => {
  const doc = '**bold** and *italic*';
  const state = applyTool(source(doc, 2, 6), 'clear');
  assert.equal(state.doc.toString(), 'bold and *italic*');
  assert.equal(markdownToolEdit(source(doc, 4), 'clear'), null);
  assert.equal(markdownToolEdit(source(doc, 3, 5), 'clear'), null);
});

test('table editing preserves escaped pipes, column alignment, and the header', () => {
  const doc = '| Name | Value |\n| :--- | ---: |\n| a\\|b | 42 |';
  const header = source(doc, doc.indexOf('Name'));
  assert.equal(canEditMarkdownTable(header, 'deleteRow'), false);
  assert.equal(canEditMarkdownTable(header, 'pasteRowAfter', { row: ['one'] }), false);
  assert.deepEqual(selectedTableCells(header, 'column'), ['Name', ':---', 'a\\|b']);

  const row = source(doc, doc.indexOf('42'));
  assert.deepEqual(selectedTableCells(row, 'row'), ['a\\|b', '42']);
  const appended = row.update(editMarkdownTable(row, 'pasteRowAfter', { row: ['next', '7'] })).state;
  assert.equal(appended.doc.toString(), doc + '\n| next | 7 |');
  const firstColumnOnly = row.update(editMarkdownTable(row, 'deleteColumn')).state;
  assert.equal(firstColumnOnly.doc.toString(), '| Name |\n| :--- |\n| a\\|b |');
  assert.equal(canEditMarkdownTable(firstColumnOnly, 'deleteColumn'), false);
});

test('table tools leave non-table text and preserve adjoining paragraphs on insertion', () => {
  const state = source('before\nafter', 'before\n'.length);
  assert.equal(canEditMarkdownTable(state, 'deleteTable'), false);
  assert.equal(editMarkdownTable(state, 'deleteTable'), null);
  const withTable = applyTool(state, 'table');
  assert.equal(withTable.doc.toString(), 'before\n\n|  |  |\n| --- | --- |\n|  |  |\n\nafter');
});
