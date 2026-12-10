// Reduce el peso de un SVG generado por pdftocairo/Chrome SIN cambiar cómo se ve:
//   1. rgb(97.2%, 66.3%, 54.5%) -> #f8a98b (los colores se repiten en miles de grupos)
//   2. números de los trazos (d="...") redondeados a 2 decimales (pdftocairo escribe 6) y matrices a 4/2 decimales
//   3. <clipPath> idénticos fusionados en uno solo y referencias reapuntadas (Chrome emite uno por elemento recortado)
//   4. <image> (bitmaps incrustados) idénticos fusionados en uno solo, referencias reapuntadas (sin pérdida)
//   5. espacios entre etiquetas colapsados (solo si el SVG no tiene <text>)
// Uso: node optimizar-svg.mjs <entrada.svg> [salida.svg]     (sin salida: sobrescribe la entrada)
import { readFileSync, writeFileSync } from "node:fs";
import { pathToFileURL } from "node:url";

const hex = (p) => Math.round((Number(p) * 255) / 100).toString(16).padStart(2, "0");
const redond = (n, f) => String(Math.round(Number(n) * f) / f);

export function optimizar(svg) {
  const antes = svg.length;
  svg = svg.replace(/rgb\(\s*([\d.]+)%\s*,\s*([\d.]+)%\s*,\s*([\d.]+)%\s*\)/g, (_, r, g, b) => {
    const h = `#${hex(r)}${hex(g)}${hex(b)}`;
    return /^#(.)\1(.)\2(.)\3$/.test(h) ? `#${h[1]}${h[3]}${h[5]}` : h;
  });
  svg = svg.replace(/ d="([^"]*)"/g, (_, d) => ` d="${d.replace(/-?\d+\.\d+/g, (n) => redond(n, 100))}"`);
  svg = svg.replace(/matrix\(([^)]*)\)/g, (_, m) => {
    const v = m.split(/[\s,]+/).filter(Boolean);
    return `matrix(${v.map((n, i) => (/^-?\d*\.\d+$/.test(n) ? redond(n, i < 4 ? 10000 : 100) : n)).join(" ")})`;
  });
  const primero = new Map(), alias = new Map();
  svg = svg.replace(/<clipPath id="([^"]+)"([^>]*)>([\s\S]*?)<\/clipPath>\s*/g, (todo, id, atr, cuerpo) => {
    const clave = atr + cuerpo;
    if (!primero.has(clave)) { primero.set(clave, id); return todo; }
    alias.set(id, primero.get(clave));
    return "";
  });
  if (alias.size) svg = svg.replace(/url\(#([^)]+)\)/g, (m, id) => (alias.has(id) ? `url(#${alias.get(id)})` : m));
  // <image> idénticos (mismos atributos y mismos datos, solo cambia el id): se conserva el primero
  const imgs = new Map(), aliasImg = new Map();
  svg = svg.replace(/<image\b([^>]*?)\sid="([^"]+)"([^>]*?)\/>\s*/g, (todo, a, id, b) => {
    const clave = a + b;
    if (!imgs.has(clave)) { imgs.set(clave, id); return todo; }
    aliasImg.set(id, imgs.get(clave));
    return "";
  });
  if (aliasImg.size) svg = svg.replace(/(href="#)([^"]+)"/g, (m, pre, id) => (aliasImg.has(id) ? `${pre}${aliasImg.get(id)}"` : m));
  if (!/<text\b/.test(svg)) svg = svg.replace(/>\s+</g, "><");
  return { svg, antes, despues: svg.length, imagenes: (svg.match(/<image\b/g) ?? []).length, clipsFusionados: alias.size, imagenesFusionadas: aliasImg.size };
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const [entrada, salida = entrada] = process.argv.slice(2);
  if (!entrada) throw new Error("Uso: node optimizar-svg.mjs <entrada.svg> [salida.svg]");
  const r = optimizar(readFileSync(entrada, "utf8"));
  writeFileSync(salida, r.svg);
  const kb = (n) => (n / 1024).toFixed(0) + " KB";
  console.log(`${entrada}: ${kb(r.antes)} -> ${kb(r.despues)} (-${Math.round((1 - r.despues / r.antes) * 100)}%), clipPaths fusionados: ${r.clipsFusionados}, <image> fusionados: ${r.imagenesFusionadas}, <image> restantes: ${r.imagenes}`);
}
