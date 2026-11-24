import { HighlightStyle, syntaxHighlighting } from '@codemirror/language';
import { markdown, markdownLanguage } from '@codemirror/lang-markdown';
import { tags } from '@lezer/highlight';

export const markdownSourceLanguage = markdown({
  base: markdownLanguage,
  addKeymap: false,
  completeHTMLTags: false,
  pasteURLAsLink: false
});

export const markdownSourceStyle = HighlightStyle.define([
  { tag: tags.heading, class: 'cosmos-markdown-heading' },
  { tag: [tags.strong, tags.emphasis, tags.strikethrough], class: 'cosmos-markdown-emphasis' },
  { tag: [tags.processingInstruction, tags.punctuation], class: 'cosmos-markdown-mark' },
  { tag: [tags.tagName, tags.angleBracket, tags.labelName], class: 'cosmos-markdown-tag' },
  { tag: tags.attributeName, class: 'cosmos-markdown-attribute' },
  { tag: [tags.attributeValue, tags.url, tags.string], class: 'cosmos-markdown-value' },
  { tag: tags.comment, class: 'cosmos-markdown-comment' }
]);

export const markdownSourceHighlighting = syntaxHighlighting(markdownSourceStyle);
