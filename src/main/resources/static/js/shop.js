document.addEventListener('DOMContentLoaded', () => {
  // Product page: show the chosen picture.
  const mainImage = document.getElementById('mainImage');
  const thumbs = document.querySelectorAll('[data-image]');
  thumbs.forEach((button) => button.addEventListener('click', () => {
    mainImage.src = button.dataset.image;
    thumbs.forEach((b) => b.classList.toggle('active', b === button));
  }));

  // Fabric: show the price for the chosen length and quantity. The server calculates the real price itself.
  const total = document.getElementById('lengthTotal');
  if (total) {
    const perYard = Number(total.dataset.perYard);
    const quantity = document.getElementById('quantity');
    const update = () => {
      const length = document.querySelector('input[name="length"]:checked');
      const amount = length ? perYard * Number(length.value) * Math.max(1, Number(quantity.value) || 1) : 0;
      total.textContent = length ? '৳' + amount.toLocaleString('en-US', { maximumFractionDigits: 2 }) : 'Choose a length';
    };
    document.querySelectorAll('input[name="length"]').forEach((i) => i.addEventListener('change', update));
    quantity.addEventListener('input', update);
    update();
  }

  // Forms that act immediately when a field changes.
  document.querySelectorAll('[data-submit-on-change]').forEach((field) =>
    field.addEventListener('change', () => field.form.requestSubmit()));

  document.querySelectorAll('form').forEach((form) => form.addEventListener('submit', (event) => {
    if (form.dataset.confirm && !window.confirm(form.dataset.confirm)) {
      event.preventDefault();
      return;
    }
    // Ignore a second press while the first one is being handled.
    if (form.method === 'post') {
      if (form.dataset.sent) event.preventDefault();
      form.dataset.sent = 'yes';
    }
  }));
  // The browser may show this page again from its cache after "back".
  window.addEventListener('pageshow', () =>
    document.querySelectorAll('form[data-sent]').forEach((form) => delete form.dataset.sent));

  // Admin product form: only show the options that the category has.
  const category = document.getElementById('categoryId');
  if (category && document.querySelector('[data-for-types]')) {
    const show = () => {
      const type = category.selectedOptions[0]?.dataset.type ?? '';
      document.querySelectorAll('[data-for-types]').forEach((el) =>
        el.classList.toggle('d-none', !el.dataset.forTypes.split(' ').includes(type)));
    };
    category.addEventListener('change', show);
    show();
  }
});
