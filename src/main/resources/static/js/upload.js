async function uploadPage() {
    if (!(await need())) return;
    await base();
    if (!S.topics.length) { $('#app').innerHTML = '<div class="panel"><h2>Video Yükle</h2><p class="meta">Önce yönetici panelinden ders ve konu eklenmeli.</p></div>'; return }
    $('#app').innerHTML = `<div class="panel"><h2>🎬 Video Yükle</h2><form onsubmit="upload(event)">
    <label>Ders<select id="us" onchange="fillT()">${S.subjects.map(s => `<option value="${s.id}">${esc(s.name)}</option>`).join('')}</select></label>
    <label>Konu<select name="topic" id="ut"></select></label>
    <label>Başlık<input name="title" required></label>
    <label>YouTube bağlantısı<input name="videoUrl" required placeholder="https://www.youtube.com/watch?v=…"></label>
    <label>Açıklama<textarea name="description" rows="4"></textarea></label>
    <button class="btn">Yayınla</button></form></div>`;
    fillT();
}
const fillT = () => $('#ut').innerHTML = S.topics.filter(t => t.subject.id == $('#us').value).map(t => `<option value="${t.id}">${esc(t.name)}</option>`).join('');
const upload = e => {
    e.preventDefault();
    go(async () => {
        const f = Object.fromEntries(new FormData(e.target));
        await api('/videos/topic/' + f.topic, 'POST', {title: f.title, description: f.description, videoUrl: f.videoUrl});
        toast('Video yayınlandı 🎉'); location.href = 'index.html';
    });
};

go(uploadPage);
