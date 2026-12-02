// Đánh dấu menu theo địa chỉ trang; Bootstrap giữ việc đóng/mở menu.
(() => {
  const nav = document.querySelector('.vh-navbar');
  if (!nav) return;
  const clean = path => path.replace(/;jsessionid=[^/;]*/gi, '').replace(/\/+$/, '') || '/';
  const current = clean(window.location.pathname);
  const home = clean(new URL(nav.querySelector('.navbar-brand').href).pathname);
  const links = [...nav.querySelectorAll('a.nav-link, a.btn')];
  let chosen = null;
  let longest = -1;
  for (const link of links) {
    const rawPath = clean(new URL(link.href).pathname);
    const path = /\/(admin|org|volunteer)\/home$/.test(rawPath) ? rawPath.slice(0, -5) : rawPath;
    const matches = current === path || (path !== home && current.startsWith(path + '/'));
    if (matches && path.length > longest) { chosen = link; longest = path.length; }
  }
  if (chosen) { chosen.classList.add('active'); chosen.setAttribute('aria-current', 'page'); }
  const toggle = nav.querySelector('.navbar-toggler');
  const menu = nav.querySelector('.navbar-collapse');
  menu.addEventListener('show.bs.collapse', () => toggle.setAttribute('aria-label', 'Đóng menu điều hướng'));
  menu.addEventListener('hide.bs.collapse', () => toggle.setAttribute('aria-label', 'Mở menu điều hướng'));
})();
