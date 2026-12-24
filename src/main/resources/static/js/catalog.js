// ==========================================================================
// Каталог на курсеви: пребарување, филтер по област и постепено прикажување.
// Се користи на почетната (index.html) и при организирање игра (host.html).
// ==========================================================================

/** Латиничната буква за секоја од \u0430 до \u044f по ред („-“ = буква што ја нема во македонската азбука). */
const CYRILLIC_ROW = 'abvgdezzi-klmnoprstufhccs-------';
/** Македонските букви надвор од тој ред: ѓ, ѕ, ј, љ, њ, ќ, џ. */
const CYRILLIC_EXTRA = { '\u0453': 'g', '\u0455': 'z', '\u0458': 'j', '\u0459': 'l', '\u045a': 'n', '\u045c': 'k', '\u045f': 'z' };

const toLatin = c => CYRILLIC_EXTRA[c] || CYRILLIC_ROW[c.charCodeAt(0) - 0x430] || c;

/**
 * Клуч за споредување при пребарување: без разлика меѓу големи и мали букви, кирилица и латиница,
 * па „istorija“, „историја“ и „ИСТОРИЈА“ се исто. Двојните латинични букви (sh, zh, gj...) се сведуваат на една.
 */
function searchKey(text) {
  return String(text || '').toLowerCase()
    .replace(/[\u0400-\u04ff]/g, toLatin)
    .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
    .replace(/dzh|dz/g, 'z').replace(/sh/g, 's').replace(/ch/g, 'c').replace(/zh/g, 'z')
    .replace(/gj/g, 'g').replace(/kj/g, 'k').replace(/lj/g, 'l').replace(/nj/g, 'n')
    .replace(/[^a-z0-9+#]+/g, ' ').trim();
}

/** Имињата на двата јазика, за да може да се бара и на оној што не е избран. */
function bothLanguages(text) {
  return searchKey(text && typeof text === 'object' ? text.mk + ' ' + text.en : text);
}

/** 2 = сите зборови се во името, 1 = во името или описот, 0 = нема совпаѓање. */
function matchScore(item, words) {
  const name = bothLanguages(item.name);
  if (words.every(w => name.includes(w))) return 2;
  const all = name + ' ' + bothLanguages(item.description);
  return words.every(w => all.includes(w)) ? 1 : 0;
}

/** Курсеви и квизови што одговараат на пребарувањето, прво оние со совпаѓање во името. */
function searchCatalog(topics, query) {
  const words = searchKey(query).split(' ').filter(Boolean);
  const find = items => items
    .map(item => ({ ...item, score: matchScore(item.quiz || item.topic, words) }))
    .filter(item => item.score)
    .sort((a, b) => b.score - a.score);
  const courses = topics.map((topic, index) => ({ topic, index }));
  const quizzes = courses.flatMap(({ topic, index }) =>
    topicQuizzes(topic).map((quiz, quizIndex) => ({ topic, index, quiz, quizIndex })));
  return { courses: find(courses), quizzes: find(quizzes) };
}

/** Поле за пребарување со лупа и копче за бришење. */
function searchField({ label, value = '', onInput }) {
  const input = h('input', { type: 'search', placeholder: label, 'aria-label': label, autocomplete: 'off', value, maxlength: '60' });
  const clear = h('button', { type: 'button', class: 'icon-btn trail', 'aria-label': t('catalog.clear'), onclick: () => { set(''); input.focus(); } },
    icon('x', { size: 18 }));
  const changed = () => { clear.classList.toggle('hidden', !input.value); onInput(input.value); };
  const set = text => { input.value = text; changed(); };
  input.addEventListener('input', changed);
  input.addEventListener('keydown', e => { if (e.key === 'Escape' && input.value) { e.preventDefault(); set(''); } });
  clear.classList.toggle('hidden', !value);
  return { el: h('div', { class: 'input-wrap search-field' }, icon('search', { size: 18, cls: 'lead-ic' }), input, clear), set };
}

/**
 * Каталог со пребарување и области.
 * @param {object[]} topics курсеви од /api/topics
 * @param {(topic, index) => Node} renderCourse
 * @param {(topic, quiz, index, quizIndex) => Node} renderQuiz резултат од пребарувањето
 * @param {number} pageSize колку курсеви се гледаат пред „Прикажи ги сите“
 * @param {boolean} syncUrl пребарувањето и областа да останат во адресата (за Назад и споделување)
 */
function courseCatalog({ topics, renderCourse, renderQuiz, pageSize = 9, syncUrl = false }) {
  const areas = [...new Set(topics.map(topic => topic.area).filter(Boolean))];
  const state = {
    query: syncUrl ? param('q') || '' : '',
    area: syncUrl && areas.includes(param('area')) ? param('area') : '',
    all: false
  };

  const results = h('div', { class: 'catalog-results' });
  const status = h('p', { class: 'visually-hidden', role: 'status' });
  const search = searchField({ label: t('catalog.search'), value: state.query, onInput: value => { state.query = value; render(); } });

  const chip = (area, label, count) => h('button', {
    type: 'button', class: 'filter-chip', 'data-area': area, onclick: () => { state.area = area; state.all = false; render(); }
  }, label, h('span', { class: 'n' }, count));
  const chips = [chip('', t('catalog.all'), topics.length),
    ...areas.map(area => chip(area, t('area.' + area), topics.filter(topic => topic.area === area).length))];

  const group = (title, nodes, cls = 'course-grid') => nodes.length
    ? [h('h3', { class: 'catalog-group' }, title, h('span', { class: 'n' }, nodes.length)), h('div', { class: cls }, nodes)]
    : [];

  function renderSearch(inArea) {
    const found = searchCatalog(topics, state.query);
    const courses = found.courses.filter(r => inArea(r.topic));
    const quizzes = found.quizzes.filter(r => inArea(r.topic));
    setText(status, joinTexts(', ', t('unit.courses', { n: courses.length }), t('unit.quizzes', { n: quizzes.length })));
    if (!courses.length && !quizzes.length) {
      return [emptyState({
        ic: 'search', title: t('catalog.nothing'), text: t('catalog.nothingText', { query: state.query.trim() }),
        action: h('button', { type: 'button', class: 'btn btn-secondary', onclick: () => { state.area = ''; search.set(''); } }, t('catalog.reset'))
      })];
    }
    return [
      ...group(t('common.courses'), courses.map(r => renderCourse(r.topic, r.index))),
      ...group(t('course.quizzes'), quizzes.map(r => renderQuiz(r.topic, r.quiz, r.index, r.quizIndex)))
    ];
  }

  function renderBrowse(inArea) {
    const courses = topics.map((topic, index) => ({ topic, index })).filter(r => inArea(r.topic));
    // „Прикажи ги сите“ нема смисла за уште еден или два курса
    const visible = state.all || courses.length <= pageSize + 2 ? courses : courses.slice(0, pageSize);
    setText(status, t('unit.courses', { n: courses.length }));
    const grid = h('div', { class: 'course-grid' }, visible.map(r => renderCourse(r.topic, r.index)));
    if (visible.length === courses.length) return [grid];
    return [grid, h('div', { class: 'catalog-more' },
      h('button', { type: 'button', class: 'btn btn-secondary', onclick: () => {
        state.all = true;
        render();
        const next = results.querySelectorAll('.course-grid > *')[pageSize];
        if (next) next.focus({ preventScroll: true });
      } }, t('catalog.showAll', { n: courses.length }), icon('chevronDown', { size: 18 })))];
  }

  function render() {
    const inArea = topic => !state.area || topic.area === state.area;
    chips.forEach(el => el.setAttribute('aria-pressed', String(el.dataset.area === state.area)));
    results.replaceChildren(...(searchKey(state.query) ? renderSearch(inArea) : renderBrowse(inArea)));
    if (syncUrl) {
      const url = new URL(location.href);
      const put = (name, value) => value ? url.searchParams.set(name, value) : url.searchParams.delete(name);
      put('q', state.query.trim());
      put('area', state.area);
      history.replaceState(null, '', url);
    }
  }

  render();
  return h('div', { class: 'catalog' },
    h('div', { class: 'catalog-tools' }, search.el,
      areas.length > 1 ? h('div', { class: 'filter-chips', role: 'group', 'aria-label': t('catalog.areas') }, chips) : null),
    status, results);
}
