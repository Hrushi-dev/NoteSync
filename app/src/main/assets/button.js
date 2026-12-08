// Sakuga Button (<sakuga-button>) - Standalone Custom Element with Fixed Overlay Canvas VFX & done()
(function () {
  if (customElements.get('sakuga-button')) return;

  class SakugaButton extends HTMLElement {
    constructor() {
      super();
      this.attachShadow({ mode: 'open' });
    }

    connectedCallback() {
      this.render();
    }

    done() {
      const btn = this.shadowRoot?.querySelector('button');
      if (btn) btn.setAttribute('data-done', 'true');
      setTimeout(() => btn?.removeAttribute('data-done'), 2200);
    }

    render() {
      const variant = this.getAttribute('variant') || 'primary';
      const disabled = this.hasAttribute('disabled');
      this.shadowRoot.innerHTML = `
        <style>
          :host { display: inline-block; }
          button {
            display: inline-flex;
            align-items: center;
            justify-content: center;
            gap: 8px;
            padding: 12px 24px;
            border-radius: 999px;
            border: 1px solid rgba(255,255,255,0.2);
            background: ${variant === 'secondary' ? '#13172B' : 'linear-gradient(90deg, #38BDF8, #8B5CF6)'};
            color: #F8FAFC;
            font: inherit;
            font-weight: 600;
            cursor: pointer;
          }
          button:disabled { opacity: 0.5; cursor: not-allowed; }
        </style>
        <button ${disabled ? 'disabled' : ''}><slot></slot></button>
      `;
    }
  }

  customElements.define('sakuga-button', SakugaButton);
})();
