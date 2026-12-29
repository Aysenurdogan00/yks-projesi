const API = '/api', $ = s => document.querySelector(s);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
const roleTr = {STUDENT: 'Öğrenci', TEACHER: 'Öğretmen', ADMIN: 'Yönetici'};
let me = JSON.parse(localStorage.getItem('user') || 'null'), mode = 1;
const S = {subjects: [], topics: [], videos: [], favs: new Set(), sub: null, top: null, q: ''};
const V = {}, U = {};

async function api(p, m = 'GET', b) {
    let r;
    try {
        r = await fetch(API + p, {method: m, headers: {'Content-Type': 'application/json'}, body: b ? JSON.stringify(b) : undefined});
    } catch (e) {
        throw new Error('Sunucuya ulaşılamıyor (' + m + ' ' + API + p + '). Uygulama çalışıyor mu?');
    }
    const t = await r.text();
    let d = t;
    try { d = JSON.parse(t) } catch {}
    if (!r.ok) throw new Error(d?.message || `Hata ${r.status} (${m} ${API + p})`);
    return d;
}
function toast(m, bad) {
    const t = $('#toast');
    t.textContent = m; t.className = 'show' + (bad ? ' bad' : '');
    clearTimeout(toast.t); toast.t = setTimeout(() => t.className = '', 2800);
}
const sayfaAdlari = {'/': 'index', '/login': 'giris', '/favorites': 'favoriler', '/upload': 'video-yukle', '/admin': 'yonetim', '/premium': 'premium', '/forgot': 'sifremi-unuttum', '/reset': 'sifre-sifirla', '/canli': 'canli-ders'};
const url = p => sayfaAdlari[p] + '.html';
const sayfa = Object.keys(sayfaAdlari).find(p => location.pathname.endsWith('/' + url(p))) || '/';
const git = p => location.href = url(p);
const bildirSonra = m => sessionStorage.setItem('bildirim', m);
const go = async f => { try { await f() } catch (e) { console.error(e); toast(e.message, 1); if ($('#app').textContent.trim() === 'Yükleniyor…') $('#app').innerHTML = `<div class="empty">⚠️ ${esc(e.message)}<br><small>Ayrıntı için tarayıcıda F12 → Console ve IntelliJ konsoluna bak.</small></div>` } };
const ytId = u => (String(u).match(/(?:youtu\.be\/|v=|embed\/|shorts\/)([\w-]{11})/) || [])[1];
const date = d => d ? new Date(d).toLocaleDateString('tr-TR') : '';

/* ---------- Üst menü + yönlendirme ---------- */
function nav() {
    const h = sayfa;
    const l = (p, t) => `<a href="${url(p)}" class="${h === p ? 'on' : ''}">${t}</a>`;
    $('#nav').innerHTML = `<div class="bar"><a class="logo" href="index.html">🎓 YKS<b>Video</b></a>
    <nav>${l('/', 'Videolar') + l('/canli', '🔴 Canlı Ders')}${me ? l('/favorites', 'Favorilerim') + l('/upload', 'Video Yükle') : ''}${l('/premium', '⭐ Premium')}${me?.role === 'ADMIN' ? l('/admin', 'Yönetim') : ''}</nav>
    <div class="user">${me ? `<span class="chip">${me.premium ? '⭐ ' : ''}${esc(me.name)} · ${roleTr[me.role]}</span><button class="btn ghost" onclick="logout()">Çıkış</button>` : '<a class="btn" href="giris.html">Giriş / Kayıt</a>'}</div></div>`;
}
const routes = {'/': home, '/login': loginPage, '/favorites': favPage, '/upload': uploadPage, '/admin': adminPage, '/premium': premiumPage, '/forgot': forgotPage, '/reset': resetPage, '/canli': canliSayfasi};
async function route() {
    const h = sayfa;
    nav();
    if (['/favorites', '/upload'].includes(h) && !me) return git('/login');
    if (h === '/admin' && me?.role !== 'ADMIN') return git('/');
    if (!$('#app').children.length) $('#app').innerHTML = '<div class="empty">Yükleniyor…</div>';
    await go(() => (routes[h] || home)());
}
const logout = () => { api('/auth/logout', 'POST').catch(() => {}); me = null; localStorage.removeItem('user'); git('/') };

/* ---------- Veri yükleme ---------- */
async function base() {
    S.subjects = await api('/subjects');
    const [v, t] = await Promise.all([api('/videos'), Promise.all(S.subjects.map(s => api('/topics/subject/' + s.id)))]);
    S.videos = v.reverse(); S.topics = t.flat();
    if (me) S.favs = new Set((await api('/favorites/user/' + me.id)).map(f => f.video.id));
}

/* ---------- Video kartı ---------- */
function card(v) {
    V[v.id] = v;
    const y = ytId(v.videoUrl), locked = v.premium && !v.videoUrl;
    return `<article class="card ${locked ? 'locked' : ''}" onclick="openVideo(${v.id})">
    <div class="thumb" ${y ? `style="background-image:url(https://img.youtube.com/vi/${y}/mqdefault.jpg)"` : ''}>${v.premium ? '<span class="badge-pr">⭐ Premium</span>' : ''}<span class="play">${locked ? '🔒' : '▶'}</span></div>
    <div class="body"><span class="tag">${esc(v.topic?.subject?.name)} · ${esc(v.topic?.name)}</span>
    <h3>${esc(v.title)}</h3><p class="meta">${esc(v.uploader?.name)} · ${date(v.createdAt)}</p></div>
    <button class="fav ${S.favs.has(v.id) ? 'on' : ''}" data-id="${v.id}" title="Favorilere ekle" onclick="event.stopPropagation();fav(${v.id})">♥</button></article>`;
}
const grid = list => list.length ? list.map(card).join('') : '<div class="empty">🎬 Burada henüz video yok.</div>';

/* ---------- Ana sayfa ---------- */
async function home() { await base(); drawHome() }
const chip = (t, on, fn) => `<button class="chip-b ${on ? 'on' : ''}" onclick="${fn}">${esc(t)}</button>`;
const pick = id => { S.sub = id; S.top = null; drawHome() };
const pickT = id => { S.top = id; drawHome() };
function drawHome() {
    const tops = S.topics.filter(t => t.subject.id === S.sub);
    $('#app').innerHTML = `<section class="hero"><h1>${me ? `Merhaba ${esc(me.name)} 👋` : 'YKS’ye birlikte hazırlanalım'}</h1>
    <p>Ders ders, konu konu video anlatımlar. İzle, soru sor, favorilerine ekle.</p>
    <input id="q" placeholder="🔍  Video ara…" value="${esc(S.q)}" oninput="S.q=this.value;drawGrid()"></section>
    <div class="chips">${chip('Tümü', !S.sub, 'pick(null)')}${S.subjects.map(s => chip(s.name, S.sub === s.id, `pick(${s.id})`)).join('')}</div>
    ${tops.length ? `<div class="chips small">${chip('Tüm konular', !S.top, 'pickT(null)')}${tops.map(t => chip(t.name, S.top === t.id, `pickT(${t.id})`)).join('')}</div>` : ''}
    <div class="grid" id="grid"></div>`;
    drawGrid();
}
function drawGrid() {
    const q = S.q.toLowerCase();
    $('#grid').innerHTML = grid(S.videos.filter(v => (!S.sub || v.topic.subject.id === S.sub) && (!S.top || v.topic.id === S.top) && (v.title + (v.description || '')).toLowerCase().includes(q)));
}

/* ---------- Favoriler ---------- */
const fav = id => go(async () => {
    if (!me) return git('/login');
    if (S.favs.has(id)) return toast('Bu video zaten favorilerinde 💙');
    await api('/favorites', 'POST', {user: {id: me.id}, video: {id}});
    S.favs.add(id); toast('Favorilere eklendi ♥');
    document.querySelectorAll(`.fav[data-id="${id}"]`).forEach(b => b.classList.add('on'));
});
async function favPage() {
    const f = await api('/favorites/user/' + me.id);
    S.favs = new Set(f.map(x => x.video.id));
    $('#app').innerHTML = `<h2 class="title">♥ Favori videolarım</h2><div class="grid">${grid(f.map(x => x.video).reverse())}</div>`;
}

/* ---------- Video detay + yorumlar ---------- */
const closeM = () => $('#modal').className = 'modal hidden';
const openVideo = id => go(async () => {
    const v = V[id], cs = (await api('/comments/video/' + id)).reverse(), y = ytId(v.videoUrl), locked = v.premium && !v.videoUrl;
    $('#modal').className = 'modal';
    $('#modal').onclick = e => { if (e.target.id === 'modal') closeM() };
    $('#modal').innerHTML = `<div class="sheet"><button class="x" onclick="closeM()">✕</button>
    <div class="player ${locked ? 'paywalled' : ''}">${locked ? paywall() : y ? `<iframe src="https://www.youtube.com/embed/${y}" allowfullscreen></iframe>` : `<video src="${esc(v.videoUrl)}" controls></video>`}</div>
    <div class="pad"><span class="tag">${esc(v.topic?.subject?.name)} · ${esc(v.topic?.name)}</span>
    <h2>${esc(v.title)}</h2><p class="meta">${esc(v.uploader?.name)} · ${date(v.createdAt)}</p>
    <p style="margin-top:12px">${esc(v.description)}</p>
    <h3>💬 Yorumlar ve sorular (${cs.length})</h3>
    ${me ? `<div class="row"><input id="cm" placeholder="Yorum yaz veya soru sor…" onkeydown="if(event.key==='Enter')send(${id})"><button class="btn" onclick="send(${id})">Gönder</button></div>`
        : '<p class="meta"><a href="giris.html" onclick="closeM()">Giriş yap</a>, yorum yazabilirsin.</p>'}
    ${cs.map(c => `<div class="cm"><span class="av">${esc((c.user?.name || '?')[0].toUpperCase())}</span><div><b>${esc(c.user?.name)}</b> <span class="meta">${roleTr[c.user?.role] || ''} · ${date(c.createdAt)}</span><div>${esc(c.content)}</div></div></div>`).join('')}
    </div></div>`;
});
const send = id => go(async () => {
    const t = $('#cm').value.trim();
    if (!t) return;
    await api('/comments', 'POST', {content: t, user: {id: me.id}, video: {id}});
    openVideo(id);
});

/* ---------- Giriş / Kayıt ---------- */
function loginPage() {
    mode = 1;
}
function tab(m) {
    mode = m;
    $('#auth').classList.toggle('login', m === 1);
    document.querySelectorAll('.tabs button').forEach((b, i) => b.classList.toggle('on', i === m - 1));
}
const auth = e => {
    e.preventDefault();
    go(async () => {
        const f = Object.fromEntries(new FormData(e.target));
        if (mode === 2) await api('/users/register', 'POST', {name: f.name, email: f.email, password: f.password, role: f.role, active: true});
        me = await api('/auth/login', 'POST', {email: f.email, password: f.password});
        localStorage.setItem('user', JSON.stringify(me));
        bildirSonra('Hoş geldin ' + me.name + ' 🎉'); git('/');
    });
};

/* ---------- Video yükleme ---------- */
async function uploadPage() {
    await base();
    if (!S.topics.length) { $('#app').innerHTML = '<div class="panel"><h2>Video Yükle</h2><p class="meta">Önce yönetici panelinden ders ve konu eklenmeli.</p></div>'; return }
    $('#app').innerHTML = `<div class="panel"><h2>🎬 Video Yükle</h2><form onsubmit="upload(event)">
    <label>Ders<select id="us" onchange="fillT()">${S.subjects.map(s => `<option value="${s.id}">${esc(s.name)}</option>`).join('')}</select></label>
    <label>Konu<select name="topic" id="ut"></select></label>
    <label>Başlık<input name="title" required></label>
    <label>Video bağlantısı<input name="videoUrl" required placeholder="https://www.youtube.com/watch?v=…"></label>
    <label>Açıklama<textarea name="description" rows="4"></textarea></label>
    ${['TEACHER', 'ADMIN'].includes(me.role) ? '<label class="chk"><input type="checkbox" name="premium"><span>⭐ Premium içerik (sadece Premium üyeler izleyebilir)</span></label>' : ''}
    <button class="btn">Yayınla</button></form></div>`;
    fillT();
}
const fillT = () => $('#ut').innerHTML = S.topics.filter(t => t.subject.id == $('#us').value).map(t => `<option value="${t.id}">${esc(t.name)}</option>`).join('');
const upload = e => {
    e.preventDefault();
    go(async () => {
        const f = Object.fromEntries(new FormData(e.target));
        await api('/videos', 'POST', {title: f.title, description: f.description, videoUrl: f.videoUrl, premium: f.premium === 'on', uploader: {id: me.id}, topic: {id: +f.topic}});
        bildirSonra('Video yayınlandı 🎉'); git('/');
    });
};

/* ---------- Yönetim paneli ---------- */
async function adminPage() {
    await base();
    const us = await api('/users');
    us.forEach(u => U[u.id] = u);
    const opt = r => ['STUDENT', 'TEACHER', 'ADMIN'].map(x => `<option value="${x}" ${x === r ? 'selected' : ''}>${roleTr[x]}</option>`).join('');
    $('#app').innerHTML = `<div class="panel wide"><h2>👥 Kullanıcılar</h2><div class="scroll"><table>
    <tr><th>Ad</th><th>E-posta</th><th>Rol</th><th>Premium</th><th>Aktif</th><th></th></tr>
    ${us.map(u => `<tr><td>${esc(u.name)}</td><td>${esc(u.email)}</td>
    <td><select onchange="updU(${u.id},{role:this.value})">${opt(u.role)}</select></td>
    <td>${u.premium ? '⭐ ' + date(u.premiumUntil) + ' a kadar ' : '— '}<button class="btn ghost" onclick="setPrem(${u.id},30)">+30 gün</button>${u.premium ? ` <button class="btn ghost" onclick="setPrem(${u.id},0)">Kaldır</button>` : ''}</td>
    <td><input type="checkbox" style="width:auto" ${u.active ? 'checked' : ''} onchange="updU(${u.id},{active:this.checked})"></td>
    <td>${u.id === me.id ? '' : `<button class="btn danger" onclick="delU(${u.id})">Sil</button>`}</td></tr>`).join('')}</table></div></div>
    <div class="panel wide"><h2>📚 Dersler ve konular</h2>
    <form class="row" onsubmit="addSub(event)"><input name="name" placeholder="Yeni ders (örn. Matematik)" required><button class="btn">Ders ekle</button></form>
    <form class="row" onsubmit="addTop(event)"><select name="subject" required>${S.subjects.map(s => `<option value="${s.id}">${esc(s.name)}</option>`).join('')}</select>
    <input name="name" placeholder="Yeni konu (örn. Türev)" required><button class="btn">Konu ekle</button></form>
    <div class="chips">${S.subjects.map(s => `<span class="chip-b">${esc(s.name)} (${S.topics.filter(t => t.subject.id === s.id).length} konu) <a onclick="delSub(${s.id})">✕</a></span>`).join('')}</div></div>`;
}
const updU = (id, ch) => go(async () => { await api('/users/admin/update/' + id, 'PUT', {...U[id], ...ch}); toast('Güncellendi ✓') });
const setPrem = (id, days) => go(async () => {
    await api('/premium/admin/' + (days > 0 ? 'grant/' + id + '?days=' + days : 'revoke/' + id), 'POST');
    if (id === me.id) { me = await api('/auth/me'); localStorage.setItem('user', JSON.stringify(me)); nav() }
    toast('Premium güncellendi ✓'); adminPage();
});
const delU = id => confirm('Kullanıcı silinsin mi?') && go(async () => { await api('/users/admin/delete/' + id, 'DELETE'); adminPage() });
const delSub = id => confirm('Ders silinsin mi?') && go(async () => { await api('/subjects/' + id, 'DELETE'); adminPage() });
const addSub = e => { e.preventDefault(); go(async () => { await api('/subjects', 'POST', {name: new FormData(e.target).get('name')}); adminPage() }) };
const addTop = e => {
    e.preventDefault();
    go(async () => {
        const f = new FormData(e.target);
        await api('/topics', 'POST', {name: f.get('name'), subject: {id: +f.get('subject')}}); adminPage();
    });
};

/* ---------- Premium: paywall, paketler, ödeme ---------- */
const paywall = () => `<div class="paywall"><div class="lock">🔒</div><h3>Bu video Premium üyelere özel</h3>
    <p>Premium’a geçerek tüm özel konu anlatımlarına erişebilirsin.</p>
    <a class="btn" href="${me ? 'premium.html' : 'giris.html'}" onclick="closeM()">${me ? '⭐ Premium’a geç' : 'Giriş yap'}</a></div>`;
const tl = n => Number(n).toLocaleString('tr-TR', {minimumFractionDigits: 2, maximumFractionDigits: 2}) + ' ₺';
let plans = [];

async function premiumPage() {
    plans = await api('/premium/plans');
    const pend = me ? await api('/premium/pending') : {};
    const monthly = plans.find(p => p.days === 30);
    const active = me?.premium;
    $('#app').innerHTML = `<section class="hero"><h1>⭐ YKS<b>Video</b> Premium</h1>
    <p>${active ? `Premium üyeliğin <b>${date(me.premiumUntil)}</b> tarihine kadar aktif. Süreni dilersen şimdiden uzatabilirsin.<br><button class="btn danger" onclick="uyelikIptal()">Üyeliği iptal et</button>` : 'Premium işaretli tüm özel konu anlatımlarına sınırsız eriş.'}</p>
    <ul class="perks"><li>🔓 Premium işaretli tüm videoları izle</li><li>⭐ Profilinde Premium rozeti</li><li>🔁 Otomatik yenileme yok: süre bitince kartından yeniden çekim yapılmaz</li><li>🔒 Ödeme iyzico’nun güvenli sayfasında yapılır</li></ul></section>
    ${pend.plan ? `<div class="pending"><div>⏳ Tamamlanmamış bir ödemen var: <b>${esc(pend.label)}</b> · ${tl(pend.amount)}</div>
    <div class="pbtn"><button class="btn" onclick="buy('${esc(pend.plan)}')">Ödemeye devam et</button><button class="btn ghost" onclick="cancelPend()">Vazgeç</button></div></div>` : ''}
    <div class="plans">${plans.map(p => {
        const perMonth = p.price / (p.days / 30), save = monthly && p !== monthly ? Math.round((1 - perMonth / monthly.price) * 100) : 0;
        return `<div class="plan ${save > 0 ? 'best' : ''}">${save > 0 ? `<span class="ribbon">%${save} tasarruf</span>` : ''}
        <h3>${esc(p.label)}</h3><div class="price">${tl(p.price)}</div>
        <p class="meta">${p.days} gün erişim · ayda ≈ ${tl(perMonth)}</p>
        <button class="btn" onclick="buy('${esc(p.key)}')">${active ? 'Süreyi uzat' : 'Premium ol'}</button></div>`;
    }).join('')}</div>
    ${me ? '<div id="hist"></div>' : '<p class="meta" style="text-align:center;margin-top:18px"><a href="giris.html">Giriş yap</a> veya kayıt ol, sonra Premium’a geç.</p>'}`;
    if (me) payHistory();
}
async function payHistory() {
    const h = await api('/premium/history');
    if (!h.length) return;
    $('#hist').innerHTML = `<div class="panel wide"><h2>🧾 Ödeme geçmişim</h2><div class="scroll"><table>
    <tr><th>Tarih</th><th>Paket</th><th>Tutar</th><th>Kart</th><th>Durum</th></tr>
    ${h.map(x => `<tr><td>${date(x.createdAt)}</td><td>${esc(plans.find(p => p.key === x.plan)?.label || x.plan)}</td><td>${tl(x.amount)}</td>
    <td>${x.cardLast4 ? '•••• ' + esc(x.cardLast4) : ''}</td><td>${x.iadeZamani ? '↩️ İade edildi' : x.status === 'PAID' ? '✅ Ödendi' : x.status === 'PENDING' ? '⏳ Bekliyor' : x.status === 'CANCELED' ? '⚪ Vazgeçildi' : '❌ Başarısız'}</td></tr>`).join('')}</table></div></div>`;
}
// iyzico SANDBOX ödeme formu bu sayfanın içindeki pencerede açılır (başka sayfaya gidilmez).
const buy = key => {
    if (!me) return git('/login');
    const p = plans.find(x => x.key === key);
    $('#modal').className = 'modal';
    $('#modal').onclick = null; // form açıkken dışarı tıklayınca kapanmasın
    $('#modal').innerHTML = `<div class="sheet pay"><button class="x" onclick="closePay()">✕</button><div class="pad">
    <h2>💳 Ödeme</h2><p class="meta">${esc(p.label)} · <b>${tl(p.price)}</b> · ${p.days} gün</p>
    <div class="testnote">🧪 <b>iyzico Sandbox (test):</b> gerçek kart kullanma, gerçek para çekilmez.<br>Test kartı: <code>5528 7900 0000 0008</code> · Tarih: ileri bir tarih · CVC: <code>123</code> · 3D Secure şifresi: <code>283126</code></div>
    <p id="payLoading" class="meta">Ödeme formu yükleniyor…</p>
    <div id="iyzipay-checkout-form" class="responsive"></div></div></div>`;
    go(async () => {
        try {
            const r = await api('/premium/checkout', 'POST', {plan: key});
            if (!r.checkoutFormContent) { location.href = r.paymentPageUrl; return } // yedek: iyzico sayfası
            // innerHTML script çalıştırmaz; createContextualFragment ile eklenen script çalışır
            document.body.appendChild(document.createRange().createContextualFragment(r.checkoutFormContent));
            setTimeout(() => $('#payLoading')?.remove(), 1500);
        } catch (err) { closeM(); throw err }
    });
};
// Ödeme penceresini kapat: iyzico betiği sayfada tek seferlik kurulduğu için sayfa yenilenir
const closePay = () => location.reload();
const cancelPend = () => go(async () => { await api('/premium/pending/cancel', 'POST'); toast('Bekleyen ödeme iptal edildi'); route() });

const uyelikIptal = () => confirm('Üyeliğin hemen sona erecek. İade yalnızca satın almadan kısa süre sonra yapılan iptallerde geçerlidir. Devam edilsin mi?') && go(async () => {
    const r = await api('/premium/iptal', 'POST');
    me = await api('/auth/me'); localStorage.setItem('user', JSON.stringify(me));
    await route(); toast(r.message);
});

/* ---------- Canlı dersler ---------- */
const durumAdi = {PLANLANDI: '🗓️ Planlandı', YAYINDA: '🔴 Yayında', BITTI: '✔️ Bitti'};
async function canliSayfasi() {
    const dersler = await api('/canli-dersler');
    const form = me ? `<div class="panel"><h2>Canlı ders aç</h2><form onsubmit="dersEkle(event)">
    <label>Başlık<input name="baslik" maxlength="150" required></label>
    <label>Açıklama<textarea name="aciklama" maxlength="1000" rows="3"></textarea></label>
    <label>Başlangıç (boş bırakırsan hemen başlar)<input name="baslangicZamani" type="datetime-local"></label>
    <label>Süre (dakika)<input name="sureDakika" type="number" min="1" value="40" required></label>
    ${me.role !== 'STUDENT' ? '<label class="chk"><input type="checkbox" name="premium"><span>⭐ Sadece Premium üyeler</span></label>' : ''}
    <button class="btn">Dersi oluştur</button></form></div>` : '';
    $('#app').innerHTML = `<h2 class="title">🔴 Canlı dersler</h2>${dersler.map(d => `<div class="panel wide">
    <h3>${d.premium ? '⭐ ' : ''}${esc(d.baslik)}</h3>
    <p class="meta">${durumAdi[d.durum]} · ${esc(d.ogretmen)} · ${new Date(d.baslangicZamani).toLocaleString('tr-TR', {dateStyle: 'medium', timeStyle: 'short'})} · ${d.sureDakika} dk</p>
    <p>${esc(d.aciklama)}</p>
    ${d.baglanti && d.durum !== 'BITTI' ? `<button class="btn" onclick="dersAc('${esc(d.baglanti)}')">Derse katıl</button>`
        : d.durum === 'BITTI' ? '' : !me ? '<a href="giris.html">Katılmak için giriş yap</a>'
        : d.premium && !me.premium ? '<a href="premium.html">Premium’a geç</a>' : '<span class="meta">Ders başlayınca katılabilirsin.</span>'}
    ${d.yonetebilir ? `${d.durum === 'PLANLANDI' ? ` <button class="btn" onclick="dersIslem(${d.id},'/baslat')">Başlat</button>` : ''}${d.durum === 'YAYINDA' ? ` <button class="btn ghost" onclick="dersIslem(${d.id},'/bitir')">Bitir</button>` : ''} <button class="btn danger" onclick="confirm('Ders silinsin mi?') && dersIslem(${d.id},'','DELETE')">Sil</button>` : ''}
    </div>`).join('') || '<div class="empty">Henüz canlı ders yok.</div>'}${form}`;
}
const dersIslem = (id, yol, metot = 'POST') => go(async () => { await api('/canli-dersler/' + id + yol, metot); await canliSayfasi() });
// Kamera ve mikrofon tarayıcıda yalnızca HTTPS (veya localhost) üzerinde açılır
const dersAc = adres => {
    if (!window.isSecureContext) return toast('Kamera için site HTTPS ile açılmalı', true);
    $('#modal').className = 'modal';
    $('#modal').onclick = null;
    $('#modal').innerHTML = `<div class="sheet"><button class="x" onclick="dersKapat()">✕</button>
    <iframe src="${esc(adres)}" allow="camera; microphone; display-capture; autoplay; fullscreen" style="width:100%;height:75vh;border:0"></iframe></div>`;
};
const dersKapat = () => { $('#modal').innerHTML = ''; closeM() };
const dersEkle = e => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.target));
    go(async () => {
        await api('/canli-dersler', 'POST', {...f, baslangicZamani: f.baslangicZamani || null, sureDakika: +f.sureDakika, premium: f.premium === 'on'});
        toast('Ders eklendi'); await canliSayfasi();
    });
};

/* ---------- Şifremi unuttum / sıfırla ---------- */
let resetToken = '';
function forgotPage() {
}
const forgot = e => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.target)), b = e.target.querySelector('button');
    b.disabled = true;
    go(async () => {
        try {
            const r = await api('/auth/forgot', 'POST', {email: f.email});
            $('#app').innerHTML = `<div class="auth"><h2 style="margin-top:0">📧 E-postanı kontrol et</h2><p>${esc(r.message)}</p>
            <p class="meta">Bağlantı 30 dakika geçerlidir. Gelmediyse spam klasörüne bak.</p>
            <p style="text-align:center"><a href="giris.html">Girişe dön</a></p></div>`;
        } catch (err) { b.disabled = false; throw err }
    });
};
function resetPage() {
    if (!resetToken) {
        $('#app').innerHTML = `<div class="auth"><h2 style="margin-top:0">Bağlantı geçersiz</h2><p class="meta">Şifre sıfırlama bağlantısı bulunamadı. E-postadaki bağlantıya tekrar tıkla veya yeni bir bağlantı iste.</p>
        <p style="text-align:center"><a href="sifremi-unuttum.html">Yeni bağlantı iste</a></p></div>`;
        return;
    }
    $('#app').innerHTML = `<div class="auth"><h2 style="margin-top:0">🔑 Yeni şifre belirle</h2>
    <form onsubmit="resetPw(event)"><label>Yeni şifre (en az 6 karakter)<input name="p1" type="password" minlength="6" autocomplete="new-password" required></label>
    <label>Yeni şifre (tekrar)<input name="p2" type="password" minlength="6" autocomplete="new-password" required></label>
    <button class="btn">Şifreyi güncelle</button></form></div>`;
}
const resetPw = e => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.target));
    if (f.p1 !== f.p2) return toast('Şifreler aynı değil', true);
    go(async () => {
        const r = await api('/auth/reset', 'POST', {token: resetToken, password: f.p1});
        resetToken = '';
        bildirSonra(r.message); git('/login');
    });
};

// Açılışta: sunucudaki oturum hâlâ geçerli mi? (premium durumu da böylece güncellenir)
(async () => {
    try { me = await api('/auth/me'); localStorage.setItem('user', JSON.stringify(me)) }
    catch { me = null; localStorage.removeItem('user') }
    // iyzico ödemeden döndüyse sonucu göster (adres: /?odeme=ok#/premium)
    const q = new URLSearchParams(location.search);
    if (q.has('reset')) { // şifre sıfırlama e-postasındaki bağlantı (/?reset=TOKEN)
        resetToken = q.get('reset');
        history.replaceState(null, '', location.pathname); // token adres çubuğunda kalmasın
        route();
        return;
    }
    if (q.has('odeme')) {
        history.replaceState(null, '', location.pathname);
        await route();
        q.get('odeme') === 'ok' ? toast('Ödeme alındı, Premium aktif! ⭐') : toast('Ödeme tamamlanamadı: ' + (q.get('mesaj') || 'bilinmeyen hata'));
        return;
    }
    await route();
    const m = sessionStorage.getItem('bildirim');
    if (m) { sessionStorage.removeItem('bildirim'); toast(m) }
})();
