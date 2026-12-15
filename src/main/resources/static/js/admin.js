async function adminPage() {
    if (!(await need())) return;
    if (me.role !== 'ADMIN') return location.href = 'index.html';
    await base();
    const us = await api('/users');
    us.forEach(u => U[u.id] = u);
    const opt = r => ['STUDENT', 'TEACHER', 'ADMIN'].map(x => `<option value="${x}" ${x === r ? 'selected' : ''}>${roleTr[x]}</option>`).join('');
    $('#app').innerHTML = `<div class="panel wide"><h2>👥 Kullanıcılar</h2><div class="scroll"><table>
    <tr><th>Ad</th><th>E-posta</th><th>Rol</th><th>Aktif</th><th></th></tr>
    ${us.map(u => `<tr><td>${esc(u.name)}</td><td>${esc(u.email)}</td>
    <td><select onchange="updU(${u.id},{role:this.value})">${opt(u.role)}</select></td>
    <td><input type="checkbox" style="width:auto" ${u.active ? 'checked' : ''} onchange="updU(${u.id},{active:this.checked})"></td>
    <td>${u.id === me.id ? '' : `<button class="btn danger" onclick="delU(${u.id})">Sil</button>`}</td></tr>`).join('')}</table></div></div>
    <div class="panel wide"><h2>📚 Dersler ve konular</h2>
    <form class="row" onsubmit="addSub(event)"><input name="name" placeholder="Yeni ders (örn. Matematik)" required><button class="btn">Ders ekle</button></form>
    <form class="row" onsubmit="addTop(event)"><select name="subject" required>${S.subjects.map(s => `<option value="${s.id}">${esc(s.name)}</option>`).join('')}</select>
    <input name="name" placeholder="Yeni konu (örn. Türev)" required><button class="btn">Konu ekle</button></form>
    ${S.subjects.map(s => `<div class="chips"><span class="chip-b on">${esc(s.name)} <a class="rm" onclick="delSub(${s.id})" title="Dersi sil">✕</a></span>
    ${S.topics.filter(t => t.subject.id === s.id).map(t => `<span class="chip-b">${esc(t.name)} <a class="rm" onclick="delTop(${t.id})" title="Konuyu sil">✕</a></span>`).join('')}</div>`).join('')}</div>`;
}
const updU = (id, ch) => go(async () => { await api('/users/admin/update/' + id, 'PUT', {...U[id], ...ch}); toast('Güncellendi ✓') });
const delU = id => confirm('Kullanıcı silinsin mi? Yüklediği videolar, yorumları ve favorileri de silinir.') && go(async () => { await api('/users/admin/delete/' + id, 'DELETE'); adminPage() });
const delTop = id => confirm('Konu silinsin mi? Konudaki tüm videolar, yorumlar ve favoriler de silinir.') && go(async () => { await api('/topics/' + id, 'DELETE'); toast('Konu silindi'); adminPage() });
const delSub = id => confirm('Ders silinsin mi? Dersin tüm konuları, videoları, yorumları ve favorileri de silinir.') && go(async () => { await api('/subjects/' + id, 'DELETE'); adminPage() });
const addSub = e => { e.preventDefault(); go(async () => { await api('/subjects', 'POST', {name: new FormData(e.target).get('name')}); adminPage() }) };
const addTop = e => {
    e.preventDefault();
    go(async () => {
        const f = new FormData(e.target);
        await api('/topics/subject/' + f.get('subject'), 'POST', {name: f.get('name')}); adminPage();
    });
};

go(adminPage);
