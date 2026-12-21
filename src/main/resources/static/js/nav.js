async function buildNavbar() {
  const navbar = document.getElementById('navbar');
  if (!navbar) return;
  let user = null;
  if (isLoggedIn()) {
    try { user = await getCurrentUser(); }
    catch (_) { localStorage.removeItem('accessToken'); localStorage.removeItem('slotwiseUser'); }
  }

  let roleLinks = '';
  if (user?.roles?.includes('ROLE_ADMIN')) {
    roleLinks = '<li><a href="provider-applications.html">Provider Applications</a></li>';
  } else if (user?.roles?.includes('ROLE_PROVIDER') && user.providerStatus === 'APPROVED') {
    roleLinks = '<li><a href="my-services.html">My Services</a></li>' +
      '<li><a href="availability.html">Availability</a></li>' +
      '<li><a href="provider-bookings.html">Bookings</a></li>';
  } else if (user?.roles?.includes('ROLE_CUSTOMER')) {
    roleLinks = '<li><a href="apply-provider.html">Become a Provider</a></li>' +
      '<li><a href="my-bookings.html">My Bookings</a></li>';
  }

  const accountLinks = user
    ? `<li><a href="dashboard.html">Dashboard</a></li>${roleLinks}<li><a href="#" id="logoutLink">Logout</a></li>`
    : '<li><a href="login.html">Log in</a></li><li><a href="signup.html" class="nav-btn">Sign up</a></li>';
  navbar.innerHTML = `<nav><a href="index.html" class="nav-logo">Slotwise</a><ul><li><a href="index.html">Home</a></li><li><a href="services.html">Browse Services</a></li>${accountLinks}</ul></nav>`;
  document.getElementById('logoutLink')?.addEventListener('click', event => {
    event.preventDefault(); logout();
  });
}
document.addEventListener('DOMContentLoaded', buildNavbar);
