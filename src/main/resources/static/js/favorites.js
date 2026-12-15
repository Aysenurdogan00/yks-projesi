async function favPage() {
    if (!(await need())) return;
    const f = await api('/favorites/user/' + me.id);
    S.favs = new Set(f.map(x => x.video.id));
    $('#app').innerHTML = `<h2 class="title">♥ Favori videolarım</h2><div class="grid">${grid(f.map(x => x.video).reverse())}</div>`;
}

go(favPage);
