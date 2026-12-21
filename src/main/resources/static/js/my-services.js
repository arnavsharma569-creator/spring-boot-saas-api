document.addEventListener('DOMContentLoaded', () => loadList(
  '/api/services/mine', 'servicesList', service => `
    <article class="data-card">
      <h3>${escapeHtml(service.name)}</h3>
      <p>${escapeHtml(service.description || '')}</p>
      <p>$${escapeHtml(service.price)} · ${escapeHtml(service.durationMinutes)} minutes · ${service.active ? 'Active' : 'Inactive'}</p>
    </article>`,
  'You have not created any services yet.'
));
