async function loadProviderApplications() {
  const container = document.getElementById('applicationsList');
  if (!container) return;
  container.textContent = 'Loading applications...';
  try {
    const response = await fetchProtected('/api/admin/provider-applications');
    if (!response.ok) throw new Error(await readApiError(response));
    const applications = await response.json();
    if (!Array.isArray(applications) || applications.length === 0) {
      container.innerHTML = '<p class="empty-state">There are no pending provider applications.</p>';
      return;
    }
    container.innerHTML = applications.map(application => `
      <article class="data-card">
        <h3>${escapeHtml(application.username)}</h3>
        <p>Email: ${escapeHtml(application.email || 'Not provided')}</p>
        <p>Status: ${escapeHtml(application.providerStatus)}</p>
        <div class="application-actions">
          <button class="btn-primary" data-action="approve" data-user-id="${escapeHtml(application.userId)}">Approve</button>
          <button class="btn-outline" data-action="reject" data-user-id="${escapeHtml(application.userId)}">Reject</button>
        </div>
      </article>`).join('');
  } catch (error) {
    container.innerHTML = `<p class="form-message error">${escapeHtml(error.message || 'Unable to load applications.')}</p>`;
  }
}

document.addEventListener('click', async event => {
  const button = event.target.closest('button[data-action][data-user-id]');
  if (!button) return;
  const action = button.dataset.action;
  const userId = button.dataset.userId;
  if (!['approve', 'reject'].includes(action)) return;
  button.disabled = true;
  try {
    const response = await fetchProtected(`/api/admin/provider-applications/${encodeURIComponent(userId)}/${action}`, { method: 'PUT' });
    if (!response.ok) throw new Error(await readApiError(response));
    await loadProviderApplications();
  } catch (error) {
    button.disabled = false;
    window.alert(error.message || `Unable to ${action} application.`);
  }
});

document.addEventListener('DOMContentLoaded', loadProviderApplications);
