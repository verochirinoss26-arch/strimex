(() => {
  const formulario = document.getElementById("formulario");
  const idEditar = Number(parametro("id")) || 0;
  const elegido = { avatar: null, color: null, gustos: [] };
  const MAXIMO = 3 * 1024 * 1024;
  // Imágenes: lo que ya está guardado, lo nuevo elegido (aún sin subir) y si se pidió quitarla.
  const imagen = {
    foto: { guardada: null, nueva: null, quitar: false, original: null, ajuste: null },
    fondo: { guardada: null, nueva: null, quitar: false, original: null, ajuste: null },
  };
  Campos.preparar(formulario);

  function pintarOpciones(datos) {
    document.getElementById("avatares").innerHTML = datos.avatares.map(a =>
      `<button type="button" class="avatar-opcion" data-avatar="${a}" aria-label="Dibujito ${a}">${a}</button>`).join("");
    document.getElementById("colores").innerHTML = datos.colores.map(c =>
      `<button type="button" class="color-opcion" data-color="${c}" style="background:${c}" aria-label="Color ${c}"></button>`).join("");
    const gu = document.getElementById("gustos");
    gu.innerHTML = datos.generos.map((g, i) =>
      `<button type="button" class="chip" data-gusto="${escapar(g)}" style="--g:${COLORES_ACENTO[i % COLORES_ACENTO.length]}">${escapar(g)}</button>`).join("");
    elegir("avatar", elegido.avatar || datos.avatares[0]);
    elegir("color", elegido.color || datos.colores[0]);
    elegido.gustos.forEach(g => gu.querySelector(`[data-gusto="${CSS.escape(g)}"]`)?.classList.add("si"));
    contarGustos();
  }

  function elegir(tipo, valor) {
    elegido[tipo] = valor;
    document.querySelectorAll(`[data-${tipo}]`).forEach(b => b.classList.toggle("si", b.dataset[tipo] === valor));
    document.querySelectorAll(".avatar-opcion").forEach(b => { b.style.background = elegido.color || ""; });
    pintarImagenes();
  }

  /** Dirección de lo que se ve: lo nuevo elegido, si no lo guardado, salvo que se haya pedido quitar. */
  function verImagen(tipo) {
    const i = imagen[tipo];
    if (i.nueva) return URL.createObjectURL(i.nueva);
    if (i.guardada && !i.quitar) return rutaSubida(i.guardada);
    return null;
  }

  function pintarImagenes() {
    const foto = verImagen("foto");
    const fondo = verImagen("fondo");
    const caja = document.getElementById("vista-foto");
    caja.style.background = elegido.color || "";
    caja.querySelector("img")?.remove();
    document.getElementById("vista-avatar").textContent = elegido.avatar || "";
    document.getElementById("vista-avatar").hidden = !!foto;
    if (foto) {
      const img = document.createElement("img");
      img.src = foto;
      img.alt = "Foto del perfil";
      caja.prepend(img);
    }
    const portada = document.getElementById("portada");
    portada.style.backgroundImage = fondo ? `url("${fondo}")` : "";
    portada.classList.toggle("con-imagen", !!fondo);
    document.getElementById("quitar-foto").hidden = !foto;
    document.getElementById("quitar-fondo").hidden = !fondo;
    document.getElementById("editar-foto").hidden = !foto;
    document.getElementById("editar-fondo").hidden = !fondo;
  }

  /** Abre la ventanita para acomodar la foto; al guardar queda lista para subir. */
  async function acomodar(tipo, fuente, ajuste) {
    try {
      const r = await EditorFoto.abrir(tipo, fuente, ajuste);
      if (!r) return;
      imagen[tipo].original = fuente;
      imagen[tipo].ajuste = r.ajuste;
      imagen[tipo].nueva = r.blob;
      imagen[tipo].quitar = false;
      pintarImagenes();
    } catch (e) {
      Avisos.mostrar("No se pudo abrir la imagen.", "error", "Prueba con otra foto.");
    }
  }

  function editar(tipo) {
    const i = imagen[tipo];
    if (i.original) acomodar(tipo, i.original, i.ajuste);
    else if (i.guardada && !i.quitar) acomodar(tipo, rutaSubida(i.guardada), null);
  }

  function elegirArchivo(tipo, input) {
    const archivo = input.files[0];
    input.value = "";
    if (!archivo) return;
    if (!/^image\/(jpeg|png|webp)$/.test(archivo.type)) {
      Avisos.mostrar("Ese archivo no es una imagen JPG, PNG o WEBP.", "error", archivo.name);
      return;
    }
    if (archivo.size > MAXIMO) {
      Avisos.mostrar("La imagen pesa más de 3 MB.", "error", `${archivo.name} pesa ${(archivo.size / 1048576).toFixed(1)} MB. Elige una más liviana.`);
      return;
    }
    acomodar(tipo, archivo, null);
  }

  function quitar(tipo) {
    imagen[tipo].nueva = null;
    imagen[tipo].original = null;
    imagen[tipo].ajuste = null;
    imagen[tipo].quitar = true;
    pintarImagenes();
  }

  async function guardarImagenes(id) {
    for (const tipo of ["foto", "fondo"]) {
      const i = imagen[tipo];
      if (i.nueva) {
        const r = await fetch(`/api/perfiles/imagen?id=${id}&tipo=${tipo}`, {
          method: "POST", credentials: "same-origin", headers: { "Content-Type": "application/octet-stream" }, body: i.nueva,
        });
        const cuerpo = await r.json().catch(() => ({}));
        if (!r.ok || cuerpo.ok === false) throw new ErrorApi(cuerpo.error || "No se pudo subir la imagen.", null, r.status, "");
      } else if (i.quitar && i.guardada) {
        await api("/perfiles/quitar-imagen", { id, tipo });
      }
    }
  }

  function contarGustos() {
    const n = elegido.gustos.length;
    const t = document.getElementById("cuenta-gustos");
    t.textContent = n < 3 ? `Elegiste ${n}. Te faltan ${3 - n} como mínimo.` : n === 6 ? "Elegiste 6: es el máximo." : `Elegiste ${n}. ¡Bien! (máximo 6)`;
    t.style.color = n < 3 ? "var(--error)" : "var(--ok)";
  }

  document.getElementById("archivo-foto").addEventListener("change", e => elegirArchivo("foto", e.target));
  document.getElementById("archivo-fondo").addEventListener("change", e => elegirArchivo("fondo", e.target));
  document.getElementById("quitar-foto").addEventListener("click", () => quitar("foto"));
  document.getElementById("quitar-fondo").addEventListener("click", () => quitar("fondo"));
  document.getElementById("editar-foto").addEventListener("click", () => editar("foto"));
  document.getElementById("editar-fondo").addEventListener("click", () => editar("fondo"));

  formulario.addEventListener("click", e => {
    const a = e.target.closest("[data-avatar]");
    const c = e.target.closest("[data-color]");
    const g = e.target.closest("[data-gusto]");
    if (a) elegir("avatar", a.dataset.avatar);
    if (c) elegir("color", c.dataset.color);
    if (g) {
      const v = g.dataset.gusto;
      if (elegido.gustos.includes(v)) elegido.gustos = elegido.gustos.filter(x => x !== v);
      else if (elegido.gustos.length >= 6) { Avisos.mostrar("Máximo 6 gustos.", "info", "Quita uno para elegir otro."); return; }
      else elegido.gustos.push(v);
      g.classList.toggle("si", elegido.gustos.includes(v));
      contarGustos();
    }
  });

  formulario.addEventListener("submit", async e => {
    e.preventDefault();
    if (!Campos.validarTodo(formulario)) return;
    if (elegido.gustos.length < 3) { Avisos.mostrar("Elige al menos 3 gustos.", "error", `Llevas ${elegido.gustos.length}.`); return; }
    const datos = {
      id: idEditar, nombre: document.getElementById("nombre").value.trim(), avatar: elegido.avatar, color: elegido.color,
      infantil: document.getElementById("infantil").value === "si", idioma: document.getElementById("idioma").value, gustos: elegido.gustos,
    };
    const boton = document.getElementById("guardar");
    boton.disabled = true;
    boton.classList.add("cargando");
    try {
      const r = await api(idEditar ? "/perfiles/editar" : "/perfiles/crear", datos);
      await guardarImagenes(r.perfil.id);
      sessionStorage.setItem("sx_mensaje", r.mensaje);
      location.href = "perfiles.html";
    } catch (err) {
      mostrarError(err, formulario);
    } finally {
      boton.disabled = false;
      boton.classList.remove("cargando");
    }
  });

  (async () => {
    try {
      const datos = await api("/perfiles/");
      if (idEditar) {
        const { perfil } = await api("/perfiles/uno?id=" + idEditar);
        document.getElementById("titulo").textContent = "Editar a " + perfil.nombre;
        document.getElementById("nombre").value = perfil.nombre;
        document.getElementById("infantil").value = perfil.infantil ? "si" : "no";
        document.getElementById("idioma").value = perfil.idioma;
        elegido.avatar = perfil.avatar;
        elegido.color = perfil.color;
        elegido.gustos = perfil.gustos;
        imagen.foto.guardada = perfil.foto;
        imagen.fondo.guardada = perfil.fondo;
      } else if (datos.perfiles.length >= datos.maximo) {
        Avisos.mostrar(`Ya tienes ${datos.maximo} perfiles, que es el máximo.`, "error", "Borra uno para crear otro.");
        document.getElementById("guardar").disabled = true;
      }
      if (parametro("primero")) document.getElementById("cancelar").classList.add("oculto");
      pintarOpciones(datos);
    } catch (e) { mostrarError(e); }
  })();
})();
