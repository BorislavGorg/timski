// ==========================================================================
// Аватари: приказ, избор од готовите и своја фотографија (сечење во круг).
// Аватарот е кратка ознака: "fox" (img/avatars/fox.svg) или "upload:{id}" (слика од серверот).
// ==========================================================================

/** Истата листа, по ист редослед, е во AvatarService.java. */
const AVATARS = ['owl', 'fox', 'cat', 'panda', 'lion', 'frog', 'penguin', 'bunny', 'robot', 'astronaut',
  'wizard', 'luna', 'max', 'zara', 'leo'];
const DEFAULT_AVATAR = 'owl';
const AVATAR_SIZE = 320;                    // исти димензии за сите прикачени слики
const AVATAR_MAX_FILE = 10 * 1024 * 1024;
const AVATAR_MIN_PIXELS = 100;

function avatarUrl(ref) {
  if (ref && ref.startsWith('upload:')) return '/api/avatars/' + encodeURIComponent(ref.slice(7));
  return 'img/avatars/' + (AVATARS.includes(ref) ? ref : DEFAULT_AVATAR) + '.svg';
}

/** Кружна слика. Секаде стои до името, па за читачите на екран е декоративна. */
function avatarEl(ref, cls = '') {
  const img = h('img', { src: avatarUrl(ref), alt: '', draggable: 'false' });
  img.addEventListener('error', () => {
    if (!img.src.endsWith(DEFAULT_AVATAR + '.svg')) img.src = avatarUrl(DEFAULT_AVATAR);
  });
  return h('span', { class: 'avatar' + (cls ? ' ' + cls : ''), 'data-avatar': ref || DEFAULT_AVATAR }, img);
}

// ------------------------------------------------------------------ избор

/**
 * Избор на аватар: 15 готови и своја фотографија.
 * @param {{value?: string, onChange?: () => void}} opts value е сегашниот аватар
 * @returns {{el: HTMLElement, body: () => object, changed: () => boolean, reset: (ref: string) => void}}
 *          body() е делот за барањето до серверот: { avatar } или { avatarImage }
 */
function avatarPicker({ value, onChange } = {}) {
  let initial = value || DEFAULT_AVATAR;
  let selected = initial;                                   // готов аватар, "upload:{id}" или 'photo'
  let photo = initial.startsWith('upload:') ? avatarUrl(initial) : null;   // своја слика (URL или data URL)
  let photoRef = photo ? initial : null;                    // ознаката на веќе зачуваната слика

  const tile = (ref, label, img) => h('button', {
    type: 'button', class: 'avatar-tile', role: 'radio', 'data-ref': ref, 'aria-label': label, title: label,
    onclick: () => select(ref)
  }, img, h('span', { class: 'avatar-check' }, icon('check', { size: 12, stroke: 4 })));

  const preview = h('div', { class: 'avatar-preview' });
  const previewName = h('div', { class: 'strong', 'aria-live': 'polite' });
  const grid = h('div', { class: 'avatar-grid', role: 'radiogroup', 'aria-label': t('avatar.title') },
    AVATARS.map(ref => tile(ref, t('avatar.name.' + ref), avatarEl(ref))));
  const photoSlot = h('div', { class: 'avatar-photo-slot', role: 'radiogroup', 'aria-label': t('avatar.own') });
  const fileInput = h('input', { type: 'file', accept: 'image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp',
    class: 'hidden', tabindex: '-1', 'aria-hidden': 'true' });
  const uploadLabel = h('span', {});
  const uploadBtn = h('button', { type: 'button', class: 'avatar-upload', onclick: () => fileInput.click() },
    h('span', { class: 'avatar-upload-icon' }, icon('camera', { size: 20 })),
    h('span', { class: 'avatar-upload-text' }, uploadLabel, h('small', {}, t('avatar.formats'))));
  const errorEl = h('div', { class: 'alert alert-error hidden', role: 'alert' });

  function setError(text) {
    errorEl.replaceChildren();
    if (text) errorEl.append(icon('alert', { size: 18 }), h('span', {}, text));
    errorEl.classList.toggle('hidden', !text);
  }

  function select(ref) {
    selected = ref;
    setError(null);
    render();
    if (onChange) onChange();
  }

  function photoImg() {
    return h('span', { class: 'avatar' }, h('img', { src: photo, alt: '', draggable: 'false' }));
  }

  function render() {
    const isPhoto = selected === 'photo' || selected.startsWith('upload:');
    preview.replaceChildren(isPhoto ? photoImg() : avatarEl(selected));
    setText(previewName, isPhoto ? t('avatar.own') : t('avatar.name.' + selected));
    photoSlot.replaceChildren(...(photo ? [tile(photoRef || 'photo', t('avatar.own'), photoImg())] : []));
    setText(uploadLabel, t(photo ? 'avatar.change' : 'avatar.upload'));
    const tiles = [...grid.children, ...photoSlot.children];
    tiles.forEach(el => {
      const on = el.dataset.ref === selected;
      el.classList.toggle('selected', on);
      el.setAttribute('aria-checked', String(on));
      el.tabIndex = on ? 0 : -1;
    });
    if (isPhoto) grid.children[0].tabIndex = 0;
  }

  // со стрелките се движи низ аватарите, како кај обични radio копчиња
  grid.addEventListener('keydown', e => {
    const tiles = [...grid.children];
    const i = tiles.indexOf(document.activeElement);
    if (i < 0) return;
    const columns = getComputedStyle(grid).gridTemplateColumns.split(' ').length;
    const step = { ArrowRight: 1, ArrowLeft: -1, ArrowDown: columns, ArrowUp: -columns }[e.key];
    if (!step) return;
    e.preventDefault();
    const next = tiles[(i + step + tiles.length) % tiles.length];
    select(next.dataset.ref);
    next.focus();
  });

  fileInput.addEventListener('change', async () => {
    const file = fileInput.files[0];
    fileInput.value = '';
    if (!file) return;
    setError(null);
    try {
      const image = await readPhoto(file);
      const result = await cropPhoto(image);
      if (!result) return;
      photo = result;
      photoRef = null;
      select('photo');
    } catch (e) {
      setError(e.text || t('avatar.errorRead'));
    }
  });

  render();
  return {
    el: h('div', { class: 'avatar-picker' },
      h('div', { class: 'avatar-picker-head' }, preview,
        h('div', {}, previewName, h('div', { class: 'text-muted small' }, t('avatar.hint')))),
      grid,
      h('div', { class: 'avatar-photo' }, photoSlot, uploadBtn, fileInput),
      errorEl),
    body: () => selected === 'photo' ? { avatarImage: photo } : { avatar: selected },
    changed: () => selected !== initial,
    reset(ref) {
      initial = selected = ref || DEFAULT_AVATAR;
      photo = initial.startsWith('upload:') ? avatarUrl(initial) : null;
      photoRef = photo ? initial : null;
      render();
    }
  };
}

// ------------------------------------------------------------------ своја фотографија

/** Го проверува фајлот (големина и вистински тип, не само наставка) и го вчитува во платно. */
async function readPhoto(file) {
  if (file.size > AVATAR_MAX_FILE) throw new AppError(t('avatar.errorSize'));
  const b = new Uint8Array(await file.slice(0, 12).arrayBuffer());
  const ascii = (from, to) => String.fromCharCode(...b.slice(from, to));
  const jpeg = b[0] === 0xFF && b[1] === 0xD8 && b[2] === 0xFF;
  const png = b[0] === 0x89 && ascii(1, 4) === 'PNG';
  const webp = ascii(0, 4) === 'RIFF' && ascii(8, 12) === 'WEBP';
  if (!jpeg && !png && !webp) throw new AppError(t('avatar.errorFormat'));

  const url = URL.createObjectURL(file);
  try {
    const img = new Image();
    img.src = url;
    await img.decode().catch(() => { throw new AppError(t('avatar.errorRead')); });
    const w = img.naturalWidth, ht = img.naturalHeight;
    if (Math.min(w, ht) < AVATAR_MIN_PIXELS) throw new AppError(t('avatar.errorSmall', { n: AVATAR_MIN_PIXELS }));
    // работна копија до 1600 px: поместувањето е мазно и кај фотографии од 12+ мегапиксели
    const k = Math.min(1, 1600 / Math.max(w, ht));
    const canvas = h('canvas', { width: Math.round(w * k), height: Math.round(ht * k) });
    const ctx = canvas.getContext('2d');
    ctx.imageSmoothingQuality = 'high';
    ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
    return canvas;
  } finally {
    URL.revokeObjectURL(url);
  }
}

function rotated(source) {
  const canvas = h('canvas', { width: source.height, height: source.width });
  const ctx = canvas.getContext('2d');
  ctx.translate(canvas.width, 0);
  ctx.rotate(Math.PI / 2);
  ctx.drawImage(source, 0, 0);
  return canvas;
}

/**
 * Дијалог за сечење: влечење, зум (лизгач, тркалце, два прста) и вртење, со преглед во круг.
 * @returns {Promise<string|null>} JPEG data URL од 320×320, или null ако корисникот се откажал
 */
function cropPhoto(source) {
  return new Promise(resolve => {
    let image = source;
    let zoom = 1;                // 1 = кратката страна точно го исполнува кругот
    let cx = 0.5, cy = 0.5;      // центарот на кругот, како дел од сликата (0–1)
    let result = null;
    const MAX_ZOOM = 5;

    const stage = h('canvas', { class: 'crop-canvas', width: 560, height: 560, tabindex: '0', role: 'img', 'aria-label': t('avatar.cropArea') });
    const small = h('canvas', { class: 'crop-thumb', width: 160, height: 160 });
    const tiny = h('canvas', { class: 'crop-thumb tiny', width: 72, height: 72 });
    const slider = h('input', { type: 'range', min: '0', max: '100', value: '0', class: 'range', 'aria-label': t('avatar.zoom'),
      oninput: () => setZoom(Math.pow(MAX_ZOOM, slider.value / 100)) });

    /** Страна на исечениот квадрат, во пиксели од сликата. */
    const side = () => Math.min(image.width, image.height) / zoom;

    function clamp() {
      const hx = side() / 2 / image.width, hy = side() / 2 / image.height;
      cx = Math.min(1 - hx, Math.max(hx, cx));
      cy = Math.min(1 - hy, Math.max(hy, cy));
    }

    /** Го црта исечокот; margin е делот околу кругот што се гледа само во големиот приказ. */
    function paint(canvas, margin = 0) {
      const ctx = canvas.getContext('2d');
      const k = canvas.width * (1 - 2 * margin) / side();
      ctx.imageSmoothingQuality = 'high';
      ctx.fillStyle = '#fff';
      ctx.fillRect(0, 0, canvas.width, canvas.height);
      ctx.drawImage(image, canvas.width / 2 - cx * image.width * k, canvas.height / 2 - cy * image.height * k,
        image.width * k, image.height * k);
    }

    const STAGE_MARGIN = 0.06;
    function draw() {
      clamp();
      paint(stage, STAGE_MARGIN);
      paint(small);
      paint(tiny);
    }

    function setZoom(value) {
      zoom = Math.min(MAX_ZOOM, Math.max(1, value));
      slider.value = Math.log(zoom) / Math.log(MAX_ZOOM) * 100;
      slider.style.setProperty('--fill', slider.value + '%');
      draw();
    }

    /** Поместување во пиксели на екранот. */
    function move(dx, dy) {
      const k = stage.clientWidth * (1 - 2 * STAGE_MARGIN) / side();
      cx -= dx / k / image.width;
      cy -= dy / k / image.height;
      draw();
    }

    const pointers = new Map();
    const distance = () => { const [a, b] = [...pointers.values()]; return Math.hypot(a.x - b.x, a.y - b.y); };
    stage.addEventListener('pointerdown', e => {
      stage.setPointerCapture(e.pointerId);
      pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
      stage.classList.add('dragging');
    });
    stage.addEventListener('pointermove', e => {
      const p = pointers.get(e.pointerId);
      if (!p) return;
      const before = pointers.size === 2 ? distance() : 0;
      const dx = e.clientX - p.x, dy = e.clientY - p.y;
      pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
      if (pointers.size === 2) {
        if (before) setZoom(zoom * distance() / before);
        move(dx / 2, dy / 2);
      } else move(dx, dy);
    });
    const release = e => { pointers.delete(e.pointerId); if (!pointers.size) stage.classList.remove('dragging'); };
    stage.addEventListener('pointerup', release);
    stage.addEventListener('pointercancel', release);
    stage.addEventListener('wheel', e => { e.preventDefault(); setZoom(zoom * Math.exp(-e.deltaY / 500)); }, { passive: false });
    stage.addEventListener('keydown', e => {
      const arrows = { ArrowLeft: [12, 0], ArrowRight: [-12, 0], ArrowUp: [0, 12], ArrowDown: [0, -12] }[e.key];
      if (arrows) move(...arrows);
      else if (e.key === '+' || e.key === '=') setZoom(zoom * 1.12);
      else if (e.key === '-') setZoom(zoom / 1.12);
      else return;
      e.preventDefault();
    });

    const zoomBtn = (ic, label, factor) => h('button', { type: 'button', class: 'icon-btn', 'aria-label': label, title: label,
      onclick: () => setZoom(zoom * factor) }, icon(ic, { size: 18 }));

    const dialog = openDialog({
      title: t('avatar.cropTitle'),
      cls: 'crop-dialog',
      body: [
        h('p', { class: 'text-muted small' }, t('avatar.cropHint')),
        h('div', { class: 'crop-layout' },
          h('div', { class: 'crop-stage' }, stage, h('div', { class: 'crop-mask', 'aria-hidden': 'true' })),
          h('div', { class: 'crop-side' }, h('span', { class: 'text-muted small' }, t('avatar.preview')), small, tiny)),
        h('div', { class: 'crop-tools' },
          zoomBtn('zoomOut', t('avatar.zoomOut'), 1 / 1.25), slider, zoomBtn('zoomIn', t('avatar.zoomIn'), 1.25),
          h('button', { type: 'button', class: 'btn btn-secondary btn-sm', onclick: () => {
            image = rotated(image);
            [cx, cy] = [1 - cy, cx];
            draw();
          } }, icon('rotate', { size: 16 }), t('avatar.rotate')))
      ],
      actions: close => [
        h('button', { type: 'button', class: 'btn btn-ghost', onclick: close }, t('common.cancel')),
        h('button', { type: 'button', class: 'btn btn-primary', onclick: () => {
          const out = h('canvas', { width: AVATAR_SIZE, height: AVATAR_SIZE });
          paint(out);
          result = out.toDataURL('image/jpeg', 0.92);
          close();
        } }, icon('check', { size: 18 }), t('avatar.use'))
      ],
      onClose: () => resolve(result)
    });
    draw();
    slider.style.setProperty('--fill', '0%');
    dialog.focus(stage);
  });
}
