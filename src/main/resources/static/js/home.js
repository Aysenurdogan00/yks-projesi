async function home() { await base(); drawHome() }
const chip = (t, on, fn) => `<button class="chip-b ${on ? 'on' : ''}" onclick="${fn}">${esc(t)}</button>`;
const pick = id => { S.sub = id; S.top = null; drawHome() };
const pickT = id => { S.top = id; drawHome() };
function drawHome() {
    const tops = S.topics.filter(t => t.subject.id === S.sub);
    $('#app').innerHTML = `<section class="hero"><h1>${me ? `Merhaba ${esc(me.name)} 👋` : 'YKS’ye birlikte hazırlanalım'}</h1>
    <p>Ders ders, konu konu video anlatımlar. İzle, soru sor, favorilerine ekle.</p>
    <input id="q" placeholder="🔍  Video ara…" value="${esc(S.q)}" oninput="S.q=this.value;drawGrid()"></section>
    <div id="liveStrip"></div>
    <div class="chips">${chip('Tümü', !S.sub, 'pick(null)')}${S.subjects.map(s => chip(s.name, S.sub === s.id, `pick(${s.id})`)).join('')}</div>
    ${tops.length ? `<div class="chips small">${chip('Tüm konular', !S.top, 'pickT(null)')}${tops.map(t => chip(t.name, S.top === t.id, `pickT(${t.id})`)).join('')}</div>` : ''}
    <div class="grid" id="grid"></div>`;
    drawGrid(); liveStrip();
}
function drawGrid() {
    const q = S.q.toLowerCase();
    $('#grid').innerHTML = grid(S.videos.filter(v => (!S.sub || v.topic.subject.id === S.sub) && (!S.top || v.topic.id === S.top) && (v.title + (v.description || '')).toLowerCase().includes(q)));
}

async function liveStrip() {
    const el = $('#liveStrip');
    if (!me) { el.innerHTML = '<div class="live-note">📡 Canlı dersleri görmek için <a href="login.html">giriş yap</a>.</div>'; return }
    const ls = (await api('/live')).slice(0, 3);
    el.innerHTML = ls.length ? `<h3 class="sec">📡 Yaklaşan canlı dersler <a href="live.html">Tümü →</a></h3><div class="live-row">${ls.map(liveCard).join('')}</div>` : '';
}
go(home);
