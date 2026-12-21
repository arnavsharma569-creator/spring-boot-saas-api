document.addEventListener('DOMContentLoaded', () => loadList(
  '/api/bookings/mine', 'bookingsList', booking => `
    <article class="data-card">
      <h3>${escapeHtml(booking.serviceName)}</h3>
      <p>Provider: ${escapeHtml(booking.providerUsername)} · ${escapeHtml(booking.startTime)} – ${escapeHtml(booking.endTime)}</p>
      <p>Status: ${escapeHtml(booking.status)}</p>
    </article>`,
  'You have not made any bookings yet.'
));
