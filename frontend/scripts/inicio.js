(async () => {
  Menu.pintar();
  const zonaFilas = document.getElementById("filas");
  const zonaDestacada = document.getElementById("destacada");
  const zonaMosaicos = document.getElementById("mosaicos");
  const TIPOS = [["Todo", icono("rejilla") + " Todo"], ["Película", icono("pelicula") + " Películas"], ["Serie", icono("serie") + " Series"], ["Anime", icono("estrella") + " Anime"]];
  let tipo = "Todo", genero = null, inicio = null, categorias = [], masAbierto = false;
  const PRIMEROS = 8;

  function pintarFilas(d, filas) {
    zonaFilas.innerHTML = filas.filter(f => f.peliculas.length).map((f, i) => `
      <section id="${f.id}" class="aparece" style="animation-delay:${i * 0.06}s">
        <div class="cabeza-fila">
          <h2 class="titulo-seccion" style="--c:${COLORES_ACENTO[i % COLORES_ACENTO.length]}">${escapar(f.titulo)}<small>${escapar(f.detalle)}</small></h2>
          <button type="button" class="ver-todo">Ver todo ${icono("der")}</button>
        </div>
        <div class="carrusel-caja">
          <button type="button" class="flecha izq" aria-label="Anteriores">${icono("izq")}</button>
          <div class="carrusel">${f.peliculas.map(x => tarjeta(x, { vistas: d.vistas, conMatch: f.id === "para-ti" })).join("")}</div>
          <button type="button" class="flecha der" aria-label="Siguientes">${icono("der")}</button>
        </div>
      </section>`).join("");
    activarFlechas();
  }

  function pintarDestacada(d) {
    const p = d.destacada;
    if (!p) { zonaDestacada.innerHTML = ""; return; }
    zonaDestacada.innerHTML = `
      <div class="destacada aparece">
        <div>
          <span class="etiqueta" style="--g:var(--c2)">★ ${p.puntaje}% para ti</span>
          <h1>${escapar(p.titulo)}</h1>
          <div class="datos">${p.anio} · ${escapar(p.tipo)} · ${escapar(p.generos.join(", "))} · ${escapar(p.clasificacion)}</div>
          <div class="motivo">${icono("foco")} ${escapar(p.motivo)}</div>
          <div class="fila-botones izq">
            <a class="btn btn-1" href="pelicula.html?id=${p.id}">${icono("triangulo")} Ver detalles</a>
            <button class="btn btn-3" id="agregar-destacada">${icono("mas")} Favoritos</button>
          </div>
        </div>
        ${tarjeta(p, { grande: true })}
      </div>`;
    const b = document.getElementById("agregar-destacada");
    const pintarFavorito = si => { b.dataset.si = si ? "1" : ""; b.innerHTML = si ? icono("check") + " En favoritos" : icono("mas") + " Favoritos"; };
    pintarFavorito(d.lista.includes(p.id));
    b.addEventListener("click", async () => {
      try {
        const r = await api("/interaccion/lista", { peliculaId: p.id, agregar: !b.dataset.si });
        pintarFavorito(r.enLista);
        Avisos.mostrar(r.mensaje);
      } catch (e) { mostrarError(e); }
    });
  }

  function pintarBotones() {
    document.getElementById("tipos").innerHTML = TIPOS.map(([v, t]) =>
      `<button type="button" class="boton-tipo ${tipo === v ? "si" : ""}" data-tipo="${v}" aria-pressed="${tipo === v}">${t}</button>`).join("");
    const orden = categorias.filter(c => c.nombre !== "Anime").sort((a, b) => b.cantidad - a.cantidad);
    if (orden.slice(PRIMEROS).some(c => c.nombre === genero)) masAbierto = true;
    const boton = c => `<button type="button" class="boton-genero ${genero === c.nombre ? "si" : ""}" data-genero="${escapar(c.nombre)}" aria-pressed="${genero === c.nombre}">${escapar(c.nombre)}</button>`;
    const resto = orden.slice(PRIMEROS);
    document.getElementById("generos").innerHTML = orden.slice(0, PRIMEROS).map(boton).join("")
      + (resto.length ? `<button type="button" class="boton-mas" id="ver-mas" aria-expanded="${masAbierto}">${masAbierto ? icono("arriba") + " Menos géneros" : `${icono("abajo")} Más géneros (${resto.length})`}</button>` : "")
      + (masAbierto && resto.length ? `<div class="mas-generos">${resto.map(boton).join("")}</div>` : "");
    document.getElementById("ver-mas")?.addEventListener("click", () => { masAbierto = !masAbierto; pintarBotones(); });
    document.querySelectorAll("[data-tipo]").forEach(b => b.addEventListener("click", () => { tipo = b.dataset.tipo; filtrar(); }));
    document.querySelectorAll("[data-genero]").forEach(b => b.addEventListener("click", () => {
      genero = genero === b.dataset.genero ? null : b.dataset.genero; filtrar();
    }));
  }

  function pintarMosaicos() {
    const lista = categorias.filter(c => c.abanico.length >= 3);
    zonaMosaicos.innerHTML = lista.length ? `
      <h2 class="titulo-seccion" style="--c:var(--c3)">¿Qué se te antoja hoy?<small>elige un género</small></h2>
      <div class="abanicos">${lista.map((c, i) => `
        <a class="abanico" href="categoria.html?genero=${encodeURIComponent(c.nombre)}" style="--k:${COLORES_ACENTO[i % COLORES_ACENTO.length]}">
          ${abanico(c.abanico)}<b>${escapar(c.nombre)}</b><small>${c.cantidad} títulos</small>
        </a>`).join("")}</div>` : "";
  }

  async function filtrar() {
    pintarBotones();
    const estado = document.getElementById("estado-filtro");
    if (tipo === "Todo" && !genero) {
      estado.innerHTML = "Toca un tipo o un género para ver solo eso.";
      pintarDestacada(inicio);
      pintarFilas(inicio, inicio.filas);
      zonaMosaicos.hidden = false;
      return;
    }
    zonaDestacada.innerHTML = "";
    zonaMosaicos.hidden = true;
    zonaFilas.innerHTML = `<p class="vacio"><b>${icono("pelicula")}</b>Buscando…</p>`;
    try {
      const q = new URLSearchParams({ tipo, genero: genero || "" });
      const d = (await api("/recomendaciones/explorar?" + q)).explorar;
      estado.innerHTML = `Mostrando <b>${escapar(d.nombre)}</b> · ${d.total} títulos <button type="button" class="quitar-filtros" id="quitar">${icono("cerrar")} Quitar filtros</button>`;
      document.getElementById("quitar").addEventListener("click", () => { tipo = "Todo"; genero = null; filtrar(); });
      if (!d.total) {
        zonaFilas.innerHTML = `<div class="vacio"><b>${icono("triste")}</b>No hay ${escapar(d.nombre.toLowerCase())} en el catálogo por ahora.<br>Prueba con otro género o quita los filtros.</div>`;
        return;
      }
      pintarFilas(d, d.filas);
    } catch (e) {
      mostrarError(e);
      zonaFilas.innerHTML = `<div class="vacio"><b>${icono("triste")}</b>${escapar(e.message)}</div>`;
    }
  }

  try {
    const [d, c] = await Promise.all([api("/recomendaciones/inicio"), api("/recomendaciones/categorias")]);
    inicio = d;
    categorias = c.categorias;
    document.getElementById("filtros").hidden = false;
    pintarMosaicos();
    await filtrar();
    if (location.hash) document.querySelector(location.hash)?.scrollIntoView();
  } catch (e) {
    mostrarError(e);
    zonaFilas.innerHTML = `<div class="vacio"><b>${icono("triste")}</b>${escapar(e.message)}<br><small>${escapar(e.detalle || "")}</small></div>`;
  }
})();
