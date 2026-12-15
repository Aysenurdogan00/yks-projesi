/* Uygulama içi canlı ders (WebRTC). Video tarayıcılar arasında doğrudan akar;
   sunucu sadece bağlantı mesajlarını (offer / answer / candidate) taşır. */
const LID = +new URLSearchParams(location.search).get('id');
const ICE = {iceServers: [{urls: 'stun:stun.l.google.com:19302'}]};
const PEER = Array.from(crypto.getRandomValues(new Uint8Array(12)), b => b.toString(16).padStart(2, '0')).join('');
let lesson, isHost, stream, pc, running = false;
const pcs = {};                                   // host: izleyici kimliği -> bağlantı
const sleep = ms => new Promise(r => setTimeout(r, ms));
const info = t => $('#info').textContent = t;
const sig = (to, type, obj) => api(`/live/${LID}/signal`, 'POST', {peer: isHost ? 'host' : PEER, to, type, data: JSON.stringify(obj)});

async function roomPage() {
    if (!(await need())) return;
    lesson = await api('/live/' + LID);
    isHost = lesson.host.id === me.id;
    $('#app').innerHTML = `<h2 class="title">📡 ${esc(lesson.title)}</h2>
    <p class="meta">📅 ${fmt(lesson.startTime)} · ${esc(lesson.host.name)}</p>
    <div class="panel wide"><div class="stage"><video id="v" autoplay playsinline ${isHost ? 'muted' : ''}></video></div>
    <p id="info" class="meta" style="margin:12px 0"></p><div class="row" id="ctl">${isHost
        ? '<button class="btn" id="b1" onclick="hostStart()">▶ Yayını başlat</button><button class="btn ghost" id="b2" onclick="shareScreen()" disabled>🖥 Ekranı paylaş</button><button class="btn danger" id="b3" onclick="hostEnd()" disabled>⏹ Dersi bitir</button>'
        : '<button class="btn" id="b1" onclick="viewerJoin()">Derse katıl</button>'}</div></div>`;
    info(isHost ? 'Yayını başlatınca tarayıcı kamera ve mikrofon izni isteyecek. Ders saatinden 15 dakika önce başlatabilirsin.'
        : lesson.live ? '🔴 Ders canlı! Katıl düğmesine bas.' : 'Ders henüz başlamadı. Başlayınca bu sayfayı yenileyip katılabilirsin.');
}

/* ---------- Ortak ---------- */
const mk = id => {
    const p = new RTCPeerConnection(ICE);
    p.q = [];
    p.onicecandidate = e => e.candidate && sig(id, 'candidate', e.candidate).catch(() => {});
    return p;
};
const cand = (p, data) => { if (!p) return; const c = JSON.parse(data); p.remoteDescription ? p.addIceCandidate(c).catch(() => {}) : p.q.push(c) };
const flush = async p => { for (const c of p.q.splice(0)) await p.addIceCandidate(c).catch(() => {}) };
async function loop(peer, handler) {
    let errs = 0;
    while (running) {
        try {
            const r = await api(`/live/${LID}/poll?peer=${peer}`);
            errs = 0;
            if (!r.live) return ended('Ders sona erdi.');
            for (const s of r.signals) await handler(s);
        } catch (e) { if (++errs >= 3) return ended('Bağlantı koptu. Sayfayı yenileyip tekrar katıl.') }
        await sleep(1000);
    }
}
function ended(t) {
    running = false;
    stream?.getTracks().forEach(x => x.stop());
    Object.values(pcs).forEach(p => p.close()); pc?.close();
    info('⏹ ' + t);
    document.querySelectorAll('#ctl button').forEach(b => b.disabled = true);
}

/* ---------- Öğretmen (yayıncı) ---------- */
const count = () => info('🔴 Yayındasın. İzleyici sayısı: ' + Object.keys(pcs).length);
const hostStart = () => go(async () => {
    if (!navigator.mediaDevices) throw new Error('Kamera için siteyi http://localhost:8081 adresinden aç (başka cihazlarda HTTPS gerekir).');
    stream = await navigator.mediaDevices.getUserMedia({video: true, audio: true});
    $('#v').srcObject = stream;
    await api(`/live/${LID}/start`, 'POST');
    running = true;
    $('#b1').disabled = true; $('#b2').disabled = false; $('#b3').disabled = false; count();
    loop('host', async s => {
        if (s.type === 'join') {
            const p = pcs[s.from] = mk(s.from);
            stream.getTracks().forEach(t => p.addTrack(t, stream));
            await p.setLocalDescription(await p.createOffer());
            await sig(s.from, 'offer', p.localDescription); count();
        } else if (s.type === 'answer') { const p = pcs[s.from]; if (p) { await p.setRemoteDescription(JSON.parse(s.data)); await flush(p) } }
        else if (s.type === 'candidate') cand(pcs[s.from], s.data);
        else if (s.type === 'leave') { pcs[s.from]?.close(); delete pcs[s.from]; count() }
    });
});
async function swapVideo(t) {
    for (const p of Object.values(pcs)) await p.getSenders().find(s => s.track?.kind === 'video')?.replaceTrack(t);
    const old = stream.getVideoTracks()[0]; stream.removeTrack(old); old.stop(); stream.addTrack(t);
}
const shareScreen = () => go(async () => {
    const t = (await navigator.mediaDevices.getDisplayMedia({video: true})).getVideoTracks()[0];
    await swapVideo(t);
    t.onended = () => running && go(async () => swapVideo((await navigator.mediaDevices.getUserMedia({video: true})).getVideoTracks()[0]));
});
const hostEnd = () => go(async () => { await api(`/live/${LID}/end`, 'POST'); ended('Ders bitirildi.') });

/* ---------- İzleyici ---------- */
const viewerJoin = () => go(async () => {
    pc = mk('host');
    pc.ontrack = e => { $('#v').srcObject = e.streams[0]; $('#v').play().catch(() => {}) };
    await api(`/live/${LID}/join`, 'POST', {peer: PEER});
    running = true; $('#b1').disabled = true; info('Bağlanılıyor…');
    loop(PEER, async s => {
        if (s.type === 'offer') {
            await pc.setRemoteDescription(JSON.parse(s.data)); await flush(pc);
            await pc.setLocalDescription(await pc.createAnswer());
            await sig('host', 'answer', pc.localDescription); info('🔴 Canlı yayını izliyorsun');
        } else if (s.type === 'candidate') cand(pc, s.data);
    });
});

// Sayfadan ayrılınca izleyici dersten çıkar, öğretmen yayını kapatır
addEventListener('pagehide', () => {
    if (!running) return;
    fetch(`${API}/live/${LID}/${isHost ? 'end' : 'leave'}`, {method: 'POST', keepalive: true,
        headers: {'Content-Type': 'application/json', 'X-XSRF-TOKEN': csrf()}, body: JSON.stringify({peer: PEER})});
});
go(roomPage);
