const codeLanguages = new Set([
  'markup', 'javascript', 'css', 'php', 'ruby', 'python', 'java', 'c', 'csharp', 'cpp'
]);
const languageAliases = { html: 'markup', xml: 'markup', js: 'javascript', py: 'python', 'c#': 'csharp', 'c++': 'cpp' };

function createCodeBlock(editor, paragraph, language) {
  const languageName = language?.toLowerCase();
  const normalizedLanguage = Object.hasOwn(languageAliases, languageName) ? languageAliases[languageName] : languageName;
  const attributes = codeLanguages.has(normalizedLanguage) ? { class: `language-${normalizedLanguage}` } : {};
  const codeBlock = editor.dom.create('pre', attributes, '<br data-mce-bogus="1">');
  editor.dom.replace(codeBlock, paragraph);
  editor.selection.setCursorLocation(codeBlock, 0);
  editor.nodeChanged();
}

function readCodeBlock(codeBlock) {
  const copy = codeBlock.cloneNode(true);
  for (const lineBreak of copy.querySelectorAll('br:not([data-mce-bogus])')) {
    lineBreak.replaceWith('\n');
  }
  return copy.textContent;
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
  const openingFence = !codeBlock && /^ {0,3}`{3,}[ \t]*([\w+#-]+)?[ \t]*$/.exec(block.textContent);
  const codeText = codeBlock ? readCodeBlock(codeBlock) : '';
  const closingFence = codeBlock && /(?:^|\n)`{3,}[ \t\n]*$/.exec(codeText);
  if (!openingFence && !closingFence) return;

  event.preventDefault();
  event.stopImmediatePropagation();
  editor.undoManager.transact(() => {
    if (openingFence) {
      createCodeBlock(editor, block, openingFence[1]);
    } else {
      block.textContent = codeText.slice(0, closingFence.index);
      const paragraph = editor.dom.create('p', {}, '<br data-mce-bogus="1">');
      block.after(paragraph);
      editor.selection.setCursorLocation(paragraph, 0);
      editor.nodeChanged();
    }
  });
}

window.cosmosConfigureEditorCode = function (editor) {
  editor.on('keydown', event => interpretCodeFence(editor, event), true);
};
