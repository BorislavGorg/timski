// ==========================================================================
// Врска со играта во живо преку WebSocket (STOMP)
// Библиотеката @stomp/stompjs се вчитува од CDN во host.html и play.html.
// ==========================================================================

/**
 * Се поврзува и слуша настани за играта.
 * @param {string} pin
 * @param {(event: {type: string, payload: object}) => void} onEvent
 * @param {() => void} onConnected се повикува секогаш кога врската е воспоставена (и по повторно поврзување)
 */
function connectGame(pin, onEvent, onConnected) {
  const protocol = location.protocol === 'https:' ? 'wss://' : 'ws://';
  const client = new StompJs.Client({
    brokerURL: protocol + location.host + '/ws',
    reconnectDelay: 3000
  });
  client.onConnect = () => {
    client.subscribe('/topic/game/' + pin, message => onEvent(JSON.parse(message.body)));
    if (onConnected) onConnected();
  };
  client.onWebSocketClose = () => console.warn('WebSocket врската е прекината, се поврзувам повторно...');
  client.activate();
  return client;
}

/** Плочки со одговори за играта во живо. Ако onPick е null, не се кликаат (екран на домаќинот). */
function liveOptions(options, onPick) {
  return h('div', { class: 'options' }, options.map((o, i) =>
    h('button', { class: 'option o' + i, 'data-id': o.id, disabled: !onPick, onclick: onPick ? () => onPick(o, i) : null },
      h('span', { class: 'letter' }, letter(i)), h('span', { class: 'text' }, rich(o.text)))));
}

function leaderboardList(entries, highlightPlayerId) {
  if (!entries.length) {
    return emptyState({ ic: 'users', title: t('live.noResults'), text: t('live.noResultsText') });
  }
  return h('ol', { class: 'leaderboard' }, entries.map((e, i) =>
    h('li', { class: 'r' + e.rank + (e.playerId === highlightPlayerId ? ' me' : ''), style: 'animation-delay:' + (i * 0.03) + 's' },
      h('span', { class: 'rank' }, e.rank),
      avatarEl(e.avatar),
      h('span', { class: 'nick' }, e.nickname, e.playerId === highlightPlayerId ? h('span', { class: 'badge badge-soft', style: 'margin-left:8px' }, t('live.you')) : null),
      h('span', { class: 'pts' }, e.score, h('small', {}, t('common.points'))))));
}

function podium(entries) {
  const place = (e, cls, rank) => e
    ? h('div', { class: 'place ' + cls },
        rank === 1 ? h('div', { class: 'crown' }, icon('crown', { size: 26 })) : null,
        avatarEl(e.avatar),
        h('div', { class: 'nick', title: e.nickname }, e.nickname),
        h('div', { class: 'score' }, t('unit.points', { n: e.score })),
        h('div', { class: 'block' }, rank))
    : h('div', { class: 'place' });
  return h('div', { class: 'podium' },
    place(entries[1], 'p2', 2), place(entries[0], 'p1', 1), place(entries[2], 'p3', 3));
}
