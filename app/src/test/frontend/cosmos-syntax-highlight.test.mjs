import assert from 'node:assert/strict';
import test from 'node:test';
import { syntaxTree } from '@codemirror/language';
import { EditorState } from '@codemirror/state';
import { highlightTree } from '@lezer/highlight';
import { codeTokens, highlightCodeBlocks } from '../../main/frontend/cosmos-code-highlight.js';
import { markdownSourceLanguage, markdownSourceStyle } from '../../main/frontend/cosmos-markdown-language.js';

function originalText(tokens) {
  if (typeof tokens === 'string') return tokens;
  if (Array.isArray(tokens)) return tokens.map(originalText).join('');
  return originalText(tokens.content);
}

test('rendered syntax tokens preserve code text and are not highlighted twice', () => {
  function fragment() {
    return {
      ownerDocument,
      children: [],
      append(child) { this.children.push(child); },
      get textContent() {
        return this.children.map(child => typeof child === 'string' ? child : child.textContent).join('');
      }
    };
  }
  const ownerDocument = {
    createDocumentFragment: fragment,
    createElement: fragment
  };
  function codeBlock(language, source) {
    return {
      ownerDocument,
      textContent: source,
      parentElement: { classList: ['example', 'language-' + language] },
      dataset: {},
      hasAttribute: () => false,
      replaceChildren(tokens) { this.tokens = tokens; }
    };
  }
  const source = 'String escaped = "<strong> & content";';
  const code = codeBlock('java', source);
  code.hasAttribute = () => Object.hasOwn(code.dataset, 'cosmosHighlighted');
  const unsupported = codeBlock('unknown', 'Leave unchanged');
  const container = { querySelectorAll: () => [code, unsupported] };

  highlightCodeBlocks(container);

  assert.equal(code.tokens.textContent, source);
  assert.ok(code.tokens.children.some(child => child.className === 'token string'));
  assert.equal(unsupported.tokens, undefined);
  const previous = code.tokens;
  highlightCodeBlocks(container);
  assert.equal(code.tokens, previous);
});

test('code highlighting preserves whitespace, Unicode and HTML-looking source', () => {
  const java = '// Kommentar\n\n  String name = "Ärger\u00a0& <code>";\n';
  assert.equal(originalText(codeTokens(java, 'java')), java);
  assert.ok(codeTokens(java, 'java').some(token => token.type === 'string'));
  const html = '<p class="center">Ä &amp; Ö</p>';
  assert.equal(originalText(codeTokens(html, 'markup')), html);
});

test('known code languages have a grammar and unknown ones stay plain', () => {
  for (const language of ['markup', 'javascript', 'css', 'php', 'ruby', 'python', 'java', 'c', 'csharp', 'cpp']) {
    assert.ok(codeTokens('sample', language), language);
  }
  assert.equal(codeTokens('untagged', undefined), null);
  assert.equal(codeTokens('fallback', 'unsupported'), null);
});

test('Markdown and HTML syntax are highlighted while fenced source stays plain', () => {
  const doc = '## Heading\n\n- **Bold**\n\n<p class="center">Text</p>\n\n> ```java\n> int value = 10;\n> ```';
  const state = EditorState.create({ doc, extensions: markdownSourceLanguage });
  const spans = [];
  highlightTree(syntaxTree(state), markdownSourceStyle, (from, to, classes) => {
    spans.push({ text: doc.slice(from, to), from, to, classes });
  });
  assert.ok(spans.some(span => span.text.includes('Heading') && span.classes.includes('cosmos-markdown-heading')));
  assert.ok(spans.some(span => span.text === 'Bold' && span.classes.includes('cosmos-markdown-emphasis')));
  assert.ok(spans.some(span => span.text === 'class' && span.classes.includes('cosmos-markdown-attribute')));
  assert.ok(spans.some(span => span.text === 'java' && span.classes.includes('cosmos-markdown-tag')));
  const codeStart = doc.indexOf('int value');
  const codeEnd = doc.indexOf(';', codeStart) + 1;
  assert.ok(spans.every(span => span.to <= codeStart || span.from >= codeEnd));
});
