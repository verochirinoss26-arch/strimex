(() => {
  const formulario = document.getElementById("formulario");
  const boton = document.getElementById("enviar");
  const clave = document.getElementById("clave");
  const clave2 = document.getElementById("clave2");
  Campos.preparar(formulario);

  formulario.addEventListener("submit", async e => {
    e.preventDefault();
    if (!Campos.validarTodo(formulario)) return;
    if (clave.value !== clave2.value) {
      Campos.marcar(clave2, false, "Las dos contraseñas no son iguales.");
      Avisos.mostrar("Las dos contraseñas no son iguales.", "error");
      return;
    }
    boton.disabled = true;
    boton.classList.add("cargando");
    try {
      const r = await api("/cuenta/crear", Campos.datos(formulario));
      sessionStorage.setItem("sx_mensaje", r.mensaje);
      location.href = "perfil.html?primero=1";
    } catch (err) {
      mostrarError(err, formulario);
    } finally {
      boton.disabled = false;
      boton.classList.remove("cargando");
    }
  });
})();
