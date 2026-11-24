import Prism from 'prismjs';
import 'prismjs/components/prism-markup-templating.js';
import 'prismjs/components/prism-php.js';
import 'prismjs/components/prism-ruby.js';
import 'prismjs/components/prism-python.js';
import 'prismjs/components/prism-java.js';
import 'prismjs/components/prism-c.js';
import 'prismjs/components/prism-csharp.js';
import 'prismjs/components/prism-cpp.js';

Prism.manual = true;

export function codeTokens(code, language) {
  if (!Object.hasOwn(Prism.languages, language)) return null;
  const grammar = Prism.languages[language];
  if (typeof grammar !== 'object') return null;
  const environment = { code, grammar, language };
  // Grammatiken für eingebettete Sprachen benötigen beide Prism-Hooks.
  Prism.hooks.run('before-tokenize', environment);
  environment.tokens = Prism.tokenize(environment.code, environment.grammar);
  Prism.hooks.run('after-tokenize', environment);
  return environment.tokens;
}

function appendTokens(parent, tokens) {
  if (typeof tokens === 'string') {
    parent.append(tokens);
  } else if (Array.isArray(tokens)) {
    tokens.forEach(token => appendTokens(parent, token));
  } else {
    const token = parent.ownerDocument.createElement('span');
    token.className = ['token', tokens.type, ...(tokens.alias ? [tokens.alias].flat() : [])].join(' ');
    appendTokens(token, tokens.content);
    parent.append(token);
  }
}

export function highlightCodeBlocks(container) {
  for (const code of container.querySelectorAll('.cosmos-formatted-text pre[class*="language-"] > code')) {
    if (code.hasAttribute('data-cosmos-highlighted')) continue;
    const language = [...code.parentElement.classList].find(name => name.startsWith('language-'))?.slice(9);
    const tokens = codeTokens(code.textContent, language);
    if (!tokens) continue;
    const formatted = code.ownerDocument.createDocumentFragment();
    appendTokens(formatted, tokens);
    code.replaceChildren(formatted);
    code.dataset.cosmosHighlighted = '';
  }
}

if (typeof window !== 'undefined') {
  window.cosmosHighlightCodeBlocks = highlightCodeBlocks;
}
