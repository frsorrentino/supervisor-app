// Odometer: a number whose digit columns each roll on their own spring, so a carry ripples
// left column by column (each higher column waits a beat). Digits sit on a shallow drum and get
// vertical motion blur + a stretch from their own speed. Leading columns grow in and fold away
// on a width spring. Every counter style shares it; P holds the live values from Controls.
window.Odometer = (() => {
  const { S, tune, step, clamp, after, cancel, spring } = Motion;
  const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;
  const WIDTH = spring('--count-width', '380 22');
  const mod = (n, m) => ((n % m) + m) % m;
  const NS = 'http://www.w3.org/2000/svg';
  let uid = 0, defs = null;
  const live = new Set();

  function filterDefs() {
    if (defs) return defs;
    const svg = document.createElementNS(NS, 'svg');
    svg.setAttribute('aria-hidden', 'true');
    svg.style.cssText = 'position:absolute;width:0;height:0';
    defs = document.createElementNS(NS, 'defs');
    svg.appendChild(defs); document.body.appendChild(svg);
    return defs;
  }

  function create(root, { digits, max, P, group = false, prefix = '' }) {
    root.classList.add('odo');
    const span = (cls, text) => { const s = document.createElement('span'); s.className = cls; s.textContent = text; root.appendChild(s); return s; };
    if (prefix) span('pre', prefix);
    const probe = span('probe', '0'), sepProbe = group ? span('probe', ',') : null;
    const cols = [], filters = [];
    let H = 0, DW = 0, SW = 0, R = 1;

    for (let c = digits - 1; c >= 0; c--) {
      const el = span('col', '');
      const nodes = Array.from({ length: 4 }, () => { const d = document.createElement('span'); d.className = 'dg'; el.appendChild(d); return d; });
      // vertical-only motion blur: one SVG filter per column, its strength follows the speed
      const f = document.createElementNS(NS, 'filter'), id = 'cb' + uid++;
      f.id = id; f.setAttribute('x', '-20%'); f.setAttribute('y', '-60%'); f.setAttribute('width', '140%'); f.setAttribute('height', '220%');
      const g = document.createElementNS(NS, 'feGaussianBlur'); g.setAttribute('stdDeviation', '0 0');
      f.appendChild(g); filterDefs().appendChild(f); filters.push(f);
      const s = S(0), w = S(c === 0 ? 1 : 0);
      tune(s, ...P.roll()); tune(w, ...WIDTH);
      const col = { c, el, nodes, g, id, p: 10 ** c, s, w, timer: null, blur: 0 };
      if (group && c > 0 && c % 3 === 0) col.sep = span('sep', ',');
      cols[c] = col;
    }

    function measure() {
      const r = probe.getBoundingClientRect();
      H = r.height; DW = r.width; R = H * .9;
      if (sepProbe) SW = sepProbe.getBoundingClientRect().width;
    }

    function target(col, t, instant) {
      const s = col.s;
      if (instant) { s.x = s.t = t; s.v = 0; }
      else {
        // a big jump spins two turns at most: shift by whole turns, the digit on show stays the same
        const d = t - s.x;
        if (Math.abs(d) > 25 && (col.c === 0 || s.x >= 1)) s.x += Math.trunc((d - Math.sign(d) * 15) / 10) * 10;
        s.t = t;
      }
      col.w.t = col.c === 0 || t > 0 ? 1 : 0;
      if (instant) { col.w.x = col.w.t; col.w.v = 0; }
    }

    let value = 0;
    function set(v, instant = false) {
      value = v;
      cols.forEach(col => {
        const apply = () => { col.timer = null; target(col, Math.floor(value / col.p), instant); };
        if (instant) { if (col.timer) cancel(col.timer); apply(); }
        else if (col.c === 0 || !P.stagger) apply();
        else if (!col.timer) col.timer = after(col.c * P.stagger / 1000, apply);   // the carry ripples left
      });
    }

    function frame(dt) { cols.forEach(col => { step(col.s, dt); step(col.w, dt); }); }

    function render() {
      cols.forEach(col => {
        const s = col.s, x = s.x, base = Math.floor(x);
        col.nodes.forEach((n, k) => {
          const i = base - 1 + k;
          const blank = i < 0 || i * col.p > max || (col.c > 0 && i === 0);   // no leading zeros, nothing past the ends
          const txt = blank ? '' : String(mod(i, 10));
          if (n.textContent !== txt) n.textContent = txt;
          const a = clamp((i - x) * H / R, -1.5, 1.5), cs = Math.cos(a);
          n.style.transform = `translate3d(-50%,${(R * Math.sin(a)).toFixed(2)}px,0) scaleY(${cs.toFixed(3)})`;
          n.style.opacity = (cs * cs * cs).toFixed(3);
        });
        const w = Math.max(0, col.w.x), wc = Math.min(w, 1), op = clamp(w * 1.5 - .2, 0, 1);
        col.el.style.width = (w * DW).toFixed(2) + 'px';
        col.el.style.opacity = op;
        if (col.sep) { col.sep.style.width = (w * SW).toFixed(2) + 'px'; col.sep.style.opacity = op; }
        const px = Math.abs(s.v) * H;   // speed in px/s
        const b = reduce ? 0 : Math.round(Math.min(px * .0032 * P.blur, H * .16) * 4) / 4;
        if (b !== col.blur) {
          col.blur = b;
          if (b < .25) col.el.style.filter = 'none';
          else { col.g.setAttribute('stdDeviation', `0 ${b}`); col.el.style.filter = `url(#${col.id})`; }
        }
        col.el.style.transform = `scale(${(.45 + .55 * wc).toFixed(3)},${(1 + Math.min(px * .00005 * P.blur, .16)).toFixed(3)})`;
      });
    }

    const o = {
      set, frame, render, measure, cols,
      retune: () => cols.forEach(col => tune(col.s, ...P.roll())),
      destroy: () => { cols.forEach(col => col.timer && cancel(col.timer)); filters.forEach(f => f.remove()); live.delete(o); },
    };
    measure();
    live.add(o);
    return o;
  }

  document.fonts && document.fonts.ready.then(() => live.forEach(o => o.measure()));
  return { create, retuneAll: () => live.forEach(o => o.retune()) };
})();

// Odometer (Text set)
// A figure that keeps climbing: each digit column rolls on its own spring, a carry ripples left
// one column at a time, big jumps spin at most two turns. Climbs by itself; click or Enter to
// add a jump now.
(() => {
  const { after, cancel, spring } = Motion;
  const el = document.getElementById('num');
  const ROLL = spring('--spring-settle', '280 22');
  const P = { roll: () => ROLL, stagger: 70, blur: 1 };
  const odo = Odometer.create(el, { digits: 6, max: 999999, P, group: true, prefix: '$' });
  // a steady climb with the odd big day, then it starts over
  const STEPS = [128, 342, 96, 1480, 215, 60, 2930, 410, 175, 4120];
  const START = 48210, MAX = 99000;
  let value = START, k = 0, timer = null, clock = 0, userUntil = 0;
  const fmt = v => '$' + v.toLocaleString('en-US');

  function go(v) { value = v; odo.set(v); el.setAttribute('aria-label', fmt(v)); }
  function climb() {
    const v = value + STEPS[k++ % STEPS.length];
    go(v > MAX ? START : v);
  }
  function schedule() { if (timer) cancel(timer); timer = after(1.9, tick); }
  function tick() { if (clock >= userUntil) climb(); schedule(); }

  const poke = () => { userUntil = clock + 4; climb(); };
  el.addEventListener('click', poke);
  el.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); poke(); } });

  odo.set(START, true);
  schedule();
  Motion.register({
    frame(dt) { clock += dt; odo.frame(dt); },
    render() { odo.render(); },
  });
})();
