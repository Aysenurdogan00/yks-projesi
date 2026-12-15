function loginPage() {
    $('#app').innerHTML = `<div class="auth login" id="auth"><div class="tabs"><button class="on" onclick="tab(1)">Giriş Yap</button><button onclick="tab(2)">Kayıt Ol</button></div>
    <form onsubmit="auth(event)">
    <label class="reg">Ad Soyad<input name="name" maxlength="50"></label>
    <label>E-posta<input name="email" type="email" required></label>
    <label>Şifre<input name="password" type="password" required></label>
    <label class="reg">Ben bir…<select name="role"><option value="STUDENT">Öğrenciyim</option><option value="TEACHER">Öğretmenim</option></select></label>
    <button class="btn">Devam et</button></form></div>`;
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
        toast('Hoş geldin ' + me.name + ' 🎉'); setTimeout(() => location.href = 'index.html', 600);
    });
};

loginPage();
