function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}
async function loadList(endpoint, elementId, render, empty = 'Nothing here yet.') {
  const target = document.getElementById(elementId);
  if (!target) return;
  target.innerHTML = '<p class="muted">Loading…</p>';
  try {
    const response = await fetchProtected(endpoint);
    if (!response.ok) throw new Error(await readApiError(response));
    const items = await response.json();
    target.innerHTML = items.length ? items.map(render).join('') : `<p class="empty-state">${escapeHtml(empty)}</p>`;
  } catch (error) {
    target.innerHTML = `<p class="form-message error">${escapeHtml(error.message)}</p>`;
  }
}
async function loadDashboard() {
  const target = document.getElementById('dashboardContent');
  if (!target) return;
  if (!isLoggedIn()) { location.href = 'login.html'; return; }
  try {
    const user = await getCurrentUser();
    const role = user.roles.includes('ROLE_ADMIN') ? 'Administrator' :
      (user.roles.includes('ROLE_PROVIDER') && user.providerStatus === 'APPROVED' ? 'Service provider' : 'Customer');
    let cards = [
      ['Browse services', 'Explore services and find an appointment.', 'services.html']
    ];
    if (user.roles.includes('ROLE_ADMIN')) cards.push(['Provider applications', 'Review applications from new providers.', 'provider-applications.html']);
    else if (user.roles.includes('ROLE_PROVIDER') && user.providerStatus === 'APPROVED') {
      cards.push(['My services', 'Create and manage your services.', 'my-services.html'],
        ['Availability', 'Set working hours and generate appointment slots.', 'availability.html'],
        ['Bookings', 'View and manage customer bookings.', 'provider-bookings.html']);
    } else {
      cards.push(['My bookings', 'View and manage your appointments.', 'my-bookings.html']);
      if (user.providerStatus !== 'PENDING' && user.providerStatus !== 'APPROVED')
        cards.push(['Become a provider', 'Apply to offer services on Slotwise.', 'apply-provider.html']);
    }
    target.innerHTML = `<p class="eyebrow">${escapeHtml(role)} workspace</p><h1>Welcome, ${escapeHtml(user.username)}.</h1>
      <p class="muted">What would you like to do today?</p><div class="dashboard-grid">${cards.map(c =>
        `<a class="dashboard-card" href="${c[2]}"><span class="card-arrow">↗</span><h2>${c[0]}</h2><p>${c[1]}</p></a>`).join('')}</div>`;
  } catch (error) { target.innerHTML = `<p class="form-message error">${escapeHtml(error.message)}</p>`; }
}
