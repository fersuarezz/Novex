// Renderiza dos SVG con Chrome (a su tamaño y a 2x) y mide cuánto difieren, para comprobar que la versión
// optimizada se ve igual. Deja los PNG en la carpeta de salida (para mirarlos).
// Uso: CHROME_PATH=... node comparar.mjs <antes.svg> <despues.svg> <carpeta-salida>
import { readFileSync, mkdirSync } from "node:fs";
import { basename, join, resolve } from "node:path";
import { pathToFileURL } from "node:url";
import { chromium } from "playwright-core";

const [antes, despues, salida] = process.argv.slice(2);
if (!salida) throw new Error("Uso: node comparar.mjs <antes.svg> <despues.svg> <carpeta-salida>");
mkdirSync(salida, { recursive: true });
// Tamaño del SVG: width/height de la raíz y, si faltan (logos, pies), el viewBox
const tam = (f) => {
  const raiz = /<svg\b[^>]*>/.exec(readFileSync(f, "utf8"))?.[0] ?? "";
  const wh = [/\swidth="([\d.]+)(?:px)?"/.exec(raiz), /\sheight="([\d.]+)(?:px)?"/.exec(raiz)];
  if (wh[0] && wh[1]) return { w: Math.ceil(wh[0][1]), h: Math.ceil(wh[1][1]) };
  const vb = /viewBox="[\d.\-]+[ ,]+[\d.\-]+[ ,]+([\d.]+)[ ,]+([\d.]+)"/.exec(raiz);
  if (!vb) throw new Error(`Sin width/height ni viewBox en ${f}`);
  return { w: Math.ceil(vb[1]), h: Math.ceil(vb[2]) };
};
const browser = await chromium.launch(process.env.CHROME_PATH ? { executablePath: process.env.CHROME_PATH } : { channel: "chrome" });
const { w, h } = tam(antes);
const png = {};
for (const [k, f] of Object.entries({ antes, despues })) {
  const page = await browser.newPage({ viewport: { width: w, height: h }, deviceScaleFactor: 2 });
  await page.goto(pathToFileURL(resolve(f)).href);
  await page.waitForTimeout(300);
  const ruta = join(salida, `${k}-${basename(f, ".svg")}.png`);
  png[k] = await page.screenshot({ path: ruta });
  console.log(`${k}: ${ruta}`);
  await page.close();
}
const page = await browser.newPage();
const r = await page.evaluate(async ([a, b]) => {
  const cargar = (u) => new Promise((ok) => { const i = new Image(); i.onload = () => ok(i); i.src = "data:image/png;base64," + u; });
  const [ia, ib] = await Promise.all([cargar(a), cargar(b)]);
  const dat = (i) => { const c = document.createElement("canvas"); c.width = i.width; c.height = i.height; const x = c.getContext("2d"); x.drawImage(i, 0, 0); return x.getImageData(0, 0, i.width, i.height).data; };
  const da = dat(ia), db = dat(ib); let suma = 0, mal = 0, max = 0;
  for (let p = 0; p < da.length; p += 4) { const d = Math.max(Math.abs(da[p] - db[p]), Math.abs(da[p + 1] - db[p + 1]), Math.abs(da[p + 2] - db[p + 2])); suma += d; if (d > 24) mal++; if (d > max) max = d; }
  const n = da.length / 4; return { px: n, mediaAbs: suma / n, pctDifiere: (100 * mal) / n, maxDif: max };
}, [png.antes.toString("base64"), png.despues.toString("base64")]);
console.log(`diferencia media por píxel: ${r.mediaAbs.toFixed(3)} / 255; píxeles que difieren más de 24/255: ${r.pctDifiere.toFixed(3)} %; máxima: ${r.maxDif}/255`);
console.log(r.pctDifiere < 0.5 ? "OK: visualmente equivalentes" : "REVISAR: hay diferencias apreciables, míralas antes de aceptar");
await browser.close();
