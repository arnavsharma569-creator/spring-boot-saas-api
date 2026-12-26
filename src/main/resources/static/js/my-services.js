let editingServiceId = null;

document.addEventListener('DOMContentLoaded', async () => {
  const form = document.getElementById('serviceForm');
  form?.addEventListener('submit', async e => {
    e.preventDefault();
    const payload = {name:form.elements.name.value.trim(), description:form.elements.description.value.trim(), price:Number(form.elements.price.value), durationMinutes:Number(form.elements.durationMinutes.value)};
    const msg = document.getElementById('serviceMessage');
    try {
      const endpoint = editingServiceId ? `/api/services/${editingServiceId}` : '/api/services';
      const method = editingServiceId ? 'PUT' : 'POST';
      const r = await fetchProtected(endpoint, {method, body:JSON.stringify(payload)});
      if (!r.ok) throw new Error(await readApiError(r));
      msg.textContent = editingServiceId ? 'Service updated successfully.' : 'Service created successfully.';
      msg.className = 'form-message success';
      resetServiceForm();
      await loadMyServices();
    } catch (err) { msg.textContent = err.message; msg.className = 'form-message error'; }
  });
  document.getElementById('cancelServiceEdit')?.addEventListener('click', resetServiceForm);
  await loadMyServices();
});

function resetServiceForm() {
  editingServiceId = null;
  const form = document.getElementById('serviceForm');
  form?.reset();
  document.getElementById('serviceFormHeading').textContent = 'Create a service';
  document.getElementById('serviceSubmit').textContent = 'Create service';
  document.getElementById('cancelServiceEdit').hidden = true;
}

async function loadMyServices() {
  await loadList('/api/services/mine', 'servicesList', s => `<article class="list-card"><div><h2>${escapeHtml(s.name)}</h2><p>${escapeHtml(s.description || '')}</p><p>$${escapeHtml(s.price)} · ${escapeHtml(s.durationMinutes)} minutes · ${s.active ? 'Active' : 'Inactive'}</p></div><div class="list-actions"><button class="btn-small" data-edit-service="${s.id}" data-name="${escapeHtml(s.name)}" data-description="${escapeHtml(s.description || '')}" data-price="${s.price}" data-duration="${s.durationMinutes}">Edit</button>${s.active ? `<button class="btn-small btn-danger" data-deactivate="${s.id}">Deactivate</button>` : ''}</div></article>`, 'You have not created any services yet.');
  document.querySelectorAll('[data-edit-service]').forEach(button => button.addEventListener('click', () => {
    editingServiceId = Number(button.dataset.editService);
    const form = document.getElementById('serviceForm');
    form.elements.name.value = button.dataset.name;
    form.elements.description.value = button.dataset.description;
    form.elements.price.value = button.dataset.price;
    form.elements.durationMinutes.value = button.dataset.duration;
    document.getElementById('serviceFormHeading').textContent = 'Edit service';
    document.getElementById('serviceSubmit').textContent = 'Save changes';
    document.getElementById('cancelServiceEdit').hidden = false;
    form.scrollIntoView({behavior:'smooth', block:'start'});
  }));
  document.querySelectorAll('[data-deactivate]').forEach(button => button.addEventListener('click', async () => {
    if (!confirm('Deactivate this service?')) return;
    const r = await fetchProtected(`/api/services/${button.dataset.deactivate}`, {method:'DELETE'});
    if (!r.ok) alert(await readApiError(r)); else loadMyServices();
  }));
}
