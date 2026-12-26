document.addEventListener('DOMContentLoaded', () => loadList('/api/bookings/mine', 'bookingsList', b => `
  <article class="list-card"><div><h2>${escapeHtml(b.serviceName)}</h2>
  <p>${escapeHtml(b.providerUsername)} · ${escapeHtml(new Date(b.startTime).toLocaleString())}</p>
  <span class="status-pill ${b.status === 'CONFIRMED' ? 'status-ok' : 'status-muted'}">${escapeHtml(b.status)}</span></div>
  <div class="list-actions"><strong>$${escapeHtml(b.totalPrice)}</strong>
  ${b.status === 'CONFIRMED' ? `<button class="btn-small btn-danger" data-cancel="${b.id}">Cancel</button>` : ''}</div></article>`,
  'You have no bookings yet. Browse services to make your first booking.').then(wireCancelButtons));
function wireCancelButtons() {
  document.querySelectorAll('[data-cancel]').forEach(button => button.addEventListener('click', async () => {
    if (!confirm('Cancel this booking?')) return;
    button.disabled = true;
    try {
      const r = await fetchProtected(`/api/bookings/${button.dataset.cancel}/cancel`, {method:'PUT'});
      if (!r.ok) throw new Error(await readApiError(r));
      location.reload();
    } catch (e) { alert(e.message); button.disabled = false; }
  }));
}
