import { updateOverflowTooltipTabStop } from './cosmos-overflow-tooltip.js';

class CosmosProfileIdentity extends HTMLElement {
  #inlineSize = -1;

  #updateLayout = () => {
    if (!this.clientWidth) return;

    // Maßgeblich ist immer die verfügbare Breite der kompakten Zeile.
    this.removeAttribute('data-stacked');
    const identityLines = Array.from(this.querySelectorAll('.cosmos-profile-identity-line'));
    const hasClippedLine = identityLines.some(line => line.scrollWidth > line.clientWidth);
    this.toggleAttribute('data-stacked', hasClippedLine);

    // Erst die endgültige Darstellung entscheidet, ob der Tooltip einen Tabstopp braucht.
    identityLines.forEach(line => updateOverflowTooltipTabStop(line));
  };

  #resizeObserver = new ResizeObserver(([entry]) => {
    // Änderungen der Höhe durch das Stapeln dürfen keine neue Messung auslösen.
    const inlineSize = entry.contentRect.width;
    if (inlineSize !== this.#inlineSize) {
      this.#inlineSize = inlineSize;
      this.#updateLayout();
    }
  });

  #textObserver = new MutationObserver(this.#updateLayout);

  connectedCallback() {
    this.#inlineSize = -1;
    this.#resizeObserver.observe(this);
    this.#textObserver.observe(this, {
      childList: true,
      characterData: true,
      subtree: true,
      attributes: true,
      attributeFilter: ['hidden'],
    });
    document.fonts.addEventListener('loadingdone', this.#updateLayout);
  }

  disconnectedCallback() {
    this.#resizeObserver.disconnect();
    this.#textObserver.disconnect();
    document.fonts.removeEventListener('loadingdone', this.#updateLayout);
  }
}

customElements.define('cosmos-profile-identity', CosmosProfileIdentity);
