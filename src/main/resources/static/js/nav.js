function buildNavbar() {
  const loggedIn = isLoggedIn();
  const links = loggedIn
    ? `<li><a href="index.html">Home</a></li>
       <li><a onclick="logout()" class="btn-primary nav-btn">Logout</a></li>`
    : `<li><a href="index.html">Home</a></li>
       <li><a href="login.html">Log in</a></li>
       <li><a href="signup.html" class="btn-primary nav-btn">Sign up</a></li>`;

  const navbar = document.getElementById('navbar');
  if (navbar) {
    navbar.innerHTML = `<nav><a href="index.html" class="nav-logo">Slotwise</a><ul>${links}</ul></nav>`;
  }
}

document.addEventListener('DOMContentLoaded', buildNavbar);
