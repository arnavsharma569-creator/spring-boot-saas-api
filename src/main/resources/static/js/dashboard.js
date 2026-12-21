function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, char => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[char]);
}

async function loadList(endpoint, elementId, renderItem, emptyMessage = 'Nothing to display yet.') {
  const container = document.getElementById(elementId);
  if (!container) return;
  container.textContent = 'Loading...';
  try {
    const response = await fetchProtected(endpoint);
    if (!response.ok) throw new Error(await readApiError(response));
    const items = await response.json();
    if (!Array.isArray(items)) throw new Error('Unexpected response from the server.');
    container.innerHTML = items.length
      ? items.map(renderItem).join('')
      : `<p class="empty-state">${escapeHtml(emptyMessage)}</p>`;
  } catch (error) {
    container.innerHTML = `<p class="form-message error">${escapeHtml(error.message || 'Unable to load data.')}</p>`;
  }
}
