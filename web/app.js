// Nyart Web Studio — HTML/CSS/JS puro (zero build), compatível com GitHub Pages e Firebase Firestore do Nyart Android.

const SWATCHES = [
  "#2b1e2c", "#ffffff", "#e04c8a", "#ff80b5", "#ffc1dc",
  "#7d5ce6", "#b59cff", "#20a98e", "#63dfc5", "#ffb74d",
  "#ff6e6e", "#5c9ce6", "#8d6e63", "#607d8b"
];

const STICKERS = [
  "✨", "🌸", "💖", "🎀", "⭐", "🦋", "🍓", "🌙",
  "🎨", "☁️", "🐱", "🐰", "🐻", "🦄", "🌈", "🍀",
  "🎵", "💌", "👑", "💎", "🔥", "⚡", "🫧", "🧸",
  "🍰", "🍩", "🧋", "🐾", "🌷", "🌻"
];

// ==================== ESTADO DO EDITOR ====================
const state = {
  projectId: `nyart_${Date.now()}`,
  projectName: "Meu Desenho",
  width: 1080,
  height: 1080,
  backgroundType: "WHITE", // WHITE | TRANSPARENT | COLOR
  backgroundColor: "#ffeef6",
  layers: [], // { id, name, canvas, ctx, visible, locked, opacity }
  activeLayerId: null,
  tool: "pen",
  color: "#e04c8a",
  brushSize: 14,
  brushOpacity: 1.0,
  shape: "heart",
  shapeFilled: false,
  text: "Nyart!",
  textFont: "sans-serif",
  textBold: true,
  textItalic: false,
  textSize: 56,
  sticker: "✨",
  stickerSize: 96,
  zoom: 0.65,
  panX: 0,
  panY: 0,
  zoomLocked: false,
  undoStack: [],
  redoStack: [],
  maxHistory: 12,
  // Interação ativa
  isDrawing: false,
  isPanning: false,
  lastPt: null,
  lastMid: null,
  shapeStart: null,
  shapeEnd: null,
  panStart: null,
  // Firebase opcional
  fb: null,
  fbUser: null,
  cloudProjects: []
};

// ==================== ELEMENTOS DOM ====================
const displayCanvas = document.getElementById("displayCanvas");
const displayCtx = displayCanvas.getContext("2d");
const canvasViewport = document.getElementById("canvasViewport");
const canvasStage = document.getElementById("canvasStage");
const statusToast = document.getElementById("statusToast");

// Overlay temporário para traço suave/translúcido
const strokeOverlay = document.createElement("canvas");
const strokeOverlayCtx = strokeOverlay.getContext("2d");

let toastTimer = null;
function showToast(msg) {
  statusToast.textContent = msg;
  statusToast.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => statusToast.classList.add("hidden"), 2600);
}

function uid(prefix = "id") {
  return `${prefix}_${Math.random().toString(36).slice(2, 10)}`;
}

// ==================== INDEXEDDB LOCAL ====================
const DB_NAME = "nyart_web_db";
const STORE_NAME = "projects";

function openLocalDb() {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, 1);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME, { keyPath: "id" });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

async function idbPutProject(projObj) {
  const db = await openLocalDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, "readwrite");
    tx.objectStore(STORE_NAME).put(projObj);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

async function idbListProjects() {
  const db = await openLocalDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, "readonly");
    const req = tx.objectStore(STORE_NAME).getAll();
    req.onsuccess = () => resolve((req.result || []).sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0)));
    req.onerror = () => reject(req.error);
  });
}

async function idbGetProject(id) {
  const db = await openLocalDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, "readonly");
    const req = tx.objectStore(STORE_NAME).get(id);
    req.onsuccess = () => resolve(req.result || null);
    req.onerror = () => reject(req.error);
  });
}

async function idbDeleteProject(id) {
  const db = await openLocalDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, "readwrite");
    tx.objectStore(STORE_NAME).delete(id);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

// ==================== CAMADAS & RENDERIZAÇÃO ====================
function createLayerObj(name, fillColor = null, id = uid("layer")) {
  const c = document.createElement("canvas");
  c.width = state.width;
  c.height = state.height;
  const ctx = c.getContext("2d");
  if (fillColor) {
    ctx.fillStyle = fillColor;
    ctx.fillRect(0, 0, c.width, c.height);
  }
  return { id, name, canvas: c, ctx, visible: true, locked: false, opacity: 1.0 };
}

function getActiveLayer() {
  return state.layers.find((l) => l.id === state.activeLayerId) || null;
}

function resizeCanvasWorkspace(w, h) {
  state.width = w;
  state.height = h;
  displayCanvas.width = w;
  displayCanvas.height = h;
  strokeOverlay.width = w;
  strokeOverlay.height = h;
  fitToStage();
}

function fitToStage() {
  const rect = canvasStage.getBoundingClientRect();
  const availW = Math.max(200, rect.width - 48);
  const availH = Math.max(200, rect.height - 48);
  state.zoom = Math.min(availW / state.width, availH / state.height, 1.0);
  state.panX = 0;
  state.panY = 0;
  applyViewportTransform();
}

function applyViewportTransform() {
  canvasViewport.style.transform = `translate(${state.panX}px, ${state.panY}px) scale(${state.zoom})`;
  document.getElementById("zoomLabel").textContent = `${Math.round(state.zoom * 100)}%`;
}

function renderComposite() {
  displayCtx.clearRect(0, 0, state.width, state.height);
  if (state.backgroundType === "WHITE") {
    displayCtx.fillStyle = "#ffffff";
    displayCtx.fillRect(0, 0, state.width, state.height);
  } else if (state.backgroundType === "COLOR") {
    displayCtx.fillStyle = state.backgroundColor;
    displayCtx.fillRect(0, 0, state.width, state.height);
  }

  for (const layer of state.layers) {
    if (!layer.visible || layer.opacity <= 0) continue;
    displayCtx.save();
    displayCtx.globalAlpha = layer.opacity;
    displayCtx.drawImage(layer.canvas, 0, 0);
    if (state.isDrawing && layer.id === state.activeLayerId && usesOverlay(state.tool)) {
      displayCtx.globalAlpha = (state.tool === "marker" ? state.brushOpacity * 0.55 : state.brushOpacity) * layer.opacity;
      displayCtx.drawImage(strokeOverlay, 0, 0);
    }
    displayCtx.restore();
  }

  if (state.tool === "shape" && state.shapeStart && state.shapeEnd) {
    drawShape(displayCtx, state.shape, state.shapeStart, state.shapeEnd, state.color, state.brushSize, state.brushOpacity, state.shapeFilled);
  }
}

function usesOverlay(tool) {
  return tool === "marker" || tool === "soft" || (tool === "pen" && state.brushOpacity < 0.99);
}

// ==================== HISTÓRICO (DESFAZER / REFAZER) ====================
function captureHistorySnapshot() {
  return {
    activeLayerId: state.activeLayerId,
    backgroundType: state.backgroundType,
    backgroundColor: state.backgroundColor,
    layers: state.layers.map((l) => ({
      id: l.id,
      name: l.name,
      visible: l.visible,
      locked: l.locked,
      opacity: l.opacity,
      dataUrl: l.canvas.toDataURL("image/png")
    }))
  };
}

function pushUndo() {
  state.undoStack.push(captureHistorySnapshot());
  if (state.undoStack.length > state.maxHistory) state.undoStack.shift();
  state.redoStack = [];
}

async function restoreSnapshot(snap) {
  const newLayers = [];
  for (const item of snap.layers) {
    const layer = createLayerObj(item.name, null, item.id);
    layer.visible = item.visible;
    layer.locked = item.locked;
    layer.opacity = item.opacity;
    await drawDataUrlOnto(layer.ctx, item.dataUrl, state.width, state.height);
    newLayers.push(layer);
  }
  state.layers = newLayers;
  state.activeLayerId = snap.activeLayerId;
  state.backgroundType = snap.backgroundType;
  state.backgroundColor = snap.backgroundColor;
  renderLayersUI();
  renderComposite();
}

function drawDataUrlOnto(ctx, dataUrl, w, h) {
  return new Promise((resolve) => {
    if (!dataUrl) return resolve();
    const img = new Image();
    img.onload = () => {
      ctx.clearRect(0, 0, w, h);
      ctx.drawImage(img, 0, 0, w, h);
      resolve();
    };
    img.onerror = () => resolve();
    img.src = dataUrl;
  });
}

// ==================== FERRAMENTAS DE DESENHO ====================
function drawSegment(ctx, tool, p0, ctrl, p2, pressure = 0.85) {
  const size = Math.max(1.5, state.brushSize * (0.65 + 0.5 * pressure));
  ctx.save();
  if (tool === "eraser") {
    ctx.globalCompositeOperation = "destination-out";
    ctx.strokeStyle = "#000";
    ctx.lineWidth = size;
    ctx.lineCap = "round";
    ctx.lineJoin = "round";
    ctx.beginPath();
    ctx.moveTo(p0.x, p0.y);
    ctx.quadraticCurveTo(ctrl.x, ctrl.y, p2.x, p2.y);
    ctx.stroke();
  } else if (tool === "pen") {
    ctx.strokeStyle = state.color;
    ctx.lineWidth = size;
    ctx.lineCap = "round";
    ctx.lineJoin = "round";
    ctx.beginPath();
    ctx.moveTo(p0.x, p0.y);
    ctx.quadraticCurveTo(ctrl.x, ctrl.y, p2.x, p2.y);
    ctx.stroke();
  } else if (tool === "soft") {
    ctx.strokeStyle = state.color;
    ctx.lineWidth = size;
    ctx.lineCap = "round";
    ctx.lineJoin = "round";
    ctx.shadowColor = state.color;
    ctx.shadowBlur = size * 0.65;
    ctx.beginPath();
    ctx.moveTo(p0.x, p0.y);
    ctx.quadraticCurveTo(ctrl.x, ctrl.y, p2.x, p2.y);
    ctx.stroke();
  } else if (tool === "pencil") {
    ctx.strokeStyle = state.color;
    ctx.globalAlpha = state.brushOpacity * 0.65;
    ctx.lineWidth = Math.max(1, size * 0.55);
    ctx.lineCap = "round";
    ctx.beginPath();
    ctx.moveTo(p0.x, p0.y);
    ctx.quadraticCurveTo(ctrl.x, ctrl.y, p2.x, p2.y);
    ctx.stroke();
    ctx.fillStyle = state.color;
    const dist = Math.hypot(p2.x - p0.x, p2.y - p0.y);
    const steps = Math.max(1, Math.floor(dist / 2));
    for (let i = 0; i <= steps; i++) {
      const t = i / steps;
      const x = (1 - t) * (1 - t) * p0.x + 2 * (1 - t) * t * ctrl.x + t * t * p2.x;
      const y = (1 - t) * (1 - t) * p0.y + 2 * (1 - t) * t * ctrl.y + t * t * p2.y;
      for (let g = 0; g < 4; g++) {
        const a = Math.random() * Math.PI * 2;
        const r = Math.random() * size * 0.5;
        ctx.globalAlpha = state.brushOpacity * (0.15 + Math.random() * 0.35);
        ctx.fillRect(x + Math.cos(a) * r, y + Math.sin(a) * r, 1.6, 1.6);
      }
    }
  } else if (tool === "marker") {
    ctx.fillStyle = state.color;
    const dist = Math.hypot(p2.x - p0.x, p2.y - p0.y);
    const steps = Math.max(1, Math.floor(dist / Math.max(1, size * 0.14)));
    for (let i = 0; i <= steps; i++) {
      const t = i / steps;
      const x = (1 - t) * (1 - t) * p0.x + 2 * (1 - t) * t * ctrl.x + t * t * p2.x;
      const y = (1 - t) * (1 - t) * p0.y + 2 * (1 - t) * t * ctrl.y + t * t * p2.y;
      ctx.save();
      ctx.translate(x, y);
      ctx.rotate((-38 * Math.PI) / 180);
      ctx.fillRect(-size * 0.65, -size * 0.22, size * 1.3, size * 0.44);
      ctx.restore();
    }
  } else if (tool === "airbrush") {
    ctx.fillStyle = state.color;
    const dist = Math.hypot(p2.x - p0.x, p2.y - p0.y);
    const steps = Math.max(1, Math.floor(dist / 3));
    const radius = Math.max(8, size * 1.2);
    for (let i = 0; i <= steps; i++) {
      const t = i / steps;
      const x = (1 - t) * (1 - t) * p0.x + 2 * (1 - t) * t * ctrl.x + t * t * p2.x;
      const y = (1 - t) * (1 - t) * p0.y + 2 * (1 - t) * t * ctrl.y + t * t * p2.y;
      for (let d = 0; d < 18; d++) {
        const rn = (Math.random() + Math.random()) * 0.5;
        const a = Math.random() * Math.PI * 2;
        ctx.globalAlpha = state.brushOpacity * (1 - rn) * 0.32;
        ctx.beginPath();
        ctx.arc(x + Math.cos(a) * radius * rn, y + Math.sin(a) * radius * rn, Math.max(1, size * 0.05), 0, Math.PI * 2);
        ctx.fill();
      }
    }
  }
  ctx.restore();
}

function drawShape(ctx, shape, start, end, color, strokeWidth, opacity, filled) {
  const left = Math.min(start.x, end.x);
  const top = Math.min(start.y, end.y);
  const w = Math.abs(end.x - start.x);
  const h = Math.abs(end.y - start.y);
  const cx = left + w / 2;
  const cy = top + h / 2;

  ctx.save();
  ctx.globalAlpha = opacity;
  ctx.strokeStyle = color;
  ctx.fillStyle = color;
  ctx.lineWidth = Math.max(2, strokeWidth);
  ctx.lineCap = "round";
  ctx.lineJoin = "round";
  ctx.beginPath();

  if (shape === "line") {
    ctx.moveTo(start.x, start.y);
    ctx.lineTo(end.x, end.y);
    ctx.stroke();
    ctx.restore();
    return;
  } else if (shape === "rect") {
    ctx.rect(left, top, w, h);
  } else if (shape === "circle") {
    ctx.ellipse(cx, cy, w / 2, h / 2, 0, 0, Math.PI * 2);
  } else if (shape === "triangle") {
    ctx.moveTo(cx, top);
    ctx.lineTo(left + w, top + h);
    ctx.lineTo(left, top + h);
    ctx.closePath();
  } else if (shape === "star") {
    for (let i = 0; i < 10; i++) {
      const a = -Math.PI / 2 + (i * Math.PI) / 5;
      const rx = i % 2 === 0 ? w / 2 : w * 0.21;
      const ry = i % 2 === 0 ? h / 2 : h * 0.21;
      const px = cx + Math.cos(a) * rx;
      const py = cy + Math.sin(a) * ry;
      if (i === 0) ctx.moveTo(px, py);
      else ctx.lineTo(px, py);
    }
    ctx.closePath();
  } else if (shape === "heart") {
    ctx.moveTo(left + w * 0.5, top + h * 0.28);
    ctx.bezierCurveTo(left + w * 0.5, top + h * 0.05, left, top + h * 0.05, left, top + h * 0.36);
    ctx.bezierCurveTo(left, top + h * 0.62, left + w * 0.32, top + h * 0.78, left + w * 0.5, top + h);
    ctx.bezierCurveTo(left + w * 0.68, top + h * 0.78, left + w, top + h * 0.62, left + w, top + h * 0.36);
    ctx.bezierCurveTo(left + w, top + h * 0.05, left + w * 0.5, top + h * 0.05, left + w * 0.5, top + h * 0.28);
    ctx.closePath();
  }

  if (filled) ctx.fill();
  else ctx.stroke();
  ctx.restore();
}

function hexToRgba(hex, alphaFloat = 1) {
  const clean = hex.replace("#", "");
  const r = parseInt(clean.slice(0, 2), 16) || 0;
  const g = parseInt(clean.slice(2, 4), 16) || 0;
  const b = parseInt(clean.slice(4, 6), 16) || 0;
  return [r, g, b, Math.round(alphaFloat * 255)];
}

function floodFillLayer(layer, sx, sy, hexColor, opacity, tolerance = 28) {
  const w = state.width;
  const h = state.height;
  const x0 = Math.round(sx);
  const y0 = Math.round(sy);
  if (x0 < 0 || y0 < 0 || x0 >= w || y0 >= h) return;

  const imgData = layer.ctx.getImageData(0, 0, w, h);
  const d = imgData.data;
  const startIdx = (y0 * w + x0) * 4;
  const tR = d[startIdx], tG = d[startIdx + 1], tB = d[startIdx + 2], tA = d[startIdx + 3];
  const [fR, fG, fB, fA] = hexToRgba(hexColor, opacity);
  if (tR === fR && tG === fG && tB === fB && tA === fA) return;

  const visited = new Uint8Array(w * h);
  const stack = [x0, y0];
  const matches = (i) =>
    Math.abs(d[i] - tR) <= tolerance &&
    Math.abs(d[i + 1] - tG) <= tolerance &&
    Math.abs(d[i + 2] - tB) <= tolerance &&
    Math.abs(d[i + 3] - tA) <= tolerance;

  while (stack.length > 0) {
    const y = stack.pop();
    const x = stack.pop();
    let lx = x;
    while (lx > 0 && !visited[y * w + lx - 1] && matches((y * w + lx - 1) * 4)) lx--;
    let rx = x;
    while (rx < w - 1 && !visited[y * w + rx + 1] && matches((y * w + rx + 1) * 4)) rx++;

    let up = false, dn = false;
    for (let cx = lx; cx <= rx; cx++) {
      const p = y * w + cx;
      visited[p] = 1;
      const i = p * 4;
      d[i] = fR; d[i + 1] = fG; d[i + 2] = fB; d[i + 3] = fA;
      if (y > 0) {
        const u = (y - 1) * w + cx;
        const m = !visited[u] && matches(u * 4);
        if (!up && m) { stack.push(cx, y - 1); up = true; }
        else if (up && !m) up = false;
      }
      if (y < h - 1) {
        const b = (y + 1) * w + cx;
        const m = !visited[b] && matches(b * 4);
        if (!dn && m) { stack.push(cx, y + 1); dn = true; }
        else if (dn && !m) dn = false;
      }
    }
  }
  layer.ctx.putImageData(imgData, 0, 0);
}

// ==================== TIRAR FUNDO & EXTRAIR LINHA ====================
function removeBackgroundBorders(layer, tolerance) {
  const w = state.width, h = state.height;
  const imgData = layer.ctx.getImageData(0, 0, w, h);
  const d = imgData.data;
  const visited = new Uint8Array(w * h);

  // Cor de referência do canto superior esquerdo (ou primeiro pixel opaco de borda)
  let refR = d[0], refG = d[1], refB = d[2];
  for (let x = 0; x < w; x += 8) {
    if (d[x * 4 + 3] > 20) { refR = d[x * 4]; refG = d[x * 4 + 1]; refB = d[x * 4 + 2]; break; }
  }
  const tolSq = tolerance * tolerance * 3;
  const isBg = (p) => {
    const i = p * 4;
    if (d[i + 3] < 12) return true;
    const dr = d[i] - refR, dg = d[i + 1] - refG, db = d[i + 2] - refB;
    return dr * dr + dg * dg + db * db <= tolSq;
  };

  const queue = new Int32Array(w * h);
  let head = 0, tail = 0;
  const enq = (p) => {
    if (!visited[p] && isBg(p)) { visited[p] = 1; queue[tail++] = p; }
  };
  for (let x = 0; x < w; x++) { enq(x); enq((h - 1) * w + x); }
  for (let y = 0; y < h; y++) { enq(y * w); enq(y * w + w - 1); }

  while (head < tail) {
    const p = queue[head++];
    d[p * 4 + 3] = 0;
    const x = p % w, y = (p / w) | 0;
    if (x > 0) enq(p - 1);
    if (x < w - 1) enq(p + 1);
    if (y > 0) enq(p - w);
    if (y < h - 1) enq(p + w);
  }
  layer.ctx.putImageData(imgData, 0, 0);
}

function extractLineartFromLayer(sourceLayer, threshold, smooth, createPaintBelow) {
  const w = state.width, h = state.height;
  const src = sourceLayer.ctx.getImageData(0, 0, w, h).data;
  const lum = new Float32Array(w * h);
  for (let p = 0; p < w * h; p++) {
    const i = p * 4;
    const a = src[i + 3] / 255;
    if (a < 0.04) { lum[p] = 255; continue; }
    const r = src[i] * a + 255 * (1 - a);
    const g = src[i + 1] * a + 255 * (1 - a);
    const b = src[i + 2] * a + 255 * (1 - a);
    lum[p] = 0.299 * r + 0.587 * g + 0.114 * b;
  }

  let work = lum;
  if (smooth) {
    const s = new Float32Array(w * h);
    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        let sum = 0, cnt = 0;
        for (let ny = Math.max(0, y - 1); ny <= Math.min(h - 1, y + 1); ny++) {
          for (let nx = Math.max(0, x - 1); nx <= Math.min(w - 1, x + 1); nx++) {
            sum += lum[ny * w + nx]; cnt++;
          }
        }
        s[y * w + x] = sum / cnt;
      }
    }
    work = s;
  }

  const lineLayer = createLayerObj("Linhas (Lineart)");
  lineLayer.locked = true;
  const out = lineLayer.ctx.createImageData(w, h);
  for (let p = 0; p < w * h; p++) {
    const l = work[p];
    if (l <= threshold && src[p * 4 + 3] > 8) {
      const strength = Math.min(1, Math.max(0, (threshold - l) / 28));
      const a = Math.round(strength * 255);
      if (a > 10) {
        const i = p * 4;
        out.data[i] = 31; out.data[i + 1] = 22; out.data[i + 2] = 38; out.data[i + 3] = a;
      }
    }
  }
  lineLayer.ctx.putImageData(out, 0, 0);

  if (createPaintBelow) {
    const paintLayer = createLayerObj("Pintura (baixo)");
    state.layers.push(paintLayer, lineLayer);
    state.activeLayerId = paintLayer.id;
  } else {
    state.layers.push(lineLayer);
    state.activeLayerId = lineLayer.id;
  }
}

// ==================== EVENTOS DO CANVAS ====================
function clientToCanvas(e) {
  const rect = displayCanvas.getBoundingClientRect();
  return {
    x: ((e.clientX - rect.left) / rect.width) * state.width,
    y: ((e.clientY - rect.top) / rect.height) * state.height
  };
}

let spacePressed = false;
window.addEventListener("keydown", (e) => {
  if (e.code === "Space" && document.activeElement.tagName !== "INPUT" && document.activeElement.tagName !== "TEXTAREA") {
    spacePressed = true;
  }
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "z") {
    e.preventDefault();
    document.getElementById("btnUndo").click();
  }
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "y") {
    e.preventDefault();
    document.getElementById("btnRedo").click();
  }
});
window.addEventListener("keyup", (e) => { if (e.code === "Space") spacePressed = false; });

canvasStage.addEventListener("wheel", (e) => {
  if (state.zoomLocked) return;
  e.preventDefault();
  const factor = e.deltaY < 0 ? 1.12 : 1 / 1.12;
  state.zoom = Math.min(6, Math.max(0.2, state.zoom * factor));
  applyViewportTransform();
}, { passive: false });

displayCanvas.addEventListener("pointerdown", (e) => {
  if (e.button === 1 || spacePressed) {
    if (state.zoomLocked) return;
    state.isPanning = true;
    state.panStart = { x: e.clientX - state.panX, y: e.clientY - state.panY };
    displayCanvas.setPointerCapture(e.pointerId);
    return;
  }

  const pt = clientToCanvas(e);
  if (state.tool === "eyedropper") {
    const px = displayCtx.getImageData(Math.round(pt.x), Math.round(pt.y), 1, 1).data;
    const hex = `#${[px[0], px[1], px[2]].map((v) => v.toString(16).padStart(2, "0")).join("")}`;
    setColor(hex);
    showToast(`Cor capturada: ${hex.toUpperCase()}`);
    return;
  }

  const layer = getActiveLayer();
  if (!layer || layer.locked || !layer.visible) {
    showToast("Camada travada ou oculta!");
    return;
  }

  if (state.tool === "bucket") {
    pushUndo();
    floodFillLayer(layer, pt.x, pt.y, state.color, state.brushOpacity);
    renderComposite();
    renderLayersUI();
    return;
  }

  if (state.tool === "text") {
    if (!state.text.trim()) { showToast("Digite um texto no painel lateral!"); return; }
    pushUndo();
    layer.ctx.save();
    layer.ctx.globalAlpha = state.brushOpacity;
    layer.ctx.fillStyle = state.color;
    layer.ctx.textAlign = "center";
    layer.ctx.textBaseline = "middle";
    const style = `${state.textItalic ? "italic " : ""}${state.textBold ? "bold " : ""}${state.textSize}px ${state.textFont}`;
    layer.ctx.font = style;
    layer.ctx.fillText(state.text, pt.x, pt.y);
    layer.ctx.restore();
    renderComposite();
    renderLayersUI();
    return;
  }

  if (state.tool === "sticker") {
    pushUndo();
    layer.ctx.save();
    layer.ctx.globalAlpha = state.brushOpacity;
    layer.ctx.font = `${state.stickerSize}px sans-serif`;
    layer.ctx.textAlign = "center";
    layer.ctx.textBaseline = "middle";
    layer.ctx.fillText(state.sticker, pt.x, pt.y);
    layer.ctx.restore();
    renderComposite();
    renderLayersUI();
    return;
  }

  if (state.tool === "shape") {
    state.isDrawing = true;
    state.shapeStart = pt;
    state.shapeEnd = pt;
    displayCanvas.setPointerCapture(e.pointerId);
    renderComposite();
    return;
  }

  pushUndo();
  state.isDrawing = true;
  state.lastPt = pt;
  state.lastMid = pt;
  displayCanvas.setPointerCapture(e.pointerId);
  if (usesOverlay(state.tool)) {
    strokeOverlayCtx.clearRect(0, 0, state.width, state.height);
    drawSegment(strokeOverlayCtx, state.tool, pt, pt, { x: pt.x + 0.1, y: pt.y + 0.1 }, e.pressure || 0.85);
  } else {
    drawSegment(layer.ctx, state.tool, pt, pt, { x: pt.x + 0.1, y: pt.y + 0.1 }, e.pressure || 0.85);
  }
  renderComposite();
});

displayCanvas.addEventListener("pointermove", (e) => {
  if (state.isPanning) {
    state.panX = e.clientX - state.panStart.x;
    state.panY = e.clientY - state.panStart.y;
    applyViewportTransform();
    return;
  }
  if (!state.isDrawing) return;
  const pt = clientToCanvas(e);
  if (state.tool === "shape") {
    state.shapeEnd = pt;
    renderComposite();
    return;
  }
  const layer = getActiveLayer();
  if (!layer) return;
  const mid = { x: (state.lastPt.x + pt.x) / 2, y: (state.lastPt.y + pt.y) / 2 };
  const targetCtx = usesOverlay(state.tool) ? strokeOverlayCtx : layer.ctx;
  drawSegment(targetCtx, state.tool, state.lastMid, state.lastPt, mid, e.pressure || 0.85);
  state.lastPt = pt;
  state.lastMid = mid;
  renderComposite();
});

function endPointer() {
  if (state.isPanning) {
    state.isPanning = false;
    return;
  }
  if (!state.isDrawing) return;
  const layer = getActiveLayer();
  if (state.tool === "shape" && state.shapeStart && state.shapeEnd && layer) {
    pushUndo();
    drawShape(layer.ctx, state.shape, state.shapeStart, state.shapeEnd, state.color, state.brushSize, state.brushOpacity, state.shapeFilled);
    state.shapeStart = null;
    state.shapeEnd = null;
  } else if (usesOverlay(state.tool) && layer) {
    layer.ctx.save();
    layer.ctx.globalAlpha = state.tool === "marker" ? state.brushOpacity * 0.55 : state.brushOpacity;
    layer.ctx.drawImage(strokeOverlay, 0, 0);
    layer.ctx.restore();
    strokeOverlayCtx.clearRect(0, 0, state.width, state.height);
  }
  state.isDrawing = false;
  state.lastPt = null;
  state.lastMid = null;
  renderComposite();
  renderLayersUI();
}
displayCanvas.addEventListener("pointerup", endPointer);
displayCanvas.addEventListener("pointercancel", endPointer);

// ==================== SERIALIZAÇÃO (.nyart.json, IndexedDB, Firebase) ====================
function exportCompositeDataUrl(mime = "image/png", quality = 0.94) {
  const c = document.createElement("canvas");
  c.width = state.width;
  c.height = state.height;
  const ctx = c.getContext("2d");
  if (mime === "image/jpeg" && state.backgroundType === "TRANSPARENT") {
    ctx.fillStyle = "#ffffff";
    ctx.fillRect(0, 0, c.width, c.height);
  } else if (state.backgroundType === "WHITE") {
    ctx.fillStyle = "#ffffff";
    ctx.fillRect(0, 0, c.width, c.height);
  } else if (state.backgroundType === "COLOR") {
    ctx.fillStyle = state.backgroundColor;
    ctx.fillRect(0, 0, c.width, c.height);
  }
  for (const l of state.layers) {
    if (!l.visible || l.opacity <= 0) continue;
    ctx.globalAlpha = l.opacity;
    ctx.drawImage(l.canvas, 0, 0);
  }
  return c.toDataURL(mime, quality);
}

function makeThumbnailBase64() {
  const scale = Math.min(220 / state.width, 220 / state.height, 1);
  const c = document.createElement("canvas");
  c.width = Math.max(1, Math.round(state.width * scale));
  c.height = Math.max(1, Math.round(state.height * scale));
  const ctx = c.getContext("2d");
  ctx.fillStyle = state.backgroundType === "COLOR" ? state.backgroundColor : "#ffffff";
  ctx.fillRect(0, 0, c.width, c.height);
  for (const l of state.layers) {
    if (!l.visible || l.opacity <= 0) continue;
    ctx.globalAlpha = l.opacity;
    ctx.drawImage(l.canvas, 0, 0, c.width, c.height);
  }
  return c.toDataURL("image/jpeg", 0.72).split(",")[1] || "";
}

function serializeCurrentProject() {
  return {
    id: state.projectId,
    name: state.projectName,
    width: state.width,
    height: state.height,
    backgroundType: state.backgroundType,
    backgroundColor: state.backgroundColor,
    updatedAt: Date.now(),
    thumbnailBase64: makeThumbnailBase64(),
    layers: state.layers.map((l, idx) => ({
      id: l.id,
      name: l.name,
      orderIndex: idx,
      visible: l.visible,
      locked: l.locked,
      opacity: l.opacity,
      imageDataUrl: l.canvas.toDataURL("image/png")
    }))
  };
}

async function loadSerializedProject(proj) {
  state.projectId = proj.id || uid("nyart");
  state.projectName = proj.name || "Meu Desenho";
  state.backgroundType = proj.backgroundType || "WHITE";
  state.backgroundColor = proj.backgroundColor || "#ffeef6";
  document.getElementById("projectNameInput").value = state.projectName;
  document.getElementById("bgMode").value = state.backgroundType;
  document.getElementById("bgColorPicker").value = state.backgroundColor;

  resizeCanvasWorkspace(proj.width || 1080, proj.height || 1080);
  state.layers = [];
  for (const l of proj.layers || []) {
    const layer = createLayerObj(l.name || "Camada", null, l.id || uid("layer"));
    layer.visible = l.visible !== false;
    layer.locked = Boolean(l.locked);
    layer.opacity = typeof l.opacity === "number" ? l.opacity : 1.0;
    const url = l.imageDataUrl || (l.imageBase64 ? `data:image/png;base64,${l.imageBase64}` : "");
    await drawDataUrlOnto(layer.ctx, url, state.width, state.height);
    state.layers.push(layer);
  }
  if (state.layers.length === 0) state.layers.push(createLayerObj("Camada 1"));
  state.activeLayerId = state.layers[state.layers.length - 1].id;
  state.undoStack = [];
  state.redoStack = [];
  renderLayersUI();
  renderComposite();
}

// ==================== FIREBASE WEB SYNC (MESMO SCHEMA DO ANDROID) ====================
function argbIntFromHex(hex) {
  const clean = (hex || "#ffffff").replace("#", "");
  const rgb = parseInt(clean, 16) || 0xffffff;
  // ARGB 32-bit signed int compatível com Android Color.parseColor
  return (0xff000000 | rgb) >> 0;
}

function hexFromArgbInt(argb) {
  const rgb = (Number(argb) & 0xffffff).toString(16).padStart(6, "0");
  return `#${rgb}`;
}

async function initFirebaseFromSavedConfig() {
  const raw = localStorage.getItem("nyart_firebase_config");
  const dbId = localStorage.getItem("nyart_firebase_db_id") || "(default)";
  document.getElementById("firebaseConfigInput").value = raw || "";
  document.getElementById("firebaseDbIdInput").value = dbId;
  if (!raw) return;

  try {
    const cfg = JSON.parse(raw);
    const appMod = await import("https://www.gstatic.com/firebasejs/11.4.0/firebase-app.js");
    const authMod = await import("https://www.gstatic.com/firebasejs/11.4.0/firebase-auth.js");
    const fsMod = await import("https://www.gstatic.com/firebasejs/11.4.0/firebase-firestore.js");

    const fbApp = appMod.getApps().length ? appMod.getApp() : appMod.initializeApp(cfg);
    const auth = authMod.getAuth(fbApp);
    const db = dbId && dbId !== "(default)" ? fsMod.getFirestore(fbApp, dbId) : fsMod.getFirestore(fbApp);

    state.fb = { auth, db, authMod, fsMod };
    authMod.onAuthStateChanged(auth, (user) => {
      state.fbUser = user;
      updateCloudUI();
      if (user) fetchCloudProjects();
    });
  } catch (err) {
    console.error("Firebase init error:", err);
    showToast("Configuração Firebase inválida.");
  }
}

function updateCloudUI() {
  const lbl = document.getElementById("cloudUserLabel");
  const btnIn = document.getElementById("btnGoogleLogin");
  const btnOut = document.getElementById("btnGoogleLogout");
  const btnSync = document.getElementById("btnCloudSyncNow");
  const btnTop = document.getElementById("btnCloudStatus");

  if (state.fbUser) {
    lbl.textContent = `Conectado: ${state.fbUser.displayName || state.fbUser.email}`;
    btnIn.classList.add("hidden");
    btnOut.classList.remove("hidden");
    btnSync.classList.remove("hidden");
    btnTop.textContent = "☁️ Conectado";
  } else {
    lbl.textContent = "Não conectado (modo 100% offline local)";
    btnIn.classList.remove("hidden");
    btnOut.classList.add("hidden");
    btnSync.classList.add("hidden");
    btnTop.textContent = "☁️ Nuvem";
  }
}

async function uploadCurrentProjectToCloud() {
  if (!state.fb || !state.fbUser) return;
  const { db, fsMod } = state.fb;
  const uidStr = state.fbUser.uid;
  const safeId = state.projectId.replace(/[^a-zA-Z0-9_\-]/g, "_").slice(0, 120);
  const projRef = fsMod.doc(db, "users", uidStr, "projects", safeId);
  const existing = await fsMod.getDoc(projRef);
  const thumbB64 = makeThumbnailBase64();
  const baseFields = {
    name: state.projectName.trim().slice(0, 100) || "Sem título",
    width: state.width,
    height: state.height,
    backgroundType: state.backgroundType,
    backgroundColor: argbIntFromHex(state.backgroundColor),
    layerCount: state.layers.length,
    thumbnailBase64: thumbB64,
    updatedAt: fsMod.serverTimestamp()
  };

  if (existing.exists()) {
    await fsMod.updateDoc(projRef, baseFields);
  } else {
    await fsMod.setDoc(projRef, { ...baseFields, userId: uidStr, createdAt: fsMod.serverTimestamp() });
  }

  for (let i = 0; i < state.layers.length; i++) {
    const l = state.layers[i];
    const safeLayerId = l.id.replace(/[^a-zA-Z0-9_\-]/g, "_").slice(0, 120);
    const layerRef = fsMod.doc(db, "users", uidStr, "projects", safeId, "layers", safeLayerId);
    const layerSnap = await fsMod.getDoc(layerRef);
    let b64 = l.canvas.toDataURL("image/png").split(",")[1] || "";
    if (b64.length > 800000) {
      b64 = l.canvas.toDataURL("image/webp", 0.72).split(",")[1] || "";
    }
    const layerFields = {
      name: l.name.slice(0, 80),
      orderIndex: i,
      visible: l.visible,
      locked: l.locked,
      opacity: l.opacity,
      imageBase64: b64.slice(0, 850000),
      updatedAt: fsMod.serverTimestamp()
    };
    if (layerSnap.exists()) {
      await fsMod.updateDoc(layerRef, layerFields);
    } else {
      await fsMod.setDoc(layerRef, {
        ...layerFields,
        userId: uidStr,
        projectId: safeId,
        createdAt: fsMod.serverTimestamp()
      });
    }
  }
}

async function fetchCloudProjects() {
  if (!state.fb || !state.fbUser) return [];
  const { db, fsMod } = state.fb;
  const col = fsMod.collection(db, "users", state.fbUser.uid, "projects");
  const snap = await fsMod.getDocs(col);
  state.cloudProjects = snap.docs.map((d) => ({ id: d.id, ...d.data(), fromCloud: true }));
  return state.cloudProjects;
}

async function loadCloudProject(projectId) {
  if (!state.fb || !state.fbUser) return;
  const { db, fsMod } = state.fb;
  const projRef = fsMod.doc(db, "users", state.fbUser.uid, "projects", projectId);
  const pSnap = await fsMod.getDoc(projRef);
  if (!pSnap.exists()) return;
  const p = pSnap.data();
  const lSnap = await fsMod.getDocs(fsMod.collection(projRef, "layers"));
  const layers = lSnap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (a.orderIndex || 0) - (b.orderIndex || 0));
  await loadSerializedProject({
    id: projectId,
    name: p.name,
    width: p.width,
    height: p.height,
    backgroundType: p.backgroundType,
    backgroundColor: hexFromArgbInt(p.backgroundColor),
    layers
  });
  showToast("Projeto carregado da nuvem!");
}

// ==================== UI BUILDERS ====================
function setColor(hex) {
  state.color = hex;
  document.getElementById("colorPicker").value = hex;
  document.querySelectorAll(".swatch").forEach((el) => {
    el.classList.toggle("active", el.dataset.color.toLowerCase() === hex.toLowerCase());
  });
}

function updateBrushBadge() {
  document.getElementById("sizeVal").textContent = `${state.brushSize} px`;
  document.getElementById("opacityVal").textContent = `${Math.round(state.brushOpacity * 100)}%`;
  document.getElementById("brushSummary").textContent = `${state.brushSize} px • ${Math.round(state.brushOpacity * 100)}%`;
}

function renderLayersUI() {
  const list = document.getElementById("layerList");
  document.getElementById("layerCount").textContent = state.layers.length;
  const active = getActiveLayer();
  if (active) {
    document.getElementById("layerOpacity").value = Math.round(active.opacity * 100);
    document.getElementById("layerOpacityVal").textContent = `${Math.round(active.opacity * 100)}%`;
  }

  list.innerHTML = "";
  [...state.layers].reverse().forEach((layer, revIdx) => {
    const origIdx = state.layers.length - 1 - revIdx;
    const item = document.createElement("div");
    item.className = `layer-item ${layer.id === state.activeLayerId ? "active" : ""}`;
    item.onclick = () => { state.activeLayerId = layer.id; renderLayersUI(); };

    const top = document.createElement("div");
    top.className = "layer-top";
    const img = document.createElement("img");
    img.className = "layer-thumb";
    img.src = layer.canvas.toDataURL("image/png");
    img.alt = layer.name;
    const nameSpan = document.createElement("span");
    nameSpan.className = "layer-name";
    nameSpan.textContent = `${layer.name} (${Math.round(layer.opacity * 100)}%)`;
    top.append(img, nameSpan);

    const ctrls = document.createElement("div");
    ctrls.className = "layer-controls";
    const mkBtn = (txt, title, fn) => {
      const b = document.createElement("button");
      b.textContent = txt;
      b.title = title;
      b.onclick = (e) => { e.stopPropagation(); fn(); };
      return b;
    };
    ctrls.append(
      mkBtn(layer.visible ? "👁️" : "🙈", "Mostrar/Ocultar", () => { layer.visible = !layer.visible; renderComposite(); renderLayersUI(); }),
      mkBtn(layer.locked ? "🔒" : "🔓", "Travar/Destravar", () => { layer.locked = !layer.locked; renderLayersUI(); }),
      mkBtn("⬆️", "Subir camada", () => {
        if (origIdx < state.layers.length - 1) {
          pushUndo();
          [state.layers[origIdx], state.layers[origIdx + 1]] = [state.layers[origIdx + 1], state.layers[origIdx]];
          renderComposite(); renderLayersUI();
        }
      }),
      mkBtn("⬇️", "Descer camada", () => {
        if (origIdx > 0) {
          pushUndo();
          [state.layers[origIdx], state.layers[origIdx - 1]] = [state.layers[origIdx - 1], state.layers[origIdx]];
          renderComposite(); renderLayersUI();
        }
      }),
      mkBtn("✏️", "Renomear", () => {
        const next = prompt("Nome da camada:", layer.name);
        if (next && next.trim()) { layer.name = next.trim().slice(0, 80); renderLayersUI(); }
      }),
      mkBtn("📄", "Duplicar", () => {
        pushUndo();
        const dup = createLayerObj(`${layer.name} cópia`);
        dup.ctx.drawImage(layer.canvas, 0, 0);
        dup.opacity = layer.opacity;
        state.layers.splice(origIdx + 1, 0, dup);
        state.activeLayerId = dup.id;
        renderComposite(); renderLayersUI();
      }),
      mkBtn("🗑️", "Excluir", () => {
        if (state.layers.length <= 1) { showToast("Precisa manter ao menos 1 camada."); return; }
        pushUndo();
        state.layers.splice(origIdx, 1);
        if (state.activeLayerId === layer.id) state.activeLayerId = state.layers[state.layers.length - 1].id;
        renderComposite(); renderLayersUI();
      })
    );

    item.append(top, ctrls);
    list.append(item);
  });
}

function bindUI() {
  // Swatches
  const swGrid = document.getElementById("swatchGrid");
  SWATCHES.forEach((hex) => {
    const btn = document.createElement("button");
    btn.className = "swatch";
    btn.dataset.color = hex;
    btn.style.background = hex;
    btn.onclick = () => setColor(hex);
    swGrid.append(btn);
  });
  setColor(state.color);

  // Stickers
  const stGrid = document.getElementById("stickerGrid");
  STICKERS.forEach((em) => {
    const btn = document.createElement("button");
    btn.className = `sticker-btn ${em === state.sticker ? "active" : ""}`;
    btn.textContent = em;
    btn.onclick = () => {
      state.sticker = em;
      stGrid.querySelectorAll(".sticker-btn").forEach((b) => b.classList.toggle("active", b.textContent === em));
    };
    stGrid.append(btn);
  });

  // Ferramentas
  document.querySelectorAll(".tool-btn").forEach((btn) => {
    btn.onclick = () => {
      state.tool = btn.dataset.tool;
      document.querySelectorAll(".tool-btn").forEach((b) => b.classList.toggle("active", b === btn));
      document.getElementById("shapeOptions").classList.toggle("hidden", state.tool !== "shape");
      document.getElementById("textOptions").classList.toggle("hidden", state.tool !== "text");
      document.getElementById("stickerOptions").classList.toggle("hidden", state.tool !== "sticker");
    };
  });

  document.getElementById("colorPicker").oninput = (e) => setColor(e.target.value);
  document.getElementById("brushSize").oninput = (e) => { state.brushSize = +e.target.value; updateBrushBadge(); };
  document.getElementById("brushOpacity").oninput = (e) => { state.brushOpacity = +e.target.value / 100; updateBrushBadge(); };
  document.getElementById("projectNameInput").oninput = (e) => { state.projectName = e.target.value || "Sem título"; };

  // Formas / Texto / Emojis
  document.querySelectorAll("#shapeChips .mini-chip").forEach((btn) => {
    btn.onclick = () => {
      state.shape = btn.dataset.shape;
      document.querySelectorAll("#shapeChips .mini-chip").forEach((b) => b.classList.toggle("active", b === btn));
    };
  });
  document.getElementById("shapeFilled").onchange = (e) => { state.shapeFilled = e.target.checked; };
  document.getElementById("textInput").oninput = (e) => { state.text = e.target.value; };
  document.getElementById("textFont").onchange = (e) => { state.textFont = e.target.value; };
  document.getElementById("textBold").onchange = (e) => { state.textBold = e.target.checked; };
  document.getElementById("textItalic").onchange = (e) => { state.textItalic = e.target.checked; };
  document.getElementById("textSize").oninput = (e) => {
    state.textSize = +e.target.value;
    document.getElementById("textSizeVal").textContent = `${state.textSize} px`;
  };
  document.getElementById("stickerSize").oninput = (e) => {
    state.stickerSize = +e.target.value;
    document.getElementById("stickerSizeVal").textContent = `${state.stickerSize} px`;
  };

  // Camadas
  document.getElementById("btnAddLayer").onclick = () => {
    pushUndo();
    const l = createLayerObj(`Camada ${state.layers.length + 1}`);
    state.layers.push(l);
    state.activeLayerId = l.id;
    renderComposite(); renderLayersUI();
  };
  document.getElementById("btnAddColorLayer").onclick = () => {
    pushUndo();
    const l = createLayerObj(`Cor ${state.layers.length + 1}`, state.color);
    state.layers.push(l);
    state.activeLayerId = l.id;
    renderComposite(); renderLayersUI();
  };
  document.getElementById("layerOpacity").oninput = (e) => {
    const l = getActiveLayer();
    if (!l) return;
    l.opacity = +e.target.value / 100;
    document.getElementById("layerOpacityVal").textContent = `${e.target.value}%`;
    renderComposite();
  };
  document.getElementById("btnMergeDown").onclick = () => {
    const idx = state.layers.findIndex((l) => l.id === state.activeLayerId);
    if (idx <= 0) { showToast("Sem camada abaixo para mesclar."); return; }
    pushUndo();
    const top = state.layers[idx], bottom = state.layers[idx - 1];
    bottom.ctx.save();
    bottom.ctx.globalAlpha = top.opacity;
    bottom.ctx.drawImage(top.canvas, 0, 0);
    bottom.ctx.restore();
    state.layers.splice(idx, 1);
    state.activeLayerId = bottom.id;
    renderComposite(); renderLayersUI();
    showToast("Camada mesclada!");
  };
  document.getElementById("btnFlattenAll").onclick = () => {
    if (state.layers.length <= 1) return;
    pushUndo();
    const flat = createLayerObj("Camada achatada");
    for (const l of state.layers) {
      if (!l.visible) continue;
      flat.ctx.globalAlpha = l.opacity;
      flat.ctx.drawImage(l.canvas, 0, 0);
    }
    state.layers = [flat];
    state.activeLayerId = flat.id;
    renderComposite(); renderLayersUI();
    showToast("Camadas achatadas!");
  };
  document.getElementById("bgMode").onchange = (e) => { state.backgroundType = e.target.value; renderComposite(); };
  document.getElementById("bgColorPicker").oninput = (e) => {
    state.backgroundColor = e.target.value;
    state.backgroundType = "COLOR";
    document.getElementById("bgMode").value = "COLOR";
    renderComposite();
  };

  // Undo / Redo / Clear / Zoom
  document.getElementById("btnUndo").onclick = async () => {
    if (!state.undoStack.length) return;
    state.redoStack.push(captureHistorySnapshot());
    await restoreSnapshot(state.undoStack.pop());
  };
  document.getElementById("btnRedo").onclick = async () => {
    if (!state.redoStack.length) return;
    state.undoStack.push(captureHistorySnapshot());
    await restoreSnapshot(state.redoStack.pop());
  };
  document.getElementById("btnClearLayer").onclick = () => {
    const l = getActiveLayer();
    if (!l || l.locked) { showToast("Camada travada!"); return; }
    if (!confirm(`Limpar toda a camada "${l.name}"?`)) return;
    pushUndo();
    l.ctx.clearRect(0, 0, state.width, state.height);
    renderComposite(); renderLayersUI();
  };
  document.getElementById("btnZoomIn").onclick = () => { if (!state.zoomLocked) { state.zoom = Math.min(6, state.zoom * 1.25); applyViewportTransform(); } };
  document.getElementById("btnZoomOut").onclick = () => { if (!state.zoomLocked) { state.zoom = Math.max(0.2, state.zoom / 1.25); applyViewportTransform(); } };
  document.getElementById("btnZoomFit").onclick = () => fitToStage();
  document.getElementById("btnLockZoom").onclick = (e) => {
    state.zoomLocked = !state.zoomLocked;
    e.currentTarget.textContent = state.zoomLocked ? "🔒 Travado" : "🔓 Livre";
    e.currentTarget.classList.toggle("locked", state.zoomLocked);
  };

  // Tema claro / escuro
  const savedTheme = localStorage.getItem("nyart_web_theme");
  if (savedTheme === "dark") document.body.classList.add("dark");
  document.getElementById("btnToggleTheme").onclick = () => {
    document.body.classList.toggle("dark");
    localStorage.setItem("nyart_web_theme", document.body.classList.contains("dark") ? "dark" : "light");
  };

  // Importar imagem
  document.getElementById("btnImportImg").onclick = () => document.getElementById("fileImportImg").click();
  document.getElementById("fileImportImg").onchange = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        pushUndo();
        const l = createLayerObj(`Foto ${state.layers.length + 1}`);
        const sc = Math.min(state.width / img.width, state.height / img.height);
        const dw = img.width * sc, dh = img.height * sc;
        l.ctx.drawImage(img, (state.width - dw) / 2, (state.height - dh) / 2, dw, dh);
        state.layers.push(l);
        state.activeLayerId = l.id;
        renderComposite(); renderLayersUI();
        showToast("Imagem importada como camada!");
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
    e.target.value = "";
  };

  // Export PNG / JPG / .nyart.json
  const downloadFile = (url, filename) => {
    const a = document.createElement("a");
    a.href = url; a.download = filename; a.click();
  };
  document.getElementById("btnExportPng").onclick = () => downloadFile(exportCompositeDataUrl("image/png"), `${state.projectName}.png`);
  document.getElementById("btnExportJpg").onclick = () => downloadFile(exportCompositeDataUrl("image/jpeg", 0.94), `${state.projectName}.jpg`);
  document.getElementById("btnExportNyart").onclick = () => {
    const blob = new Blob([JSON.stringify(serializeCurrentProject())], { type: "application/json" });
    downloadFile(URL.createObjectURL(blob), `${state.projectName}.nyart.json`);
  };
  document.getElementById("btnImportNyart").onclick = () => document.getElementById("fileImportNyart").click();
  document.getElementById("fileImportNyart").onchange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const data = JSON.parse(await file.text());
      await loadSerializedProject(data);
      showToast("Projeto .nyart.json aberto!");
    } catch {
      showToast("Arquivo .nyart.json inválido.");
    }
    e.target.value = "";
  };

  // Salvar local (IndexedDB) + nuvem (se conectado)
  document.getElementById("btnSaveProject").onclick = async () => {
    const data = serializeCurrentProject();
    await idbPutProject(data);
    if (state.fb && state.fbUser) {
      try {
        showToast("Salvando localmente e na nuvem...");
        await uploadCurrentProjectToCloud();
        showToast("Salvo no PC e sincronizado na nuvem!");
      } catch (err) {
        console.error(err);
        showToast("Salvo no navegador (falha ao sincronizar nuvem).");
      }
    } else {
      showToast("Projeto salvo localmente no navegador!");
    }
  };

  // Modais
  document.querySelectorAll("[data-close]").forEach((btn) => {
    btn.onclick = () => btn.closest("dialog").close();
  });

  document.getElementById("btnNewProject").onclick = () => document.getElementById("modalNewProject").showModal();
  document.getElementById("confirmNewProj").onclick = () => {
    const name = document.getElementById("newProjName").value.trim() || "Meu Desenho";
    const [w, h] = document.getElementById("newProjPreset").value.split("x").map(Number);
    const bg = document.getElementById("newProjBg").value;
    state.projectId = uid("nyart");
    state.projectName = name;
    state.backgroundType = bg;
    document.getElementById("projectNameInput").value = name;
    document.getElementById("bgMode").value = bg;
    resizeCanvasWorkspace(w, h);
    state.layers = [createLayerObj("Camada 1")];
    state.activeLayerId = state.layers[0].id;
    state.undoStack = [];
    state.redoStack = [];
    renderLayersUI();
    renderComposite();
    document.getElementById("modalNewProject").close();
  };

  document.getElementById("btnRemoveBg").onclick = () => document.getElementById("modalRemoveBg").showModal();
  document.getElementById("rmBgTol").oninput = (e) => { document.getElementById("rmBgTolVal").textContent = e.target.value; };
  document.getElementById("confirmRemoveBg").onclick = () => {
    const l = getActiveLayer();
    if (!l || l.locked) { showToast("Camada travada!"); return; }
    pushUndo();
    removeBackgroundBorders(l, +document.getElementById("rmBgTol").value);
    renderComposite(); renderLayersUI();
    document.getElementById("modalRemoveBg").close();
    showToast("Fundo removido!");
  };

  document.getElementById("btnExtractLine").onclick = () => document.getElementById("modalExtractLine").showModal();
  document.getElementById("lineThresh").oninput = (e) => { document.getElementById("lineThreshVal").textContent = e.target.value; };
  document.getElementById("confirmExtractLine").onclick = () => {
    const l = getActiveLayer();
    if (!l) return;
    pushUndo();
    extractLineartFromLayer(
      l,
      +document.getElementById("lineThresh").value,
      document.getElementById("lineSmooth").checked,
      document.getElementById("linePaintBelow").checked
    );
    renderComposite(); renderLayersUI();
    document.getElementById("modalExtractLine").close();
    showToast("Lineart extraída no topo!");
  };

  document.getElementById("btnOpenProjects").onclick = async () => {
    const grid = document.getElementById("projectsGrid");
    grid.innerHTML = "<p class='hint'>Carregando...</p>";
    document.getElementById("modalProjects").showModal();
    const locals = await idbListProjects();
    let clouds = [];
    if (state.fb && state.fbUser) {
      try { clouds = await fetchCloudProjects(); } catch {}
    }
    const localIds = new Set(locals.map((p) => p.id));
    const all = [...locals, ...clouds.filter((c) => !localIds.has(c.id))];
    grid.innerHTML = "";
    if (!all.length) {
      grid.innerHTML = "<p class='hint'>Nenhum projeto salvo ainda. Clique em Salvar!</p>";
      return;
    }
    all.forEach((p) => {
      const card = document.createElement("div");
      card.className = "proj-card";
      const img = document.createElement("img");
      if (p.thumbnailBase64) img.src = `data:image/jpeg;base64,${p.thumbnailBase64}`;
      const body = document.createElement("div");
      body.className = "proj-card-body";
      body.innerHTML = `
        <div class="proj-card-title">${p.name || "Sem título"}</div>
        <div class="proj-card-meta">${p.width}×${p.height} • ${p.fromCloud ? "☁️ Nuvem" : "💻 Local"}</div>
      `;
      const row = document.createElement("div");
      row.className = "row-gap";
      const openBtn = document.createElement("button");
      openBtn.className = "mini-chip primary";
      openBtn.textContent = "Abrir";
      openBtn.onclick = async () => {
        if (p.fromCloud) await loadCloudProject(p.id);
        else { const full = await idbGetProject(p.id); if (full) await loadSerializedProject(full); }
        document.getElementById("modalProjects").close();
      };
      row.append(openBtn);
      if (!p.fromCloud) {
        const delBtn = document.createElement("button");
        delBtn.className = "mini-chip";
        delBtn.textContent = "Excluir";
        delBtn.onclick = async () => {
          await idbDeleteProject(p.id);
          card.remove();
        };
        row.append(delBtn);
      }
      body.append(row);
      card.append(img, body);
      grid.append(card);
    });
  };

  // Nuvem / Firebase Modal
  document.getElementById("btnCloudStatus").onclick = () => document.getElementById("modalCloud").showModal();
  document.getElementById("btnSaveFirebaseConfig").onclick = async () => {
    const txt = document.getElementById("firebaseConfigInput").value.trim();
    const dbId = document.getElementById("firebaseDbIdInput").value.trim() || "(default)";
    localStorage.setItem("nyart_firebase_config", txt);
    localStorage.setItem("nyart_firebase_db_id", dbId);
    await initFirebaseFromSavedConfig();
    showToast("Configuração Firebase salva!");
  };
  document.getElementById("btnGoogleLogin").onclick = async () => {
    if (!state.fb) {
      showToast("Cole e salve sua configuração Firebase primeiro.");
      return;
    }
    try {
      const provider = new state.fb.authMod.GoogleAuthProvider();
      await state.fb.authMod.signInWithPopup(state.fb.auth, provider);
      showToast("Conectado com Google!");
    } catch (err) {
      console.error(err);
      showToast("Erro no login Google.");
    }
  };
  document.getElementById("btnGoogleLogout").onclick = async () => {
    if (!state.fb) return;
    await state.fb.authMod.signOut(state.fb.auth);
    showToast("Desconectado.");
  };
  document.getElementById("btnCloudSyncNow").onclick = async () => {
    try {
      await uploadCurrentProjectToCloud();
      await fetchCloudProjects();
      showToast("Sincronizado com a nuvem!");
    } catch (err) {
      console.error(err);
      showToast("Falha ao sincronizar.");
    }
  };
}

// ==================== BOOT ====================
resizeCanvasWorkspace(1080, 1080);
state.layers = [createLayerObj("Camada 1")];
state.activeLayerId = state.layers[0].id;
bindUI();
updateBrushBadge();
renderLayersUI();
renderComposite();
initFirebaseFromSavedConfig();
window.addEventListener("resize", () => fitToStage());
