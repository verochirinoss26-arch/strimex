/**
 * Ventanita para acomodar una foto antes de subirla: se arrastra para moverla,
 * se acerca con la barrita (o la ruedita del mouse) y se gira de a 90°.
 * EditorFoto.abrir(tipo, fuente, ajuste) devuelve { blob, ajuste } al guardar, o null si se cancela.
 */
const EditorFoto = (() => {
  const MEDIDAS = {
    foto: { ancho: 360, alto: 360, salidaAncho: 600, salidaAlto: 600, titulo: "Acomoda tu foto de perfil" },
    fondo: { ancho: 520, alto: 144, salidaAncho: 1520, salidaAlto: 420, titulo: "Acomoda tu foto de fondo" },
  };

  function cargarImagen(fuente) {
    return new Promise((ok, falla) => {
      const img = new Image();
      img.onload = () => ok(img);
      img.onerror = () => falla(new Error("No se pudo abrir la imagen."));
      if (!(fuente instanceof Blob)) img.crossOrigin = "anonymous";
      img.src = fuente instanceof Blob ? URL.createObjectURL(fuente) : fuente;
    });
  }

  async function abrir(tipo, fuente, ajusteAnterior) {
    const m = MEDIDAS[tipo];
    const img = await cargarImagen(fuente);
    const a = Object.assign({ zoom: 1, giro: 0, x: 0, y: 0 }, ajusteAnterior || {});

    const velo = document.createElement("div");
    velo.className = "velo-editor";
    velo.innerHTML = `
      <div class="editor-foto" role="dialog" aria-modal="true" aria-label="${m.titulo}">
        <h3>${m.titulo}</h3>
        <p class="sub">Arrastra para moverla. Lo que queda dentro del marco es lo que se verá.</p>
        <div class="lienzo-editor ${tipo}" style="aspect-ratio:${m.ancho} / ${m.alto}">
          <canvas width="${m.ancho * 2}" height="${m.alto * 2}"></canvas><div class="marco-editor"></div>
        </div>
        <div class="controles-editor">
          <span aria-hidden="true">${icono("lupa")}</span>
          <input type="range" min="1" max="4" step="0.01" aria-label="Acercar o alejar">
          <button type="button" class="redondo-editor" data-accion="izq" title="Girar a la izquierda" aria-label="Girar a la izquierda">${icono("girarIzq")}</button>
          <button type="button" class="redondo-editor" data-accion="der" title="Girar a la derecha" aria-label="Girar a la derecha">${icono("girarDer")}</button>
          <button type="button" class="redondo-editor" data-accion="centrar" title="Volver a centrar" aria-label="Volver a centrar">⌖</button>
        </div>
        <div class="fila-botones">
          <button type="button" class="btn btn-2" data-accion="cancelar">Cancelar</button>
          <button type="button" class="btn btn-1" data-accion="guardar">Guardar</button>
        </div>
      </div>`;
    document.body.appendChild(velo);
    document.body.classList.add("sin-scroll");

    const lienzo = velo.querySelector(".lienzo-editor");
    const cv = velo.querySelector("canvas");
    const ctx = cv.getContext("2d");
    const barra = velo.querySelector("input[type=range]");
    barra.value = a.zoom;

    // Escala mínima para que la foto siempre cubra todo el marco.
    function cubre(ancho, alto) {
      const girada = a.giro % 180 !== 0;
      const iw = girada ? img.height : img.width, ih = girada ? img.width : img.height;
      return Math.max(ancho / iw, alto / ih);
    }

    function dibujar(c = ctx, ancho = cv.width, alto = cv.height) {
      const f = ancho / cv.width;
      c.save();
      c.fillStyle = "#fff";
      c.fillRect(0, 0, ancho, alto);
      c.translate(ancho / 2 + a.x * f, alto / 2 + a.y * f);
      c.rotate(a.giro * Math.PI / 180);
      const s = cubre(ancho, alto) * a.zoom;
      c.drawImage(img, -img.width * s / 2, -img.height * s / 2, img.width * s, img.height * s);
      c.restore();
    }

    // No deja que la foto se salga y aparezca un borde vacío.
    function limitar() {
      const girada = a.giro % 180 !== 0;
      const s = cubre(cv.width, cv.height) * a.zoom;
      const w = (girada ? img.height : img.width) * s, h = (girada ? img.width : img.height) * s;
      const mx = Math.max(0, (w - cv.width) / 2), my = Math.max(0, (h - cv.height) / 2);
      a.x = Math.min(mx, Math.max(-mx, a.x));
      a.y = Math.min(my, Math.max(-my, a.y));
    }

    function refrescar() { limitar(); dibujar(); }
    refrescar();

    let arrastre = null;
    lienzo.addEventListener("pointerdown", e => {
      arrastre = { x: e.clientX, y: e.clientY, ax: a.x, ay: a.y };
      lienzo.setPointerCapture(e.pointerId);
    });
    lienzo.addEventListener("pointermove", e => {
      if (!arrastre) return;
      const k = cv.width / lienzo.clientWidth;
      a.x = arrastre.ax + (e.clientX - arrastre.x) * k;
      a.y = arrastre.ay + (e.clientY - arrastre.y) * k;
      refrescar();
    });
    const soltar = () => { arrastre = null; };
    lienzo.addEventListener("pointerup", soltar);
    lienzo.addEventListener("pointercancel", soltar);
    lienzo.addEventListener("wheel", e => {
      e.preventDefault();
      a.zoom = Math.min(4, Math.max(1, a.zoom - e.deltaY * 0.0015));
      barra.value = a.zoom;
      refrescar();
    }, { passive: false });
    barra.addEventListener("input", () => { a.zoom = Number(barra.value); refrescar(); });

    return new Promise(listo => {
      function cerrar(resultado) {
        velo.remove();
        document.body.classList.remove("sin-scroll");
        document.removeEventListener("keydown", tecla);
        listo(resultado);
      }
      function tecla(e) { if (e.key === "Escape") cerrar(null); }
      document.addEventListener("keydown", tecla);
      velo.addEventListener("click", e => {
        const accion = e.target.closest("[data-accion]")?.dataset.accion;
        if (accion === "izq") { a.giro = (a.giro + 270) % 360; refrescar(); }
        if (accion === "der") { a.giro = (a.giro + 90) % 360; refrescar(); }
        if (accion === "centrar") { a.x = 0; a.y = 0; a.zoom = 1; barra.value = 1; refrescar(); }
        if (accion === "cancelar" || e.target === velo) cerrar(null);
        if (accion === "guardar") {
          const salida = document.createElement("canvas");
          salida.width = m.salidaAncho;
          salida.height = m.salidaAlto;
          dibujar(salida.getContext("2d"), salida.width, salida.height);
          salida.toBlob(blob => cerrar(blob ? { blob, ajuste: { ...a } } : null), "image/jpeg", 0.9);
        }
      });
      velo.querySelector("[data-accion=guardar]").focus();
    });
  }

  return { abrir };
})();
