// ==========================================================================
// Преводи: македонски и англиски.
//
//   t('home.how')                        текст од речникот (js/i18n/mk.js, en.js)
//   t('unit.levels', { n: 3 })           параметри и множина
//   loc(topic.name)                      содржина од серверот: { mk: '...', en: '...' }
//   live(() => loc(a) + ' · ' + loc(b))  составен текст
//
// Сите три враќаат „жив“ текст. Кога h() ќе го стави во страницата, при промена на јазикот
// се менува само тој текст, на место: без освежување, без прекин на квизот или тајмерот.
// ==========================================================================

const LANGUAGES = {
  mk: { name: 'Македонски', code: 'MK', flag: 'img/flags/mk.svg' },
  en: { name: 'English', code: 'EN', flag: 'img/flags/gb.svg' }
};

/** Текст што се пресметува на тековниот јазик. */
class LiveText {
  constructor(read) { this.read = read; }
  toString() { return this.read(); }
}

const I18n = (() => {
  const KEY = 'znajko.lang';
  const plurals = { mk: new Intl.PluralRules('mk'), en: new Intl.PluralRules('en') };
  const listeners = [];
  let bindings = [];
  let title = null;
  let lang = LANGUAGES[localStorage.getItem(KEY)] ? localStorage.getItem(KEY) : 'mk';
  document.documentElement.lang = lang;

  function format(key, params) {
    const entry = window.ZNAJKO_TEXTS[lang][key];
    if (entry === undefined) {
      console.error('Нема превод за „' + key + '“ (' + lang + ')');
      return key;
    }
    const text = typeof entry === 'string' ? entry : entry[plurals[lang].select(params.n)] || entry.other;
    return text.replace(/\{(\w+)\}/g, (_, name) => String(loc(params[name])));
  }

  /** Го врзува текстот со јазол или атрибут; target е WeakRef за отстранетите елементи да се ослободат. */
  function bind(target, text, write) {
    write(target, String(text));
    bindings.push({ target: new WeakRef(target), text, write });
    if (bindings.length > 4000) bindings = bindings.filter(b => b.target.deref());
  }

  function apply() {
    document.documentElement.lang = lang;
    bindings = bindings.filter(b => {
      const target = b.target.deref();
      if (target) b.write(target, String(b.text));
      return !!target;
    });
    if (title) document.title = String(title);
    listeners.forEach(fn => fn(lang));
  }

  function set(value) {
    if (!LANGUAGES[value] || value === lang) return;
    lang = value;
    localStorage.setItem(KEY, lang);
    apply();
  }

  window.addEventListener('storage', e => {
    if (e.key === KEY && LANGUAGES[e.newValue] && e.newValue !== lang) { lang = e.newValue; apply(); }
  });

  return {
    get lang() { return lang; },
    /** Дали корисникот сам избрал јазик на овој уред. */
    get chosen() { return !!localStorage.getItem(KEY); },
    set, format, bind,
    onChange: fn => listeners.push(fn),
    setTitle(text) { title = text; document.title = String(text); }
  };
})();

function t(key, params = {}) {
  return new LiveText(() => I18n.format(key, params));
}

/** Содржина на двата јазика → жив текст. Обичен текст (на пр. прекар) се враќа непроменет. */
function loc(value) {
  return value && typeof value === 'object' && 'mk' in value ? new LiveText(() => value[I18n.lang] || value.mk) : value;
}

function live(read) {
  return new LiveText(read);
}

/** Спојува текстови на тековниот јазик: joinTexts(' · ', topic.name, quiz.name). */
function joinTexts(separator, ...parts) {
  return new LiveText(() => parts.map(p => String(loc(p))).join(separator));
}

/** Наслов на страницата (табот): setPageTitle(quiz.name) → „Фудбал – Знајко“. */
function setPageTitle(...parts) {
  I18n.setTitle(joinTexts(' – ', ...parts, t('brand')));
}

/** Текстуален јазол што се преведува сам. */
function textNode(text) {
  const node = document.createTextNode('');
  if (text instanceof LiveText) I18n.bind(node, text, (n, value) => { n.data = value; });
  else node.data = String(text);
  return node;
}

function setAttr(el, name, value) {
  if (value instanceof LiveText) I18n.bind(el, value, (n, v) => n.setAttribute(name, v));
  else el.setAttribute(name, value === true ? '' : value);
}

/** Го заменува текстот во елементот. */
function setText(el, text) {
  el.replaceChildren(textNode(text));
}

/**
 * Статичен HTML: data-i18n="клуч" за текстот и data-i18n-атрибут="клуч" за атрибут,
 * на пр. <input data-i18n-placeholder="play.nickPlaceholder">.
 */
function hydrateTexts(root = document) {
  root.querySelectorAll('*').forEach(el => {
    for (const { name, value } of [...el.attributes]) {
      if (name === 'data-i18n') el.append(textNode(t(value)));
      else if (name.startsWith('data-i18n-')) setAttr(el, name.slice('data-i18n-'.length), t(value));
      else continue;
      el.removeAttribute(name);
    }
  });
}
