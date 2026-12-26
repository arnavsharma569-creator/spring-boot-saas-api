document.addEventListener('DOMContentLoaded', () => {
  if (!isLoggedIn()) { location.replace('login.html'); return; }
  const dateInput = document.getElementById('browseDate');
  if (dateInput) {
    const today = new Date(Date.now() + 24 * 60 * 60 * 1000); // open on tomorrow so there is always something to book
    dateInput.value = `${today.getFullYear()}-${String(today.getMonth()+1).padStart(2,'0')}-${String(today.getDate()).padStart(2,'0')}`;
    dateInput.addEventListener('change', loadServices);
  }
  loadServices();
});

async function loadServices() {
  const grid = document.getElementById('servicesGrid');
  const date = document.getElementById('browseDate')?.value;
  if (!grid || !date) return;
  grid.innerHTML = '<p>Loading services and appointment times…</p>';
  try {
    const response = await fetchProtected('/api/services');
    if (!response.ok) throw new Error(`Unable to load services (${response.status}).`);
    const services = await response.json();
    if (!services.length) {
      grid.innerHTML = '<div class="empty-state"><h2>No services available yet</h2><p>Approved providers have not published any services.</p></div>';
      return;
    }
    const cards = await Promise.all(services.map(async service => {
      const r = await fetchProtected(`/api/services/${service.id}/slots?from=${encodeURIComponent(date)}&to=${encodeURIComponent(date)}`);
      if (!r.ok) throw new Error(`Could not load slots for ${service.name}.`);
      const slots = await r.json();
      const time = value => new Date(value).toLocaleTimeString([], {hour:'numeric', minute:'2-digit'});
      const choices = slots.sort((x, y) => x.startTime.localeCompare(y.startTime)).map(slot => {
        const available = slot.status === 'AVAILABLE' && new Date(slot.startTime) > new Date();
        const label = `${time(slot.startTime)} to ${time(slot.endTime)}${available ? ', book' : ', not available'}`;
        return `<button class="slot" data-book-slot="${slot.id}" aria-label="${label}" title="${label}" ${available ? '' : 'disabled'}>${time(slot.startTime)}</button>`;
      }).join('');
      return `<article class="service-card"><h2>${escapeHtml(service.name)}</h2><p>with ${escapeHtml(service.providerUsername || 'a Slotwise provider')}</p><p>${escapeHtml(service.description || '')}</p><div class="service-meta"><strong>$${escapeHtml(service.price)}</strong><span>${escapeHtml(service.durationMinutes)} minutes</span></div>${choices ? `<div class="slot-grid">${choices}</div>` : '<p>No times on this date. Try another day.</p>'}</article>`;
    }));
    grid.innerHTML = cards.join('');
    grid.querySelectorAll('[data-book-slot]').forEach(button => button.addEventListener('click', () => bookSlot(Number(button.dataset.bookSlot), button)));
  } catch (error) {
    console.error(error);
    grid.innerHTML = `<div class="empty-state"><h2>Unable to load appointments</h2><p>${escapeHtml(error.message)}</p><button class="btn-primary" onclick="loadServices()">Try again</button></div>`;
  }
}

async function bookSlot(slotId, button) {
  const message = document.getElementById('browseMessage');
  if (typeof isLoggedIn === 'function' && !isLoggedIn()) {
    location.href = 'login.html';
    return;
  }
  button.disabled = true;
  try {
    const response = await fetchProtected('/api/bookings', {method:'POST', body:JSON.stringify({slotId})});
    if (!response.ok) throw new Error(await readApiError(response));
    message.textContent = 'Appointment booked successfully. You can view it under My bookings.';
    message.className = 'form-message success';
    await loadServices();
  } catch (error) {
    message.textContent = error.message;
    message.className = 'form-message error';
    button.disabled = false;
  }
}
