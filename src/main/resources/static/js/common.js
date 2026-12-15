const API = '/api', $ = s => document.querySelector(s);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
const roleTr = {STUDENT: 'Öğrenci', TEACHER: 'Öğretmen', ADMIN: 'Yönetici'};
let me = null, mode = 1;
const S = {subjects: [], topics: [], videos: [], favs: new Set(), sub: null, top: null, q: ''};
const V = {}, U = {};

const csrf = () => decodeURIComponent((document.cookie.match(/XSRF-TOKEN=([^;]+)/) || [])[1] || '');
async function api(p, m = 'GET', b) {
    const h = {'Content-Type': 'application/json'};
    if (m !== 'GET') h['X-XSRF-TOKEN'] = csrf();   // CSRF koruması
    let r;
    try { r = await fetch(API + p, {method: m, headers: h, body: b ? JSON.stringify(b) : undefined}) }
    catch { throw new Error('Sunucuya ulaşılamıyor. Uygulama çalışıyor mu?') }
    const t = await r.text();
    let d = t;
    try { d = JSON.parse(t) } catch {}
    if (r.status === 401 && p !== '/auth/login') { me = null; nav(); throw new Error('Bu işlem için önce giriş yapmalısın.') }
    if (!r.ok) throw new Error(d?.message || `Hata ${r.status}`);
    return d;
}
function toast(m, bad) {
    const t = $('#toast');
    t.textContent = m; t.className = 'show' + (bad ? ' bad' : '');
    clearTimeout(toast.t); toast.t = setTimeout(() => t.className = '', 2800);
}
const go = async f => { try { await f() } catch (e) { console.error(e); toast(e.message, 1); if ($('#app').textContent.trim() === 'Yükleniyor…') $('#app').innerHTML = `<div class="empty">⚠️ ${esc(e.message)}<br><small>Ayrıntı için tarayıcıda F12 → Console ve IntelliJ konsoluna bak.</small></div>` } };
const ytId = u => (String(u).match(/(?:youtu\.be\/|v=|embed\/|shorts\/)([\w-]{11})/) || [])[1];
const canDel = v => me && (me.role === 'ADMIN' || v.uploader?.id === me.id);
const fmt = d => new Date(d).toLocaleString('tr-TR', {weekday: 'long', day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit'});
const date = d => d ? new Date(d).toLocaleDateString('tr-TR') : '';

/* ---------- Üst menü (her sayfada) ---------- */
function nav() {
    const f = location.pathname.split('/').pop() || 'index.html';
    const l = (p, t) => `<a href="${p}" class="${f === p ? 'on' : ''}">${t}</a>`;
    $('#nav').innerHTML = `<div class="bar"><a class="logo" href="index.html">🎓 YKS<b>Video</b></a><small class="ver">v4</small>
    <nav>${l('index.html', 'Videolar')}${l('live.html', 'Canlı Dersler')}${me ? l('favorites.html', 'Favorilerim') + l('upload.html', 'Video Yükle') : ''}${me?.role === 'ADMIN' ? l('admin.html', 'Yönetim') : ''}</nav>
    <div class="user">${me ? `<span class="chip">${esc(me.name)} · ${roleTr[me.role]}</span><button class="btn ghost" onclick="logout()">Çıkış</button>` : '<a class="btn" href="login.html">Giriş / Kayıt</a>'}</div></div>`;
}
const logout = () => go(async () => { await api('/auth/logout', 'POST'); location.href = 'index.html' });
// Sunucudan oturum bilgisini al (güvenlik için giriş bilgisi tarayıcıda saklanmaz)
const ready = api('/auth/me').then(u => { me = u || null; nav() }).catch(() => nav());
// Giriş gerektiren sayfalarda kullanılır
const need = async () => { await ready; if (!me) location.href = 'login.html'; return !!me };
async function base() {
    await ready;
    S.subjects = await api('/subjects');
    const [v, t] = await Promise.all([api('/videos'), Promise.all(S.subjects.map(s => api('/topics/subject/' + s.id)))]);
    S.videos = v.reverse(); S.topics = t.flat();
    if (me) S.favs = new Set((await api('/favorites/user/' + me.id)).map(f => f.video.id));
}

function card(v) {
    V[v.id] = v;
    const y = ytId(v.videoUrl);
    return `<article class="card" onclick="openVideo(${v.id})">
    <div class="thumb" ${y ? `style="background-image:url(https://img.youtube.com/vi/${y}/mqdefault.jpg)"` : ''}><span class="play">▶</span></div>
    <div class="body"><span class="tag">${esc(v.topic?.subject?.name)} · ${esc(v.topic?.name)}</span>
    <h3>${esc(v.title)}</h3><p class="meta">${esc(v.uploader?.name)} · ${date(v.createdAt)}</p></div>
    <button class="fav ${S.favs.has(v.id) ? 'on' : ''}" data-id="${v.id}" title="Favorilere ekle" onclick="event.stopPropagation();fav(${v.id})">♥</button>
    ${canDel(v) ? `<button class="del" title="Videoyu sil" onclick="event.stopPropagation();delVideo(${v.id})">🗑</button>` : ''}</article>`;
}
const grid = list => list.length ? list.map(card).join('') : '<div class="empty">🎬 Burada henüz video yok.</div>';

const fav = id => go(async () => {
    if (!me) return location.href = 'login.html';
    if (S.favs.has(id)) {
        await api(`/favorites/user/${me.id}/video/${id}`, 'DELETE');
        S.favs.delete(id); toast('Favorilerden çıkarıldı');
        if (location.pathname.endsWith('favorites.html')) return location.reload();
    } else {
        await api('/favorites/video/' + id, 'POST');
        S.favs.add(id); toast('Favorilere eklendi ♥');
    }
    document.querySelectorAll(`.fav[data-id="${id}"]`).forEach(b => b.classList.toggle('on', S.favs.has(id)));
});
const delVideo = id => confirm('Bu video, yorumları ve favorileriyle birlikte silinsin mi?') && go(async () => {
    await api('/videos/' + id, 'DELETE'); closeM(); toast('Video silindi 🗑'); location.reload();
});
const delComment = (cid, vid) => confirm('Yorum silinsin mi?') && go(async () => { await api('/comments/' + cid, 'DELETE'); openVideo(vid) });
const closeM = () => $('#modal').className = 'modal hidden';
const openVideo = id => go(async () => {
    const v = V[id], cs = (await api('/comments/video/' + id)).reverse(), y = ytId(v.videoUrl);
    $('#modal').className = 'modal';
    $('#modal').onclick = e => { if (e.target.id === 'modal') closeM() };
    $('#modal').innerHTML = `<div class="sheet"><button class="x" onclick="closeM()">✕</button>
    <div class="player">${y ? `<iframe src="https://www.youtube.com/embed/${y}" allowfullscreen></iframe>` : `<video src="${esc(v.videoUrl)}" controls></video>`}</div>
    <div class="pad"><span class="tag">${esc(v.topic?.subject?.name)} · ${esc(v.topic?.name)}</span>
    <h2>${esc(v.title)}</h2><p class="meta">${esc(v.uploader?.name)} · ${date(v.createdAt)}</p>
    <p style="margin-top:12px">${esc(v.description)}</p>
    ${canDel(v) ? `<button class="btn danger" style="margin-top:12px" onclick="delVideo(${v.id})">🗑 Videoyu sil</button>` : ''}
    <h3>💬 Yorumlar ve sorular (${cs.length})</h3>
    ${me ? `<div class="row"><input id="cm" placeholder="Yorum yaz veya soru sor…" onkeydown="if(event.key==='Enter')send(${id})"><button class="btn" onclick="send(${id})">Gönder</button></div>`
        : '<p class="meta"><a href="login.html">Giriş yap</a>, yorum yazabilirsin.</p>'}
    ${cs.map(c => `<div class="cm"><span class="av">${esc((c.user?.name || '?')[0].toUpperCase())}</span><div><b>${esc(c.user?.name)}</b> <span class="meta">${roleTr[c.user?.role] || ''} · ${date(c.createdAt)}</span>${me && (me.role === 'ADMIN' || c.user?.id === me.id) ? ` <a class="rm" title="Yorumu sil" onclick="delComment(${c.id},${id})">🗑</a>` : ''}<div>${esc(c.content)}</div></div></div>`).join('')}
    </div></div>`;
});
const send = id => go(async () => {
    const t = $('#cm').value.trim();
    if (!t) return;
    await api('/comments/video/' + id, 'POST', {content: t});
    openVideo(id);
});

/* ---------- Canlı ders kartı (ana sayfa + canlı dersler sayfası) ---------- */
const liveStatus = l => l.live ? 'live' : new Date(l.startTime).getTime() + 3 * 3600e3 < Date.now() ? 'ended' : 'wait';
const liveCard = l => {
    const st = liveStatus(l), host = me && l.host?.id === me.id;
    const badge = {live: '<span class="tag red">🔴 Canlı yayında</span>', wait: '<span class="tag">⏳ Henüz başlamadı</span>', ended: '<span class="tag">Bitti</span>'}[st];
    const btn = host ? `<a class="btn" href="liveroom.html?id=${l.id}">${st === 'live' ? 'Yayına dön' : '▶ Dersi başlat'}</a>`
        : st === 'live' ? `<a class="btn" href="liveroom.html?id=${l.id}">Derse katıl</a>` : '<button class="btn ghost" disabled>Ders saatini bekle</button>';
    return `<div class="live">${l.subject ? `<span class="tag subj">${esc(l.subject.name)}</span> ` : ''}<span class="tag">📅 ${fmt(l.startTime)}</span> ${badge}<h3>${esc(l.title)}</h3>
    <p class="meta">${esc(l.host?.name)} · ${roleTr[l.host?.role] || ''}</p><p>${esc(l.description)}</p>${btn}
    ${me && (me.role === 'ADMIN' || host) ? ' <button class="btn danger" onclick="delLive(' + l.id + ')">Sil</button>' : ''}</div>`;
};
const delLive = id => confirm('Canlı ders silinsin mi?') && go(async () => { await api('/live/' + id, 'DELETE'); location.reload() });
nav();
