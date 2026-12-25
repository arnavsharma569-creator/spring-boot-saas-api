async function buildNavbar() {
  const root = document.getElementById('navbar');
  if (!root) return;
  let user = null;
  if (isLoggedIn()) {
    try { user = await getCurrentUser(); }
    catch (_) { localStorage.removeItem('accessToken'); localStorage.removeItem('slotwiseUser'); }
  }
  const links = [
    ['Home', 'index.html']
  ];
  if (user) {
    links.push(['Browse services', 'services.html'], ['Dashboard', 'dashboard.html']);
    if (user.roles.includes('ROLE_ADMIN')) {
      links.push(['Applications', 'provider-applications.html']);
    } else if (user.roles.includes('ROLE_PROVIDER') && user.providerStatus === 'APPROVED') {
      links.push(['My services', 'my-services.html'], ['Availability', 'availability.html'], ['Bookings', 'provider-bookings.html']);
    } else if (user.roles.includes('ROLE_CUSTOMER')) {
      links.push(['My bookings', 'my-bookings.html']);
      if (user.providerStatus !== 'PENDING' && user.providerStatus !== 'APPROVED') {
        links.push(['Become a provider', 'apply-provider.html']);
      }
    }
  } else {
    links.push(['Log in', 'login.html'], ['Sign up', 'signup.html']);
  }
  root.innerHTML = `<nav class="site-nav"><a class="nav-logo" href="index.html">slotwise<span>.</span></a>
    <button class="nav-toggle" type="button" aria-label="Toggle navigation" aria-expanded="false">☰</button>
    <div class="nav-links">${links.map(([label, href]) => `<a href="${href}">${label}</a>`).join('')}
    ${user ? '<button class="nav-logout" id="logoutLink" type="button">Log out</button>' : ''}</div></nav>`;
  root.querySelector('.nav-toggle')?.addEventListener('click', e => {
    const nav = root.querySelector('.nav-links');
    nav.classList.toggle('is-open');
    e.currentTarget.setAttribute('aria-expanded', String(nav.classList.contains('is-open')));
  });
  root.querySelector('#logoutLink')?.addEventListener('click', logout);
}
document.addEventListener('DOMContentLoaded', buildNavbar);
