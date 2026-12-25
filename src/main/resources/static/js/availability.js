let editingAvailabilityId = null;

document.addEventListener('DOMContentLoaded', async () => {
  const form = document.getElementById('availabilityForm');
  form?.addEventListener('submit', async e => {
    e.preventDefault();
    const msg = document.getElementById('availabilityMessage');
    try {
      const payload = {dayOfWeek:form.elements.dayOfWeek.value, startTime:form.elements.startTime.value, endTime:form.elements.endTime.value};
      const endpoint = editingAvailabilityId ? `/api/availability/${editingAvailabilityId}` : '/api/availability';
      const method = editingAvailabilityId ? 'PUT' : 'POST';
      const r = await fetchProtected(endpoint, {method, body:JSON.stringify(payload)});
      if (!r.ok) throw new Error(await readApiError(r));
      msg.textContent = editingAvailabilityId ? 'Availability updated.' : 'Availability saved.';
      msg.className = 'form-message success';
      resetAvailabilityForm();
      await loadMyAvailability();
    } catch (err) { msg.textContent = err.message; msg.className = 'form-message error'; }
  });
  document.getElementById('cancelAvailabilityEdit')?.addEventListener('click', resetAvailabilityForm);
  const slotForm = document.getElementById('slotGenerationForm');
  slotForm?.addEventListener('submit', async e => {
    e.preventDefault();
    const msg = document.getElementById('slotMessage');
    try {
      const id = Number(slotForm.elements.serviceId.value);
      const payload = {dateFrom:slotForm.elements.dateFrom.value, dateTo:slotForm.elements.dateTo.value};
      const r = await fetchProtected(`/api/services/${id}/slots/generate`, {method:'POST', body:JSON.stringify(payload)});
      if (!r.ok) throw new Error(await readApiError(r));
      const data = await r.json(); msg.textContent = `${data.createdSlots} slots generated.`; msg.className = 'form-message success';
    } catch (err) { msg.textContent = err.message; msg.className = 'form-message error'; }
  });
  await Promise.all([loadMyAvailability(), fillServiceSelect()]);
});

function resetAvailabilityForm() {
  editingAvailabilityId = null;
  document.getElementById('availabilityForm')?.reset();
  document.getElementById('availabilitySubmit').textContent = 'Save hours';
  document.getElementById('cancelAvailabilityEdit').hidden = true;
}

async function loadMyAvailability() {
  await loadList('/api/availability/mine', 'availabilityList', a => `<article class="list-card"><div><h2>${escapeHtml(a.dayOfWeek)}</h2><p>${escapeHtml(a.startTime)} – ${escapeHtml(a.endTime)}</p></div><div class="list-actions"><button class="btn-small" data-edit-availability="${a.id}" data-day="${a.dayOfWeek}" data-start="${a.startTime}" data-end="${a.endTime}">Edit</button></div></article>`, 'No weekly availability added yet.');
  document.querySelectorAll('[data-edit-availability]').forEach(button => button.addEventListener('click', () => {
    editingAvailabilityId = Number(button.dataset.editAvailability);
    const form = document.getElementById('availabilityForm');
    form.elements.dayOfWeek.value = button.dataset.day;
    form.elements.startTime.value = button.dataset.start;
    form.elements.endTime.value = button.dataset.end;
    document.getElementById('availabilitySubmit').textContent = 'Update hours';
    document.getElementById('cancelAvailabilityEdit').hidden = false;
    form.scrollIntoView({behavior:'smooth', block:'start'});
  }));
}

async function fillServiceSelect() {
  const select = document.getElementById('serviceId'); if (!select) return;
  try {
    const r = await fetchProtected('/api/services/mine'); if (!r.ok) throw new Error(await readApiError(r));
    const services = await r.json();
    select.innerHTML = services.filter(s => s.active).map(s => `<option value="${s.id}">${escapeHtml(s.name)}</option>`).join('');
    if (!select.options.length) select.innerHTML = '<option value="">Create an active service first</option>';
  } catch (e) { select.innerHTML = `<option value="">${escapeHtml(e.message)}</option>`; }
}
