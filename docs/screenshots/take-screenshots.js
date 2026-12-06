// Saca las capturas del README. Necesita la aplicación del entorno de capturas en marcha (ver README, "Taking the
// screenshots") y Chrome. Desde una carpeta temporal, no desde el proyecto:
//   npm install playwright-core
//   CHROME_PATH=/usr/bin/google-chrome-stable node /ruta/al/proyecto/docs/screenshots/take-screenshots.js /ruta/al/proyecto/docs/screenshots
// Oculta del menú y del login los enlaces a las herramientas de desarrollo, que solo están activas en este entorno.
const { chromium } = require('playwright-core');
const B = process.env.BASE_URL || 'http://localhost:8081';
const OUT = process.argv[2] || '.';
(async () => {
  const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH || '/usr/bin/google-chrome-stable', args: ['--no-sandbox'] });
  async function shot(name, userId, path, opts = {}) {
    const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, locale: 'en-US' });
    if (userId) await ctx.request.post(B + '/profile/change', { form: { userId: String(userId) } });
    const page = await ctx.newPage();
    await page.goto(B + path, { waitUntil: 'networkidle' });
    if (opts.before) await opts.before(page);
    await page.evaluate(() => {
      document.querySelectorAll('.sidebar__group').forEach(g => { if (g.querySelector('a[href*="/dev-tools/"]')) g.remove(); });
      document.querySelectorAll('a[href*="/dev-tools/"]').forEach(a => { const p = a.closest('p'); (p || a).remove(); });
    });
    await page.waitForTimeout(600);
    await page.screenshot({ path: `${OUT}/${name}.png`, fullPage: !!opts.full });
    console.log(name, page.url());
    await ctx.close();
  }
  await shot('map', 1, '/map');
  await shot('booking', 3, '/my-bookings/new?facilityId=10&date=2026-12-03&hours=1', { before: async p => { await p.locator('button, label, [role=button]', { hasText: '14:00' }).first().click(); } });
  await shot('passes', 3, '/passes');
  await shot('courses', 1, '/courses', { before: async p => { await p.click('button[data-filter="IN_PROGRESS"]').catch(async () => { const b = p.locator('.filter-chip').nth(1); await b.click(); }); } });
  await shot('availability', 1, '/availability/facilities?date=2026-12-02&time=11:00');
  await shot('dashboard', 1, '/dashboard');
  await shot('audit-log', 38, '/audit/log');
  const c = await browser.newContext(); await c.request.post(B + '/api/dev-tools/login-mode', { form: { mode: 'LOGIN' } }); await c.close();
  await shot('login', null, '/login');
  const d = await browser.newContext(); await d.request.post(B + '/api/dev-tools/login-mode', { form: { mode: 'DROPDOWN' } }); await d.close();
  await browser.close();
})();
