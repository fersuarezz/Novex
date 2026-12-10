// Sustituye los tiles raster de Leaflet (imágenes) por la misma zona dibujada como VECTORES.
// Los datos son teselas vectoriales de OpenFreeMap (OpenStreetMap, esquema OpenMapTiles, hasta z14; por encima se
// "sobreescala" la tesela z14 que contiene a cada tesela raster). Solo se dibuja lo necesario: suelo, usos del suelo,
// agua, edificios y calles, con una paleta parecida a la del mapa de OpenStreetMap. Sin rótulos.
import { PbfReader } from "pbf";
import { VectorTile } from "@mapbox/vector-tile";

const MAX_Z = 14;
const EXTENT = 4096;

// Colores (paleta tipo OSM Carto)
const SUELO = "#f2efe9";
const LANDCOVER = { grass: "#cdebb0", wood: "#add19e", forest: "#add19e", farmland: "#eef0d5", sand: "#f5e9c6", wetland: "#c8dfc2", rock: "#ddd" };
const LANDUSE = {
  residential: "#e9e5dc", suburb: "#e9e5dc", neighbourhood: "#e9e5dc", commercial: "#f2dad9", retail: "#ffd6d1", industrial: "#ebdbe8",
  cemetery: "#aacbaf", school: "#f0f0d8", kindergarten: "#f0f0d8", college: "#f0f0d8", university: "#f0f0d8", hospital: "#f2e6e0",
  playground: "#dffce2", pitch: "#aae0cb", track: "#aae0cb", stadium: "#aae0cb", garages: "#dfddce", railway: "#ebdbe8", bus_station: "#e6e6e6",
};
const PARK = "#c8facc";
const AGUA = "#aad3df";
const EDIFICIO = "#d9d0c9";
const EDIFICIO_BORDE = "#c3b8ad";

// Calles: [ancho en px (a z17), relleno, borde]. Sin trazos discontinuos: Chrome los expande a un contorno por guion y el SVG pesa 10 veces más. El orden de la lista es el orden de dibujo (de abajo arriba)
const CALLES = {
  path: [1.2, "#f2b8a2"], track: [1.6, "#d9bd8e"], pedestrian: [3.5, "#ededed", "#c9c4bc"],
  service: [3.5, "#ffffff", "#c9c4bc"], minor: [5.5, "#ffffff", "#c2bcb2"], tertiary: [7, "#ffffff", "#bdb7ad"],
  secondary: [8, "#f7fabf", "#b9b39b"], primary: [9, "#fcd6a4", "#c8a470"], trunk: [10, "#f9b29c", "#c97a63"], motorway: [11, "#e892a2", "#bc546e"],
};
const ORDEN_CALLES = Object.keys(CALLES);
const claseCalle = (c) => (c === "residential" || c === "living_street" || c === "unclassified" ? "minor" : c === "busway" ? "service" : c);

let tilejson;
async function urlTesela(z, x, y) {
  tilejson ??= await (await fetch("https://tiles.openfreemap.org/planet")).json();
  return tilejson.tiles[0].replace("{z}", z).replace("{x}", x).replace("{y}", y);
}

async function cargar(z, x, y) {
  const r = await fetch(await urlTesela(z, x, y));
  if (!r.ok) throw new Error(`Teselas vectoriales: ${r.status} en ${z}/${x}/${y}`);
  return new VectorTile(new PbfReader(new Uint8Array(await r.arrayBuffer())));
}

const r1 = (n) => Math.round(n * 10) / 10;

/**
 * Trazo SVG ("M..L..Z") de una geometría MVT, ya escalada a px y desplazada a (ox, oy).
 * Descarta los anillos que quedan fuera de `vis` ([x0, y0, x1, y1]) y los puntos a menos de medio píxel del anterior.
 */
function trazo(geom, k, ox, oy, cerrar, vis) {
  let d = "";
  for (const anillo of geom) {
    if (anillo.length < 2) continue;
    let x0 = Infinity, y0 = Infinity, x1 = -Infinity, y1 = -Infinity;
    const pts = [];
    for (const p of anillo) {
      const x = r1(p.x * k + ox), y = r1(p.y * k + oy);
      x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
      const u = pts[pts.length - 1];
      if (!u || Math.abs(x - u[0]) >= 0.5 || Math.abs(y - u[1]) >= 0.5) pts.push([x, y]);
    }
    if (x1 < vis[0] || x0 > vis[2] || y1 < vis[1] || y0 > vis[3] || pts.length < 2) continue;
    d += pts.map((q, i) => `${i ? "L" : "M"}${q[0]} ${q[1]}`).join("") + (cerrar ? "Z" : "");
  }
  return d;
}

/**
 * @param tiles [{ z, x, y, tx, ty }]: tiles raster visibles (z/x/y) y su posición (px) dentro del contenedor de tiles.
 * @returns cadena con un <svg> listo para insertar en el contenedor.
 */
export async function mapaVectorial(tiles) {
  const z = tiles[0].z;
  const zv = Math.min(z, MAX_Z);
  const s = 2 ** (z - zv); // cuántas teselas raster caben a lo ancho de una vectorial
  const k = (256 * s) / EXTENT; // de coordenadas de tesela vectorial a px
  const escala = 2 ** (z - 17); // los anchos de calle están pensados para z17

  // Teselas vectoriales necesarias y su origen (px) en el contenedor
  const vis = [Math.min(...tiles.map((t) => t.tx)) - 20, Math.min(...tiles.map((t) => t.ty)) - 20,
    Math.max(...tiles.map((t) => t.tx)) + 256 + 20, Math.max(...tiles.map((t) => t.ty)) + 256 + 20];
  const padres = new Map();
  for (const t of tiles) {
    const px = Math.floor(t.x / s), py = Math.floor(t.y / s);
    padres.set(`${px}/${py}`, { px, py, ox: t.tx - (t.x - px * s) * 256, oy: t.ty - (t.y - py * s) * 256 });
  }
  const datos = await Promise.all([...padres.values()].map(async (p) => ({ ...p, vt: await cargar(zv, p.px, p.py) })));

  const capas = { suelo: [], landcover: [], landuse: [], park: [], agua: [], waterway: [], edificios: [], casing: [], calles: [] };
  const calles = Object.fromEntries(ORDEN_CALLES.map((c) => [c, []]));
  const rect = (p) => `<rect x="${r1(p.ox)}" y="${r1(p.oy)}" width="${256 * s + 0.5}" height="${256 * s + 0.5}" fill="${SUELO}"/>`;

  for (const p of datos) {
    capas.suelo.push(rect(p));
    const capa = (n) => { const l = p.vt.layers[n]; return l ? Array.from({ length: l.length }, (_, i) => l.feature(i)) : []; };
    const poly = (f) => trazo(f.loadGeometry(), k, p.ox, p.oy, true, vis);
    const pintar = (arr, d, atr) => { if (d) arr.push(`<path ${atr} d="${d}"/>`); };
    for (const f of capa("landcover")) { const c = LANDCOVER[f.properties.class]; if (c && f.type === 3) capas.landcover.push(`<path fill="${c}" d="${poly(f)}"/>`); }
    for (const f of capa("landuse")) { const c = LANDUSE[f.properties.class]; if (c && f.type === 3) capas.landuse.push(`<path fill="${c}" d="${poly(f)}"/>`); }
    for (const f of capa("park")) if (f.type === 3) capas.park.push(`<path fill="${PARK}" fill-opacity=".6" d="${poly(f)}"/>`);
    for (const f of capa("water")) if (f.type === 3) capas.agua.push(`<path fill="${AGUA}" d="${poly(f)}"/>`);
    for (const f of capa("waterway")) if (f.type === 2) capas.waterway.push(`<path fill="none" stroke="${AGUA}" stroke-width="${r1(3 * escala)}" d="${trazo(f.loadGeometry(), k, p.ox, p.oy, false, vis)}"/>`);
    for (const f of capa("building")) if (f.type === 3) capas.edificios.push(`<path fill="${EDIFICIO}" stroke="${EDIFICIO_BORDE}" stroke-width=".6" d="${poly(f)}"/>`);
    for (const f of capa("transportation")) {
      if (f.type !== 2 || f.properties.brunnel === "tunnel") continue;
      const c = claseCalle(f.properties.class);
      if (!calles[c]) continue;
      calles[c].push(trazo(f.loadGeometry(), k, p.ox, p.oy, false, vis));
    }
  }

  for (const c of ORDEN_CALLES) calles[c] = calles[c].filter(Boolean);
  for (const n of Object.keys(capas)) capas[n] = capas[n].filter((x) => !x.includes(' d=""/>'));
  const lineas = [];
  for (const c of ORDEN_CALLES) { // bordes primero (todos), después los rellenos, para que los cruces queden limpios
    const [w, , borde] = CALLES[c];
    if (borde && calles[c].length) lineas.push(`<path fill="none" stroke="${borde}" stroke-width="${r1((w + 1.6) * escala)}" stroke-linecap="round" stroke-linejoin="round" d="${calles[c].join("")}"/>`);
  }
  for (const c of ORDEN_CALLES) {
    const [w, relleno, , guiones] = CALLES[c];
    if (calles[c].length) lineas.push(`<path fill="none" stroke="${relleno}" stroke-width="${r1(w * escala)}" stroke-linecap="${guiones ? "butt" : "round"}" stroke-linejoin="round"${guiones ? ` stroke-dasharray="${guiones}"` : ""} d="${calles[c].join("")}"/>`);
  }

  const orden = ["suelo", "landcover", "landuse", "park", "agua", "waterway", "edificios"];
  const cuerpo = orden.map((n) => capas[n].join("")).join("") + lineas.join("");
  return `<svg class="mapa-vectorial" xmlns="http://www.w3.org/2000/svg" width="1" height="1" style="position:absolute;left:0;top:0;overflow:visible">${cuerpo}</svg>`;
}

/**
 * Para apps con Leaflet y tiles de OpenStreetMap (<img class="leaflet-tile" src=".../z/x/y.png">): sustituye los tiles
 * de la página por el mismo mapa dibujado como vectores. Llamar desde `accion(page)` de la config, con el mapa ya cargado.
 * Cambia el texto de atribución de Leaflet (los datos vienen de OpenStreetMap a través de OpenFreeMap).
 */
export async function sustituirTilesLeaflet(page, { atribucion = "Leaflet | © OpenStreetMap contributors, OpenFreeMap" } = {}) {
  await page.waitForSelector(".leaflet-tile-loaded");
  // Esperar a que el mapa esté QUIETO: sin animación de zoom, todos los tiles cargados y la disposición sin cambios
  // durante 0,8 s. Si se cambia antes, Leaflet termina de hacer zoom después y crea otro nivel de tiles: el mapa
  // vectorial quedaría construido para un nivel anterior y huérfano.
  await page.waitForFunction(() => {
    const firma = [...document.querySelectorAll(".leaflet-tile-container")].map((c) => `${c.getAttribute("style")}|${c.children.length}`).join(";");
    const ahora = Date.now();
    if (window.__mapaFirma !== firma) { window.__mapaFirma = firma; window.__mapaDesde = ahora; }
    return ahora - window.__mapaDesde > 800 && !document.querySelector(".leaflet-zoom-anim, img.leaflet-tile:not(.leaflet-tile-loaded)");
  }, null, { polling: 100 });
  // Solo los tiles del nivel de zoom actual (el contenedor con z mayor)
  const tiles = await page.evaluate(() => {
    const todos = [...document.querySelectorAll("img.leaflet-tile-loaded")].map((i) => {
      const [, z, x, y] = /\/(\d+)\/(\d+)\/(\d+)\.png/.exec(i.src);
      const [, tx, ty] = /translate3d\((-?[\d.]+)px, (-?[\d.]+)px/.exec(i.getAttribute("style"));
      return { z: +z, x: +x, y: +y, tx: +tx, ty: +ty };
    });
    const zmax = Math.max(...todos.map((t) => t.z));
    return todos.filter((t) => t.z === zmax);
  });
  const svg = await mapaVectorial(tiles);
  await page.evaluate(([svg, atrib, z]) => {
    // El contenedor del nivel actual: el que tiene tiles de ese z
    const img = [...document.querySelectorAll("img.leaflet-tile-loaded")].find((i) => i.src.includes(`/${z}/`));
    const cont = img.closest(".leaflet-tile-container");
    document.querySelectorAll("img.leaflet-tile").forEach((i) => i.remove());
    cont.insertAdjacentHTML("afterbegin", svg);
    const a = document.querySelector(".leaflet-control-attribution");
    if (a) a.textContent = atrib;
    // Por si Leaflet vuelve a insertar algún tile raster más tarde (zoom, desplazamiento): no se imprime
    const st = document.createElement("style");
    st.textContent = "img.leaflet-tile { display: none !important; }";
    document.head.appendChild(st);
  }, [svg, atribucion, tiles[0].z]);
}
