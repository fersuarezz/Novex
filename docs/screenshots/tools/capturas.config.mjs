// Config de las capturas del README de Novex: 8 pantallas en SVG 100 % vectorial (sin ningún bitmap) a 1440x900 (solo escritorio).
// Basada en capturas.novex.config.mjs de https://github.com/TEWgijon/README-examples; ver README.md del proyecto
// ("Taking the screenshots") para arrancar el entorno de capturas y lanzar el script.
//
// Uso:  npm install && BASE_URL=http://localhost:8081 node capturar.mjs capturas.config.mjs ..   # genera ../captura-<id>-escritorio.svg
import { sustituirTilesLeaflet } from "./mapa-vectorial.mjs";

const APP = process.env.BASE_URL ?? "http://localhost:8081";

// Ids de usuario de data.sql
const ADMIN = 1, SOCIO_ADULTO = 3, AUDITOR = 38;

/** Quita los enlaces a las herramientas de desarrollo (solo activas en el entorno de capturas). */
const ocultarDevTools = (page) => page.evaluate(() => {
  document.querySelectorAll(".sidebar__group").forEach((g) => { if (g.querySelector('a[href*="/dev-tools/"]')) g.remove(); });
  document.querySelectorAll('a[href*="/dev-tools/"]').forEach((a) => (a.closest("p") ?? a).remove());
});

/** Una pantalla: `usuario` null = sin sesión (modo LOGIN); `antes` prepara el estado (pulsar un botón...). */
const pantalla = (id, ruta, usuario, titulo, antes) => ({
  id, ruta, usuario, titulo,
  async accion(page) {
    await page.waitForLoadState("networkidle");
    await antes?.(page);
    await ocultarDevTools(page);
    await page.waitForTimeout(600);
  },
});

export default {
  baseUrl: APP,
  locale: "en-US",
  listo: "body",
  vectorial: true,
  css: ".leaflet-container { background: #f2efe9 !important; }", // el color de "suelo" del mapa vectorial
  dispositivos: { escritorio: { w: 1440, h: 900 } },
  // El selector de usuario de Novex no tiene contraseña en modo DROPDOWN; el login se captura en modo LOGIN
  async preparar(contexto, p) {
    const modo = await contexto.request.post(new URL("/api/dev-tools/login-mode", APP).href, { form: { mode: p.usuario ? "DROPDOWN" : "LOGIN" } });
    if (!modo.ok()) throw new Error(`No se pudo cambiar el modo de inicio de sesión (${modo.status()})`);
    if (!p.usuario) return;
    const r = await contexto.request.post(new URL("/profile/change", APP).href, { form: { userId: String(p.usuario) } });
    if (!r.ok()) throw new Error(`No se pudo cambiar de perfil (${r.status()})`);
  },
  pantallas: [
    pantalla("map", "/map", ADMIN, "Facility map", (page) => sustituirTilesLeaflet(page)),
    pantalla("booking", "/my-bookings/new?facilityId=10&date=2026-12-03&hours=1", SOCIO_ADULTO, "Booking a facility",
      (page) => page.locator("button, label, [role=button]", { hasText: "14:00" }).first().click()),
    pantalla("passes", "/passes", SOCIO_ADULTO, "Passes"),
    pantalla("courses", "/courses", ADMIN, "Courses",
      (page) => page.click('button[data-filter="IN_PROGRESS"]').catch(() => page.locator(".filter-chip").nth(1).click())),
    pantalla("availability", "/availability/facilities?date=2026-12-02&time=11:00", ADMIN, "Employee availability"),
    pantalla("dashboard", "/dashboard", ADMIN, "Dashboard"),
    pantalla("audit-log", "/audit/log", AUDITOR, "Audit log"),
    pantalla("login", "/login", null, "Login"),
  ],
};
