/*
 * Vista «Explorar»: dibuja el cubo que manda el servidor (todas las cifras de cada cruce de una fila con una
 * columna). Cambiar de cifra, de gráfica, de orden o intercambiar filas y columnas no vuelve al servidor; lo que
 * cambia los datos (qué filas, qué columnas, qué fechas) son los controles de arriba.
 *
 * Gráficas: barras agrupadas, barras apiladas, mapa de calor, dispersión (dos cifras y una tercera como tamaño),
 * evolución (una gráfica pequeña por fila, con las columnas como líneas) y tabla. El estado se guarda en la URL
 * (cifra, gráfica, orden...) y viaja en el formulario, así que cualquier vista se puede compartir.
 *
 * Reglas de dibujo: marcas finas (barras de 16 px con extremo redondeado de 4 px), 2 px de separación entre
 * segmentos, líneas de 2 px, rejilla de 1 px, color por serie en orden fijo (--chart-series-N), texto siempre
 * con los colores de texto y no con los de la serie, leyenda siempre que hay varias series y tabla como
 * alternativa accesible. Los nombres se insertan con textContent, nunca como HTML.
 */
(function () {
    'use strict';

    const root = document.querySelector('[data-explorer]');
    if (!root) return;

    const cube = JSON.parse(root.querySelector('[data-cube]').textContent);
    const T = root.dataset;
    const lang = document.documentElement.lang || 'es';
    const NS = 'http://www.w3.org/2000/svg';
    const stage = root.querySelector('[data-ex-stage]');
    const legendEl = root.querySelector('[data-ex-legend]');
    const tooltip = root.querySelector('[data-ex-tooltip]');
    const note = root.querySelector('[data-ex-note]');
    const form = document.querySelector('[data-dashboard-form]');
    const control = name => root.querySelector(`[data-ex="${name}"]`);
    const SERIES_COLORS = 6;

    // ---------------------------------------------------------------- datos
    const measures = cube.measures;
    const measureById = new Map(measures.map(m => [m.id, m]));
    const rowItems = cube.rows.items;
    const colItems = cube.cols ? cube.cols.items : null;
    const grid = rowItems.map(() => new Array(colItems ? colItems.length : 1).fill(null));
    for (const cell of cube.cells) grid[cell.r][cell.c] = cell;

    const fullName = m => m.group === m.label ? m.label : `${m.group} · ${m.label}`;
    const valueOf = (cell, id) => cell?.v?.[id] ?? null;
    const evolutionOf = (cell, id) => cell?.evo?.[id] ?? null;
    const hasEvolution = id => cube.cells.some(cell => (evolutionOf(cell, id) || []).length > 0);

    // ---------------------------------------------------------------- estado (se guarda en la URL)
    const params = new URLSearchParams(location.search);
    const known = (value, options, fallback) => options.includes(value) ? value : fallback;
    const defaultMeasure = (measures.find(m => m.id.endsWith('totalRevenue')) || measures[0] || {}).id;
    const state = {
        measure: known(params.get('measure'), measures.map(m => m.id), defaultMeasure),
        chart: known(params.get('chart'), ['BARS', 'STACKED', 'HEATMAP', 'SCATTER', 'EVOLUTION', 'TABLE'], 'BARS'),
        sort: known(params.get('sort'), ['natural', 'desc', 'asc', 'name'], 'natural'),
        y: known(params.get('y'), measures.map(m => m.id), (measures[1] || measures[0] || {}).id),
        size: known(params.get('size'), measures.map(m => m.id), ''),
        swap: params.get('swap') === '1' && Boolean(colItems),
        scale: params.get('scale') !== 'separate',
        tableSort: null,
    };

    // ---------------------------------------------------------------- utilidades
    const clamp = (v, lo, hi) => Math.min(hi, Math.max(lo, v));
    const numberFormat = new Intl.NumberFormat(lang, {maximumFractionDigits: 1});
    const intFormat = new Intl.NumberFormat(lang, {maximumFractionDigits: 0});
    const eurFormat = new Intl.NumberFormat(lang, {style: 'currency', currency: 'EUR'});
    const compactFormat = new Intl.NumberFormat(lang, {notation: 'compact', maximumFractionDigits: 1});

    function format(value, unit) {
        if (value == null) return '—';
        switch (unit) {
            case 'EUR': return eurFormat.format(value);
            case 'PERCENT': return `${intFormat.format(value)} %`;
            case 'DURATION': {
                const h = Math.floor(value / 60);
                const m = Math.round(value % 60);
                return h > 0 ? (m > 0 ? `${h} h ${m} min` : `${h} h`) : `${m} min`;
            }
            default: return numberFormat.format(value);
        }
    }

    // En un eje: enteros hasta 10 000 y compacto a partir de ahí; una sola forma por eje
    function formatTick(value, unit, compact) {
        if (unit === 'PERCENT') return `${intFormat.format(value)} %`;
        if (unit === 'DURATION') return format(value, unit);
        const text = compact ? compactFormat.format(value) : numberFormat.format(value);
        return unit === 'EUR' ? `${text} €` : text;
    }

    function niceScale(max, unit) {
        if (unit === 'PERCENT') return {max: 100, ticks: [0, 25, 50, 75, 100]};
        if (!(max > 0)) return {max: 1, ticks: [0, 0.5, 1]};
        const raw = max / 5;
        const magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
        const normalized = raw / magnitude;
        const step = (normalized <= 1 ? 1 : normalized <= 2 ? 2 : normalized <= 5 ? 5 : 10) * magnitude;
        const top = Math.ceil(max / step - 1e-9) * step;
        const ticks = [];
        for (let v = 0; v <= top + step / 2; v += step) ticks.push(Number(v.toPrecision(12)));
        return {max: top, ticks};
    }

    const canvas = document.createElement('canvas').getContext('2d');
    function textWidth(text, font = '12px system-ui, sans-serif') {
        canvas.font = font;
        return canvas.measureText(text).width;
    }

    function fit(text, maxWidth, font) {
        if (textWidth(text, font) <= maxWidth) return text;
        let cut = text.length;
        while (cut > 1 && textWidth(text.slice(0, cut) + '…', font) > maxWidth) cut--;
        return text.slice(0, cut) + '…';
    }

    function svg(name, attrs = {}, ...children) {
        const node = document.createElementNS(NS, name);
        for (const [key, value] of Object.entries(attrs)) {
            if (value != null) node.setAttribute(key, value);
        }
        node.append(...children);
        return node;
    }

    function svgText(text, attrs) {
        const node = svg('text', attrs);
        node.textContent = text;
        return node;
    }

    function html(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text != null) node.textContent = text;
        return node;
    }

    const color = index => `var(--chart-series-${index % SERIES_COLORS})`;

    // Rampa secuencial de un solo tono (azul): el paso más claro es «cero» y recede hacia la superficie
    const RAMP = ['#cde2fb', '#9ec5f4', '#6da7ec', '#3987e5', '#256abf', '#184f95', '#0d366b'];
    const hexToRgb = hex => [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16));
    function rampColor(t) {
        const position = clamp(t, 0, 1) * (RAMP.length - 1);
        const i = Math.min(RAMP.length - 2, Math.floor(position));
        const f = position - i;
        const [a, b] = [hexToRgb(RAMP[i]), hexToRgb(RAMP[i + 1])];
        return a.map((channel, k) => Math.round(channel + (b[k] - channel) * f));
    }
    const luminance = ([r, g, b]) => [r, g, b].map(c => {
        const s = c / 255;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }).reduce((sum, c, k) => sum + c * [0.2126, 0.7152, 0.0722][k], 0);
    // Blanco o casi negro según el relleno: el mismo par en todo el gráfico
    const textOn = rgb => luminance(rgb) > 0.3 ? '#0b0b0b' : '#ffffff';

    // ---------------------------------------------------------------- qué es categoría y qué serie
    // Las categorías van en el eje; las series, en color. Intercambiar filas y columnas cambia su papel.
    function view() {
        const swapped = state.swap && colItems;
        const cats = swapped ? colItems : rowItems;
        const sers = colItems ? (swapped ? rowItems : colItems) : null;
        return {
            cats,
            sers,
            seriesCount: sers ? sers.length : 1,
            at: (ci, si) => swapped ? grid[si][ci] : grid[ci][si],
            // Una sola serie: cada categoría lleva el color de su elemento, el mismo que su casilla
            colorOf: (ci, si) => sers ? si : ci,
        };
    }

    function categoryKey(v, ci, id) {
        const m = measureById.get(id);
        const values = [];
        for (let si = 0; si < v.seriesCount; si++) {
            const value = valueOf(v.at(ci, si), id);
            if (value != null) values.push(value);
        }
        if (values.length === 0) return -Infinity;
        const sum = values.reduce((a, b) => a + b, 0);
        return m.stackable ? sum : sum / values.length;
    }

    function sortedCategories(v) {
        const order = v.cats.map((_, i) => i);
        if (state.sort === 'name') order.sort((a, b) => v.cats[a].label.localeCompare(v.cats[b].label, lang));
        else if (state.sort === 'desc') order.sort((a, b) => categoryKey(v, b, state.measure) - categoryKey(v, a, state.measure));
        else if (state.sort === 'asc') order.sort((a, b) => categoryKey(v, a, state.measure) - categoryKey(v, b, state.measure));
        return order;
    }

    // ---------------------------------------------------------------- tooltip
    function showTip(x, y, title, rows) {
        tooltip.replaceChildren(html('div', 'ex-tip__title', title));
        for (const row of rows) {
            const line = html('div', 'ex-tip__row');
            if (row.color) {
                const key = html('span', 'ex-tip__key');
                key.style.background = row.color;
                line.append(key);
            }
            line.append(html('span', 'ex-tip__name', row.name), html('strong', 'ex-tip__value', row.value));
            tooltip.append(line);
        }
        tooltip.hidden = false;
        const box = root.getBoundingClientRect();
        const width = tooltip.offsetWidth;
        const height = tooltip.offsetHeight;
        let left = x - box.left + 14;
        let top = y - box.top + 14;
        if (left + width > box.width - 8) left = x - box.left - width - 14;
        if (top + height > box.height - 8) top = y - box.top - height - 14;
        tooltip.style.left = `${Math.max(8, left)}px`;
        tooltip.style.top = `${Math.max(8, top)}px`;
    }

    const hideTip = () => { tooltip.hidden = true; };

    // Los marcadores aceptan ratón y teclado: el tooltip sale igual al enfocar una marca
    function addHover(node, getContent) {
        const fromPointer = event => {
            const content = getContent();
            showTip(event.clientX, event.clientY, content.title, content.rows);
        };
        node.addEventListener('pointerenter', fromPointer);
        node.addEventListener('pointermove', fromPointer);
        node.addEventListener('pointerleave', hideTip);
        node.addEventListener('focus', () => {
            const rect = node.getBoundingClientRect();
            const content = getContent();
            showTip(rect.left + rect.width / 2, rect.top, content.title, content.rows);
        });
        node.addEventListener('blur', hideTip);
    }

    // ---------------------------------------------------------------- leyenda
    function renderLegend(items, line) {
        legendEl.replaceChildren();
        if (items.length < 2) return; // una sola serie: el título ya dice qué se dibuja
        const list = html('ul', 'ex-legend');
        for (const item of items) {
            const entry = html('li', 'ex-legend__item');
            const key = html('span', line ? 'ex-legend__line' : 'ex-legend__swatch');
            key.style.background = item.color;
            entry.append(key, html('span', null, item.label));
            list.append(entry);
        }
        legendEl.append(list);
    }

    function seriesLegend(v) {
        const items = v.sers ? v.sers.map((s, si) => ({label: s.label, color: color(si)}))
            : v.cats.map((c, ci) => ({label: c.label, color: color(ci)}));
        return items;
    }

    // ---------------------------------------------------------------- barras (agrupadas y apiladas)
    const BAR = 16;
    const GAP = 2;

    // Barra con el extremo de datos redondeado (4 px) y el arranque recto
    function barPath(x, y, w, h, roundEnd) {
        const r = Math.min(4, w / 2, h / 2);
        if (!roundEnd || r <= 0) return `M${x},${y}h${w}v${h}h${-w}z`;
        return `M${x},${y}h${w - r}a${r},${r} 0 0 1 ${r},${r}v${h - 2 * r}a${r},${r} 0 0 1 ${-r},${r}h${-(w - r)}z`;
    }

    function drawBars(stacked) {
        const v = view();
        const m = measureById.get(state.measure);
        const order = sortedCategories(v);
        const width = Math.max(320, stage.clientWidth);
        const font = '12px system-ui, sans-serif';
        const labelWidth = clamp(Math.max(...v.cats.map(c => textWidth(c.label, font))) + 12, 70, Math.min(240, width * 0.4));
        const margin = {l: labelWidth, r: 72, t: 6, b: 30};
        const bandHeight = (stacked ? BAR : v.seriesCount * BAR + (v.seriesCount - 1) * GAP) + 18;
        const height = margin.t + order.length * bandHeight + margin.b;
        const plotWidth = width - margin.l - margin.r;

        const totals = order.map(ci => {
            const parts = [];
            for (let si = 0; si < v.seriesCount; si++) parts.push(valueOf(v.at(ci, si), m.id) ?? 0);
            return parts;
        });
        const maxValue = Math.max(0, ...totals.map(parts => stacked ? parts.reduce((a, b) => a + b, 0) : Math.max(...parts)));
        const scale = niceScale(maxValue, m.unit);
        const compact = scale.max >= 10000;
        const x = value => margin.l + (value / scale.max) * plotWidth;

        const chart = svg('svg', {viewBox: `0 0 ${width} ${height}`, width, height, class: 'ex-svg', role: 'group',
            'aria-label': `${fullName(m)}: ${cube.rows.label}${cube.cols ? ' × ' + cube.cols.label : ''}`});
        for (const tick of scale.ticks) {
            chart.append(svg('line', {x1: x(tick), x2: x(tick), y1: margin.t, y2: height - margin.b, class: 'ex-grid'}),
                svgText(formatTick(tick, m.unit, compact), {x: x(tick), y: height - margin.b + 16, class: 'ex-tick', 'text-anchor': 'middle'}));
        }

        order.forEach((ci, row) => {
            const top = margin.t + row * bandHeight + 9;
            const band = svg('g', {class: 'ex-band', tabindex: 0, role: 'img'});
            const parts = totals[row];
            const sum = parts.reduce((a, b) => a + b, 0);
            band.setAttribute('aria-label', `${v.cats[ci].label}: ` + parts.map((value, si) =>
                `${v.sers ? v.sers[si].label : ''} ${format(valueOf(v.at(ci, si), m.id), m.unit)}`.trim()).join(', '));
            band.append(svg('rect', {x: 0, y: top - 9, width, height: bandHeight, class: 'ex-hit'}),
                svgText(fit(v.cats[ci].label, labelWidth - 12, font), {x: margin.l - 10, y: top + (stacked ? BAR : v.seriesCount * BAR + (v.seriesCount - 1) * GAP) / 2 + 4, class: 'ex-label', 'text-anchor': 'end'}));

            let offset = 0;
            parts.forEach((value, si) => {
                const raw = valueOf(v.at(ci, si), m.id);
                if (raw == null) return;
                if (value <= 0) {
                    // Un cero no tiene barra, pero se rotula: así una fila vacía se distingue de una que no cargó
                    if (!stacked) band.append(svgText(format(0, m.unit), {x: margin.l + 6, y: top + si * (BAR + GAP) + BAR / 2 + 4, class: 'ex-value'}));
                    return;
                }
                const fill = color(v.colorOf(ci, si));
                if (stacked) {
                    const start = x(offset);
                    const end = x(offset + value);
                    const last = si === lastPositive(parts);
                    const w = Math.max(0, end - start - (last ? 0 : GAP));
                    if (w > 0) band.append(svg('path', {d: barPath(start, top, w, BAR, last), class: 'ex-mark', style: `fill:${fill}`}));
                    offset += value;
                } else {
                    const y = top + si * (BAR + GAP);
                    band.append(svg('path', {d: barPath(margin.l, y, Math.max(1, x(value) - margin.l), BAR, true), class: 'ex-mark', style: `fill:${fill}`}));
                    band.append(svgText(format(value, m.unit), {x: x(value) + 6, y: y + BAR / 2 + 4, class: 'ex-value'}));
                }
            });
            if (stacked) band.append(svgText(format(sum, m.unit), {x: x(sum) + 6, y: top + BAR / 2 + 4, class: 'ex-value'}));

            addHover(band, () => ({
                title: v.cats[ci].label,
                rows: parts.map((_, si) => ({
                    color: v.sers || si === 0 ? color(v.colorOf(ci, si)) : null,
                    name: v.sers ? v.sers[si].label : fullName(m),
                    value: format(valueOf(v.at(ci, si), m.id), m.unit),
                })).concat(stacked && v.sers ? [{name: T.tTotal, value: format(sum, m.unit)}] : []),
            }));
            chart.append(band);
        });

        stage.replaceChildren(chart);
        renderLegend(seriesLegend(v), false);
    }

    const lastPositive = parts => parts.reduce((last, value, i) => value > 0 ? i : last, -1);

    // ---------------------------------------------------------------- mapa de calor
    function drawHeatmap() {
        const v = view();
        const m = measureById.get(state.measure);
        const order = sortedCategories(v);
        const width = Math.max(320, stage.clientWidth);
        const font = '12px system-ui, sans-serif';
        const labelWidth = clamp(Math.max(...v.cats.map(c => textWidth(c.label, font))) + 12, 70, Math.min(240, width * 0.35));
        const cellWidth = clamp((width - labelWidth) / v.seriesCount, 64, 240);
        const cellHeight = 44;
        const header = 46;
        const height = header + order.length * (cellHeight + GAP);

        const all = [];
        for (const ci of order) for (let si = 0; si < v.seriesCount; si++) {
            const value = valueOf(v.at(ci, si), m.id);
            if (value != null) all.push(value);
        }
        const max = Math.max(0, ...all);

        const chart = svg('svg', {viewBox: `0 0 ${labelWidth + cellWidth * v.seriesCount} ${height}`,
            width: labelWidth + cellWidth * v.seriesCount, height, class: 'ex-svg', role: 'group', 'aria-label': fullName(m)});
        v.sers.forEach((s, si) => {
            // Una fecha larga («1 ene 2026 – 30 jun 2026») se parte en dos líneas antes que cortarse
            const parts = textWidth(s.label, font) <= cellWidth - 8 ? [s.label]
                : s.label.includes(' – ') ? s.label.split(' – ').map((part, i) => i === 0 ? part + ' –' : part) : [s.label];
            parts.forEach((part, line) => chart.append(svgText(fit(part, cellWidth - 8, font), {
                x: labelWidth + si * cellWidth + (cellWidth - GAP) / 2,
                y: header - 10 - (parts.length - 1 - line) * 14, class: 'ex-label', 'text-anchor': 'middle'})));
        });
        order.forEach((ci, row) => {
            const y = header + row * (cellHeight + GAP);
            chart.append(svgText(fit(v.cats[ci].label, labelWidth - 12, font), {x: labelWidth - 10, y: y + cellHeight / 2 + 4, class: 'ex-label', 'text-anchor': 'end'}));
            for (let si = 0; si < v.seriesCount; si++) {
                const value = valueOf(v.at(ci, si), m.id);
                const rgb = value == null ? null : rampColor(max > 0 ? value / max : 0);
                const x = labelWidth + si * cellWidth;
                const group = svg('g', {class: 'ex-band', tabindex: 0, role: 'img',
                    'aria-label': `${v.cats[ci].label}, ${v.sers[si].label}: ${format(value, m.unit)}`});
                group.append(svg('rect', {x, y, width: cellWidth - GAP, height: cellHeight, rx: 4, class: 'ex-cell',
                    style: rgb ? `fill:rgb(${rgb.join(',')})` : 'fill:none;stroke:var(--color-separator)'}));
                if (value == null) {
                    group.append(svgText('—', {x: x + (cellWidth - GAP) / 2, y: y + cellHeight / 2 + 5, 'text-anchor': 'middle', class: 'ex-tick'}));
                } else {
                    const label = format(value, m.unit);
                    if (textWidth(label, '600 13px system-ui, sans-serif') <= cellWidth - 14) {
                        group.append(svgText(label, {x: x + (cellWidth - GAP) / 2, y: y + cellHeight / 2 + 5, 'text-anchor': 'middle',
                            class: 'ex-cell__value', style: `fill:${textOn(rgb)}`}));
                    }
                }
                addHover(group, () => ({
                    title: `${v.cats[ci].label} · ${v.sers[si].label}`,
                    rows: [{name: fullName(m), value: format(value, m.unit)}],
                }));
                chart.append(group);
            }
        });
        stage.replaceChildren(chart);

        // Leyenda de la rampa: de cero al máximo, sin repetir los números de las celdas
        legendEl.replaceChildren();
        const bar = html('div', 'ex-ramp');
        bar.style.background = `linear-gradient(to right, ${RAMP.join(',')})`;
        const ramp = html('div', 'ex-ramp__wrap');
        ramp.append(html('span', 'ex-ramp__end', format(0, m.unit)), bar, html('span', 'ex-ramp__end', format(max, m.unit)));
        legendEl.append(ramp);
    }

    // ---------------------------------------------------------------- dispersión
    function drawScatter() {
        const v = view();
        const mx = measureById.get(state.measure);
        const my = measureById.get(state.y);
        const ms = state.size ? measureById.get(state.size) : null;
        const width = Math.max(320, stage.clientWidth);
        const height = clamp(width * 0.55, 320, 480);
        const margin = {l: 72, r: 28, t: 16, b: 52};
        const plotWidth = width - margin.l - margin.r;
        const plotHeight = height - margin.t - margin.b;

        const points = [];
        for (let ci = 0; ci < v.cats.length; ci++) for (let si = 0; si < v.seriesCount; si++) {
            const cell = v.at(ci, si);
            const px = valueOf(cell, mx.id);
            const py = valueOf(cell, my.id);
            if (px == null || py == null) continue;
            points.push({ci, si, px, py, size: ms ? valueOf(cell, ms.id) : null,
                label: v.sers ? `${v.cats[ci].label} · ${v.sers[si].label}` : v.cats[ci].label, short: v.cats[ci].label});
        }
        const sx = niceScale(Math.max(0, ...points.map(p => p.px)), mx.unit);
        const sy = niceScale(Math.max(0, ...points.map(p => p.py)), my.unit);
        const maxSize = Math.max(0, ...points.map(p => p.size ?? 0));
        const X = value => margin.l + (value / sx.max) * plotWidth;
        const Y = value => margin.t + plotHeight - (value / sy.max) * plotHeight;
        const radius = p => ms && p.size != null && maxSize > 0 ? 6 + 16 * Math.sqrt(p.size / maxSize) : 7;

        const chart = svg('svg', {viewBox: `0 0 ${width} ${height}`, width, height, class: 'ex-svg', role: 'group',
            'aria-label': `${fullName(my)} / ${fullName(mx)}`});
        for (const tick of sx.ticks) {
            chart.append(svg('line', {x1: X(tick), x2: X(tick), y1: margin.t, y2: margin.t + plotHeight, class: 'ex-grid'}),
                svgText(formatTick(tick, mx.unit, sx.max >= 10000), {x: X(tick), y: margin.t + plotHeight + 16, class: 'ex-tick', 'text-anchor': 'middle'}));
        }
        for (const tick of sy.ticks) {
            chart.append(svg('line', {x1: margin.l, x2: margin.l + plotWidth, y1: Y(tick), y2: Y(tick), class: 'ex-grid'}),
                svgText(formatTick(tick, my.unit, sy.max >= 10000), {x: margin.l - 8, y: Y(tick) + 4, class: 'ex-tick', 'text-anchor': 'end'}));
        }
        chart.append(svgText(fullName(mx), {x: margin.l + plotWidth / 2, y: height - 8, class: 'ex-axis-title', 'text-anchor': 'middle'}),
            svgText(fullName(my), {x: 14, y: margin.t + plotHeight / 2, class: 'ex-axis-title', 'text-anchor': 'middle',
                transform: `rotate(-90 14 ${margin.t + plotHeight / 2})`}));

        // Los puntos se rotulan con su categoría (la serie la dice el color); un rótulo que taparía a otro ya puesto
        // se omite y queda en el tooltip. Se rotula primero el punto más alto de cada zona
        const boxes = [];
        const free = box => boxes.every(o => box.x2 < o.x1 || box.x1 > o.x2 || box.y2 < o.y1 || box.y1 > o.y2);
        for (const p of points) {
            chart.append(svg('circle', {cx: X(p.px), cy: Y(p.py), r: radius(p), class: 'ex-dot', style: `fill:${color(v.colorOf(p.ci, p.si))}`}));
        }
        for (const p of [...points].sort((a, b) => b.py - a.py)) {
            const text = fit(p.short, 120);
            const w = textWidth(text);
            const right = X(p.px) + radius(p) + 6 + w < width - 4;
            const x1 = right ? X(p.px) + radius(p) + 6 : X(p.px) - radius(p) - 6 - w;
            const box = {x1, x2: x1 + w, y1: Y(p.py) - 7, y2: Y(p.py) + 7};
            if (!free(box)) continue;
            boxes.push(box);
            chart.append(svgText(text, {x: right ? x1 : x1 + w, y: Y(p.py) + 4, class: 'ex-label', 'text-anchor': right ? 'start' : 'end'}));
        }

        // Capa de «el más cercano»: no hace falta acertar a un punto de 14 px
        const marker = svg('circle', {r: 0, class: 'ex-focus'});
        chart.append(marker);
        const nearest = event => {
            const box = chart.getBoundingClientRect();
            const scaleX = width / box.width;
            const mouseX = (event.clientX - box.left) * scaleX;
            const mouseY = (event.clientY - box.top) * scaleX;
            let best = null;
            let bestDistance = 48;
            for (const p of points) {
                const distance = Math.hypot(X(p.px) - mouseX, Y(p.py) - mouseY);
                if (distance < bestDistance) { best = p; bestDistance = distance; }
            }
            return best;
        };
        const show = (p, event) => {
            marker.setAttribute('cx', X(p.px));
            marker.setAttribute('cy', Y(p.py));
            marker.setAttribute('r', radius(p) + 4);
            const rows = [{name: fullName(mx), value: format(p.px, mx.unit)}, {name: fullName(my), value: format(p.py, my.unit)}];
            if (ms) rows.push({name: fullName(ms), value: format(p.size, ms.unit)});
            showTip(event.clientX, event.clientY, p.label, rows);
        };
        chart.addEventListener('pointermove', event => {
            const p = nearest(event);
            if (p) show(p, event); else { marker.setAttribute('r', 0); hideTip(); }
        });
        chart.addEventListener('pointerleave', () => { marker.setAttribute('r', 0); hideTip(); });

        stage.replaceChildren(chart);
        renderLegend(seriesLegend(v), false);
        if (points.length === 0) setNote(T.tNoData);
    }

    // ---------------------------------------------------------------- evolución
    function bucketLabel(isoDate, bucket) {
        const date = new Date(isoDate + 'T00:00:00');
        return bucket === 'MONTH' ? new Intl.DateTimeFormat(lang, {month: 'short', year: '2-digit'}).format(date)
            : new Intl.DateTimeFormat(lang, {day: 'numeric', month: 'short'}).format(date);
    }

    function drawEvolution() {
        const v = view();
        const m = measureById.get(state.measure);
        const order = sortedCategories(v);
        const width = Math.max(320, stage.clientWidth);
        const columns = Math.max(1, Math.min(order.length, Math.floor(width / 300)));
        const panelWidth = (width - (columns - 1) * 16) / columns;
        const panelHeight = 200;
        const margin = {l: 52, r: 14, t: 8, b: 26};

        // Si todos comparan los mismos días, el eje son fechas; si no, el día (o mes) n de cada uno
        const sameRange = cube.cells.every(cell => cell.range[0] === cube.cells[0].range[0] && cell.range[1] === cube.cells[0].range[1]);
        const sample = cube.cells[0];
        const lines = order.map(ci => Array.from({length: v.seriesCount}, (_, si) => evolutionOf(v.at(ci, si), m.id) || []));
        const longest = Math.max(1, ...lines.flat().map(line => line.length));
        const globalMax = Math.max(0, ...lines.flat().flat().map(value => value ?? 0));
        const tickLabel = index => sameRange && sample.buckets[index]
            ? bucketLabel(sample.buckets[index], sample.bucket)
            : (sample.bucket === 'MONTH' ? T.tMonth : T.tDay).replace('{n}', index + 1);

        const wrap = html('div', 'ex-multiples');
        wrap.style.gridTemplateColumns = `repeat(${columns}, minmax(0, 1fr))`;
        order.forEach((ci, panelIndex) => {
            const panelLines = lines[panelIndex];
            const localMax = Math.max(0, ...panelLines.flat().map(value => value ?? 0));
            const scale = niceScale(state.scale ? globalMax : localMax, m.unit);
            const plotWidth = panelWidth - margin.l - margin.r;
            const plotHeight = panelHeight - margin.t - margin.b;
            const X = i => margin.l + (longest <= 1 ? plotWidth / 2 : (i / (longest - 1)) * plotWidth);
            const Y = value => margin.t + plotHeight - (value / scale.max) * plotHeight;

            const chart = svg('svg', {viewBox: `0 0 ${panelWidth} ${panelHeight}`, width: panelWidth, height: panelHeight, class: 'ex-svg', role: 'img',
                'aria-label': `${v.cats[ci].label}: ${fullName(m)}`});
            for (const tick of scale.ticks) {
                chart.append(svg('line', {x1: margin.l, x2: margin.l + plotWidth, y1: Y(tick), y2: Y(tick), class: 'ex-grid'}),
                    svgText(formatTick(tick, m.unit, scale.max >= 10000), {x: margin.l - 6, y: Y(tick) + 4, class: 'ex-tick', 'text-anchor': 'end'}));
            }
            for (const index of new Set([0, Math.floor((longest - 1) / 2), longest - 1])) {
                chart.append(svgText(tickLabel(index), {x: X(index), y: panelHeight - 6, class: 'ex-tick',
                    'text-anchor': index === 0 && longest > 1 ? 'start' : index === longest - 1 && longest > 1 ? 'end' : 'middle'}));
            }
            panelLines.forEach((values, si) => {
                if (values.length === 0) return;
                const fill = color(v.colorOf(ci, si));
                const d = values.map((value, i) => `${i === 0 ? 'M' : 'L'}${X(i)},${Y(value ?? 0)}`).join(' ');
                chart.append(svg('path', {d, class: 'ex-line', style: `stroke:${fill}`}));
                const last = values.length - 1;
                chart.append(svg('circle', {cx: X(last), cy: Y(values[last] ?? 0), r: 4, class: 'ex-dot', style: `fill:${fill}`}));
            });

            // El cursor encuentra la X: una línea fina que se ajusta al tramo más cercano
            const cursor = svg('line', {y1: margin.t, y2: margin.t + plotHeight, class: 'ex-cursor', visibility: 'hidden'});
            chart.append(cursor);
            const move = event => {
                const box = chart.getBoundingClientRect();
                const px = (event.clientX - box.left) * (panelWidth / box.width);
                const index = clamp(Math.round(((px - margin.l) / plotWidth) * (longest - 1)), 0, longest - 1);
                cursor.setAttribute('x1', X(index));
                cursor.setAttribute('x2', X(index));
                cursor.setAttribute('visibility', 'visible');
                showTip(event.clientX, event.clientY, tickLabel(index), panelLines.map((values, si) => ({
                    color: color(v.colorOf(ci, si)),
                    name: v.sers ? v.sers[si].label : fullName(m),
                    value: values.length > index ? format(values[index], m.unit) : '—',
                })));
            };
            chart.addEventListener('pointermove', move);
            chart.addEventListener('pointerleave', () => { cursor.setAttribute('visibility', 'hidden'); hideTip(); });

            const panel = html('figure', 'ex-panel');
            panel.append(html('figcaption', 'ex-panel__title', v.cats[ci].label), chart);
            wrap.append(panel);
        });
        stage.replaceChildren(wrap);
        renderLegend(seriesLegend(v), true);
    }

    // ---------------------------------------------------------------- tabla (y CSV)
    function tableRows() {
        const rows = [];
        rowItems.forEach((row, r) => (colItems || [null]).forEach((col, c) => {
            rows.push({label: col ? `${row.label} · ${col.label}` : row.label, row: row.label, col: col ? col.label : null, cell: grid[r][c]});
        }));
        return rows;
    }

    function drawTable() {
        const rows = tableRows();
        if (state.tableSort) {
            const {id, direction} = state.tableSort;
            rows.sort((a, b) => direction * ((valueOf(a.cell, id) ?? -Infinity) - (valueOf(b.cell, id) ?? -Infinity)));
        }
        const table = html('table', 'compare-table explorer-table');
        const head = html('tr');
        head.append(html('td'));
        for (const m of measures) {
            const th = html('th');
            th.scope = 'col';
            th.className = m.id === state.measure ? 'is-selected' : '';
            const button = html('button', 'explorer-table__sort', m.label);
            button.type = 'button';
            button.title = fullName(m);
            const sorted = state.tableSort?.id === m.id;
            th.setAttribute('aria-sort', sorted ? (state.tableSort.direction > 0 ? 'ascending' : 'descending') : 'none');
            if (m.group !== m.label) button.append(html('span', 'explorer-table__group', m.group));
            button.addEventListener('click', () => {
                state.tableSort = {id: m.id, direction: sorted && state.tableSort.direction < 0 ? 1 : -1};
                draw();
            });
            th.append(button);
            head.append(th);
        }
        const body = html('tbody');
        rows.forEach(rowData => {
            const tr = html('tr');
            const th = html('th', null, rowData.label);
            th.scope = 'row';
            tr.append(th);
            for (const m of measures) {
                const td = html('td', m.id === state.measure ? 'is-selected' : '', format(valueOf(rowData.cell, m.id), m.unit));
                tr.append(td);
            }
            body.append(tr);
        });
        const thead = html('thead');
        thead.append(head);
        table.append(thead, body);
        const scroll = html('div', 'compare-table__scroll');
        scroll.append(table);
        stage.replaceChildren(scroll);
        legendEl.replaceChildren();
    }

    function downloadCsv() {
        const quote = value => `"${String(value).replace(/"/g, '""')}"`;
        const header = [cube.rows.label, ...(cube.cols ? [cube.cols.label] : []), ...measures.map(fullName)];
        const lines = [header.map(quote).join(',')];
        rowItems.forEach((row, r) => (colItems || [null]).forEach((col, c) => {
            const cells = [quote(row.label), ...(col ? [quote(col.label)] : []),
                ...measures.map(m => valueOf(grid[r][c], m.id) ?? '')];
            lines.push(cells.join(','));
        }));
        const blob = new Blob(['﻿' + lines.join('\n')], {type: 'text/csv;charset=utf-8'});
        const link = document.createElement('a');
        link.href = URL.createObjectURL(blob);
        link.download = 'dashboard.csv';
        link.click();
        URL.revokeObjectURL(link.href);
    }

    // ---------------------------------------------------------------- controles
    function setNote(text) {
        note.hidden = !text;
        note.textContent = text || '';
    }

    function fillMeasureSelect(select, withNone) {
        select.replaceChildren();
        if (withNone) select.append(new Option(T.tSizeNone, ''));
        const groups = new Map();
        for (const m of measures) {
            if (!groups.has(m.group)) {
                const group = document.createElement('optgroup');
                group.label = m.group;
                groups.set(m.group, group);
                select.append(group);
            }
            groups.get(m.group).append(new Option(m.label, m.id));
        }
    }

    function availability() {
        const m = measureById.get(state.measure);
        return {
            STACKED: m.stackable ? null : T.tNotStackable,
            HEATMAP: colItems ? null : T.tNeedsColumns,
            EVOLUTION: hasEvolution(m.id) ? null : T.tNoEvolution,
        };
    }

    function syncControls() {
        const reasons = availability();
        for (const button of root.querySelectorAll('[data-ex-chart]')) {
            const reason = reasons[button.dataset.exChart];
            button.disabled = Boolean(reason);
            button.title = reason || '';
            const active = button.dataset.exChart === state.chart;
            button.classList.toggle('tab-active', active);
            button.setAttribute('aria-pressed', String(active));
        }
        control('measure').value = state.measure;
        control('sort').value = state.sort;
        control('y').value = state.y;
        control('size').value = state.size;
        control('scale').checked = state.scale;
        const visible = {
            sort: ['BARS', 'STACKED', 'HEATMAP', 'EVOLUTION'].includes(state.chart),
            y: state.chart === 'SCATTER',
            size: state.chart === 'SCATTER',
            scale: state.chart === 'EVOLUTION',
            swap: Boolean(colItems) && ['BARS', 'STACKED', 'HEATMAP', 'EVOLUTION'].includes(state.chart),
        };
        for (const [name, show] of Object.entries(visible)) {
            for (const element of root.querySelectorAll(`[data-ex-opt="${name}"]`)) element.hidden = !show;
        }
    }

    // La URL y el formulario recuerdan la vista: compartir el enlace o cambiar de filas no la pierde
    const PERSISTED = ['measure', 'chart', 'sort', 'y', 'size', 'swap', 'scale'];
    function persist() {
        const wanted = {
            measure: state.measure, chart: state.chart, sort: state.sort, y: state.y, size: state.size,
            swap: state.swap ? '1' : '', scale: state.scale ? '' : 'separate',
        };
        const url = new URL(location.href);
        for (const name of PERSISTED) {
            if (wanted[name]) url.searchParams.set(name, wanted[name]); else url.searchParams.delete(name);
            if (!form) continue;
            let input = form.querySelector(`input[type="hidden"][data-ex-state="${name}"]`);
            if (!input) {
                input = document.createElement('input');
                input.type = 'hidden';
                input.name = name;
                input.dataset.exState = name;
                form.append(input);
            }
            input.value = wanted[name];
            input.disabled = !wanted[name];
        }
        try { history.replaceState(null, '', url); } catch (e) { /* una vista sin historial sigue funcionando */ }
    }

    function draw() {
        hideTip();
        const reasons = availability();
        if (reasons[state.chart]) state.chart = 'BARS';
        setNote(null);
        syncControls();
        persist();
        stage.classList.toggle('explorer__stage--table', state.chart === 'TABLE');
        switch (state.chart) {
            case 'STACKED': drawBars(true); break;
            case 'HEATMAP': drawHeatmap(); break;
            case 'SCATTER': drawScatter(); break;
            case 'EVOLUTION': drawEvolution(); break;
            case 'TABLE': drawTable(); break;
            default: drawBars(false);
        }
    }

    fillMeasureSelect(control('measure'), false);
    fillMeasureSelect(control('y'), false);
    fillMeasureSelect(control('size'), true);

    control('measure').addEventListener('change', event => { state.measure = event.target.value; draw(); });
    control('sort').addEventListener('change', event => { state.sort = event.target.value; draw(); });
    control('y').addEventListener('change', event => { state.y = event.target.value; draw(); });
    control('size').addEventListener('change', event => { state.size = event.target.value; draw(); });
    control('scale').addEventListener('change', event => { state.scale = event.target.checked; draw(); });
    for (const button of root.querySelectorAll('[data-ex-chart]')) {
        button.addEventListener('click', () => { state.chart = button.dataset.exChart; draw(); });
    }
    root.querySelector('[data-ex-swap]').addEventListener('click', () => { state.swap = !state.swap; draw(); });
    root.querySelector('[data-ex-csv]').addEventListener('click', downloadCsv);

    // Redibuja si cambia el ancho (no el alto: dibujar cambia el alto y se entraría en bucle)
    let lastWidth = stage.clientWidth;
    new ResizeObserver(() => {
        if (Math.abs(stage.clientWidth - lastWidth) < 2) return;
        lastWidth = stage.clientWidth;
        requestAnimationFrame(draw);
    }).observe(stage);

    draw();
})();
