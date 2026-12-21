document.addEventListener('DOMContentLoaded', () => loadList(
  '/api/bookings/mine', 'bookingsList', booking => `
    <article class="data-card">
      <h3>${escapeHtml(booking.serviceName)}</h3>
      <p>Customer: ${escapeHtml(booking.customerUsername)} · ${escapeHtml(booking.startTime)} – ${escapeHtml(booking.endTime)}</p>
      <p>Status: ${escapeHtml(booking.status)}</p>
    </article>`,
  'There are no bookings for your services yet.'
));
