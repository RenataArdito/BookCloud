/*
 * BookCloud: progressive enhancement only. Every page works without this file:
 * filters submit with the Apply button, deletes post directly, covers fall back to type.
 */
(() => {
  'use strict';

  document.documentElement.classList.remove('no-js');

  // Covers: reveal the image once it has really loaded; keep the typographic cover otherwise.
  // Open Library answers 404 for unknown ISBNs (we request ?default=false).
  document.querySelectorAll('img[data-cover]').forEach((img) => {
    const settle = () => {
      img.classList.toggle('is-loaded', img.naturalWidth > 10);
      img.classList.toggle('is-missing', img.naturalWidth <= 10);
    };
    if (img.complete) {
      settle();
    } else {
      img.addEventListener('load', settle, { once: true });
      img.addEventListener('error', () => img.classList.add('is-missing'), { once: true });
    }
  });

  // Status tabs scroll sideways on narrow screens: keep the active one in view.
  document.querySelector('.tabs [aria-current="page"]')?.scrollIntoView({ block: 'nearest', inline: 'nearest' });

  // Shelf filters: selects apply immediately; the search box applies on Enter.
  document.querySelectorAll('form[data-autosubmit]').forEach((form) => {
    form.querySelectorAll('select').forEach((select) => {
      select.addEventListener('change', () => form.requestSubmit());
    });
    form.querySelectorAll('[data-js-hide]').forEach((el) => { el.hidden = true; });
    // Keep shareable URLs clean: leave out empty fields and defaults.
    form.addEventListener('submit', () => {
      form.querySelectorAll('input[name], select[name]').forEach((field) => {
        if (field.value === '' || field.value === field.dataset.default) {
          field.disabled = true;
        }
      });
    });
  });
  // Re-enable fields if the page is restored from the back/forward cache.
  window.addEventListener('pageshow', () => {
    document.querySelectorAll('form[data-autosubmit] [disabled]').forEach((field) => { field.disabled = false; });
  });

  // Destructive actions ask first, in an accessible modal dialog.
  document.querySelectorAll('form[data-confirm]').forEach((form) => {
    const dialog = document.getElementById(form.dataset.confirm);
    if (!dialog || typeof dialog.showModal !== 'function') {
      return;
    }
    form.addEventListener('submit', (event) => {
      event.preventDefault();
      dialog.showModal();
    });
    dialog.querySelector('[data-dialog-cancel]')?.addEventListener('click', () => dialog.close());
    dialog.querySelector('[data-dialog-confirm]')?.addEventListener('click', () => {
      dialog.close();
      form.submit();
    });
    dialog.addEventListener('click', (event) => {
      if (event.target === dialog) {
        dialog.close(); // click on the backdrop
      }
    });
  });

  // Toast: dismissible, leaves on its own after a few seconds unless hovered or focused.
  const toast = document.querySelector('[data-toast]');
  if (toast) {
    let timer;
    const dismiss = () => {
      toast.classList.add('is-leaving');
      toast.addEventListener('animationend', () => toast.remove(), { once: true });
    };
    const schedule = () => { timer = window.setTimeout(dismiss, 6000); };
    toast.querySelector('[data-toast-close]')?.addEventListener('click', dismiss);
    toast.addEventListener('mouseenter', () => window.clearTimeout(timer));
    toast.addEventListener('mouseleave', schedule);
    toast.addEventListener('focusin', () => window.clearTimeout(timer));
    schedule();
  }

  // Form errors: move focus to the summary so screen-reader users hear what to fix.
  document.querySelector('[data-autofocus]')?.focus();

  // Notes: show remaining characters next to the field.
  document.querySelectorAll('textarea[maxlength][data-counter]').forEach((area) => {
    const max = Number(area.getAttribute('maxlength'));
    const counter = document.createElement('span');
    counter.className = 'counter';
    const update = () => {
      const left = max - area.value.length;
      counter.textContent = `${left.toLocaleString('en')} characters left`;
    };
    area.insertAdjacentElement('afterend', counter);
    area.addEventListener('input', update);
    update();
  });
})();
