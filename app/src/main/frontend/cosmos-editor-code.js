const codeLanguages = new Set([
  'markup', 'javascript', 'css', 'php', 'ruby', 'python', 'java', 'c', 'csharp', 'cpp'
]);
const languageAliases = { html: 'markup', xml: 'markup', js: 'javascript', py: 'python', 'c#': 'csharp', 'c++': 'cpp' };

// Die öffnende Zeile enthält mindestens drei Backticks und optional eine Sprachkennung.
const openingCodeFence = /^ {0,3}(`{3,})[ \t]*(?:([\w+#-]+)[ \t]*)?$/;
const closingCodeFence = /^ {0,3}(`{3,})[ \t]*$/;
const openingFenceLengthAttribute = 'data-cosmos-code-fence-length';

function createCodeBlock(editor, language) {
  const languageName = language?.toLowerCase();
  const normalizedLanguage = Object.hasOwn(languageAliases, languageName) ? languageAliases[languageName] : languageName;
  const attributes = codeLanguages.has(normalizedLanguage) ? { class: `language-${normalizedLanguage}` } : {};
  return editor.dom.create('pre', attributes, '<br data-mce-bogus="1">');
}

function readCodeText(clonedCode) {
  for (const lineBreak of clonedCode.querySelectorAll('br:not([data-mce-bogus])')) {
    lineBreak.replaceWith('\n');
  }
  return clonedCode.textContent;
}

function rememberFencesInLoadedCode(editor) {
  for (const block of editor.getBody().querySelectorAll(`pre:not([${openingFenceLengthAttribute}])`)) {
    // Geladene Blöcke brauchen einen längeren Begrenzer als die Backticks in ihrem Inhalt.
    let requiredLength = 3;
    for (const line of readCodeText(block.cloneNode(true)).split('\n')) {
      const literalFence = closingCodeFence.exec(line);
      if (literalFence) {
        requiredLength = Math.max(requiredLength, literalFence[1].length + 1);
      }
    }
    if (requiredLength > 3) {
      block.setAttribute(openingFenceLengthAttribute, requiredLength);
    }
  }
}

function codeTextBeforeCaret(codeBlock, caret) {
  const beforeCaret = caret.cloneRange();
  beforeCaret.setStart(codeBlock, 0);
  return readCodeText(beforeCaret.cloneContents());
}

function interpretCodeFence(editor, event) {
  if (event.key !== 'Enter' || event.shiftKey || event.defaultPrevented || event.isComposing) return;

  const caret = editor.selection.getRng();
  if (!caret.collapsed) return;
  const codeBlock = editor.dom.getParent(caret.startContainer, 'pre', editor.getBody());
  const block = codeBlock || editor.dom.getParent(caret.startContainer, 'p', editor.getBody());
  if (!block) return;

  const remainingText = caret.cloneRange();
  remainingText.setEnd(block, block.childNodes.length);
  if (remainingText.toString().trim()) return;

  // Backticks auf einer eigenen Zeile starten oder beenden einen Markdown-Codeblock.
  const openingFence = !codeBlock && openingCodeFence.exec(block.textContent);
  const codeBeforeCaret = codeBlock ? codeTextBeforeCaret(codeBlock, caret) : '';
  const lastLineBreak = codeBeforeCaret.lastIndexOf('\n');
  const closingFence = codeBlock && closingCodeFence.exec(codeBeforeCaret.slice(lastLineBreak + 1));
  const requiredLength = Number(codeBlock?.getAttribute(openingFenceLengthAttribute)) || 3;
  if (!openingFence && (!closingFence || closingFence[1].length < requiredLength)) return;

  event.preventDefault();
  event.stopImmediatePropagation();
  editor.undoManager.transact(() => {
    if (openingFence) {
      const newCodeBlock = createCodeBlock(editor, openingFence[2]);
      newCodeBlock.setAttribute(openingFenceLengthAttribute, openingFence[1].length);
      editor.dom.replace(newCodeBlock, block);
      editor.selection.setCursorLocation(newCodeBlock, 0);
      editor.nodeChanged();
    } else {
      block.textContent = codeBeforeCaret.slice(0, Math.max(0, lastLineBreak));
      const paragraph = editor.dom.create('p', {}, '<br data-mce-bogus="1">');
      block.after(paragraph);
      editor.selection.setCursorLocation(paragraph, 0);
      editor.nodeChanged();
    }
  });
}

function pasteCodeBlock(editor, event) {
  if (event.defaultPrevented || !event.clipboardData) return;
  if (editor.dom.getParent(editor.selection.getNode(), 'pre, code', editor.getBody())) return;

  const clipboardText = event.clipboardData.getData('text/plain').replace(/\r\n?/g, '\n').trimEnd();
  const lines = clipboardText.split('\n');
  if (lines.length < 2) return;
  const openingFence = openingCodeFence.exec(lines[0]);
  const closingFence = closingCodeFence.exec(lines.at(-1));
  if (!openingFence || !closingFence || closingFence[1].length < openingFence[1].length) return;
  const codeLines = lines.slice(1, -1);
  if (codeLines.some(line => (closingCodeFence.exec(line)?.[1].length ?? 0) >= openingFence[1].length)) return;

  const codeBlock = createCodeBlock(editor, openingFence[2]);
  const codeText = codeLines.join('\n');
  if (codeText) codeBlock.textContent = codeText;
  event.preventDefault();
  editor.insertContent(codeBlock.outerHTML);
}

window.cosmosEditorInlineCodePatterns = function ({ text, block }) {
  if (block.closest('pre, code') || text.includes('```')) return [];
  return [{ start: '`', end: '`', format: 'code' }];
};

window.cosmosConfigureEditorCode = function (editor) {
  // Rückgängig verwendet die rohe Editorstruktur. Gespeicherte Inhalte brauchen das Attribut nicht.
  editor.serializer.addAttributeFilter(openingFenceLengthAttribute, (nodes, attribute) => {
    for (const node of nodes) node.attr(attribute, null);
  });
  rememberFencesInLoadedCode(editor);
  editor.on('SetContent', () => rememberFencesInLoadedCode(editor));
  editor.on('keydown', event => interpretCodeFence(editor, event), true);
  editor.on('paste', event => pasteCodeBlock(editor, event), true);
};
