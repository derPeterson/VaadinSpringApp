const codeLanguages = new Set([
  'markup', 'javascript', 'css', 'php', 'ruby', 'python', 'java', 'c', 'csharp', 'cpp'
]);
const languageAliases = {
  html: 'markup', xml: 'markup', js: 'javascript', py: 'python', rb: 'ruby',
  cs: 'csharp', 'c#': 'csharp', 'c++': 'cpp'
};

// Die öffnende Zeile enthält mindestens drei Backticks und optional eine Sprachkennung.
const openingCodeFence = /^ {0,3}(`{3,})[ \t]*(?:([\w+#-]+)[ \t]*)?$/;
const closingCodeFence = /^ {0,3}(`{3,})[ \t]*$/;
const openingFenceLengthAttribute = 'data-cosmos-code-fence-length';
const newCodeBlockAttribute = 'data-cosmos-new-code-block';

async function detectLanguagesInEditor(codeText) {
  const { detectCodeLanguages } = await import('./cosmos-code-language.js');
  return detectCodeLanguages(codeText);
}

function canonicalCodeLanguage(language) {
  const languageName = language?.toLowerCase();
  const normalizedLanguage = Object.hasOwn(languageAliases, languageName) ? languageAliases[languageName] : languageName;
  return codeLanguages.has(normalizedLanguage) ? normalizedLanguage : null;
}

function createCodeBlock(editor, language) {
  const canonicalLanguage = canonicalCodeLanguage(language);
  const attributes = canonicalLanguage ? { class: `language-${canonicalLanguage}` } : {};
  return editor.dom.create('pre', attributes, '<br data-mce-bogus="1">');
}

function hasCodeLanguage(codeBlock) {
  return [...codeBlock.classList].some(className => className.startsWith('language-'));
}

async function applyDetectedLanguage(editor, codeBlock, codeText, detectLanguages) {
  const sample = codeText.trim();
  // Das Modell liefert unter 20 Zeichen keine Kandidaten.
  if (sample.length < 20) return;

  const editorSurface = editor.getElement()?.closest('.cosmos-rich-editor-control');
  if (editorSurface?.dataset.editorMode === 'markdown') return;
  let modeChanged = false;
  const modeObserver = new MutationObserver(() => { modeChanged = true; });
  if (editorSurface) {
    modeObserver.observe(editorSurface, { attributes: true, attributeFilter: ['data-editor-mode'] });
  }
  let candidates;
  try {
    candidates = await detectLanguages(sample);
  } catch {
    // Ohne verfügbares Modell bleibt der eingefügte Block bearbeitbar.
    return;
  } finally {
    // Auch ein Wechsel zu Markdown und zurück lässt das Ergebnis veralten.
    modeChanged ||= modeObserver.takeRecords().length > 0;
    modeObserver.disconnect();
  }
  const language = candidates.map(({ languageId }) => canonicalCodeLanguage(languageId)).find(Boolean);
  if (!language || modeChanged || editor.destroyed || !editor.getBody()?.contains(codeBlock)
      || codeBlock.textContent !== codeText || hasCodeLanguage(codeBlock)) return;

  // Ein verspäteter Treffer darf weder den Schreibcursor noch einen neuen Entwurf verändern.
  editor.undoManager.transact(() => codeBlock.classList.add(`language-${language}`));
  editor.dispatch('change');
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
    rememberCodeFenceLength(block, readCodeText(block.cloneNode(true)));
  }
}

function rememberCodeFenceLength(codeBlock, codeText) {
  const previousLength = Number(codeBlock.getAttribute(openingFenceLengthAttribute)) || 3;
  let requiredLength = previousLength;
  for (const line of codeText.split('\n')) {
    const literalFence = closingCodeFence.exec(line);
    if (literalFence) requiredLength = Math.max(requiredLength, literalFence[1].length + 1);
  }
  if (requiredLength > previousLength) {
    codeBlock.setAttribute(openingFenceLengthAttribute, requiredLength);
  }
}

function fillCodeBlock(editor, codeBlock, codeText, detectLanguages) {
  codeBlock.textContent = codeText;
  rememberCodeFenceLength(codeBlock, codeText);
  editor.selection.setCursorLocation(codeBlock.firstChild, codeText.length);
  editor.nodeChanged();
  void applyDetectedLanguage(editor, codeBlock, codeText, detectLanguages);
}

function insertToolbarCodeBlock(editor, detectLanguages) {
  if (!editor.selection.isEditable()
      || editor.dom.getParent(editor.selection.getNode(), 'pre', editor.getBody())) return;

  // HugeRTE schützt die Einrückung im Absatz. Im Codeblock genügen normale Leerzeichen.
  const codeText = editor.selection.isCollapsed() ? '' : editor.selection.getContent({ format: 'text' })
    .replace(/^[ \t\u00a0]+/gm, indentation => indentation.replaceAll('\u00a0', ' '));
  editor.undoManager.transact(() => {
    // HugeRTE teilt bestehende Absätze und trägt die Änderung in seinen Undo-Verlauf ein.
    editor.insertContent(`<pre ${newCodeBlockAttribute}="">&nbsp;</pre>`);
    const codeBlock = editor.getBody().querySelector(`pre[${newCodeBlockAttribute}]`);
    if (!codeBlock) return;
    codeBlock.removeAttribute(newCodeBlockAttribute);
    if (codeText) {
      fillCodeBlock(editor, codeBlock, codeText, detectLanguages);
    } else {
      codeBlock.replaceChildren(editor.dom.create('br', { 'data-mce-bogus': '1' }));
      editor.selection.setCursorLocation(codeBlock, 0);
      editor.nodeChanged();
    }
  });
  editor.dispatch('change');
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

function pasteCodeBlock(editor, event, detectLanguages) {
  if (event.defaultPrevented || !event.clipboardData) return;
  const selectedNode = editor.selection.getNode();
  const editorBody = editor.getBody();
  const codeBlock = editor.dom.getParent(selectedNode, 'pre', editorBody);
  const clipboardText = event.clipboardData.getData('text/plain').replace(/\r\n?/g, '\n');

  if (codeBlock) {
    const currentCode = codeBlock.textContent;
    // HugeRTE kann einen leeren Block mit einem geschützten Leerzeichen darstellen.
    if (!clipboardText.trim() || (currentCode && currentCode !== '\u00a0')
        || hasCodeLanguage(codeBlock)) return;
    event.preventDefault();
    editor.undoManager.transact(() => fillCodeBlock(editor, codeBlock, clipboardText, detectLanguages));
    editor.dispatch('change');
    return;
  }
  if (editor.dom.getParent(selectedNode, 'code', editorBody)) return;

  const lines = clipboardText.trimEnd().split('\n');
  if (lines.length < 2) return;
  const openingFence = openingCodeFence.exec(lines[0]);
  const closingFence = closingCodeFence.exec(lines.at(-1));
  if (!openingFence || !closingFence || closingFence[1].length < openingFence[1].length) return;
  const codeLines = lines.slice(1, -1);
  if (codeLines.some(line => (closingCodeFence.exec(line)?.[1].length ?? 0) >= openingFence[1].length)) return;

  const pastedCodeBlock = createCodeBlock(editor, openingFence[2]);
  const codeText = codeLines.join('\n');
  if (codeText) pastedCodeBlock.textContent = codeText;
  event.preventDefault();
  editor.insertContent(pastedCodeBlock.outerHTML);
}

window.cosmosEditorInlineCodePatterns = function ({ text, block }) {
  if (block.closest('pre, code') || text.includes('```')) return [];
  return [{ start: '`', end: '`', format: 'code' }];
};

window.cosmosConfigureEditorCode = function (editor, detectLanguages = detectLanguagesInEditor) {
  // Rückgängig verwendet die rohe Editorstruktur. Gespeicherte Inhalte brauchen das Attribut nicht.
  editor.serializer.addAttributeFilter(openingFenceLengthAttribute, (nodes, attribute) => {
    for (const node of nodes) node.attr(attribute, null);
  });
  rememberFencesInLoadedCode(editor);
  editor.on('SetContent', () => rememberFencesInLoadedCode(editor));
  editor.on('keydown', event => interpretCodeFence(editor, event), true);
  editor.on('paste', event => pasteCodeBlock(editor, event, detectLanguages), true);
  editor.addCommand('cosmosInsertCodeBlock', () => insertToolbarCodeBlock(editor, detectLanguages));
};
