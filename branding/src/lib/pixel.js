/*
 * Lost Expedition: a tiny pixel-art engine shared by every branding page.
 *
 * Art is drawn on small canvases (1 canvas pixel = 1 art pixel) and scaled up
 * with nearest-neighbour sampling, so every output image stays crisp.
 * Everything is deterministic: random scenery uses a seeded generator.
 */
(function (global) {
  'use strict';

  // ---------------------------------------------------------------- palette
  const C = {
    ink: '#0d0b14',        // outlines

    // Night sky, from the top down to the glow at the horizon.
    n0: '#0a0e20',
    n1: '#0e1429',
    n2: '#131a33',
    n3: '#1a2344',
    n4: '#24305a',
    n5: '#2f3f73',
    n6: '#3f568c',
    n7: '#5a7aab',
    moon: '#e8edf5',
    star: '#c9d6f0',

    // Forest, far to near.
    f0: '#1e2a52',
    f1: '#151d3c',
    f2: '#0e1329',
    f3: '#0a0d1d',

    // The ground, as in the mod's dirt textures.
    e0: '#1a100c',
    e1: '#2a1a12',
    e2: '#3c271a',
    e3: '#553824',
    e4: '#6b4730',
    e5: '#7d573c',
    e6: '#a07652',
    grass: '#3f6b4a',
    grassLight: '#6f9a5c',
    grassDark: '#29483a',

    white: '#ffffff',
    paper: '#efe0bd',
    paperLight: '#fff8e4',
    paperDim: '#d3bd8f',
    paperDark: '#9c8258',
    paperDeep: '#6a5538',

    red: '#c8402f',
    redLight: '#f2795a',
    redDark: '#8c2426',
    redDeep: '#571520',

    teal: '#37c9bd',
    tealLight: '#9cf0e2',
    tealDark: '#1f8289',

    gold: '#ffc64a',
    goldLight: '#fff0b0',
    goldDark: '#d9952e',
    goldDeep: '#8a531f',

    flame: '#ff8a2b',
    flameHot: '#ffcb4d',
    flameCore: '#fff4c8',
    ember: '#d8462a',

    s3: '#343a4c',
    s4: '#474e63',
    s5: '#646c83',
    s6: '#8a92a8',
    e3b: '#38261a',

    wood: '#8f5b34',
    woodLight: '#bd8450',
    woodDark: '#5e371f',
    woodDeep: '#3a2115',
  };

  // ----------------------------------------------------------------- random
  function rng(seed) {
    let a = seed >>> 0;
    return function () {
      a = (a + 0x6d2b79f5) >>> 0;
      let t = a;
      t = Math.imul(t ^ (t >>> 15), t | 1);
      t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  // ---------------------------------------------------------------- canvas
  function canvas(w, h) {
    const c = document.createElement('canvas');
    c.width = w;
    c.height = h;
    const ctx = c.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    return c;
  }

  function px(ctx, x, y, color) {
    if (!color) return;
    ctx.fillStyle = color;
    ctx.fillRect(x, y, 1, 1);
  }

  function rect(ctx, x, y, w, h, color) {
    ctx.fillStyle = color;
    ctx.fillRect(x, y, w, h);
  }

  /** Nearest-neighbour upscale of an art canvas into a new canvas. */
  function scaled(src, s) {
    const c = canvas(src.width * s, src.height * s);
    const ctx = c.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    ctx.drawImage(src, 0, 0, c.width, c.height);
    return c;
  }

  /** Shades a hex colour by factor `f` (below 1 darkens, above 1 lightens). */
  function shade(hex, f) {
    return '#' + [0, 2, 4].map((i) => Math.max(0, Math.min(255,
      Math.round(parseInt(hex.slice(1 + i, 3 + i), 16) * f))).toString(16).padStart(2, '0')).join('');
  }

  /** Mixes two hex colours: 0 gives `a`, 1 gives `b`. */
  function mix(a, b, t) {
    return '#' + [1, 3, 5].map((i) => Math.round(parseInt(a.slice(i, i + 2), 16) * (1 - t) + parseInt(b.slice(i, i + 2), 16) * t)
      .toString(16).padStart(2, '0')).join('');
  }

  // ------------------------------------------------------------- dithering
  const BAYER4 = [
    [0, 8, 2, 10],
    [12, 4, 14, 6],
    [3, 11, 1, 9],
    [15, 7, 13, 5],
  ];

  /** Picks between two colours using an ordered dither (t in 0..1). */
  function dither(x, y, t, a, b) {
    return (BAYER4[y & 3][x & 3] + 0.5) / 16 < t ? b : a;
  }

  /** Vertical gradient through `stops` (array of colours) with ordered dithering. */
  function vGradient(ctx, x0, y0, w, h, stops) {
    const n = stops.length - 1;
    for (let y = 0; y < h; y++) {
      const f = (y / Math.max(1, h - 1)) * n;
      const i = Math.min(n - 1, Math.floor(f));
      const t = f - i;
      for (let x = 0; x < w; x++) {
        px(ctx, x0 + x, y0 + y, dither(x0 + x, y0 + y, t, stops[i], stops[i + 1]));
      }
    }
  }

  /** Soft circular glow made of dithered rings, drawn only where `mask` allows. */
  function glow(ctx, cx, cy, radius, colors, mask, squash = 1) {
    const n = colors.length;
    for (let y = Math.floor(cy - radius); y <= cy + radius; y++) {
      for (let x = Math.floor(cx - radius); x <= cx + radius; x++) {
        if (mask && !mask(x, y)) continue;
        const d = Math.hypot(x + 0.5 - cx, (y + 0.5 - cy) / squash) / radius;
        if (d >= 1) continue;
        const f = (1 - d) * n; // 0 at the rim, n at the centre
        const i = Math.floor(f);
        const t = f - i;
        if (i === 0) {
          if ((BAYER4[y & 3][x & 3] + 0.5) / 16 < t) px(ctx, x, y, colors[0]);
        } else {
          px(ctx, x, y, dither(x, y, t, colors[i - 1], colors[Math.min(i, n - 1)]));
        }
      }
    }
  }

  // ---------------------------------------------------------------- sprites
  /**
   * A sprite from an ASCII map. `.` and space are transparent; every other
   * character is looked up in `pal`.
   */
  function sprite(rows, pal) {
    const w = rows[0].length;
    rows.forEach((r, i) => {
      if (r.length !== w) throw new Error(`sprite row ${i} is ${r.length} wide, expected ${w}`);
      [...r].forEach((ch) => {
        if (ch !== '.' && ch !== ' ' && !(ch in pal)) throw new Error(`no colour for '${ch}'`);
      });
    });
    const data = rows.map((r) => [...r].map((ch) => (ch === '.' || ch === ' ' ? null : pal[ch])));
    return { w, h: rows.length, data };
  }

  /**
   * A shaded sprite from an inside-test: pixels touching the outside on the top
   * or left get the light shade, on the bottom or right the dark shade, and a
   * one-pixel outline is added around the shape (so the sprite grows by 2).
   */
  function bevel(w, h, inside, col) {
    const ins = (x, y) => x >= 0 && y >= 0 && x < w && y < h && inside(x, y);
    const data = [];
    for (let y = -1; y <= h; y++) {
      const row = [];
      for (let x = -1; x <= w; x++) {
        let c = null;
        if (ins(x, y)) {
          if (!ins(x, y - 1) || !ins(x - 1, y)) c = col.light || col.fill;
          else if (!ins(x, y + 1) || !ins(x + 1, y)) c = col.dark || col.fill;
          else c = col.fill;
          if (col.paint) c = col.paint(x, y, c) || c;
        } else if (col.outline && (ins(x - 1, y) || ins(x + 1, y) || ins(x, y - 1) || ins(x, y + 1))) {
          c = col.outline;
        }
        row.push(c);
      }
      data.push(row);
    }
    return { w: w + 2, h: h + 2, data };
  }

  /** Shaded sprite from a mask drawn with `#` (inside) and `.` (outside). */
  function mask(rows, col) {
    const w = rows[0].length;
    return bevel(w, rows.length, (x, y) => rows[y][x] === '#', col);
  }

  function draw(ctx, spr, x, y, opts = {}) {
    for (let j = 0; j < spr.h; j++) {
      for (let i = 0; i < spr.w; i++) {
        const c = spr.data[j][opts.flip ? spr.w - 1 - i : i];
        if (c) px(ctx, x + i, y + j, opts.tint || c);
      }
    }
  }

  /** Stacks sprites into one: each part is [sprite, x, y]; later parts sit on top. */
  function compose(w, h, parts) {
    const data = Array.from({ length: h }, () => Array(w).fill(null));
    parts.forEach(([spr, ox, oy]) => spr.data.forEach((row, j) => row.forEach((c, i) => {
      const X = ox + i, Y = oy + j;
      if (c && X >= 0 && Y >= 0 && X < w && Y < h) data[Y][X] = c;
    })));
    return { w, h, data };
  }

  /** Adds a one-pixel outline around every opaque pixel (the sprite grows by 2). */
  function outline(spr, color = C.ink) {
    const at = (x, y) => (x >= 0 && y >= 0 && x < spr.w && y < spr.h ? spr.data[y][x] : null);
    const data = [];
    for (let y = -1; y <= spr.h; y++) {
      const row = [];
      for (let x = -1; x <= spr.w; x++) {
        const c = at(x, y);
        row.push(c || (at(x - 1, y) || at(x + 1, y) || at(x, y - 1) || at(x, y + 1) ? color : null));
      }
      data.push(row);
    }
    return { w: spr.w + 2, h: spr.h + 2, data };
  }

  /** Draws a sprite onto its own canvas, scaled by `s`. */
  function spriteCanvas(spr, s) {
    const c = canvas(spr.w, spr.h);
    draw(c.getContext('2d'), spr, 0, 0);
    return scaled(c, s);
  }

  // ------------------------------------------------------------- textures
  /** The mod's own textures, relative to the pages in branding/src. */
  const TEX = '../../26.x/common/src/main/resources/assets/lost_expedition/textures/';

  /**
   * Loads one of the mod's textures (e.g. 'item/filed_key') as a sprite.
   * Needs Chromium started with --allow-file-access-from-files (render.js does).
   */
  function texture(name) {
    return new Promise((resolve, reject) => {
      const img = new Image();
      img.onload = () => {
        const c = canvas(img.width, img.height);
        const ctx = c.getContext('2d');
        ctx.drawImage(img, 0, 0);
        const d = ctx.getImageData(0, 0, img.width, img.height).data;
        const data = [];
        for (let y = 0; y < img.height; y++) {
          const row = [];
          for (let x = 0; x < img.width; x++) {
            const i = (y * img.width + x) * 4;
            row.push(d[i + 3] < 128 ? null : '#' + [d[i], d[i + 1], d[i + 2]].map((v) => v.toString(16).padStart(2, '0')).join(''));
          }
          data.push(row);
        }
        resolve({ w: img.width, h: img.height, data });
      };
      img.onerror = () => reject(new Error('missing texture ' + name));
      img.src = TEX + name + '.png';
    });
  }

  /** Loads several textures at once: resolves to { name: sprite }. */
  function textures(names) {
    return Promise.all(names.map(texture)).then((list) => Object.fromEntries(names.map((n, i) => [n, list[i]])));
  }

  // -------------------------------------------------------- sprite library
  const S = {};

  /**
   * A sprite from an ASCII map of materials: each character names a material
   * ({ fill, light, dark }). Pixels on the top or left edge of the shape get the
   * light shade, on the bottom or right edge the dark shade, and the shape gets
   * a one-pixel outline (so the sprite grows by 2). `flat` lists characters that
   * keep their fill colour wherever they are (for hand-placed details).
   */
  function shaded(rows, mats, opts = {}) {
    const h = rows.length, w = rows[0].length;
    rows.forEach((r, i) => { if (r.length !== w) throw new Error(`row ${i} is ${r.length} wide, expected ${w}`); });
    const at = (x, y) => (x >= 0 && y >= 0 && x < w && y < h && rows[y][x] !== '.' ? rows[y][x] : null);
    const flat = opts.flat || '';
    const data = [];
    for (let y = -1; y <= h; y++) {
      const row = [];
      for (let x = -1; x <= w; x++) {
        const ch = at(x, y);
        let c = null;
        if (ch) {
          const m = mats[ch];
          if (!m) throw new Error(`no material for '${ch}'`);
          if (flat.includes(ch)) c = m.fill;
          else if (!at(x, y - 1) || !at(x - 1, y)) c = m.light || m.fill;
          else if (!at(x, y + 1) || !at(x + 1, y)) c = m.dark || m.fill;
          else c = m.fill;
        } else if (at(x - 1, y) || at(x + 1, y) || at(x, y - 1) || at(x, y + 1)) {
          c = opts.outline === undefined ? C.ink : opts.outline;
        }
        row.push(c);
      }
      data.push(row);
    }
    return { w: w + 2, h: h + 2, data };
  }
  S.star = () => mask([
    '....#....',
    '....#....',
    '...###...',
    '..#####..',
    '#########',
    '..#####..',
    '...###...',
    '....#....',
    '....#....',
  ], { fill: C.gold, light: C.goldLight, dark: C.goldDark, outline: C.ink });

  /** The flames of the campfire, licking up in four steps. */
  const FLAMES = [[
    '.......a.........',
    '......aba........',
    '.....abba..a.....',
    '.....abcba.ab....',
    '....abccba.aba...',
    '...abcdccbaabba..',
    '...abcddcccbcba..',
    '..abccdddcccba...',
    '..abcdddddccba...',
    '...abcddddcba....',
  ], [
    '.................',
    '.......aa........',
    '......aba..a.....',
    '.....abbba.a.....',
    '....abcccbaba....',
    '...abccdcbabba...',
    '...abcddccbbcba..',
    '..abccdddcccba...',
    '..abcdddddccba...',
    '...abcddddcba....',
  ], [
    '........a........',
    '.......ba........',
    '......abba.......',
    '..a..abccb.......',
    '..ba.abccba.a....',
    '..abbbcdccbaba...',
    '...abcddcccbba...',
    '..abccddddccba...',
    '..abccddddccba...',
    '...abcddddcba....',
  ], [
    '......a..........',
    '.....ab..........',
    '.....abba........',
    '....abcbaa.a.....',
    '....abccba.ba....',
    '...abccccbabba...',
    '...abcddccbcbba..',
    '..abccdddcccba...',
    '..abcdddddcba....',
    '...abcddddcba....',
  ]];

  /** A campfire: two crossed logs in a ring of stones, with a crackling fire. */
  S.campfire = () => sprite([
    ...FLAMES[Math.floor(clock.at / 3) % 4],
    '..LlabcccbaLLl...',
    '.oLLlLabbaLLl.o..',
    'oSoWWwLlLLlwWWoSo',
    'oSsoWWWwwWWWWosSo',
    '.ooooooooooooooo.',
  ], {
    a: C.flame, b: C.flameHot, c: C.flameCore, d: C.white,
    L: C.wood, l: C.woodLight, W: C.woodDark, w: C.woodDeep,
    S: C.s5, s: C.s4, o: C.ink,
  });
  S.arrow = () => mask([
    '..#####..',
    '..#####..',
    '..#####..',
    '..#####..',
    '#########',
    '.#######.',
    '..#####..',
    '...###...',
    '....#....',
  ], { fill: C.red, light: C.redLight, dark: C.redDark, outline: C.ink });

  S.tray = () => mask([
    '#.........#',
    '#.........#',
    '###########',
  ], { fill: C.paper, light: C.paperLight, dark: C.paperDark, outline: C.ink });

  /** A small right-pointing arrow for diagrams. */
  S.next = () => mask([
    '....#...',
    '....##..',
    '#######.',
    '########',
    '#######.',
    '....##..',
    '....#...',
  ], { fill: C.paper, light: C.paperLight, dark: C.paperDark, outline: C.ink });

  S.plus = () => mask([
    '..##..',
    '..##..',
    '######',
    '######',
    '..##..',
    '..##..',
  ], { fill: C.paper, light: C.paperLight, dark: C.paperDark, outline: C.ink });

  S.question = () => mask([
    '.#####.',
    '###.###',
    '##...##',
    '....###',
    '...###.',
    '..###..',
    '..##...',
    '.......',
    '..##...',
    '..##...',
  ], { fill: C.paper, light: C.paperLight, dark: C.paperDark, outline: C.ink });

  S.gear = (d = 13, turned = 0) => {
    const c = d / 2;
    const inside = (x, y) => {
      const dx = x + 0.5 - c, dy = y + 0.5 - c;
      const r = Math.hypot(dx, dy);
      const a = Math.atan2(dy, dx) + Math.PI / 8 - turned;
      const tooth = ((a / (Math.PI / 4)) % 1 + 1) % 1 < 0.5;
      if (r < d * 0.16) return false;
      return r <= d * 0.36 || (r <= d * 0.5 && tooth);
    };
    return bevel(d, d, inside, { fill: C.red, light: C.redLight, dark: C.redDark, outline: C.ink });
  };

  S.puzzle = () => mask([
    '....####........',
    '...######.......',
    '...######.......',
    '....####........',
    '############....',
    '############....',
    '############....',
    '############.##.',
    '..##############',
    '..##############',
    '..##############',
    '..##############',
    '############.##.',
    '############....',
    '############....',
    '############....',
  ], { fill: C.teal, light: C.tealLight, dark: C.tealDark, outline: C.ink });

  S.bubble = (typed = 3) => {
    const inside = (x, y) => {
      const X = x + 0.5, Y = y + 0.5;
      const inRect = (X >= 1 && X <= 14 && Y >= 0 && Y <= 9) && !(
        (X < 2 && Y < 1) || (X > 13 && Y < 1) || (X < 2 && Y > 8) || (X > 13 && Y > 8));
      const tail = Y > 9 && Y <= 12 && X >= 3 && X <= 3 + (12 - Y) * 1.4 + 0.5;
      return inRect || tail;
    };
    const dots = [[4, 4], [5, 4], [4, 5], [5, 5], [7, 4], [8, 4], [7, 5], [8, 5], [10, 4], [11, 4], [10, 5], [11, 5]].slice(0, typed * 4);
    return bevel(15, 12, inside, {
      fill: C.paper, light: C.paperLight, dark: C.paperDark, outline: C.ink,
      paint: (x, y) => (dots.some(([a, b]) => a === x && b === y) ? C.e3 : null),
    });
  };

  S.hammer = () => {
    const head = mask([
      '.##########.',
      '############',
      '############',
      '.##########.',
    ], { fill: C.s6, light: '#a1958a', dark: C.s4, outline: C.ink });
    const handle = mask(['##', '##', '##', '##', '##', '##', '##', '##'],
      { fill: C.wood, light: C.woodLight, dark: C.woodDark, outline: C.ink });
    return compose(head.w, head.h + handle.h - 1, [[handle, 5, head.h - 1], [head, 0, 0]]);
  };

  /** A sheet of paper with a scribbled recipe. */
  S.scroll = () => sprite([
    '.oooooooooooo.',
    'oBbbbbbbbbbbbo',
    'obwwwwwwwwwwdo',
    'obwkkkwkkkkwdo',
    'obwwwwwwwwwwdo',
    'obwkkkkkwkkwdo',
    'obwwwwwwwwwwdo',
    'obwkkwkkkkkwdo',
    'obwwwwwwwwwwdo',
    'obwkkkkwkkwwdo',
    'obwwwwwwwwwwdo',
    'oBddddddddddDo',
    '.oooooooooooo.',
  ], { o: C.ink, B: C.paperDim, b: C.paperLight, w: C.paper, d: C.paperDark, D: C.paperDeep, k: C.paperDeep });
  // ---------------------------------------------------- this mod's sprites
  /** An archaeologist's brush, pointing down and to the left: bristles, a copper band and a wooden handle. */
  S.brush = () => sprite([
    '...............oo',
    '..............oLwo',
    '.............oLwWo',
    '............oLwWo.',
    '...........oLwWo..',
    '..........oLwWo...',
    '.........oLwWo....',
    '........ooWWo.....',
    '.......orRoo......',
    '......orRRdo......',
    '.....obRRddo......',
    '....obBbdDo.......',
    '...obBbBbqo.......',
    '..obBbBbqo........',
    '.obbBbBqo.........',
    'obBbBbqo..........',
    'obbbqqo...........',
    '.ooooo............',
  ].map((r) => r.padEnd(18, '.')), {
    o: C.ink, L: C.woodLight, w: C.wood, W: C.woodDark, r: '#f2a25e', R: '#d3743a', d: '#96482a', D: '#6d3120',
    b: C.paper, B: C.paperLight, q: C.paperDark,
  });

  /** A canvas tent with a red stripe, open at the front. `lit` puts a lantern inside. */
  S.tent = (lit = true) => {
    const W = 38, H = 24, data = Array.from({ length: H }, () => Array(W).fill(null));
    const apex = 17;
    for (let y = 1; y < H; y++) {
      const left = apex - Math.round(y * 0.62), right = apex + Math.round(y * 0.62), back = right + 7 + Math.round(y * 0.05);
      for (let x = left; x <= back; x++) {
        let c;
        if (x > right) c = x === right + 1 ? C.paperDeep : (y > 14 && y < 18 ? C.redDark : C.paperDark); // the long side, in shadow
        else {
          const fold = Math.abs(x - apex), open = Math.round((y - 6) * 0.36);
          if (y > 6 && fold <= open) c = lit ? (fold < open - 2 && y > 13 ? C.flameHot : fold < open ? C.flame : '#a8501f') : C.n1;
          else if (y > 6 && fold === open + 1) c = C.paperDeep;
          else c = y > 14 && y < 18 ? (x < apex ? C.redLight : C.red) : (x < apex ? C.paper : C.paperDim);
          if (x === left || x === left + 1) c = y > 14 && y < 18 ? C.redLight : C.paperLight;
        }
        if (x >= 0 && x < W) data[y][x] = c;
      }
    }
    data[0][apex] = C.woodLight;
    return outline({ w: W, h: H, data });
  };

  /** A lantern on a hook, swinging `lean` pixels to the side. */
  S.lantern = () => sprite([
    '...oo...',
    '..o..o..',
    '..o..o..',
    '.oooooo.',
    'oSssssso',
    'osaaaabo',
    'osabbaso',
    'oSabcaso',
    'osabcaso',
    'osaabaso',
    'oSsssssо'.replace('о', 'o'),
    '.oooooo.',
  ], { o: C.ink, S: C.s6, s: C.s4, a: C.flame, b: C.flameHot, c: C.flameCore });

  /** The red X every map leads to. `n` of its 3 strokes' worth is drawn, so it can be drawn in. */
  S.cross = (size = 9, col = C.red, rim = null) => {
    const data = Array.from({ length: size }, (_, y) => Array.from({ length: size }, (__, x) => (
      Math.abs(x - y) <= 1 || Math.abs(x + y - size + 1) <= 1 ? (x + y < size - 1 && Math.abs(x - y) <= 1 ? C.redLight : col) : null)));
    const spr = { w: size, h: size, data };
    return rim ? outline(spr, rim) : spr;
  };

  /** A compass rose with a red needle that swings by `turn` radians. */
  S.compass = (turn = 0) => {
    const d = 15, c = d / 2;
    return bevel(d, d, (x, y) => Math.hypot(x + 0.5 - c, y + 0.5 - c) <= c, {
      fill: C.goldDark, light: C.gold, dark: C.goldDeep, outline: C.ink,
      paint: (x, y) => {
        const dx = x + 0.5 - c, dy = y + 0.5 - c, r = Math.hypot(dx, dy);
        if (r > 5.6) return null;
        const along = dx * Math.sin(turn) - dy * Math.cos(turn), off = Math.abs(dx * Math.cos(turn) + dy * Math.sin(turn));
        if (r < 1) return C.ink;
        if (off < (5 - Math.abs(along)) * 0.32 + 0.35 && Math.abs(along) < 5) return along > 0 ? C.red : C.n5;
        return dx + dy < 0 ? C.paperLight : C.paper;
      },
    });
  };

  /** A data pack: an open box of papers. */
  S.pack = () => sprite([
    '....oooooo....',
    '...oBwwwwbo...',
    '...owkkwkbo...',
    'oooowwwwwboooo',
    'oLLowkwkkbolLo',
    '.oLowwwwwbolo.',
    'oWWWWWWWWWWWWo',
    'oLwwwwwwwwwwwo',
    'olwwwwrrwwwwdo',
    'olwwwwrrwwwwdo',
    'olwwwwwwwwwwdo',
    'oddddddddddddo',
    '.oooooooooooo.',
  ], { o: C.ink, B: C.paperLight, w: C.wood, b: C.paperDim, k: C.paperDeep, L: C.woodLight, l: C.wood, W: C.woodDeep, d: C.woodDark, r: C.red });

  // ------------------------------------------------------------- movement
  /** Where the loop is: frame `at` of `frames`. `show` sets it and everything that moves reads it. A PNG is frame 0. */
  const clock = { at: 0, frames: 24 };

  /** A sine wave from -1 to 1 that fits `times` whole periods into 24 frames. It is 0 on the first frame. */
  function sway(times = 1) {
    return Math.sin(2 * Math.PI * clock.at * times / 24);
  }

  /** How far (0..1) something is on its way that starts over `times` times per loop. It is `phase` on the first frame. */
  function loop(times = 1, phase = 0) {
    return ((clock.at * times / clock.frames + phase) % 1 + 1) % 1;
  }

  /** How far (0..1) something is that happens once per loop, from `start` and for `length` (both parts of the loop). */
  function during(start, length) {
    return Math.max(0, Math.min(1, (loop() - start) / length));
  }

  /** A flame that breathes: -1 low, 0 as on the PNG, 1 high. */
  function flicker() {
    return Math.round(0.9 * sway() + 0.9 * sway(3));
  }

  /** A shine that sweeps over a sprite once per loop, from the top left. `t` is how far it is. */
  function glint(spr, t = loop(), color = '#ffffff', keep = C.ink) {
    const at = Math.round(t * (spr.w + spr.h + 6)) - 3;
    return { w: spr.w, h: spr.h, data: spr.data.map((row, y) => row.map((c, x) => (
      c && c !== keep && at > 0 && x + y >= at && x + y < at + 3 ? mix(c, color, x + y === at + 1 ? 0.6 : 0.3) : c))) };
  }

  /**
   * Sparks above a fire, one per [x, y, colour] on the first frame. They rise from `base` to `top`, where they burn
   * out, and go round `times` times per loop.
   */
  function sparks(ctx, list, base, top, times, mask = () => true) {
    list.forEach(([x, y, color], i) => {
      const t = loop(times, (base - y) / (base - top)), X = x + Math.round(1.2 * (Math.sin(2 * Math.PI * loop(2) + i) - Math.sin(i)));
      const Y = base - Math.round(t * (base - top));
      if (mask(X, Y)) px(ctx, X, Y, clock.at === 0 ? color : t < 0.2 ? C.flameHot : t > 0.85 ? C.ember : color);
    });
  }

  /** Something in the dark that opens its eyes at frame `start`, blinks, and closes them again. */
  function eyes(ctx, x, y, start) {
    const age = clock.at - start;
    if (age < 0 || age > 19 || age === 9 || age === 10) return;
    [x, x + 2].forEach((X) => px(ctx, X, y, age === 0 || age === 19 ? C.goldDeep : C.gold));
  }

  /** Paints the art `scale` times as big into `into`, and lets the renderer ask for every other frame of the loop. */
  function show(w, h, scale, paint, frames = 1, into = document.getElementById('art')) {
    const big = canvas(w * scale, h * scale), out = big.getContext('2d');
    out.imageSmoothingEnabled = false;
    into.prepend(big);
    global.FRAMES = frames;
    global.renderFrame = (at) => {
      clock.at = at;
      clock.frames = frames;
      const art = canvas(w, h);
      paint(art.getContext('2d', { willReadFrequently: true }));
      out.clearRect(0, 0, big.width, big.height);
      out.drawImage(art, 0, 0, big.width, big.height);
    };
    global.renderFrame(0);
    ready();
  }

  // ------------------------------------------------------------- scenery
  /** Blocky heightmap: steps of random width, flat across `flats` ([x0, x1, y]). */
  function heights(w, seed, base, spread, step, flats = []) {
    const rand = rng(seed), h = [];
    let cur = base, run = 0;
    for (let x = 0; x < w; x++) {
      const flat = flats.find(([a, b]) => x >= a && x <= b);
      if (flat) { cur = flat[2]; run = 0; } else if (run-- <= 0) {
        cur = Math.max(base - spread, Math.min(base + spread, cur + Math.round((rand() - 0.5) * 2 * step)));
        run = 2 + Math.floor(rand() * 6);
      }
      h.push(cur);
    }
    return h;
  }

  /**
   * Rock texture: sprinkles darker and lighter specks over whatever is there,
   * where `mask` allows. `cols` are [dark, light].
   */
  function grain(ctx, x0, y0, w, h, seed, density, cols, mask) {
    const rand = rng(seed);
    for (let y = y0; y < y0 + h; y++) {
      for (let x = x0; x < x0 + w; x++) {
        const r = rand();
        if (r >= density || (mask && !mask(x, y))) continue;
        px(ctx, x, y, r < density * 0.6 ? cols[0] : cols[1]);
      }
    }
  }

  /** Rounded-rectangle frame: clears the corners and draws a 1px outline. */
  function frame(ctx, w, h, r, outlineColor, inner) {
    const inside = (x, y) => {
      if (x < 0 || y < 0 || x >= w || y >= h) return false;
      const cx = x < r ? r : x >= w - r ? w - r : x + 0.5;
      const cy = y < r ? r : y >= h - r ? h - r : y + 0.5;
      return Math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= r;
    };
    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        if (!inside(x, y)) ctx.clearRect(x, y, 1, 1);
        else if (!inside(x - 1, y) || !inside(x + 1, y) || !inside(x, y - 1) || !inside(x, y + 1)) px(ctx, x, y, outlineColor);
        else if (inner && (!inside(x, y - 2) || !inside(x - 2, y) || !inside(x + 2, y))) px(ctx, x, y, inner);
      }
    }
    return inside;
  }

  /** A spruce silhouette, `h` high, standing on `ground`. `lean` moves its top. */
  function spruce(ctx, x, ground, h, color, lean = 0, rim = null, mask = () => true) {
    for (let j = 0; j < h; j++) {
      const y = ground - 1 - j, up = j / h, dx = Math.round(lean * up * up);
      if (j < h * 0.12) { if (mask(x, y)) px(ctx, x, y, color); continue; }
      const tier = 5, k = (h - j) % tier, half = Math.max(0, Math.round((h - j) * 0.24 - (tier - 1 - k) * 0 + (k - tier + 1) * 0.45));
      for (let i = -half; i <= half; i++) {
        if (mask(x + dx + i, y)) px(ctx, x + dx + i, y, rim && i === rim.side * half && half > 0 ? rim.color : color);
      }
    }
  }

  /** A row of spruces that fills the width: `gap` pixels apart, `h` high, give or take `vary`. */
  function forest(ctx, w, ground, seed, color, h, vary, gap, wind = 0, mask = () => true) {
    const rand = rng(seed);
    for (let x = -4; x < w + 4; x += Math.max(2, gap + Math.round((rand() - 0.5) * gap * 0.9))) {
      spruce(ctx, x, ground, Math.round(h + (rand() - 0.5) * 2 * vary), color, wind, null, mask);
    }
  }

  /** Stars that twinkle in turn, where `mask` allows. The bright ones get a cross. */
  function stars(ctx, w, h, seed, count, mask) {
    const rand = rng(seed);
    for (let i = 0; i < count; i++) {
      const x = Math.floor(rand() * w), y = Math.floor(rand() * rand() * h), phase = rand(), big = i % 9 === 0;
      const shine = Math.sin(2 * Math.PI * (loop(2) + phase));
      if (!mask(x, y)) continue;
      const lit = clock.at === 0 ? 1 : shine;
      px(ctx, x, y, big ? C.white : lit > -0.4 ? C.star : C.n6);
      if (big && lit > 0.2) [[1, 0], [-1, 0], [0, 1], [0, -1]].forEach(([i2, j]) => { if (mask(x + i2, y + j)) px(ctx, x + i2, y + j, C.n6); });
    }
  }

  /** A slice of the ground in the mod's own dirt colours, with grass on top, from `top[x]` down to `bottom`. */
  function ground(ctx, w, top, bottom, seed, mask, light = () => 0) {
    const rand = rng(seed), noise = Array.from({ length: bottom + 1 }, () => Array.from({ length: w }, () => rand()));
    const lit = [C.grassLight, '#a89a4e', '#d8a24a'];
    for (let x = 0; x < w; x++) {
      for (let y = top[x]; y < bottom; y++) {
        if (!mask(x, y)) continue;
        const deep = y - top[x], r = noise[y][x], warm = light(x, y);
        let c;
        if (deep === 0) c = warm > 0.2 ? lit[Math.min(2, Math.floor(warm * 3))] : r < 0.4 ? C.grassLight : C.grass;
        else if (deep === 1) c = r < 0.45 ? C.grassDark : warm > 0.35 ? C.grassLight : C.grass;
        else if (deep === 2 && r < 0.35) c = C.grassDark;
        else c = r < 0.1 ? C.e1 : r < 0.3 ? C.e2 : r < 0.86 ? C.e3 : r < 0.96 ? C.e4 : C.e5;
        if (deep > 7 && deep > 2) c = { [C.e5]: C.e4, [C.e4]: C.e3, [C.e3]: C.e2, [C.e2]: C.e1, [C.e1]: C.e0 }[c] || c;
        px(ctx, x, y, c);
      }
    }
  }

  /** An old map: paper with stains, a coast and hills, inside `mask`. */
  function parchment(ctx, x0, y0, w, h, seed, mask) {
    const rand = rng(seed);
    for (let y = y0; y < y0 + h; y++) {
      for (let x = x0; x < x0 + w; x++) {
        const r = rand();
        if (!mask(x, y)) continue;
        px(ctx, x, y, r < 0.05 ? C.paperDim : r > 0.965 ? C.paperLight : dither(x, y, 0.08 + 0.3 * (y - y0) / h, C.paper, '#e3d0a4'));
      }
    }
  }

  /** A dashed line through `points`, drawn up to `t` (0 to 1). Returns where its head is. */
  function trail(ctx, points, t, color = C.red, dash = 3, gap = 2) {
    const all = [];
    for (let i = 0; i + 1 < points.length; i++) {
      const [ax, ay] = points[i], [bx, by] = points[i + 1], n = Math.max(Math.abs(bx - ax), Math.abs(by - ay));
      for (let k = 0; k < n; k++) all.push([Math.round(ax + (bx - ax) * k / n), Math.round(ay + (by - ay) * k / n)]);
    }
    const end = Math.round(all.length * t);
    all.slice(0, end).forEach(([x, y], i) => { if (i % (dash + gap) < dash) px(ctx, x, y, color); });
    return all[Math.max(0, end - 1)];
  }

  /**
   * The mod icon, 32 x 32: a brush sweeps the dirt off a golden key by night.
   * It moves in icon.gif for 24 frames. The first frame is icon.png.
   */
  function icon(at = 0, key = KEY) {
    const W = 32, H = 32, sub = canvas(W, H), c = sub.getContext('2d', { willReadFrequently: true });
    const inside = frame(c, W, H, 3, C.ink, null);
    const inner = (x, y) => inside(x, y) && x > 0 && y > 0 && x < W - 1 && y < H - 1;
    // Dirt, lit in the middle.
    const rand = rng(12);
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      const r = rand();
      if (inner(x, y)) px(c, x, y, r < 0.12 ? C.e3 : r < 0.72 ? C.e5 : r < 0.9 ? C.e4 : C.e6);
    }
    // The hole that has been brushed out.
    const hole = (x, y, grow = 0) => {
      const a = Math.atan2(y + 0.5 - 18.5, x + 0.5 - 13.5);
      return Math.hypot((x + 0.5 - 13.5) / 11.2, (y + 0.5 - 18.5) / 10.2) + 0.05 * Math.sin(5 * a + 1) < 1 + grow;
    };
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      if (!inner(x, y)) continue;
      if (hole(x, y)) px(c, x, y, !hole(x, y - 1) || !hole(x - 1, y) ? C.e0 : !hole(x - 2, y - 2) ? C.e1 : dither(x, y, 0.3, C.e2, C.e1));
      else if (hole(x, y, 0.13)) px(c, x, y, x + y > 34 ? C.e6 : C.e3);
    }
    // The key, a little plainer than in the game.
    const shine = Math.max(0, Math.min(1, (at - 13) / 8));
    draw(c, shine > 0 && shine < 1 ? glint(key, shine) : key, 4, 9);
    // The brush sweeps from side to side, and dirt flies off it.
    const swing = [0, 1, 2, 3, 4, 4, 3, 2, 1, 0, -1, -1, 0, 1, 2, 3, 4, 4, 3, 2, 1, 0, 0, 0][at % 24];
    const b = S.brush();
    for (let j = 0; j < b.h; j++) for (let i = 0; i < b.w; i++) {
      const lean = Math.round(swing * j / b.h), x = 15 + i - lean, y = -1 + j;
      if (b.data[j][i] && inner(x, y)) px(c, x, y, b.data[j][i]);
    }
    [[3, 15, 16, -1.1, -1.4], [3, 14, 17, -1.5, -0.7], [5, 14, 15, -0.8, -1.7], [15, 15, 16, -1.2, -1.5], [16, 14, 17, -1.5, -0.8], [16, 15, 15, -0.6, -1.8]]
      .forEach(([start, x, y, vx, vy], i) => {
        const t = at - start, X = Math.round(x + vx * t), Y = Math.round(y + vy * t + 0.2 * t * t);
        if (t > 0 && t < 9 && inner(X, Y)) px(c, X, Y, i % 2 ? C.e6 : C.e4);
      });
    frame(c, W, H, 3, C.ink, null);
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      if (!inner(x, y)) continue;
      const tl = !inner(x - 1, y) || !inner(x, y - 1), br = !inner(x + 1, y) || !inner(x, y + 1);
      const d = c.getImageData(x, y, 1, 1).data;
      if ((tl || br) && tl !== br && d[0] > 30) px(c, x, y, tl ? '#c79a6e' : C.e2);
    }
    return sub;
  }
  const KEY = outline(sprite([
    '.GGLL...........',
    'DGGGGL..........',
    'DG..GG..........',
    'DG..GG..........',
    'DDGGGG..........',
    '.DDGGGL.........',
    '.....DGL........',
    '......DGL.......',
    '.......DGL......',
    '........DGs.....',
    '.........DsS....',
    '..........dsS...',
    '.........dsdsS..',
    '.........ds.dsS.',
    '...........dsds.',
    '..........ds.d..',
  ], { L: C.goldLight, G: C.gold, D: C.goldDark, S: '#e7ecf6', s: '#aab3c8', d: '#68718a' }));

  /** Marks the page as finished once fonts are loaded (the renderer waits on this). */
  function ready() {
    document.fonts.ready.then(() => requestAnimationFrame(() => { document.body.dataset.ready = '1'; }));
  }

  function param(name, fallback) {
    const v = new URLSearchParams(location.search).get(name);
    return v === null ? fallback : v;
  }

  global.PX = {
    C, rng, canvas, px, rect, scaled, shade, mix, dither, vGradient, glow, sprite, bevel, mask, draw, compose,
    outline, shaded, spriteCanvas, texture, textures, S, heights, grain, frame, spruce, forest, stars, ground, parchment, trail, icon,
    clock, sway, loop, during, flicker, glint, sparks, eyes, show, ready, param,
  };
})(window);
