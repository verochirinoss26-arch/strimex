// Piezas que usan varias páginas: portadas, estrellas y textos seguros.
function escapar(t) {
  return String(t ?? "").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

const COLORES_PORTADA = [["#e75a9b", "#ffd97a"], ["#9b6fe0", "#ffb3cf"], ["#7fd6bd", "#8fbaf5"], ["#ffbe85", "#e75a9b"], ["#8fbaf5", "#9b6fe0"]];

// Las portadas se piden solo cuando están por entrar en pantalla (bajando o deslizando una fila).
const vigiaPortadas = "IntersectionObserver" in window ? new IntersectionObserver(entradas => {
  for (const e of entradas) {
    if (!e.isIntersecting) continue;
    const img = e.target;
    img.src = img.dataset.src;
    img.removeAttribute("data-src");
    vigiaPortadas.unobserve(img);
  }
}, { rootMargin: "200px 300px" }) : null;

function vigilarPortadas(raiz = document) {
  raiz.querySelectorAll("img[data-src]").forEach(img => {
    if (vigiaPortadas) vigiaPortadas.observe(img);
    else { img.src = img.dataset.src; img.removeAttribute("data-src"); }
  });
}

new MutationObserver(cambios => {
  for (const c of cambios) for (const n of c.addedNodes) if (n.nodeType === 1) vigilarPortadas(n.matches?.("img[data-src]") ? n.parentNode : n);
}).observe(document.documentElement, { childList: true, subtree: true });

const VACIA = "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7";

function rutaPortada(archivo, grande) {
  return medio("portadas/" + (grande ? "" : "chicas/") + encodeURIComponent(archivo));
}

function imagenDiferida(archivo, alt = "", grande = false) {
  // Mientras llega la portada se muestra una imagen vacía con brillo (nunca el ícono de imagen rota);
  // si la portada falla, se vuelve a pedir una vez.
  return `<img src="${VACIA}" data-src="${rutaPortada(archivo, grande)}" alt="${escapar(alt)}" class="diferida"
    onload="if(!this.dataset.src)this.classList.add('lista')"
    onerror="if(!this.dataset.src&&!this.dataset.otra){this.dataset.otra=1;this.src=this.src.split('?')[0]+'?otra=1'}">`;
}

// Tres portadas abiertas como cartas (inicio y página de cada género).
function abanico(portadas) {
  return `<div class="cartas">${portadas.slice(0, 3).map(f => imagenDiferida(f)).join("")}</div>`;
}

// Foto o fondo de perfil: en la PC es una ruta (subidas/…); en la nube, una dirección https de Cloudinary.
const rutaSubida = r => /^https?:\/\//.test(r) ? r : "/" + r;

function portadaImagen(p, grande = false) {
  if (p.portada) return imagenDiferida(p.portada, "Portada de " + p.titulo, grande);
  const [a, b] = COLORES_PORTADA[p.id % COLORES_PORTADA.length];
  return `<div class="sin-portada" style="--a:${a};--b:${b}">${escapar(p.titulo)}</div>`;
}

function tarjeta(p, { vistas = [], conMatch = false, grande = false } = {}) {
  const visto = vistas.includes(p.id) ? `<span class="chapa visto">${icono("check")} Vista</span>` : "";
  const match = conMatch && p.puntaje ? `<span class="chapa match">${p.puntaje}% para ti</span>` : "";
  const nota = p.votos ? `★ ${p.promedio.toFixed(1)}` : "Sin votos";
  return `<a class="tarjeta" href="pelicula.html?id=${p.id}" title="${escapar(p.titulo)}">
      ${portadaImagen(p, grande)}<span class="chapa anio">${p.anio}</span>${visto}${match}
      <div class="pie">${escapar(p.titulo)}<br><small>${escapar(p.tipo)} · ${nota}</small></div></a>`;
}

function estrellasTexto(n) {
  return n ? "★".repeat(n) + "☆".repeat(5 - n) : "";
}

const COLORES_ACENTO = ["var(--c1)", "var(--c3)", "var(--c4)", "var(--c6)", "var(--c5)", "var(--c7)", "var(--c2)"];

function parametro(nombre) {
  return new URLSearchParams(location.search).get(nombre);
}

/**
 * Filas de portadas: no se deslizan con el dedo; las flechas pasan de grupo en grupo
 * y «Ver todo» abre la fila completa en rejilla («Ver menos» la vuelve a cerrar).
 */
function activarFlechas(raiz = document) {
  raiz.querySelectorAll(".carrusel-caja").forEach(c => {
    const pista = c.querySelector(".carrusel");
    const izq = c.querySelector(".flecha.izq");
    const der = c.querySelector(".flecha.der");
    const seccion = c.closest("section");
    const verTodo = seccion?.querySelector(".ver-todo");
    const revisar = () => {
      const sobra = pista.scrollWidth - pista.clientWidth;
      const abierta = seccion?.classList.contains("abierta");
      izq.disabled = pista.scrollLeft <= 2;
      der.disabled = pista.scrollLeft >= sobra - 2;
      c.classList.toggle("sin-flechas", abierta || sobra <= 2);
      if (verTodo) verTodo.hidden = !abierta && sobra <= 2;
    };
    const paso = () => pista.clientWidth + parseFloat(getComputedStyle(pista).columnGap || 0);
    izq.addEventListener("click", () => pista.scrollBy({ left: -paso(), behavior: "smooth" }));
    der.addEventListener("click", () => pista.scrollBy({ left: paso(), behavior: "smooth" }));
    pista.addEventListener("scroll", revisar, { passive: true });
    verTodo?.addEventListener("click", () => {
      const abrir = !seccion.classList.contains("abierta");
      seccion.classList.toggle("abierta", abrir);
      pista.scrollLeft = 0;
      verTodo.innerHTML = abrir ? `Ver menos ${icono("arriba")}` : `Ver todo ${icono("der")}`;
      if (!abrir) seccion.scrollIntoView({ behavior: "smooth", block: "start" });
      vigilarPortadas(pista);
      revisar();
    });
    new ResizeObserver(revisar).observe(pista);
    revisar();
  });
}
