// Sakuga Toast (<sakuga-toast>) - Standalone Custom Element with Fixed Overlay Canvas VFX
(function () {
  if (customElements.get('sakuga-toast')) return;

  class SakugaToast extends HTMLElement {
    constructor() {
      super();
      this._timer = null;
      this._visible = false;
      this.attachShadow({ mode: 'open' });
    }

    connectedCallback() {
      this.setAttribute('role', 'status');
      this.setAttribute('aria-live', 'polite');
      this.render();
    }

    get duration() {
      const attr = parseFloat(this.getAttribute('duration'));
      return Number.isFinite(attr) ? attr * 1000 : 2600;
    }

    show(message = 'Saved') {
      if (!this.shadowRoot) return;
      const label = this.shadowRoot.querySelector('.sk-msg');
      const wrap = this.shadowRoot.querySelector('.sk-toast');
      if (label) label.textContent = message;
      if (wrap) wrap.classList.add('open');
      this._visible = true;
      this._spawnBurst();
      clearTimeout(this._timer);
      this._timer = setTimeout(() => this.hide(), this.duration);
    }

    hide() {
      clearTimeout(this._timer);
      this._visible = false;
      const wrap = this.shadowRoot?.querySelector('.sk-toast');
      if (wrap) wrap.classList.remove('open');
    }

    _spawnBurst() {
      if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return;
      this.dispatchEvent(new CustomEvent('sakuga-toast-show', { bubbles: true }));
    }

    render() {
      this.shadowRoot.innerHTML = `
        <style>
          :host { display: inline-block; }
          .sk-toast {
            display: inline-flex;
            align-items: center;
            gap: 10px;
            padding: 10px 14px;
            border-radius: 999px;
            background: var(--sk-bg, #13172B);
            color: var(--sk-fg, #F8FAFC);
            border: 1px solid var(--sk-accent, #38BDF8);
            opacity: 0;
            transform: scale(0.9);
            pointer-events: none;
            transition: opacity 0.18s ease, transform 0.18s ease;
          }
          .sk-toast.open {
            opacity: 1;
            transform: scale(1);
            pointer-events: auto;
          }
          button {
            background: transparent;
            border: none;
            color: inherit;
            cursor: pointer;
            padding: 2px 6px;
          }
        </style>
        <div class="sk-toast">
          <span class="sk-msg"></span>
          <button type="button" aria-label="Close">×</button>
        </div>
      `;
      this.shadowRoot.querySelector('button')?.addEventListener('click', () => this.hide());
    }
  }

  customElements.define('sakuga-toast', SakugaToast);
})();
