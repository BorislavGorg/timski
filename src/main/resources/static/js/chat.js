// ==========================================================================
// Чатботот Знајко: панел што се отвора од десно
// ==========================================================================

const CHAT_SUGGESTIONS = [
  t('chat.suggest1'),
  t('chat.suggest2'),
  t('chat.suggest3'),
  t('chat.suggest4')
];

/**
 * Го отвора разговорот за едно прашање.
 * @param {string} questionText текстот на прашањето (за заглавието)
 * @param {() => Promise<object>} loadHistory враќа ChatResponse
 * @param {(msg: string) => Promise<object>} send праќа порака, враќа ChatResponse
 */
function openChat(questionText, loadHistory, send) {
  const messagesEl = h('div', { class: 'chat-messages', 'aria-live': 'polite' },
    h('div', { class: 'bubble assistant typing' }, h('span'), h('span'), h('span')));
  const input = h('input', { type: 'text', placeholder: t('chat.placeholder'), maxlength: '500', 'aria-label': t('chat.inputLabel') });
  const sendBtn = h('button', { class: 'btn btn-primary btn-icon', type: 'submit', 'aria-label': t('chat.send') }, icon('send', { size: 18 }));
  const footEl = h('div', { class: 'chat-foot' });
  const suggestionsEl = h('div', { class: 'chat-suggestions hidden' },
    CHAT_SUGGESTIONS.map(s => h('button', { type: 'button', onclick: () => submit(String(s)) }, s)));

  const opener = document.activeElement;
  const close = () => {
    backdrop.remove();
    document.removeEventListener('keydown', onKey);
    if (opener && opener.focus) opener.focus();
  };
  const onKey = e => { if (e.key === 'Escape') close(); };

  const panel = h('div', { class: 'chat-panel', role: 'dialog', 'aria-modal': 'true', 'aria-label': t('chat.dialog') },
    h('div', { class: 'chat-head' },
      logoMark(40),
      h('div', { class: 'body' },
        h('h3', {}, t('brand'), h('span', { class: 'badge badge-soft' }, icon('sparkles', { size: 12 }), t('chat.badge'))),
        h('div', { class: 'q', title: questionText }, questionText)),
      h('button', { class: 'icon-btn', onclick: close, 'aria-label': t('common.close') }, icon('x', { size: 20 }))),
    messagesEl,
    suggestionsEl,
    h('form', { class: 'chat-form', onsubmit: e => { e.preventDefault(); submit(input.value); } }, input, sendBtn),
    footEl);
  const backdrop = h('div', { class: 'chat-backdrop', onclick: e => { if (e.target === backdrop) close(); } }, panel);
  document.body.append(backdrop);
  document.addEventListener('keydown', onKey);

  function render(resp) {
    messagesEl.innerHTML = '';
    if (resp.messages.length === 0) {
      messagesEl.append(h('div', { class: 'bubble assistant' },
        t('chat.hello')));
    }
    for (const m of resp.messages) {
      messagesEl.append(h('div', { class: 'bubble ' + m.role }, rich(m.content)));
    }
    footEl.innerHTML = '';
    footEl.append(icon(resp.available ? 'message' : 'alert', { size: 14 }),
      resp.available
        ? t('chat.remaining', { n: resp.remaining })
        : t('chat.offline'));
    const noMore = resp.remaining <= 0;
    input.disabled = noMore;
    sendBtn.disabled = noMore;
    suggestionsEl.classList.toggle('hidden', noMore || resp.messages.length > 0);
    messagesEl.scrollTop = messagesEl.scrollHeight;
  }

  async function submit(text) {
    text = (text || '').trim();
    if (!text || input.disabled) return;
    input.value = '';
    input.disabled = true;
    sendBtn.disabled = true;
    suggestionsEl.classList.add('hidden');
    messagesEl.append(h('div', { class: 'bubble user' }, text));
    const typing = h('div', { class: 'bubble assistant typing', 'aria-label': t('chat.thinking') }, h('span'), h('span'), h('span'));
    messagesEl.append(typing);
    messagesEl.scrollTop = messagesEl.scrollHeight;
    try {
      render(await send(text));
    } catch (e) {
      typing.remove();
      messagesEl.append(h('div', { class: 'bubble assistant error' }, errorText(e)));
      input.disabled = false;
      sendBtn.disabled = false;
    }
    input.focus();
  }

  loadHistory().then(render).catch(e => {
    messagesEl.innerHTML = '';
    messagesEl.append(h('div', { class: 'bubble assistant error' }, errorText(e)));
  });
  input.focus();
}
