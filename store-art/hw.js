// 3D hardware for the store art: extruded widget "gadgets" and Android phones, built with CSS 3D transforms.
// Each object is a stack of layers along Z, so the sides are real geometry and catch the perspective.

const W_AR = 900 / 1620;      // widget renders
const P_AR = 2482 / 1206;     // phone screen captures

/** A widget turned into a solid object. opts: w, depth, tilt (CSS transform), x, y, face (extra HTML on the front). */
function gadget(id, o = {}) {
  const w = o.w || 600, h = w * W_AR, d = o.depth ?? Math.round(w * .055), step = 1.5;
  const src = `assets/widgets/widget_${id}.webp`;
  let layers = '';
  for (let z = -d; z < 0; z += step) {
    const k = (z + d) / d; // 0 at back, 1 at front
    layers += `<img class="ly" src="${src}" style="transform:translateZ(${z.toFixed(1)}px);filter:brightness(${(.42 + .22 * k).toFixed(2)}) saturate(1.1)">`;
  }
  return `<div class="obj" style="left:${o.x || 0}px;top:${o.y || 0}px;width:${w}px;height:${h}px;transform:${o.tilt || 'none'};${o.style || ''}">
    ${o.shadow === false ? '' : shadowEl(w, h, d, o)}
    ${layers}
    <div class="face"><img src="${src}"><div class="gloss" style="-webkit-mask:url(${src}) 0 0/100% 100%"></div>${o.face || ''}</div>
  </div>`;
}

/** Android phone with titanium sides. content: inner screen HTML. */
function phone3d(content, o = {}) {
  const w = o.w || 520, h = w * (P_AR * .953 + .047), d = o.depth ?? Math.round(w * .075), r = w * .13, step = 1.2;
  let layers = '';
  for (let z = -d; z < 0; z += step) {
    const k = (z + d) / d, mid = 1 - Math.abs(k - .5) * 2; // rounded edge: brighter in the middle of the side
    const c = Math.round(38 + 70 * mid);
    layers += `<div class="pl" style="border-radius:${r}px;transform:translateZ(${z.toFixed(1)}px);background:rgb(${c},${c},${c + 8})"></div>`;
  }
  const btn = (top, len) => `<div class="pbtn" style="top:${top}%;height:${len}%;width:${d * .55}px;left:${w - d * .275}px;transform:translateZ(${-d / 2}px) rotateY(90deg)"></div>`;
  // Optional widget that lifts off the home screen: {id, z}. Placed where homeScreen() leaves its slot.
  let pop = '';
  if (o.pop) {
    const bez = w * .024, sw = w - 2 * bez, gw = sw * .93, gx = bez + sw * .035, gy = bez + (h - 2 * bez) * (o.wy || 26) / 100;
    pop = `<div class="popshade" style="left:${gx}px;top:${gy}px;width:${gw}px;height:${gw * W_AR}px;transform:translateZ(2px) translate(${o.pop.z * .18}px,${o.pop.z * .3}px)"></div>`
      + gadget(o.pop.id, { w: gw, x: gx, y: gy, tilt: `translateZ(${o.pop.z}px) ${o.pop.tilt || ''}`, shadow: false });
  }
  return `<div class="obj" style="left:${o.x || 0}px;top:${o.y || 0}px;width:${w}px;height:${h}px;transform:${o.tilt || 'none'};${o.style || ''}">
    ${o.shadow === false ? '' : shadowEl(w, h, d, o)}
    ${layers}${btn(20, 7)}${btn(30, 12)}
    <div class="face phone-face" style="--w:${w}px;border-radius:${r}px"><div class="scr">${content}<div class="glare"></div></div>${o.face ? o.face(widgetRect(w, h, o.wy ?? 26)) : ''}</div>
    ${pop}
  </div>`;
}

/** Where homeScreen() puts its widget, in phone-face pixels. */
function widgetRect(w, h, wy) {
  const bez = w * .024, sw = w - 2 * bez, sh = h - 2 * bez, ww = sw * .93;
  return { x: bez + sw * .035, y: bez + sh * wy / 100, w: ww, h: ww * W_AR };
}

/** A widget as a flat card (2D only: widgets stay flat, phones are the 3D hardware). */
function card(id, o = {}) {
  return `<div class="wcard" style="width:${o.w || 500}px;left:${o.x || 0}px;top:${o.y || 0}px;transform:rotate(${o.rot || 0}deg);z-index:6;${o.style || ''}"><img src="assets/widgets/widget_${id}.webp"></div>`;
}

const shot = name => `<img src="assets/screens/skin_${name}.webp" style="width:100%;height:100%;object-fit:cover">`;

function shadowEl(w, h, d, o) {
  const s = o.shadowStyle || '';
  return `<div class="shade" style="width:${w}px;height:${h}px;transform:translateZ(${-d - 2}px) translate(${o.sx ?? 30}px, ${o.sy ?? 60}px);${s}"></div>`;
}

/** Android home screen with one widget, for inside phone3d. */
function homeScreen(id, wy = 26, wpx = 520, clock = true) {
  const apps = [['#ff7a59', '50%', 'Camera'], ['#4f7cff', '22%', 'Messages'], ['#2fbf8f', '50% 50% 50% 0', 'Maps'], ['#ffb52e', '12%', 'Notes'],
    ['#9b6bff', '50%', 'Photos'], ['#ff5c8a', '50% 0', 'Music'], ['#26b5d9', '22%', 'Mail'], ['#5b5f6b', '50%', 'Settings']];
  return `<div class="home" style="--w:${wpx}px">
      <div class="wall"><div class="sun"></div><div class="grid"></div></div>
      <div class="status"><span>12:30</span><span class="dots"><i style="width:.62em;border-radius:50%"></i><i></i></span></div>
      ${clock ? '<div class="clock"><div class="t">12:30</div><div class="d">Thursday, Dec 17</div></div>' : ''}
      ${id ? `<div class="hwidget" style="top:${wy}%"><img src="assets/widgets/widget_${id}.webp"></div>`
           : `<div class="hslot" style="top:${wy}%"></div>`}
      <div class="apps" style="bottom:16%">${apps.map(([c, g, n]) => `<div class="app"><i style="background:${c};--gr:${g}"></i>${n}</div>`).join('')}</div>
      <div class="searchbar"></div><div class="navpill"></div>
    </div>`;
}

/** Fill every [data-gadget] / [data-phone] placeholder. */
function build() {
  document.querySelectorAll('[data-build]').forEach(el => {
    const o = JSON.parse(el.dataset.build);
    let html;
    if (o.card) html = card(o.card, o);
    else if (o.gadget) html = gadget(o.gadget, o);
    else {
      const content = o.home !== undefined ? homeScreen(o.home, o.wy ?? 26, o.w) : shot(o.screen);
      html = phone3d(content, o);
    }
    el.outerHTML = html;
  });
}
