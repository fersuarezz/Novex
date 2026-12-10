// "Modo vectorial": lo que hay que quitar de una página para que Chrome la exporte a PDF (y de ahí a SVG) SIN rasterizar.
//
// Chrome convierte en bitmap TODA la página (no solo el elemento) en cuanto encuentra sombras con desenfoque, filtros,
// modos de mezcla, desenfoque de fondo (`backdrop-filter`, el efecto "cristal") o degradados translúcidos. Cada uno se
// sustituye por una aproximación plana que se ve igual a este tamaño:
//   - sombras, filtros, mezclas y desenfoques  -> se anulan (CSS_VECTORIAL)
//   - degradado translúcido                    -> su color medio, compuesto sobre el fondo del elemento
//   - elemento con desenfoque de fondo         -> relleno casi opaco (lo que el desenfoque conseguía: que no se
//                                                  transparente lo que hay detrás)
// Se activa con `vectorial: true` en la config (ver capturar.mjs). Otros motivos de bitmap que NO resuelve: bitmaps de
// verdad (fotos, tiles de un mapa: ver mapa-vectorial.mjs) y trazos discontinuos (stroke-dasharray), que Chrome expande
// a un contorno por guion y multiplican el peso del SVG (usa líneas continuas).

export const CSS_VECTORIAL = `
  *, *::before, *::after { box-shadow: none !important; text-shadow: none !important; backdrop-filter: none !important;
    -webkit-backdrop-filter: none !important; filter: none !important; mix-blend-mode: normal !important; }
  *::before, *::after { background-image: none !important; }
`;

/** Aplana degradados translúcidos y desenfoques de fondo de la página (ejecutar antes de page.pdf, con los estilos de la app aún activos). */
export async function aplanarPagina(page, opacidadCristal = 0.97) {
  await page.evaluate((cristal) => {
    const rgba = (s) => { const m = /rgba?\(([^)]+)\)/.exec(s); if (!m) return [0, 0, 0, 0]; const v = m[1].split(/[,\s/]+/).filter(Boolean).map(Number); return [v[0], v[1], v[2], v[3] ?? 1]; };
    const sobre = (t, d) => { const a = t[3] + d[3] * (1 - t[3]); return a === 0 ? [0, 0, 0, 0] : [0, 1, 2].map((i) => (t[i] * t[3] + d[i] * d[3] * (1 - t[3])) / a).concat(a); };
    for (const el of document.querySelectorAll("html, body, body *")) {
      const cs = getComputedStyle(el);
      const glass = cs.backdropFilter !== "none";
      const grad = cs.backgroundImage.includes("gradient");
      if (!glass && !grad) continue;
      let color = rgba(cs.backgroundColor);
      if (grad) {
        const stops = [...cs.backgroundImage.matchAll(/rgba?\([^)]+\)/g)].map((m) => rgba(m[0]));
        if (stops.length) color = sobre([0, 1, 2].map((i) => stops.reduce((s, c) => s + c[i], 0) / stops.length).concat(stops.reduce((s, c) => s + c[3], 0) / stops.length), color);
        el.style.setProperty("background-image", "none", "important");
      }
      if (glass) color[3] = Math.max(color[3], cristal);
      el.style.setProperty("background-color", `rgba(${color.slice(0, 3).map(Math.round)},${color[3].toFixed(3)})`, "important");
    }
  }, opacidadCristal);
}
