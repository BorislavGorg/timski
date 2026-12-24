// ==========================================================================
// Заеднички помошни функции: API, најава, навигација и UI компоненти.
// Се вчитува по js/icons.js, преводите (js/i18n.js) и js/avatar.js на секоја страница.
// ==========================================================================

/** Ознака на понудениот одговор: А Б В Г, односно A B C D. */
function letter(i) {
  return live(() => I18n.format('letters').split(' ')[i]);
}

/** Грешка со преведена порака (text е жив текст). */
class AppError extends Error {
  constructor(text) {
    super(String(text));
    this.text = text;
  }
}

/** Порака за корисникот од која било грешка. */
function errorText(e) {
  return e.text || e.message;
}

const Auth = {
  get token() { return localStorage.getItem('znajko.token'); },
  /** { username, role, avatar, language, theme } или null за гостин. */
  get user() {
    const raw = localStorage.getItem('znajko.user');
    return raw ? JSON.parse(raw) : null;
  },
  isLoggedIn() { return !!this.token; },
  save(resp) {
    localStorage.setItem('znajko.token', resp.token);
    this.saveUser(resp.user);
  },
  saveUser(user) {
    localStorage.setItem('znajko.user', JSON.stringify(user));
    // аватарот во менито и на сите места означени со data-my-avatar се менува веднаш
    document.querySelectorAll('[data-my-avatar]').forEach(el => {
      if (el.dataset.avatar === user.avatar) return;
      const next = avatarEl(user.avatar, el.className.replace(/^avatar ?/, ''));
      next.dataset.myAvatar = '';
      el.replaceWith(next);
    });
  },
  clear() {
    localStorage.removeItem('znajko.token');
    localStorage.removeItem('znajko.user');
    localStorage.removeItem(Preferences.PENDING);
  },
  loginUrl(next) {
    return 'login.html?next=' + encodeURIComponent(next || (location.pathname + location.search));
  },
  /** Ако корисникот не е најавен, го праќа на најава и потоа назад на оваа страница. */
  require() {
    if (!this.isLoggedIn()) {
      location.href = this.loginUrl();
      return false;
    }
    return true;
  }
};

/** Аватарот на најавениот корисник; се освежува сам кога ќе се смени. */
function myAvatar(cls) {
  const el = avatarEl(Auth.user && Auth.user.avatar, cls);
  el.dataset.myAvatar = '';
  return el;
}

/** fetch кон нашиот API. Враќа JSON или фрла AppError со пораката од серверот. */
async function api(path, { method = 'GET', body } = {}) {
  const headers = { 'Accept': 'application/json', 'Accept-Language': I18n.lang };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (Auth.token) headers['Authorization'] = 'Bearer ' + Auth.token;

  let res;
  try {
    res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  } catch (e) {
    const err = new AppError(t('error.network'));
    err.network = true;
    throw err;
  }
  if (res.status === 401 && Auth.token) {
    // токенот истекол
    Auth.clear();
    Auth.require();
    throw new AppError(t('error.sessionExpired'));
  }
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch (e) { data = null; }
  if (!res.ok) {
    const err = new AppError(data && data.error ? data.error : t('error.unknown', { status: res.status }));
    err.status = res.status;
    throw err;
  }
  return data;
}

// ------------------------------------------------------------------ јазик и тема во профилот

/**
 * Јазикот и темата важат веднаш на овој уред, а за најавен корисник се чуваат и во неговата сметка.
 * PENDING означува избор што уште не стигнал до серверот (на пр. немало интернет).
 */
const Preferences = {
  PENDING: 'znajko.prefsPending',

  setLanguage(lang) {
    if (lang === I18n.lang && I18n.chosen) return Promise.resolve();
    I18n.set(lang);
    localStorage.setItem('znajko.lang', lang);
    return this.push();
  },

  setTheme(theme) {
    Theme.set(theme);
    return this.push();
  },

  async push() {
    if (!Auth.isLoggedIn()) return;
    localStorage.setItem(this.PENDING, '1');
    const user = await api('/api/auth/me/preferences', { method: 'PATCH', body: { language: I18n.lang, theme: Theme.choice() } });
    localStorage.removeItem(this.PENDING);
    Auth.saveUser(user);
  },

  /** Изборот зачуван во сметката важи и на овој уред. Ако нема, се зачувува сегашниот. */
  async adopt(user) {
    if (localStorage.getItem(this.PENDING) || !user.language || !user.theme) return this.push();
    if (user.language !== I18n.lang || !I18n.chosen) {
      I18n.set(user.language);
      localStorage.setItem('znajko.lang', user.language);
    }
    if (user.theme !== Theme.choice()) Theme.set(user.theme);
  },

  /** При отворање страница: профилот може да е сменет на друг уред. */
  async sync() {
    if (!Auth.isLoggedIn()) return;
    let res;
    try {
      res = await fetch('/api/auth/me', { headers: { 'Authorization': 'Bearer ' + Auth.token } });
    } catch (e) {
      return;   // без интернет: останува зачуваното на уредот
    }
    if (res.status === 401) {
      // истечена најава: страницата се прикажува како за гостин (или бара најава)
      Auth.clear();
      location.reload();
      return;
    }
    if (!res.ok) return;
    const user = await res.json();
    Auth.saveUser(user);
    await this.adopt(user).catch(() => {});
  }
};

/** Мал помошник за креирање DOM елементи: h('div', {class: 'x'}, 'текст', дете...) */
function h(tag, attrs = {}, ...children) {
  const el = document.createElement(tag);
  for (const [key, value] of Object.entries(attrs || {})) {
    if (value === null || value === undefined || value === false) continue;
    if (key === 'class') el.className = value;
    else if (key.startsWith('on')) el.addEventListener(key.slice(2), value);
    else if (key === 'html') el.innerHTML = value;
    else setAttr(el, key, value);
  }
  for (const child of children.flat()) {
    if (child === null || child === undefined || child === false) continue;
    el.append(child instanceof Node ? child : textNode(child));
  }
  return el;
}

/**
 * Текст на прашање или одговор во кој може да има код: `x = 1` во редот, или блок меѓу три навалени наводници.
 * Без код е обичен текст. Секогаш се прикажува како текст, никогаш како HTML.
 */
function rich(value) {
  const text = loc(value);
  if (!String(text).includes('`')) return textNode(text);
  const el = h('span', { class: 'rich' });
  I18n.bind(el, text instanceof LiveText ? text : live(() => text), (node, current) => {
    node.replaceChildren(...current.split(/(```[\s\S]*?```|`[^`]+`)/).filter(Boolean).map(part => {
      if (part.startsWith('```')) return h('code', { class: 'code-block' }, part.slice(3, -3).replace(/^\n|\n$/g, ''));
      if (part.length > 2 && part.startsWith('`')) return h('code', {}, part.slice(1, -1));
      return part.replace(/^\n|\n$/g, '');
    }));
  });
  return el;
}

/** Истиот текст без ознаките за код, за читачи на екран и наслови. */
function plain(value) {
  const text = loc(value);
  return live(() => String(text).replace(/`/g, ''));
}

function param(name) {
  return new URLSearchParams(location.search).get(name);
}

function formatDuration(totalSeconds) {
  const s = Math.max(0, Math.round(totalSeconds || 0));
  return s < 60 ? t('time.seconds', { s }) : t('time.minutes', { m: Math.floor(s / 60), s: s % 60 });
}

// ------------------------------------------------------------------ известувања

function toast(message, type = 'info') {
  document.querySelectorAll('.toast').forEach(t => t.remove());
  const ic = type === 'error' ? 'alert' : type === 'success' ? 'checkCircle' : 'sparkles';
  const t = h('div', { class: 'toast toast-' + type, role: 'status' }, icon(ic, { size: 18 }), h('span', {}, message));
  document.body.append(t);
  setTimeout(() => t.classList.add('leaving'), 3200);
  setTimeout(() => t.remove(), 3600);
}

// ------------------------------------------------------------------ дијалог

/**
 * Модален дијалог: Escape и клик надвор го затвораат, а Tab останува внатре.
 * @param {{title: *, cls?: string, body: Node[], actions: (close: () => void) => Node[], onClose?: () => void}} opts
 */
function openDialog({ title, cls = '', body, actions, onClose }) {
  const opener = document.activeElement;
  let closed = false;
  const close = () => {
    if (closed) return;
    closed = true;
    document.removeEventListener('keydown', onKey, true);
    backdrop.remove();
    if (opener && opener.focus) opener.focus();
    if (onClose) onClose();
  };
  const panel = h('div', { class: 'dialog ' + cls, role: 'dialog', 'aria-modal': 'true', 'aria-label': title },
    h('div', { class: 'dialog-head' }, h('h2', {}, title),
      h('button', { type: 'button', class: 'icon-btn', onclick: close, 'aria-label': t('common.close') }, icon('x', { size: 20 }))),
    h('div', { class: 'dialog-body' }, body),
    h('div', { class: 'dialog-actions' }, actions(close)));
  const backdrop = h('div', { class: 'dialog-backdrop' }, panel);
  // влечење што почнало во дијалогот, а завршило надвор од него, не смее да го затвори
  backdrop.addEventListener('pointerdown', e => { if (e.target === backdrop) close(); });
  const onKey = e => {
    if (e.key === 'Escape') { e.stopPropagation(); close(); }
    if (e.key !== 'Tab') return;
    const items = [...panel.querySelectorAll('button, input, canvas[tabindex]')].filter(el => !el.disabled);
    const first = items[0], last = items[items.length - 1];
    if (e.shiftKey && document.activeElement === first) { e.preventDefault(); last.focus(); }
    else if (!e.shiftKey && document.activeElement === last) { e.preventDefault(); first.focus(); }
  };
  document.addEventListener('keydown', onKey, true);
  document.body.append(backdrop);
  return { close, focus: el => el.focus({ preventScroll: true }) };
}

// ------------------------------------------------------------------ навигација

/** Паѓачко мени: се затвора со клик надвор и со Escape. */
function dropdown(trigger, menu, cls = '') {
  const el = h('div', { class: 'dropdown ' + cls }, trigger, menu);
  const toggle = open => {
    el.classList.toggle('open', open);
    trigger.setAttribute('aria-expanded', String(open));
  };
  trigger.setAttribute('aria-haspopup', 'true');
  toggle(false);
  trigger.addEventListener('click', () => toggle(!el.classList.contains('open')));
  document.addEventListener('click', e => { if (!el.contains(e.target)) toggle(false); });
  el.addEventListener('keydown', e => {
    if (e.key === 'Escape' && el.classList.contains('open')) { toggle(false); trigger.focus(); }
  });
  return { el, close: () => toggle(false) };
}

/** Избор на јазик со знамиња. */
function languageMenu() {
  const flag = lang => h('img', { class: 'flag', src: LANGUAGES[lang].flag, alt: '', width: '22', height: '22' });
  const trigger = h('button', { type: 'button', class: 'lang-trigger', 'aria-label': t('lang.current', { name: live(() => LANGUAGES[I18n.lang].name) }) });
  const items = Object.entries(LANGUAGES).map(([lang, info]) => h('button', {
    type: 'button', class: 'dropdown-item', role: 'menuitemradio', lang, 'data-lang': lang,
    onclick: () => { menu.close(); trigger.focus(); Preferences.setLanguage(lang).catch(() => {}); }
  }, flag(lang), h('span', { class: 'grow' }, info.name), icon('check', { size: 16, stroke: 3, cls: 'tick' })));
  const menu = dropdown(trigger, h('div', { class: 'dropdown-menu lang-menu', role: 'menu', 'aria-label': t('lang.label') }, items), 'lang-dropdown');
  const render = () => {
    trigger.replaceChildren(flag(I18n.lang), h('span', { class: 'lang-code' }, LANGUAGES[I18n.lang].code), icon('chevronDown', { size: 14, cls: 'chev' }));
    items.forEach(el => el.setAttribute('aria-checked', String(el.dataset.lang === I18n.lang)));
  };
  I18n.onChange(render);
  render();
  return menu.el;
}

/** Прекинувач за светла/темна тема: сонце и месечина на лизгач. */
function themeToggle() {
  const label = () => t(Theme.current() === 'dark' ? 'theme.toLight' : 'theme.toDark');
  const btn = h('button', { type: 'button', class: 'theme-toggle', role: 'switch',
      'aria-label': live(() => String(label())), title: live(() => String(label())),
      onclick: () => Preferences.setTheme(Theme.current() === 'dark' ? 'light' : 'dark').catch(() => {}) },
    h('span', { class: 'stars' }),
    h('span', { class: 'thumb' }, icon('sun', { size: 15, stroke: 2.4 }), icon('moon', { size: 14, stroke: 2.4 })));
  const render = () => {
    btn.setAttribute('aria-checked', String(Theme.current() === 'dark'));
    btn.setAttribute('aria-label', String(label()));
    btn.title = String(label());
  };
  Theme.onChange(render);
  render();
  return btn;
}

/**
 * Заглавие со лого, навигација, јазик, тема и корисничко мени.
 * @param {{active?: string, minimal?: boolean}} opts active: courses | host | play
 */
function renderHeader({ active = '', minimal = false } = {}) {
  const user = Auth.user;
  const logo = h('a', { class: 'brand', href: 'index.html', 'aria-label': t('brand.home') },
    logoMark(34), h('span', { class: 'brand-name' }, t('brand')));
  const controls = [languageMenu(), themeToggle()];

  if (minimal) {
    document.body.prepend(h('header', { class: 'site-header minimal' },
      h('div', { class: 'container header-inner' }, logo,
        h('div', { class: 'header-right' },
          h('a', { class: 'btn btn-ghost btn-sm back-link', href: 'index.html', 'aria-label': t('nav.backToCourses') },
            icon('arrowLeft', { size: 16 }), h('span', {}, t('nav.backToCourses'))),
          controls))));
    return;
  }

  const link = (href, ic, label, key) => h('a', {
    href, class: 'nav-link' + (active === key ? ' active' : ''), 'aria-current': active === key ? 'page' : null
  }, icon(ic, { size: 18 }), h('span', {}, label));

  const nav = h('nav', { class: 'nav-links', 'aria-label': t('nav.main') },
    link('index.html', 'grid', t('common.courses'), 'courses'),
    link('host.html', 'radio', t('nav.live'), 'host'),
    link('play.html', 'hash', t('nav.join'), 'play'));

  let right;
  if (user) {
    const item = (href, ic, label) => h('a', { class: 'dropdown-item', href, role: 'menuitem' }, icon(ic, { size: 18 }), label);
    const menu = h('div', { class: 'dropdown-menu', role: 'menu' },
      h('div', { class: 'dropdown-head' },
        myAvatar('avatar-lg'),
        h('div', { class: 'grow' }, h('div', { class: 'strong ellipsis' }, user.username),
          h('div', { class: 'text-muted small' }, t(user.role === 'ADMIN' ? 'role.admin' : 'role.user')))),
      item('index.html', 'grid', t('nav.myCourses')),
      item('host.html', 'radio', t('nav.organize')),
      item('profile.html', 'settings', t('nav.profile')),
      h('div', { class: 'dropdown-divider' }),
      h('button', { type: 'button', class: 'dropdown-item danger', role: 'menuitem', onclick: () => { Auth.clear(); location.href = 'index.html'; } },
        icon('logOut', { size: 18 }), t('nav.logout')));
    const trigger = h('button', { type: 'button', class: 'user-trigger', 'aria-label': t('nav.userMenu', { name: user.username }) },
      myAvatar(),
      h('span', { class: 'user-name' }, user.username),
      icon('chevronDown', { size: 16, cls: 'chev' }));
    right = dropdown(trigger, menu, 'user-dropdown').el;
  } else {
    right = h('div', { class: 'auth-actions' },
      h('a', { class: 'btn btn-ghost btn-sm', href: Auth.loginUrl() }, t('nav.login')),
      h('a', { class: 'btn btn-primary btn-sm', href: 'login.html?mode=register' }, t('nav.register')));
  }

  const toggle = h('button', { type: 'button', class: 'nav-toggle', 'aria-label': t('nav.menu'), 'aria-expanded': 'false' }, icon('menu', { size: 22 }));
  const header = h('header', { class: 'site-header' },
    h('div', { class: 'container header-inner' }, logo, nav, h('div', { class: 'header-right' }, controls, right, toggle)));
  toggle.addEventListener('click', () => {
    const open = header.classList.toggle('nav-open');
    toggle.setAttribute('aria-expanded', String(open));
  });
  document.body.prepend(header);
}

/** Ги заменува <span data-icon="име" data-size="20"> со SVG икони. */
function hydrateIcons(root = document) {
  root.querySelectorAll('[data-icon]').forEach(el => {
    el.replaceWith(icon(el.dataset.icon, { size: Number(el.dataset.size) || 20, cls: el.className }));
  });
}

/** Заеднички почеток за секоја страница: заглавие, икони, преводи и (по избор) подножје. */
function initPage({ active = '', minimal = false, footer = false } = {}) {
  renderHeader({ active, minimal });
  hydrateIcons();
  hydrateTexts();
  if (footer) renderFooter();
  Preferences.sync();
}

function renderFooter() {
  document.body.append(h('footer', { class: 'site-footer' },
    h('div', { class: 'container footer-inner' },
      h('div', { class: 'brand small' }, logoMark(26), h('span', { class: 'brand-name' }, t('brand'))),
      h('p', { class: 'text-muted small' }, t('footer.text')),
      h('nav', { class: 'footer-links' },
        h('a', { href: 'index.html' }, t('common.courses')),
        h('a', { href: 'host.html' }, t('nav.live')),
        h('a', { href: 'play.html' }, t('footer.join'))))));
}

// ------------------------------------------------------------------ курсеви и нивоа

const COURSE_TONES = ['indigo', 'amber', 'sky', 'rose', 'teal', 'violet'];
const EMOJI_ICONS = {
  '⚽': 'ball', '🏀': 'ball', '🎾': 'ball', '🌍': 'globe', '🌎': 'globe', '🌏': 'globe', '🗺️': 'globe',
  '☀️': 'sun', '☀': 'sun', '🔬': 'flask', '🧪': 'flask', '🎵': 'music', '🎬': 'music', '💻': 'code',
  '🏛️': 'landmark', '📜': 'landmark', '🏆': 'trophy', '🎨': 'palette', '🎭': 'palette'
};
const ICON_TONES = {
  ball: 'amber', globe: 'sky', sun: 'rose', flask: 'teal', code: 'indigo', landmark: 'violet',
  basketball: 'rose', tennis: 'teal', building: 'indigo', mountain: 'teal', map: 'sky', palette: 'rose',
  atom: 'indigo', leaf: 'success', castle: 'amber', scroll: 'sky', music: 'violet', book: 'indigo',
  // курсеви и квизови од проширениот каталог
  trophy: 'amber', medal: 'sky', flame: 'orange', shield: 'rose', bulb: 'amber', user: 'sky', gear: 'orange',
  sparkles: 'violet', award: 'amber', mask: 'fuchsia', cpu: 'indigo', monitor: 'sky', terminal: 'success',
  coffee: 'orange', browser: 'sky', database: 'teal', branch: 'violet', network: 'indigo', layers: 'violet',
  dna: 'fuchsia', brain: 'fuchsia', target: 'rose', barChart: 'success', robot: 'sky', scale: 'amber',
  sigma: 'violet', hash: 'indigo', variable: 'rose', ruler: 'teal', triangle: 'orange', wave: 'sky', dice: 'fuchsia',
  magnet: 'rose', thermometer: 'orange', eye: 'teal', grid: 'indigo', hexagon: 'success', heart: 'rose',
  microscope: 'violet', virus: 'teal', rocket: 'indigo', telescope: 'violet', planet: 'orange', star: 'amber',
  paw: 'orange', tree: 'success', cloud: 'sky', recycle: 'teal', temple: 'amber', flag: 'rose', film: 'fuchsia',
  tv: 'sky', headphones: 'rose', gamepad: 'violet', car: 'rose', key: 'amber', battery: 'success', route: 'teal',
  wrench: 'orange', zap: 'amber', chip: 'violet', windmill: 'success', phone: 'sky', briefcase: 'teal',
  megaphone: 'fuchsia', wallet: 'success', speech: 'sky', check: 'success', pen: 'rose', message: 'violet',
  puzzle: 'fuchsia', shapes: 'orange'
};

/**
 * Икона и боја за курс или квиз, изведени од нивната икона во базата (со резерва по редослед).
 * Иконата е име од icons.js (на пр. „mountain“) или емоџи (на пр. „⚽“).
 */
function courseVisual(item, index = 0) {
  const key = (item.icon || '').trim();
  const ic = ICONS[key] ? key : (EMOJI_ICONS[key] || 'book');
  return { icon: ic, tone: ICON_TONES[ic] || COURSE_TONES[index % COURSE_TONES.length] };
}

function courseIcon(item, index, size = 'md') {
  const v = courseVisual(item, index);
  return h('div', { class: 'course-icon tone-' + v.tone + ' size-' + size }, icon(v.icon, { size: size === 'lg' ? 34 : size === 'sm' ? 20 : 26 }));
}

function courseUrl(topic) {
  return 'course.html?course=' + encodeURIComponent(topic.slug || topic.id);
}

/** Страница на еден квиз во курсот (Курс → Квиз → Нивоа). */
function quizUrl(topic, quiz) {
  return courseUrl(topic) + '&quiz=' + encodeURIComponent(quiz.slug || quiz.id);
}

/** Квизовите на курсот, по редослед. */
function topicQuizzes(topic) {
  return topic.quizzes || [];
}

/** Нивоата на квизот, подредени по број. */
function quizLevels(quiz) {
  return [...(quiz.levels || [])].sort((a, b) => a.number - b.number);
}

/** Сите нивоа од сите квизови на курсот. */
function topicLevels(topic) {
  return topicQuizzes(topic).flatMap(quizLevels);
}

/** Тежина на нивото според неговата позиција во квизот: easy | medium | hard. */
function levelTier(level, count) {
  const ratio = level.number / Math.max(1, count);
  return ratio <= 0.34 ? 'easy' : ratio <= 0.67 ? 'medium' : 'hard';
}

function difficultyMeter(level, count) {
  const total = Math.min(Math.max(count, 3), 5);
  const filled = Math.max(1, Math.round(level.number / Math.max(1, count) * total));
  const label = t('difficulty.' + levelTier(level, count));
  const bars = [];
  for (let i = 0; i < total; i++) bars.push(h('span', { class: i < filled ? 'on' : '' }));
  return h('div', { class: 'difficulty tier-' + levelTier(level, count), title: t('difficulty.title', { label }) },
    h('span', { class: 'bars' }, bars), h('span', { class: 'label' }, label));
}

function levelSummary(level, count) {
  return t('levelSummary.' + levelTier(level, count));
}

// ------------------------------------------------------------------ состојби

function skeletonCards(n, cls = '') {
  return h('div', { class: 'skeleton-grid ' + cls }, Array.from({ length: n }, () =>
    h('div', { class: 'card skeleton-card' },
      h('div', { class: 'skeleton sk-icon' }), h('div', { class: 'skeleton sk-line w-60' }),
      h('div', { class: 'skeleton sk-line w-90' }), h('div', { class: 'skeleton sk-line w-40' }))));
}

function emptyState({ ic = 'inbox', title, text, action }) {
  return h('div', { class: 'state-box' },
    h('div', { class: 'state-icon' }, icon(ic, { size: 28 })),
    h('h3', {}, title),
    text ? h('p', { class: 'text-muted' }, text) : null,
    action || null);
}

function errorState(message, onRetry) {
  return h('div', { class: 'state-box error' },
    h('div', { class: 'state-icon' }, icon('wifiOff', { size: 28 })),
    h('h3', {}, t('error.load')),
    h('p', { class: 'text-muted' }, message),
    onRetry ? h('button', { class: 'btn btn-secondary', onclick: onRetry }, icon('refresh', { size: 18 }), t('common.retry')) : null);
}

function loadingBlock(text = t('common.loading')) {
  return h('div', { class: 'loading-block' }, h('div', { class: 'spinner' }), h('p', { class: 'text-muted' }, text));
}

// ------------------------------------------------------------------ кругови и тајмери

/** Кружен индикатор на напредок (0–100). */
function progressRing(percent, { size = 132, stroke = 12, cls = '', label } = {}) {
  const r = (size - stroke) / 2;
  const c = 2 * Math.PI * r;
  const p = Math.max(0, Math.min(100, percent));
  const wrap = h('div', { class: 'ring ' + cls, style: 'width:' + size + 'px;height:' + size + 'px' });
  wrap.innerHTML = '<svg width="' + size + '" height="' + size + '" viewBox="0 0 ' + size + ' ' + size + '">'
    + '<circle class="ring-track" cx="' + size / 2 + '" cy="' + size / 2 + '" r="' + r + '" stroke-width="' + stroke + '" fill="none"/>'
    + '<circle class="ring-value" cx="' + size / 2 + '" cy="' + size / 2 + '" r="' + r + '" stroke-width="' + stroke
    + '" fill="none" stroke-linecap="round" stroke-dasharray="' + c + '" stroke-dashoffset="' + c + '"'
    + ' transform="rotate(-90 ' + size / 2 + ' ' + size / 2 + ')"/></svg>';
  wrap.append(h('div', { class: 'ring-label' }, label !== undefined ? label : Math.round(p) + '%'));
  requestAnimationFrame(() => requestAnimationFrame(() => {
    wrap.querySelector('.ring-value').style.strokeDashoffset = c * (1 - p / 100);
  }));
  return wrap;
}

/** Кружен тајмер. update(ratio, секунди) го освежува. */
function timerRing(size = 64) {
  const stroke = 6;
  const r = (size - stroke) / 2;
  const c = 2 * Math.PI * r;
  const el = h('div', { class: 'timer-ring', style: 'width:' + size + 'px;height:' + size + 'px', role: 'timer' });
  el.innerHTML = '<svg width="' + size + '" height="' + size + '" viewBox="0 0 ' + size + ' ' + size + '">'
    + '<circle class="ring-track" cx="' + size / 2 + '" cy="' + size / 2 + '" r="' + r + '" stroke-width="' + stroke + '" fill="none"/>'
    + '<circle class="ring-value" cx="' + size / 2 + '" cy="' + size / 2 + '" r="' + r + '" stroke-width="' + stroke
    + '" fill="none" stroke-linecap="round" stroke-dasharray="' + c + '" transform="rotate(-90 ' + size / 2 + ' ' + size / 2 + ')"/></svg>';
  const label = h('span', { class: 'timer-label' });
  el.append(label);
  const arc = el.querySelector('.ring-value');
  return {
    el,
    update(ratio, seconds) {
      arc.style.strokeDashoffset = c * (1 - ratio);
      label.textContent = seconds;
      el.classList.toggle('warn', ratio < 0.5 && ratio >= 0.2);
      el.classList.toggle('danger', ratio < 0.2);
    }
  };
}

/** Брои наназад до endsAt (ms) и го ажурира тајмерот (timerRing или null). */
function startTimer(ring, endsAt, totalMs, onEnd) {
  let done = false;
  function tick() {
    const left = Math.max(0, endsAt - Date.now());
    if (ring) ring.update(left / totalMs, Math.ceil(left / 1000));
    if (left <= 0 && !done) {
      done = true;
      clearInterval(id);
      if (onEnd) onEnd();
    }
  }
  const id = setInterval(tick, 200);
  tick();
  return () => { done = true; clearInterval(id); };
}

// ------------------------------------------------------------------ преглед на прашања

/** Преглед на едно прашање по завршување (соло и во живо), со копче за Знајко. */
function reviewItem(item, onAsk) {
  const status = item.correct ? 'correct' : (item.selectedOptionId ? 'wrong' : 'timeout');
  const statusIcon = { correct: 'check', wrong: 'x', timeout: 'hourglass' }[status];
  const statusText = t('review.' + status);
  const options = item.options.map(o => {
    const chosen = o.id === item.selectedOptionId;
    const cls = o.correct ? 'is-correct' : chosen ? 'is-wrong' : '';
    return h('li', { class: cls },
      h('span', { class: 'opt-mark' }, o.correct ? icon('check', { size: 14, stroke: 3 }) : chosen ? icon('x', { size: 14, stroke: 3 }) : null),
      h('span', { class: 'opt-text' }, rich(o.text)),
      chosen ? h('span', { class: 'opt-tag' }, t('review.yourAnswer')) : null);
  });
  return h('article', { class: 'card review-item status-' + status },
    h('header', { class: 'review-head' },
      h('span', { class: 'status-dot' }, icon(statusIcon, { size: 16, stroke: 2.5 })),
      h('span', { class: 'review-num' }, t('common.question', { n: item.index })),
      item.category ? h('span', { class: 'badge badge-soft' }, loc(item.category)) : null,
      h('span', { class: 'spacer' }),
      h('span', { class: 'badge ' + (status === 'correct' ? 'badge-success' : status === 'wrong' ? 'badge-danger' : 'badge-neutral') },
        status === 'correct' ? live(() => '+' + t('unit.points', { n: item.points })) : statusText)),
    h('h4', { class: 'review-q' }, rich(item.text)),
    h('ul', { class: 'review-options' }, options),
    item.explanation ? h('div', { class: 'callout' }, icon('bulb', { size: 18 }), h('p', {}, rich(item.explanation))) : null,
    onAsk ? h('div', { class: 'review-actions' },
      h('button', { class: 'btn btn-soft btn-sm', onclick: () => onAsk(item) }, icon('sparkles', { size: 16 }), t('common.askZnajko'))) : null);
}
