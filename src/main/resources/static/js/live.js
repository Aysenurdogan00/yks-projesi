let LS = [], SUBS = [], liveSub = null;
const lchip = (t, on, fn) => `<button class="chip-b ${on ? 'on' : ''}" onclick="${fn}">${esc(t)}</button>`;
async function livePage() {
    await ready;
    if (!me) { $('#app').innerHTML = '<div class="panel"><h2>📡 Canlı Dersler</h2><p class="meta"><a href="login.html">Giriş yap</a>, canlı dersleri görmek ve oluşturmak için.</p></div>'; return }
    SUBS = await api('/subjects');
    $('#app').innerHTML = `<h2 class="title">📡 Canlı Dersler</h2>
    <div class="panel wide"><h2>➕ Canlı ders oluştur</h2>
    <p class="meta" style="margin-bottom:14px">Dersi, tarih ve saatini seç. Ders saati gelince (en fazla 15 dakika önce) bu sayfadan <b>Dersi başlat</b> düğmesine basarsın; diğer kullanıcılar da aynı yerden <b>Derse katıl</b> der.</p>
    <form onsubmit="addLive(event)">
    <label>Ders<select name="subject" required><option value="">Ders seç…</option>${SUBS.map(s => `<option value="${s.id}">${esc(s.name)}</option>`).join('')}</select></label>
    <label>Başlık<input name="title" required maxlength="150" placeholder="Örn. Türev - soru çözümü"></label>
    <label>Tarih ve saat<input name="startTime" type="datetime-local" required></label>
    <label>Açıklama<textarea name="description" rows="3" maxlength="1000"></textarea></label>
    <button class="btn">Oluştur</button></form></div>
    <div class="chips" id="liveFilter"></div><div class="grid" id="liveList"></div>`;
    await refreshLive();
    setInterval(() => refreshLive().catch(() => {}), 15000);   // canlı olan dersler kendiliğinden güncellenir
}
async function refreshLive() { LS = await api('/live'); drawLive() }
const pickLive = id => { liveSub = id; drawLive() };
function drawLive() {
    $('#liveFilter').innerHTML = lchip('Tüm dersler', !liveSub, 'pickLive(null)') + SUBS.map(s => lchip(s.name, liveSub === s.id, `pickLive(${s.id})`)).join('');
    const ls = LS.filter(l => !liveSub || l.subject?.id === liveSub);
    $('#liveList').innerHTML = ls.length ? ls.map(liveCard).join('') : '<div class="empty">📅 Bu filtrede yaklaşan canlı ders yok.</div>';
}
const addLive = e => {
    e.preventDefault();
    go(async () => {
        const f = Object.fromEntries(new FormData(e.target));
        const subjectId = f.subject;
        delete f.subject;
        await api('/live/subject/' + subjectId, 'POST', f); toast('Canlı ders oluşturuldu 📡'); e.target.reset(); refreshLive();
    });
};
go(livePage);
