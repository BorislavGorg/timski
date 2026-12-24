// ==========================================================================
// Светла и темна тема. Се вчитува во <head>, пред содржината, за страницата
// никогаш да не блесне во погрешна тема. Боите се во css/style.css.
// ==========================================================================

const Theme = (() => {
  const KEY = 'znajko.theme';
  const OPTIONS = ['light', 'dark', 'system'];
  const root = document.documentElement;
  const system = window.matchMedia('(prefers-color-scheme: dark)');
  const listeners = [];

  /** Изборот на корисникот; додека не избере, важи темата на уредот. */
  function choice() {
    const saved = localStorage.getItem(KEY);
    return OPTIONS.includes(saved) ? saved : 'system';
  }

  /** Темата што навистина се прикажува: light или dark. */
  function current() {
    const c = choice();
    return c === 'system' ? (system.matches ? 'dark' : 'light') : c;
  }

  function apply(animate) {
    const theme = current();
    if (root.dataset.theme !== theme) {
      if (animate) {
        root.classList.add('theme-anim');
        clearTimeout(apply.timer);
        apply.timer = setTimeout(() => root.classList.remove('theme-anim'), 450);
      }
      root.dataset.theme = theme;
    }
    listeners.forEach(fn => fn(theme));
  }

  function set(value) {
    localStorage.setItem(KEY, value);
    apply(true);
  }

  system.addEventListener('change', () => apply(true));
  // избор во друг таб на истиот прелистувач
  window.addEventListener('storage', e => { if (e.key === KEY) apply(true); });
  apply(false);

  return { choice, current, set, onChange: fn => listeners.push(fn) };
})();
