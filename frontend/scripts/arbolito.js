(() => {
  Menu.pintar();
  const caja = document.getElementById("metricas");
  const FINAL = "Híbrido mejorado (pesos aprendidos)";
  const POPULAR = "Sistema actual (más populares)";
  const NOMBRES = {
    "Al azar (referencia)": ["Al azar", "base para comparar"],
    "Sistema actual (más populares)": ["Solo lo popular", "sistema actual"],
    "Colaborativo por usuarios": ["Gente con tus gustos", "filtrado colaborativo"],
    "Colaborativo por películas": ["Si te gustó esta…", "colaborativo por títulos"],
    "Análisis de contenido": ["Tus géneros favoritos", "análisis de contenido"],
    "Árbol de decisión": ["Preguntas en cadena", "árbol de decisión"],
    "Factorización de matrices": ["Gustos escondidos", "factorización de matrices"],
    "Híbrido anterior (pesos fijos)": ["Mezcla simple", "pesos fijos"],
    "Híbrido mejorado (pesos aprendidos)": ["La mezcla final", "pesos aprendidos"]
  };
  const conTecnico = n => NOMBRES[n]
    ? `${escapar(NOMBRES[n][0])}<small class="tecnico">${escapar(NOMBRES[n][1])}</small>` : escapar(n);
  let vuelta = 0;

  function numeros(d) {
    const total = d.perfilesEvaluados;
    const final = d.metodos.find(m => m.nombre === FINAL);
    const popular = d.metodos.find(m => m.nombre === POPULAR);
    const barras = d.metodos.map((m, i) => `
      <div class="barra-gusto barra-prueba${m.nombre === FINAL ? " ganadora" : ""}">
        <span>${conTecnico(m.nombre)}</span>
        <div class="pista"><div class="relleno" data-v="${(100 * m.perfilesConAcierto / total).toFixed(1)}" style="background:${COLORES_ACENTO[i % COLORES_ACENTO.length]}"></div></div>
        <span class="cuenta">${m.perfilesConAcierto} de ${total}</span></div>`).join("");
    return `
      <h2 class="titulo-seccion" style="--c:var(--c5);margin-top:26px">${icono("lupa")} Prueba «lo último que vio»<small>¿adivina lo que vas a ver después?</small></h2>
      <section class="panel aparece">
        <div class="pasos-prueba">
          <div style="--c:var(--c1)"><b>1. Escondemos</b><span>De cada perfil tapamos los ${d.escondidos} últimos títulos que puntuó.</span></div>
          <div style="--c:var(--c3)"><b>2. Arbolito aprende</b><span>Aprende solo con lo que esa persona vio antes.</span></div>
          <div style="--c:var(--c4)"><b>3. Buscamos</b><span>Miramos si los títulos tapados que le gustaron aparecen en sus ${d.top} recomendaciones.</span></div>
        </div>
        <div class="resultado-grande">
          <div class="cifra">${final.perfilesConAcierto} <small>de ${total} perfiles</small></div>
          <p class="sub">La mezcla final encontró al menos uno de sus títulos escondidos en las ${d.top} que les recomendó.<br>
            Mostrando solo lo popular, fueron <b>${popular.perfilesConAcierto} de ${total}</b>.</p>
        </div>
        <h3>Perfiles donde encontró al menos uno</h3>
        ${barras}
        <p class="sub" style="margin-top:12px">Se probaron ${total} perfiles a los que les gustó al menos uno de sus últimos ${d.escondidos} títulos ·
          ${mil(d.calificaciones)} estrellas · ${d.peliculas} títulos · tardó ${d.segundos} s.</p>
        <div class="fila-botones"><button class="btn btn-3" id="recalcular">${icono("repetir")} Probar otra vez</button></div>
      </section>`;
  }

  function vivo(perfiles) {
    const tuyos = perfiles.filter(p => p.tuyo), otros = perfiles.filter(p => !p.tuyo);
    const opciones = lista => lista.map(p => `<option value="${p.id}">${escapar(p.avatar)} ${escapar(p.nombre)}</option>`).join("");
    return `
      <h2 class="titulo-seccion" style="--c:var(--c6);margin-top:26px">${icono("play")} Pruébala en vivo<small>para mostrarlo en la exposición</small></h2>
      <section class="panel aparece">
        <p class="sub">Elige un perfil. Arbolito no podrá ver 3 de sus títulos favoritos y tendrá que encontrarlos solo.</p>
        ${perfiles.length ? `
        <div class="vivo-arriba">
          <select class="entrada" id="perfil-prueba" aria-label="Perfil para la prueba">
            ${tuyos.length ? `<optgroup label="Tus perfiles">${opciones(tuyos)}</optgroup>` : ""}
            ${otros.length ? `<optgroup label="Perfiles de ejemplo">${opciones(otros)}</optgroup>` : ""}
          </select>
          <button class="btn btn-1" id="probar-vivo">${icono("play")} ¡Pon a prueba a Arbolito!</button>
          <button class="btn btn-3" id="otra-vez" hidden>${icono("repetir")} Otra vez con otros 3</button>
        </div>
        <div id="vivo-resultado"></div>` : `<p class="vacio"><b>${icono("brote")}</b>Aún ningún perfil tiene 6 favoritos o más para hacer la prueba.</p>`}
      </section>`;
  }

  const portadita = (p, clase = "", extra = "") => `
    <div class="portadita ${clase}">${p.portada ? `<img src="${rutaPortada(p.portada, false)}" alt="Portada de ${escapar(p.titulo)}">`
      : `<div class="sin-portada">${escapar(p.titulo)}</div>`}${extra}<span>${escapar(p.titulo)}</span></div>`;

  async function probarVivo(nueva) {
    if (nueva) vuelta++;
    const zona = document.getElementById("vivo-resultado");
    const boton = document.getElementById("probar-vivo");
    const perfil = document.getElementById("perfil-prueba").value;
    boton.disabled = true;
    zona.innerHTML = `<p class="vacio"><b>${icono("brote")}</b>Arbolito está aprendiendo sin esos 3 títulos…</p>`;
    try {
      const d = await api(`/recomendaciones/en-vivo?perfil=${perfil}&vuelta=${vuelta}`);
      zona.innerHTML = `
        <h3>${icono("ojoNo")} Estos 3 favoritos se los escondimos</h3>
        <div class="fila-escondidas">${d.escondidas.map(p => portadita(p, "escondida")).join("")}</div>
        <h3>${icono("arbol")} Sus ${d.top.length} recomendaciones</h3>
        <div class="fila-top" id="fila-top"></div>
        <div class="resultado-vivo" id="resultado-vivo" hidden></div>`;
      const fila = document.getElementById("fila-top");
      for (const x of d.top) {
        await new Promise(r => setTimeout(r, 160));
        fila.insertAdjacentHTML("beforeend", portadita(x.titulo, x.encontrada ? "encontrada" : "otra",
          `<b class="puesto">${x.puesto}°</b>${x.encontrada ? `<b class="la-encontro">${icono("check")} ¡La encontró!</b>` : ""}`));
      }
      const puestos = d.top.filter(x => x.encontrada).map(x => x.puesto);
      const r = document.getElementById("resultado-vivo");
      r.hidden = false;
      r.textContent = d.encontradas
        ? `${icono("bien")} Encontró ${d.encontradas} de 3 favoritos escondidos entre sus ${d.top.length} recomendaciones (puesto${puestos.length > 1 ? "s" : ""} ${puestos.join(", ")}). Aprendió en ${d.segundos} s.`
        : `${icono("pregunta")} Esta vez no encontró ninguno de los 3 entre sus ${d.top.length} recomendaciones. Prueba otra vez con otros 3.`;
      document.getElementById("otra-vez").hidden = false;
    } catch (e) {
      mostrarError(e);
      zona.innerHTML = `<div class="vacio"><b>${icono("triste")}</b>${escapar(e.message)}</div>`;
    } finally {
      boton.disabled = false;
    }
  }

  function mil(n) { return String(n).replace(/\B(?=(\d{3})+(?!\d))/g, " "); }

  async function cargar(recalcular = false) {
    caja.innerHTML = `<p class="vacio"><b>${icono("brote")}</b>Arbolito está haciendo su prueba…</p>`;
    try {
      const [d, p] = await Promise.all([
        api("/recomendaciones/metricas" + (recalcular ? "?recalcular=1" : "")),
        api("/recomendaciones/prueba-perfiles")
      ]);
      caja.innerHTML = numeros(d) + vivo(p.perfiles) + `
        <div class="fila-botones" style="justify-content:center;margin-top:22px">
          <a class="btn btn-1" href="rincon.html#encuesta">${icono("nota")} Contar qué me pareció</a></div>`;
      setTimeout(() => caja.querySelectorAll(".relleno").forEach(b => { b.style.width = b.dataset.v + "%"; }), 80);
      document.getElementById("recalcular").addEventListener("click", () => cargar(true));
      document.getElementById("probar-vivo")?.addEventListener("click", () => probarVivo(false));
      document.getElementById("otra-vez")?.addEventListener("click", () => probarVivo(true));
      document.getElementById("perfil-prueba")?.addEventListener("change", () => {
        vuelta = 0;
        document.getElementById("vivo-resultado").innerHTML = "";
        document.getElementById("otra-vez").hidden = true;
      });
      if (recalcular) Avisos.mostrar("Listo, Arbolito volvió a hacer la prueba.");
    } catch (e) {
      mostrarError(e);
      caja.innerHTML = `<div class="vacio"><b>${icono("triste")}</b>${escapar(e.message)}</div>`;
    }
  }
  cargar();
})();
