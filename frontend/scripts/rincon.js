(async () => {
  Menu.pintar();
  const contenido = document.getElementById("contenido");
  const PESTANAS = [
    ["resumen", "casa", "Mi resumen", "var(--c2)"],
    ["porque", "foco", "Por qué te lo recomienda", "#c4b0f5"],
    ["sabe", "arbol", "Lo que Arbolito sabe de mí", "var(--c4)"],
    ["encuesta", "nota", "Encuesta", "var(--c7)"],
  ];
  const FUENTES = {
    estrellas: ["estrella", "estrellas", "var(--c2)"],
    vista: ["play", "vistas sin estrellas", "#c4b0f5"],
    comentario: ["globo", "comentarios", "var(--c4)"],
  };
  const GUARDADA = "sx_rincon_pestana";

  function pestanaInicial() {
    if (location.hash === "#encuesta") return "encuesta";
    const g = localStorage.getItem(GUARDADA);
    return PESTANAS.some(p => p[0] === g) ? g : "resumen";
  }

  const barra = (texto, valor, color, maximo = 100, unidad = "%") => `
    <div class="barra-gusto"><span>${escapar(texto)}</span><div class="pista"><div class="relleno" data-v="${(100 * valor / maximo).toFixed(1)}" style="background:${color}"></div></div><span>${valor}${unidad}</span></div>`;

  function cabecera(p, r) {
    const fondo = p.fondo ? ` style="background-image:url('${encodeURI(rutaSubida(p.fondo))}')"` : "";
    const foto = p.foto ? `<img src="${encodeURI(rutaSubida(p.foto))}" alt="Foto de ${escapar(p.nombre)}">` : escapar(p.avatar);
    return `
      <section class="rincon-cabeza aparece">
        <div class="rincon-banner${p.fondo ? " con-foto" : ""}"${fondo}></div>
        <div class="rincon-datos">
          <div class="rincon-foto" style="background:${p.color}">${foto}</div>
          <div>
            <h1>Mi rincón · ${escapar(p.nombre)}</h1>
            <div class="rincon-cifras">
              <span><b>${r.vistas}</b> vistas</span><span><b>${r.calificadas}</b> con estrellas</span>
              <span><b>${r.promedio || "–"}</b> de 5 en promedio</span><span><b>${r.horas}</b> horas</span>
            </div>
          </div>
        </div>
      </section>`;
  }

  function resumen(d) {
    const p = d.perfil;
    const generos = Object.entries(d.generos);
    return `
      <div class="rejilla-2">
        <section class="panel">
          <h2>${icono("diana")} Tus géneros favoritos</h2>
          <p class="sub">Lo que más disfrutas según lo que viste, tus estrellas, tus comentarios y lo que elegiste (${escapar(p.gustos.join(", "))}).</p>
          ${generos.map(([g, v], i) => barra(g, v, COLORES_ACENTO[i % COLORES_ACENTO.length])).join("") || '<p class="vacio">Aún no hay datos.</p>'}
        </section>
        <section class="panel">
          <h2>${icono("libro")} De dónde aprendió Arbolito</h2>
          <p class="sub">Todo lo que haces le enseña algo.</p>
          <div class="rincon-chips">${Object.entries(d.fuentes).map(([f, n]) =>
            `<span style="background:${FUENTES[f][2]}">${icono(FUENTES[f][0])} ${n} ${FUENTES[f][1]}</span>`).join("")}
            <span style="background:var(--c7)">${icono("corazon")} ${p.gustos.length} gustos elegidos</span></div>
          <h3>${icono("reloj")} Lo último que puntuaste</h3>
          ${d.ultimas.length ? `<div class="rincon-ultimas">${d.ultimas.map(u => `
            <a href="pelicula.html?id=${u.titulo.id}">${portadaImagen(u.titulo)}<span>${escapar(u.titulo.titulo)}</span><small>${"★".repeat(u.estrellas)}</small></a>`).join("")}</div>`
            : '<p class="sub">Aún no pones estrellas. Cuando lo hagas, aparecerán aquí.</p>'}
        </section>
      </div>`;
  }

  function porque(d) {
    return `
      <section class="panel">
        <h2>${icono("foco")} Por qué te lo recomienda</h2>
        <p class="sub">Cada recomendación junta varias ideas de Arbolito: gente con tus gustos, tus géneros favoritos y tus preguntas en cadena.</p>
        <div class="rincon-razones">${d.porque.map((x, i) => `
          <a class="rincon-razon" href="pelicula.html?id=${x.id}" style="--k:${COLORES_ACENTO[i % COLORES_ACENTO.length]}">
            ${portadaImagen(x)}
            <div><b>${escapar(x.titulo)}</b><span class="para-ti">${x.puntaje}% para ti</span>
              <p>${escapar(x.motivo)}</p>
              <div class="partes"><span>${icono("gente")} ${x.colaborativo}%</span><span>${icono("etiqueta")} ${x.contenido}%</span><span>${icono("arbol")} ${x.arbol}%</span></div></div>
          </a>`).join("") || '<p class="vacio">Pon estrellas a algunos títulos para ver tus razones.</p>'}</div>
      </section>`;
  }

  function sabe(d) {
    const importancia = Object.entries(d.importancia);
    return `
      <div class="rejilla-2">
        <section class="panel">
          <h2>${icono("gente")} Gente con tus gustos</h2>
          <p class="sub">Personas que ponen estrellas parecido a ti. Lo que a ellas les encanta, Arbolito te lo muestra.</p>
          ${d.vecinos.map(v => `<div class="vecino"><span>${icono("persona")}</span>${escapar(v.nombre)} <small style="color:var(--suave)">(${v.enComun} en común)</small><b>${v.parecido}%</b></div>`).join("")
            || '<p class="vacio">Pon estrellas a algunos títulos para encontrar gente parecida.</p>'}
        </section>
        <section class="panel">
          <h2>${icono("arbol")} Tus preguntas en cadena</h2>
          <p class="sub">Así decide Arbolito si algo te va a gustar: hace ${d.nodos} preguntas en ${d.profundidad} niveles.</p>
          <div class="arbol-texto">${escapar(d.arbolTexto)}</div>
        </section>
        <section class="panel">
          <h2>${icono("balanza")} Qué pesa más en tus gustos</h2>
          <p class="sub">Lo que más mira Arbolito para decidir por ti.</p>
          ${importancia.map(([k, v], i) => barra(k, v, COLORES_ACENTO[(i + 2) % COLORES_ACENTO.length])).join("")}
        </section>
        <section class="panel">
          <h2>${icono("globo")} Lo que entendió de tus comentarios</h2>
          <p class="sub">Lee si lo que escribiste es bueno o malo y lo usa para conocerte.</p>
          ${d.sentimientos.length ? d.sentimientos.map(s => `<div class="vecino" style="align-items:flex-start"><span class="sentimiento ${s.etiqueta}">${s.etiqueta}</span><span><b style="color:var(--texto);margin:0">${escapar(s.pelicula)}</b><br><small style="color:var(--suave)">«${escapar(s.texto)}»</small></span></div>`).join("")
            : '<p class="sub">Aún no comentas. Tus comentarios también le enseñan.</p>'}
        </section>
      </div>`;
  }

  function encuesta() {
    return `
      <section class="panel" id="encuesta">
        <h2>${icono("nota")} Encuesta</h2>
        <p class="sub">Cuéntanos qué te parece Strimex. Toca un número del 1 (nada) al 5 (mucho).</p>
        <div class="rejilla-3">
          <div class="campo"><label>¿Qué tan contenta o contento estás? <span class="marca obligatorio">1 A 5</span></label><div class="escala" data-p="satisfaccion"></div></div>
          <div class="campo"><label>¿Acertó con tus gustos? <span class="marca obligatorio">1 A 5</span></label><div class="escala" data-p="acierto"></div></div>
          <div class="campo"><label>¿Es fácil de usar? <span class="marca obligatorio">1 A 5</span></label><div class="escala" data-p="facilidad"></div></div>
        </div>
        <div class="campos" style="margin-top:14px">
          <div class="campo"><label for="recomendaria">¿Se lo recomendarías a una amiga o amigo? <span class="marca obligatorio">ELIGE</span></label>
            <select class="entrada" id="recomendaria"><option value="">Elige una opción</option><option value="si">Sí</option><option value="no">No</option></select></div>
          <div class="campo"><label for="comentario-encuesta">Algo más que quieras decir <span class="marca opcional">OPCIONAL</span></label>
            <input class="entrada" id="comentario-encuesta" maxlength="200" placeholder="Ejemplo: más películas de romance, por favor"></div>
        </div>
        <div class="fila-botones"><button class="btn btn-1" id="enviar-encuesta">Enviar encuesta</button></div>
      </section>`;
  }

  try {
    const d = await api("/recomendaciones/mis-gustos");
    let actual = pestanaInicial();
    contenido.innerHTML = cabecera(d.perfil, d.resumen) + `
      <div class="rincon-pestanas aparece" role="tablist">${PESTANAS.map(([id, ic, txt, color]) =>
        `<button type="button" role="tab" data-p="${id}" style="--k:${color}">${icono(ic)} ${txt}</button>`).join("")}</div>
      <div data-panel="resumen" role="tabpanel">${resumen(d)}</div>
      <div data-panel="porque" role="tabpanel">${porque(d)}</div>
      <div data-panel="sabe" role="tabpanel">${sabe(d)}</div>
      <div data-panel="encuesta" role="tabpanel">${encuesta()}</div>`;

    function mostrar(id) {
      actual = id;
      localStorage.setItem(GUARDADA, id);
      contenido.querySelectorAll(".rincon-pestanas button").forEach(b => {
        b.classList.toggle("si", b.dataset.p === id);
        b.setAttribute("aria-selected", b.dataset.p === id);
      });
      contenido.querySelectorAll("[data-panel]").forEach(x => { x.hidden = x.dataset.panel !== id; });
      const visible = contenido.querySelector(`[data-panel="${id}"]`);
      vigilarPortadas(visible);
      setTimeout(() => visible.querySelectorAll(".relleno").forEach(b => { b.style.width = b.dataset.v + "%"; }), 60);
    }
    contenido.querySelector(".rincon-pestanas").addEventListener("click", e => {
      const b = e.target.closest("[data-p]");
      if (b) mostrar(b.dataset.p);
    });
    window.addEventListener("hashchange", () => { if (location.hash === "#encuesta") mostrar("encuesta"); });
    mostrar(actual);
    prepararEncuesta();
  } catch (e) {
    mostrarError(e);
    contenido.innerHTML = `<div class="vacio"><b>${icono("triste")}</b>${escapar(e.message)}</div>`;
  }

  function prepararEncuesta() {
    const respuestas = {};
    document.querySelectorAll(".escala").forEach(c => {
      c.innerHTML = [1, 2, 3, 4, 5].map(n => `<button type="button" data-n="${n}">${n}</button>`).join("");
      c.addEventListener("click", e => {
        const b = e.target.closest("button");
        if (!b) return;
        respuestas[c.dataset.p] = Number(b.dataset.n);
        c.querySelectorAll("button").forEach(x => x.classList.toggle("si", x === b));
      });
    });
    document.getElementById("enviar-encuesta").addEventListener("click", async () => {
      const faltan = ["satisfaccion", "acierto", "facilidad"].filter(k => !respuestas[k]);
      const rec = document.getElementById("recomendaria").value;
      if (faltan.length || !rec) {
        Avisos.mostrar("Faltan respuestas en la encuesta.", "error", "Toca un número en cada pregunta y elige si nos recomendarías.");
        return;
      }
      try {
        const r = await api("/interaccion/encuesta", { ...respuestas, recomendaria: rec === "si", comentario: document.getElementById("comentario-encuesta").value });
        Avisos.mostrar(r.mensaje, "ok", `Promedio: ${r.resumen.satisfaccion} de 5 (${r.resumen.respuestas} respuestas).`);
        document.getElementById("enviar-encuesta").disabled = true;
      } catch (e) { mostrarError(e); }
    });
  }
})();
