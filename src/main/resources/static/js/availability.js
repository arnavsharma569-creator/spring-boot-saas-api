document.addEventListener('DOMContentLoaded', () => loadList(
  '/api/availability/mine', 'availabilityList', availability => `
    <article class="data-card">
      <h3>${escapeHtml(availability.dayOfWeek)}</h3>
      <p>${escapeHtml(availability.startTime)} – ${escapeHtml(availability.endTime)}</p>
    </article>`,
  'You have not added availability yet.'
));
