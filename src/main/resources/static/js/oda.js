// Kamera/mikrofon: tarayıcının WebRTC API'si. Cihazları tanıştıran: Spring WebSocket (/ws/ders)
const id = new URLSearchParams(location.search).get('id');
const baglantilar = {};
let yerel, soket;
const yaz = m => document.getElementById('durum').textContent = m;

function videoEkle(kim, akis) {
    let v = document.getElementById('v-' + kim);
    if (!v) {
        v = document.createElement('video');
        v.id = 'v-' + kim; v.autoplay = true; v.playsInline = true; v.muted = kim === 'ben';
        document.getElementById('videolar').append(v);
    }
    v.srcObject = akis;
}

const gonder = (kime, veri) => soket.send(JSON.stringify({kime, veri}));

function baglanti(kim) {
    if (baglantilar[kim]) return baglantilar[kim];
    const pc = new RTCPeerConnection({iceServers: [{urls: 'stun:stun.l.google.com:19302'}]});
    pc.bekleyen = [];
    yerel.getTracks().forEach(t => pc.addTrack(t, yerel));
    pc.onicecandidate = e => e.candidate && gonder(kim, {aday: e.candidate});
    pc.ontrack = e => videoEkle(kim, e.streams[0]);
    return baglantilar[kim] = pc;
}

async function isle(m) {
    if (m.tip === 'liste') {
        yaz(m.kisiler.length ? 'Derse bağlandın' : 'Diğer katılımcılar bekleniyor…');
        for (const kim of m.kisiler) {
            const pc = baglanti(kim);
            await pc.setLocalDescription(await pc.createOffer());
            gonder(kim, {sdp: pc.localDescription});
        }
    } else if (m.tip === 'sinyal') {
        const pc = baglanti(m.kimden);
        if (m.veri.sdp) {
            await pc.setRemoteDescription(m.veri.sdp);
            if (m.veri.sdp.type === 'offer') {
                await pc.setLocalDescription(await pc.createAnswer());
                gonder(m.kimden, {sdp: pc.localDescription});
            }
            for (const a of pc.bekleyen.splice(0)) await pc.addIceCandidate(a);
            yaz('Derse bağlandın');
        } else if (pc.remoteDescription) await pc.addIceCandidate(m.veri.aday);
        else pc.bekleyen.push(m.veri.aday);
    } else if (m.tip === 'ayrildi') {
        baglantilar[m.kimden]?.close();
        delete baglantilar[m.kimden];
        document.getElementById('v-' + m.kimden)?.remove();
    }
}

function acKapa(tur, dugme) {
    yerel?.getTracks().filter(t => t.kind === tur).forEach(t => {
        t.enabled = !t.enabled;
        dugme.textContent = (tur === 'audio' ? 'Mikrofonu ' : 'Kamerayı ') + (t.enabled ? 'kapat' : 'aç');
    });
}

(async () => {
    try {
        yerel = await navigator.mediaDevices.getUserMedia({video: {facingMode: 'user'}, audio: true});
    } catch (e) {
        return yaz('Kamera açılamadı: ' + e.name);
    }
    videoEkle('ben', yerel);
    soket = new WebSocket((location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host + '/ws/ders?id=' + id);
    let sira = Promise.resolve();   // mesajlar sırayla işlensin
    soket.onmessage = e => sira = sira.then(() => isle(JSON.parse(e.data))).catch(console.error);
    soket.onclose = () => yaz('Bağlantı kapandı. Giriş yaptığından ve dersin yayında olduğundan emin ol.');
})();
