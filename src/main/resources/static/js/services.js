function escapeServiceText(value) {
  return String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}
async function loadPublicServices(targetId = 'servicesGrid') {
  const target = document.getElementById(targetId);
  if (!target) return;
  try {
    const response = await fetch('/api/services');
    if (!response.ok) throw new Error(`Could not load services (${response.status}).`);
    const services = await response.json();
    const activeServices = services.filter(service => service.active);
    target.innerHTML = activeServices.length ? activeServices.map(service => `
      <article class="data-card service-card">
        <h3>${escapeServiceText(service.name)}</h3>
        <p>${escapeServiceText(service.description || 'No description provided.')}</p>
        <p><strong>Provider:</strong> ${escapeServiceText(service.providerUsername)}</p>
        <p><strong>Price:</strong> $${escapeServiceText(service.price)} · ${escapeServiceText(service.durationMinutes)} minutes</p>
        <a class="btn-primary" href="${isLoggedIn() ? 'login.html' : 'signup.html'}">Continue to book</a>
      </article>`).join('') : '<p class="empty-state">No services are available yet. Please check back soon.</p>';
  } catch (error) {
    target.innerHTML = `<p class="form-message error">${escapeServiceText(error.message)}</p>`;
  }
}
document.addEventListener('DOMContentLoaded', () => loadPublicServices());
