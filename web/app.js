(() => {
  'use strict';

  const STORAGE_KEY = 'nyart_web_projects_v2';
  const TOOLS = [
    { id: 'brush', label: 'Pincel', icon: '🖌️' },
    { id: 'eraser', label: 'Borracha', icon: '🧽' },
    { id: 'smudge', label: 'Borrar', icon: '👆' },
    { id: 'blur', label: 'Desfoque', icon: '💧' },
    { id: 'bucket', label: 'Balde', icon: '🪣' },
    { id: 'eyedropper', label: 'Conta-gotas', icon: '💉' },
    { id: 'wand', label: 'Varinha', icon: '🪄' },
    { id: 'lasso', label: 'Laço', icon: '➰' },
    { id: 'transform', label: 'Transformar', icon: '✥' },
    { id: 'text', label: 'Texto', icon: 'T' },
    { id: 'shape', label: 'Formas', icon: '⭐' },
    { id: 'sticker', label: 'Adesivos', icon: '🎀' },
    { id: 'frame', label: 'Moldura', icon: '🖼️' },
  ];

  const BRUSHES = [
    { id: 'dip', label: 'Caneta de pena', cat: 'Canetas' },
    { id: 'digital', label: 'Caneta digital', cat: 'Canetas' },
    { id: 'pencil', label: 'Lápis', cat: 'Desenho' },
    { id: 'soft', label: 'Pincel macio', cat: 'Pintura' },
    { id: 'oil', label: 'Pincel de óleo', cat: 'Pintura' },
    { id: 'charcoal', label: 'Carvão', cat: 'Textura' },
    { id: 'chalk', label: 'Giz', cat: 'Textura' },
    { id: 'marker', label: 'Marcador', cat: 'Pintura' },
    { id: 'airbrush', label: 'Aerógrafo', cat: 'Spray' },
    { id: 'heart', label: 'Carimbo Coração', cat: 'Carimbos' },
    { id: 'star', label: 'Carimbo Estrela', cat: 'Carimbos' },
    { id: 'flower', label: 'Carimbo Flor', cat: 'Carimbos' },
  ];

  const BLEND_MODES = [
    { id: 'source-over', label: 'Normal' },
    { id: 'multiply', label: 'Multiplicar' },
    { id: 'screen', label: 'Clarear (Tela)' },
    { id: 'overlay', label: 'Sobrepor' },
    { id: 'darken', label: 'Escurecer' },
    { id: 'lighten', label: 'Iluminar' },
  ];

  const SYMMETRIES = [
    { id: 'none', label: 'Sem régua' },
    { id: 'h', label: 'Espelho H' },
    { id: 'v', label: 'Espelho V' },
    { id: 'quad', label: 'Espelho 4×' },
    { id: 'rad6', label: 'Radial 6×' },
    { id: 'rad8', label: 'Radial 8×' },
    { id: 'straight', label: 'Régua reta' },
  ];

  const SHAPES = [
    { id: 'line', label: 'Linha' },
    { id: 'rect', label: 'Retângulo' },
    { id: 'ellipse', label: 'Elipse' },
    { id: 'triangle', label: 'Triângulo' },
    { id: 'star', label: 'Estrela' },
    { id: 'heart', label: 'Coração' },
    { id: 'arrow', label: 'Seta' },
  ];

  const FRAMES = [
    { id: 'simple', label: 'Borda simples' },
    { id: 'cute', label: 'Moldura fofa' },
    { id: 'comic2h', label: '2 quadros' },
    { id: 'comic2x2', label: '4 quadros' },
    { id: 'comic3v', label: '3 faixas' },
  ];

  const PRESETS = [
    { label: 'Quadrado', w: 1080, h: 1080 },
    { label: 'Retrato 4:5', w: 1080, h: 1350 },
    { label: 'Paisagem HD', w: 1920, h: 1080 },
    { label: 'Stories 9:16', w: 1080, h: 1920 },
    { label: 'Tablet 4:3', w: 2048, h: 1536 },
    { label: 'Folha A4', w: 1240, h: 1754 },
  ];

  const PALETTE = [
    '#1F1626', '#FFFFFF', '#E04C8A', '#FF80B5', '#FFC1DC', '#7D5CE6',
    '#B59CFF', '#E5D9FF', '#20A98E', '#63DFC5', '#C5F7EC', '#FFB74D',
    '#FFE082', '#FF6E6E', '#5C9CE6', '#81D4FA', '#8D6E63', '#FFCCBC',
    '#90A4AE', '#455A64', '#FFD180', '#F48FB1', '#CE93D8', '#80CBC4',
  ];

  const STICKERS = [
    '✨', '🌸', '💖', '🎀', '⭐', '🦋', '🍓', '🌙', '🎨', '☁️', '🐱', '🐰',
    '🐻', '🦄', '🌈', '🍀', '🎵', '💌', '👑', '💎', '🔥', '⚡', '🫧', '🧸',
    '🍰', '🍩', '🧋', '🐾', '🌷', '🌻', '🍒', '💫', '🫶', '🧁', '🍭', '🎈',
  ];

  const state = {
    projectId: uid('nyart'),
    projectName: 'Meu Desenho',
    width: 1080,
    height: 1080,
    bgType: 'transparent', // 'transparent' | 'white' | 'color'
    bgColor: '#FFF0F6',
    layers: [],
    activeLayerId: '',
    tool: 'brush',
    brush: 'dip',
    eraserStyle: 'hard',
    color: '#E04C8A',
    recentColors: PALETTE.slice(0, 8),
    brushSize: 14,
    brushOpacity: 1,
    eraserSize: 28,
    eraserOpacity: 1,
    stabilizer: 3,
    smartShapes: true,
    symmetry: 'none',
    bucketRef: 'line', // 'line' | 'all' | 'active'
    bucketTol: 34,
    wandTol: 32,
    shape: 'heart',
    shapeFilled: false,
    frame: 'cute',
    frameWidth: 10,
    frameMargin: 36,
    text: { content: 'Nyart!', font: 'sans-serif', size: 68, bold: true, italic: false, outline: false, outlineW: 6, outlineColor: '#FFFFFF' },
    sticker: '✨',
    stickerSize: 120,
    zoom: 1,
    panX: 0,
    panY: 0,
    zoomLocked: false,
    selectionMask: null,
    selectionCanvas: null,
    transformDraft: null,
    ref: { visible: false, collapsed: false, img: null, zoom: 1, flip: false, gray: false },
    undoStack: [],
    redoStack: [],
    activeDockTab: 'layers',
  };

  // DOM refs
  const mainCanvas = document.getElementById('mainCanvas');
  const mainCtx = mainCanvas.getContext('2d');
  const canvasStage = document.getElementById('canvasStage');
  const toolRail = document.getElementById('toolRail');
  const rightDock = document.getElementById('rightDock');
  const modalBackdrop = document.getElementById('modalBackdrop');
  const modalCard = document.getElementById('modalCard');
  const toastEl = document.getElementById('toast');

  // Offscreen caches for zero-lag drawing
  const strokeOverlay = document.createElement('canvas');
  const strokeCtx = strokeOverlay.getContext('2d');
  const belowCache = document.createElement('canvas');
  const aboveCache = document.createElement('canvas');
  let splitCacheReady = false;
  let checkerPattern = null;

  // Pointer & stroke tracking
  let isDrawing = false;
  let isPanning = false;
  const pinchPointers = new Map(); let isPinching = false, pinchDist = 0, pinchMid = null;
  let isDraggingShape = false;
  let isStraightPreview = false;
  let isDraggingLasso = false;
  let isDraggingTransform = false;
  let prevPt = { x: 0, y: 0 };
  let lastMid = { x: 0, y: 0 };
  let smoothPt = { x: 0, y: 0 };
  let shapeStart = { x: 0, y: 0 };
  let shapeEnd = { x: 0, y: 0 };
  let lassoPoints = [];
  let smartPoints = [];
  let smartHoldTimer = null;
  let snappedSmartShape = null;
  let lastClientX = 0;
  let lastClientY = 0;
  let toastTimer = null;

  function uid(prefix) {
    return `${prefix}_${Math.random().toString(36).slice(2, 10)}`;
  }

  function showToast(msg) {
    toastEl.textContent = msg;
    toastEl.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastEl.classList.add('hidden'), 3200);
  }

  function createLayerCanvas(w, h) {
    const c = document.createElement('canvas');
    c.width = w;
    c.height = h;
    return c;
  }

  function makeLayer(name, w = state.width, h = state.height) {
    return {
      id: uid('layer'),
      name,
      canvas: createLayerCanvas(w, h),
      visible: true,
      locked: false,
      alphaLock: false,
      clipping: false,
      blendMode: 'source-over',
      opacity: 1,
    };
  }

  function getActiveLayer() {
    return state.layers.find((l) => l.id === state.activeLayerId) || state.layers[state.layers.length - 1] || null;
  }

  function syncOverlaySizes() {
    for (const c of [strokeOverlay, belowCache, aboveCache]) {
      if (c.width !== state.width || c.height !== state.height) {
        c.width = state.width;
        c.height = state.height;
      }
    }
    document.getElementById('canvasDimBadge').textContent = `${state.width}×${state.height}`;
  }

  function buildCheckerPattern() {
    const tile = document.createElement('canvas');
    tile.width = 32;
    tile.height = 32;
    const tctx = tile.getContext('2d');
    tctx.fillStyle = '#f6f3fa';
    tctx.fillRect(0, 0, 32, 32);
    tctx.fillStyle = '#ddd6ea';
    tctx.fillRect(16, 0, 16, 16);
    tctx.fillRect(0, 16, 16, 16);
    checkerPattern = mainCtx.createPattern(tile, 'repeat');
  }

  // ==================== HISTORY ====================

  function captureSnapshot() {
    return {
      width: state.width,
      height: state.height,
      bgType: state.bgType,
      bgColor: state.bgColor,
      activeLayerId: state.activeLayerId,
      layers: state.layers.map((l) => {
        const copy = createLayerCanvas(l.canvas.width, l.canvas.height);
        copy.getContext('2d').drawImage(l.canvas, 0, 0);
        return {
          id: l.id, name: l.name, visible: l.visible, locked: l.locked,
          alphaLock: l.alphaLock, clipping: l.clipping, blendMode: l.blendMode,
          opacity: l.opacity, canvas: copy,
        };
      }),
    };
  }

  function pushUndo() {
    state.undoStack.push(captureSnapshot());
    if (state.undoStack.length > 16) state.undoStack.shift();
    state.redoStack = [];
    updateHistoryButtons();
  }

  function restoreSnapshot(snap) {
    state.width = snap.width;
    state.height = snap.height;
    state.bgType = snap.bgType;
    state.bgColor = snap.bgColor;
    state.layers = snap.layers.map((l) => {
      const c = createLayerCanvas(l.canvas.width, l.canvas.height);
      c.getContext('2d').drawImage(l.canvas, 0, 0);
      return { ...l, canvas: c };
    });
    state.activeLayerId = snap.activeLayerId;
    state.transformDraft = null;
    syncOverlaySizes();
    updateHistoryButtons();
    renderAllUI();
    renderMainCanvas();
  }

  function undo() {
    if (!state.undoStack.length) return;
    state.redoStack.push(captureSnapshot());
    restoreSnapshot(state.undoStack.pop());
  }

  function redo() {
    if (!state.redoStack.length) return;
    state.undoStack.push(captureSnapshot());
    restoreSnapshot(state.redoStack.pop());
  }

  function updateHistoryButtons() {
    document.getElementById('btnUndo').disabled = state.undoStack.length === 0;
    document.getElementById('btnRedo').disabled = state.redoStack.length === 0;
  }

  // ==================== COMPOSITING & RENDERING ====================

  function drawLayersWithClipping(ctx, layerList, w, h) {
    let i = 0;
    while (i < layerList.length) {
      const base = layerList[i];
      let clipEnd = i + 1;
      while (clipEnd < layerList.length && layerList[clipEnd].clipping) clipEnd++;
      if (!base.visible || base.opacity <= 0) {
        i = clipEnd;
        continue;
      }
      if (clipEnd === i + 1) {
        ctx.save();
        ctx.globalAlpha = base.opacity;
        ctx.globalCompositeOperation = base.blendMode || 'source-over';
        ctx.drawImage(base.canvas, 0, 0);
        ctx.restore();
      } else {
        const grp = createLayerCanvas(w, h);
        const gctx = grp.getContext('2d');
        gctx.globalAlpha = base.opacity;
        gctx.drawImage(base.canvas, 0, 0);
        for (let c = i + 1; c < clipEnd; c++) {
          const child = layerList[c];
          if (!child.visible || child.opacity <= 0) continue;
          const tmp = createLayerCanvas(w, h);
          const tctx = tmp.getContext('2d');
          tctx.globalAlpha = child.opacity;
          tctx.drawImage(child.canvas, 0, 0);
          tctx.globalCompositeOperation = 'destination-in';
          tctx.globalAlpha = 1;
          tctx.drawImage(base.canvas, 0, 0);
          gctx.save();
          gctx.globalCompositeOperation = child.blendMode || 'source-over';
          gctx.globalAlpha = 1;
          gctx.drawImage(tmp, 0, 0);
          gctx.restore();
        }
        ctx.save();
        ctx.globalCompositeOperation = base.blendMode || 'source-over';
        ctx.drawImage(grp, 0, 0);
        ctx.restore();
      }
      i = clipEnd;
    }
  }

  function compositeProject(forceWhiteForJpg = false) {
    const out = createLayerCanvas(state.width, state.height);
    const ctx = out.getContext('2d');
    if (forceWhiteForJpg && state.bgType === 'transparent') {
      ctx.fillStyle = '#FFFFFF';
      ctx.fillRect(0, 0, state.width, state.height);
    } else if (state.bgType === 'white') {
      ctx.fillStyle = '#FFFFFF';
      ctx.fillRect(0, 0, state.width, state.height);
    } else if (state.bgType === 'color') {
      ctx.fillStyle = state.bgColor;
      ctx.fillRect(0, 0, state.width, state.height);
    }
    drawLayersWithClipping(ctx, state.layers, state.width, state.height);
    return out;
  }

  function prepareSplitCache() {
    splitCacheReady = false;
    const idx = state.layers.findIndex((l) => l.id === state.activeLayerId);
    if (idx < 0) return;
    const active = state.layers[idx];
    const hasClippedChild = idx + 1 < state.layers.length && state.layers[idx + 1].clipping;
    if (active.clipping || hasClippedChild) return;

    syncOverlaySizes();
    const bctx = belowCache.getContext('2d');
    const actx = aboveCache.getContext('2d');
    bctx.clearRect(0, 0, state.width, state.height);
    actx.clearRect(0, 0, state.width, state.height);
    if (idx > 0) drawLayersWithClipping(bctx, state.layers.slice(0, idx), state.width, state.height);
    if (idx + 1 < state.layers.length) drawLayersWithClipping(actx, state.layers.slice(idx + 1), state.width, state.height);
    splitCacheReady = true;
  }

  function getViewTransform() {
    const rect = canvasStage.getBoundingClientRect();
    const pad = 28;
    const availW = Math.max(80, rect.width - pad * 2);
    const availH = Math.max(80, rect.height - pad * 2);
    const fitScale = Math.min(availW / state.width, availH / state.height);
    const scale = fitScale * state.zoom;
    const cx = rect.width * 0.5 + state.panX;
    const cy = rect.height * 0.5 + state.panY;
    return { scale, cx, cy, rect };
  }

  function clientToCanvas(clientX, clientY) {
    const { scale, cx, cy, rect } = getViewTransform();
    const vx = clientX - rect.left;
    const vy = clientY - rect.top;
    return {
      x: (vx - cx) / scale + state.width * 0.5,
      y: (vy - cy) / scale + state.height * 0.5,
    };
  }

  function renderMainCanvas() {
    const rect = canvasStage.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;
    const targetW = Math.max(1, Math.round(rect.width * dpr));
    const targetH = Math.max(1, Math.round(rect.height * dpr));
    if (mainCanvas.width !== targetW || mainCanvas.height !== targetH) {
      mainCanvas.width = targetW;
      mainCanvas.height = targetH;
      buildCheckerPattern();
    }
    mainCtx.save();
    mainCtx.setTransform(dpr, 0, 0, dpr, 0, 0);
    mainCtx.clearRect(0, 0, rect.width, rect.height);

    const { scale, cx, cy } = getViewTransform();
    mainCtx.translate(cx, cy);
    mainCtx.scale(scale, scale);
    mainCtx.translate(-state.width * 0.5, -state.height * 0.5);

    // Shadow
    mainCtx.fillStyle = 'rgba(40, 20, 65, 0.14)';
    mainCtx.fillRect(10, 12, state.width, state.height);

    // Background
    if (state.bgType === 'transparent') {
      mainCtx.fillStyle = checkerPattern || '#f3eef9';
      mainCtx.fillRect(0, 0, state.width, state.height);
    } else if (state.bgType === 'white') {
      mainCtx.fillStyle = '#FFFFFF';
      mainCtx.fillRect(0, 0, state.width, state.height);
    } else {
      mainCtx.fillStyle = state.bgColor;
      mainCtx.fillRect(0, 0, state.width, state.height);
    }

    const active = getActiveLayer();
    if (isDrawing && splitCacheReady && active) {
      mainCtx.drawImage(belowCache, 0, 0);
      if (active.visible && active.opacity > 0) {
        if (state.tool === 'smudge' || state.tool === 'blur') {
          mainCtx.save();
          mainCtx.globalAlpha = active.opacity;
          mainCtx.globalCompositeOperation = active.blendMode;
          mainCtx.drawImage(active.canvas, 0, 0);
          mainCtx.restore();
        } else {
          const tmp = createLayerCanvas(state.width, state.height);
          const tctx = tmp.getContext('2d');
          tctx.drawImage(active.canvas, 0, 0);
          if (state.tool === 'eraser') {
            tctx.globalCompositeOperation = 'destination-out';
            tctx.globalAlpha = state.eraserOpacity;
            tctx.drawImage(strokeOverlay, 0, 0);
          } else {
            if (active.alphaLock) tctx.globalCompositeOperation = 'source-atop';
            tctx.globalAlpha = state.brushOpacity;
            tctx.drawImage(strokeOverlay, 0, 0);
          }
          mainCtx.save();
          mainCtx.globalAlpha = active.opacity;
          mainCtx.globalCompositeOperation = active.blendMode;
          mainCtx.drawImage(tmp, 0, 0);
          mainCtx.restore();
        }
      }
      mainCtx.drawImage(aboveCache, 0, 0);
    } else if (state.transformDraft && active) {
      const previewLayers = state.layers.map((l) => {
        if (l.id !== active.id) return l;
        return { ...l, canvas: buildTransformedCanvas(l.canvas, state.transformDraft) };
      });
      drawLayersWithClipping(mainCtx, previewLayers, state.width, state.height);
      const d = state.transformDraft;
      mainCtx.save();
      mainCtx.translate(state.width * 0.5 + d.ox, state.height * 0.5 + d.oy);
      mainCtx.rotate((d.rot * Math.PI) / 180);
      mainCtx.scale(d.scale, d.scale);
      mainCtx.strokeStyle = '#20A98E';
      mainCtx.lineWidth = 3 / scale;
      mainCtx.setLineDash([10 / scale, 6 / scale]);
      mainCtx.strokeRect(-state.width * 0.45, -state.height * 0.45, state.width * 0.9, state.height * 0.9);
      mainCtx.restore();
    } else {
      drawLayersWithClipping(mainCtx, state.layers, state.width, state.height);
      if (isDrawing && state.tool !== 'smudge' && state.tool !== 'blur') {
        mainCtx.save();
        mainCtx.globalAlpha = state.tool === 'eraser' ? 0.45 : state.brushOpacity;
        mainCtx.drawImage(strokeOverlay, 0, 0);
        mainCtx.restore();
      }
    }

    // Manual Shape preview
    if (isDraggingShape && state.tool === 'shape') {
      drawShapeOnCtx(mainCtx, state.shape, shapeStart, shapeEnd, state.color, state.brushSize, state.brushOpacity, state.shapeFilled);
    }

    // Straight ruler preview
    if (isStraightPreview) {
      const col = state.tool === 'eraser' ? '#E04C8A' : state.color;
      drawShapeOnCtx(mainCtx, 'line', shapeStart, shapeEnd, col, state.tool === 'eraser' ? state.eraserSize : state.brushSize, 0.7, false);
    }

    // Selection overlay
    if (state.selectionCanvas) {
      mainCtx.drawImage(state.selectionCanvas, 0, 0);
    }

    // Lasso live drag
    if (isDraggingLasso && lassoPoints.length >= 2) {
      mainCtx.save();
      mainCtx.strokeStyle = '#7D5CE6';
      mainCtx.lineWidth = 3 / scale;
      mainCtx.setLineDash([8 / scale, 6 / scale]);
      mainCtx.beginPath();
      mainCtx.moveTo(lassoPoints[0].x, lassoPoints[0].y);
      for (let i = 1; i < lassoPoints.length; i++) mainCtx.lineTo(lassoPoints[i].x, lassoPoints[i].y);
      mainCtx.stroke();
      mainCtx.restore();
    }

    // Symmetry guides
    drawSymmetryGuides(mainCtx, scale);

    // Canvas border
    mainCtx.strokeStyle = 'rgba(110, 90, 140, 0.35)';
    mainCtx.lineWidth = 1.5 / scale;
    mainCtx.strokeRect(0, 0, state.width, state.height);

    mainCtx.restore();
  }

  function drawSymmetryGuides(ctx, scale) {
    if (state.symmetry === 'none' || state.symmetry === 'straight') return;
    ctx.save();
    ctx.strokeStyle = 'rgba(224, 76, 138, 0.65)';
    ctx.lineWidth = 2 / scale;
    ctx.setLineDash([10 / scale, 8 / scale]);
    const w = state.width, h = state.height, cx = w * 0.5, cy = h * 0.5;
    if (state.symmetry === 'h' || state.symmetry === 'quad') {
      ctx.beginPath(); ctx.moveTo(cx, 0); ctx.lineTo(cx, h); ctx.stroke();
    }
    if (state.symmetry === 'v' || state.symmetry === 'quad') {
      ctx.beginPath(); ctx.moveTo(0, cy); ctx.lineTo(w, cy); ctx.stroke();
    }
    if (state.symmetry === 'rad6' || state.symmetry === 'rad8') {
      const n = state.symmetry === 'rad6' ? 6 : 8;
      const r = Math.hypot(cx, cy);
      for (let i = 0; i < n; i++) {
        const a = (2 * Math.PI * i) / n;
        ctx.beginPath(); ctx.moveTo(cx, cy); ctx.lineTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r); ctx.stroke();
      }
    }
    ctx.restore();
  }

  // ==================== SYMMETRY & 12 BRUSHES ====================

  function symmetryPoints(pt) {
    const w = state.width, h = state.height, cx = w * 0.5, cy = h * 0.5;
    switch (state.symmetry) {
      case 'h': return [pt, { x: w - pt.x, y: pt.y }];
      case 'v': return [pt, { x: pt.x, y: h - pt.y }];
      case 'quad': return [pt, { x: w - pt.x, y: pt.y }, { x: pt.x, y: h - pt.y }, { x: w - pt.x, y: h - pt.y }];
      case 'rad6':
      case 'rad8': {
        const n = state.symmetry === 'rad6' ? 6 : 8;
        const r = Math.hypot(pt.x - cx, pt.y - cy);
        const a0 = Math.atan2(pt.y - cy, pt.x - cx);
        return Array.from({ length: n }, (_, i) => {
          const a = a0 + (2 * Math.PI * i) / n;
          return { x: cx + Math.cos(a) * r, y: cy + Math.sin(a) * r };
        });
      }
      default: return [pt];
    }
  }

  function drawBrushSegmentSym(ctx, brushId, from, ctrl, to, color, size) {
    const fl = symmetryPoints(from);
    const cl = symmetryPoints(ctrl);
    const tl = symmetryPoints(to);
    for (let i = 0; i < fl.length; i++) {
      drawSingleBrushSegment(ctx, brushId, fl[i], cl[i], tl[i], color, size);
    }
  }

  function drawSingleBrushSegment(ctx, brushId, from, ctrl, to, color, size) {
    const dist = Math.hypot(to.x - from.x, to.y - from.y);
    ctx.save();
    ctx.strokeStyle = color;
    ctx.fillStyle = color;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';

    if (brushId === 'dip' || brushId === 'digital') {
      const speedFactor = brushId === 'dip' ? Math.max(0.55, 1.15 - Math.min(dist, 50) / 90) : 1;
      ctx.lineWidth = Math.max(1.5, size * speedFactor);
      ctx.beginPath();
      ctx.moveTo(from.x, from.y);
      ctx.quadraticCurveTo(ctrl.x, ctrl.y, to.x, to.y);
      ctx.stroke();
    } else if (brushId === 'soft') {
      ctx.lineWidth = Math.max(2, size * 1.1);
      ctx.shadowColor = color;
      ctx.shadowBlur = Math.max(4, size * 0.45);
      ctx.beginPath();
      ctx.moveTo(from.x, from.y);
      ctx.quadraticCurveTo(ctrl.x, ctrl.y, to.x, to.y);
      ctx.stroke();
    } else if (brushId === 'marker') {
      ctx.globalAlpha = 0.42;
      ctx.lineCap = 'butt';
      ctx.lineWidth = Math.max(4, size * 1.5);
      ctx.beginPath();
      ctx.moveTo(from.x, from.y);
      ctx.quadraticCurveTo(ctrl.x, ctrl.y, to.x, to.y);
      ctx.stroke();
    } else if (brushId === 'oil') {
      const bristles = 5;
      for (let b = 0; b < bristles; b++) {
        const off = ((b - 2) / 2) * size * 0.36;
        ctx.globalAlpha = b % 2 === 0 ? 0.72 : 0.92;
        ctx.lineWidth = Math.max(1.5, size * 0.32);
        ctx.beginPath();
        ctx.moveTo(from.x + off, from.y - off * 0.5);
        ctx.quadraticCurveTo(ctrl.x + off, ctrl.y - off * 0.5, to.x + off, to.y - off * 0.5);
        ctx.stroke();
      }
    } else if (brushId === 'pencil' || brushId === 'charcoal' || brushId === 'chalk' || brushId === 'airbrush') {
      const steps = Math.max(1, Math.ceil(dist / Math.max(1.5, size * 0.22)));
      const spread = brushId === 'airbrush' ? size * 1.1 : brushId === 'charcoal' ? size * 0.85 : brushId === 'chalk' ? size * 0.75 : size * 0.45;
      const dots = brushId === 'airbrush' ? 14 : brushId === 'charcoal' ? 10 : 7;
      for (let s = 0; s <= steps; s++) {
        const t = s / steps;
        const px = (1 - t) * (1 - t) * from.x + 2 * (1 - t) * t * ctrl.x + t * t * to.x;
        const py = (1 - t) * (1 - t) * from.y + 2 * (1 - t) * t * ctrl.y + t * t * to.y;
        for (let k = 0; k < dots; k++) {
          const ang = Math.random() * Math.PI * 2;
          const r = Math.random() * spread;
          ctx.globalAlpha = brushId === 'airbrush' ? 0.14 : brushId === 'pencil' ? 0.42 : 0.32;
          const dotR = brushId === 'chalk' ? Math.max(1.5, size * 0.15) : Math.max(1, size * 0.12);
          if (brushId === 'chalk') {
            ctx.fillRect(px + Math.cos(ang) * r, py + Math.sin(ang) * r, dotR * 1.8, dotR);
          } else {
            ctx.beginPath();
            ctx.arc(px + Math.cos(ang) * r, py + Math.sin(ang) * r, dotR, 0, Math.PI * 2);
            ctx.fill();
          }
        }
      }
    } else if (brushId === 'heart' || brushId === 'star' || brushId === 'flower') {
      const spacing = Math.max(10, size * 1.35);
      const steps = Math.max(1, Math.floor(dist / spacing));
      for (let s = 0; s <= steps; s++) {
        const t = steps === 0 ? 1 : s / steps;
        const px = from.x + (to.x - from.x) * t;
        const py = from.y + (to.y - from.y) * t;
        const r = Math.max(6, size * 0.6);
        if (brushId === 'flower') {
          for (let k = 0; k < 5; k++) {
            const a = (2 * Math.PI * k) / 5;
            ctx.beginPath();
            ctx.arc(px + Math.cos(a) * r * 0.52, py + Math.sin(a) * r * 0.52, r * 0.42, 0, Math.PI * 2);
            ctx.fill();
          }
          ctx.fillStyle = '#FFE082';
          ctx.beginPath();
          ctx.arc(px, py, r * 0.32, 0, Math.PI * 2);
          ctx.fill();
          ctx.fillStyle = color;
        } else {
          drawShapeOnCtx(ctx, brushId, { x: px - r, y: py - r }, { x: px + r, y: py + r }, color, 2, 1, true);
        }
      }
    }
    ctx.restore();
  }

  function drawEraserSegmentSym(ctx, from, ctrl, to, size) {
    const fl = symmetryPoints(from);
    const cl = symmetryPoints(ctrl);
    const tl = symmetryPoints(to);
    ctx.save();
    ctx.strokeStyle = '#000000';
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.lineWidth = Math.max(2, size);
    if (state.eraserStyle === 'soft') {
      ctx.shadowColor = '#000000';
      ctx.shadowBlur = Math.max(5, size * 0.45);
    }
    for (let i = 0; i < fl.length; i++) {
      ctx.beginPath();
      ctx.moveTo(fl[i].x, fl[i].y);
      ctx.quadraticCurveTo(cl[i].x, cl[i].y, tl[i].x, tl[i].y);
      ctx.stroke();
    }
    ctx.restore();
  }

  function smudgeAt(layer, from, to) {
    const ctx = layer.canvas.getContext('2d');
    const r = Math.max(4, Math.round(state.brushSize * 0.55));
    const sx = Math.max(0, Math.min(state.width - r * 2, Math.round(from.x - r)));
    const sy = Math.max(0, Math.min(state.height - r * 2, Math.round(from.y - r)));
    const dx = Math.round(to.x - r);
    const dy = Math.round(to.y - r);
    ctx.save();
    ctx.globalAlpha = Math.min(0.65, state.brushOpacity * 0.55);
    if (layer.alphaLock) ctx.globalCompositeOperation = 'source-atop';
    ctx.drawImage(layer.canvas, sx, sy, r * 2, r * 2, dx, dy, r * 2, r * 2);
    ctx.restore();
  }

  function blurAt(layer, pt) {
    const ctx = layer.canvas.getContext('2d');
    const r = Math.max(6, Math.round(state.brushSize * 0.65));
    const sx = Math.max(0, Math.round(pt.x - r));
    const sy = Math.max(0, Math.round(pt.y - r));
    const sw = Math.min(state.width - sx, r * 2);
    const sh = Math.min(state.height - sy, r * 2);
    if (sw < 2 || sh < 2) return;
    ctx.save();
    ctx.filter = 'blur(3px)';
    ctx.globalAlpha = Math.min(0.8, state.brushOpacity * 0.7);
    ctx.drawImage(layer.canvas, sx, sy, sw, sh, sx, sy, sw, sh);
    ctx.restore();
  }

  function commitOverlayToLayer(layer, overlay, opacity, isEraser) {
    const ctx = layer.canvas.getContext('2d');
    if (!state.selectionMask) {
      ctx.save();
      ctx.globalAlpha = opacity;
      if (isEraser) ctx.globalCompositeOperation = 'destination-out';
      else if (layer.alphaLock) ctx.globalCompositeOperation = 'source-atop';
      ctx.drawImage(overlay, 0, 0);
      ctx.restore();
      return;
    }
    // Apply masked to selection
    const masked = createLayerCanvas(state.width, state.height);
    const mctx = masked.getContext('2d');
    mctx.drawImage(overlay, 0, 0);
    const img = mctx.getImageData(0, 0, state.width, state.height);
    const d = img.data;
    const mask = state.selectionMask;
    for (let i = 0; i < mask.length; i++) {
      if (!mask[i]) d[i * 4 + 3] = 0;
    }
    mctx.putImageData(img, 0, 0);
    ctx.save();
    ctx.globalAlpha = opacity;
    if (isEraser) ctx.globalCompositeOperation = 'destination-out';
    else if (layer.alphaLock) ctx.globalCompositeOperation = 'source-atop';
    ctx.drawImage(masked, 0, 0);
    ctx.restore();
  }

  // ==================== FORMAS INTELIGENTES (HOLD-TO-SNAP) ====================

  function analyzeSmartShape(pts) {
    if (pts.length < 8) return null;
    let pathLen = 0, minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity;
    for (let i = 0; i < pts.length; i++) {
      const p = pts[i];
      if (p.x < minX) minX = p.x;
      if (p.y < minY) minY = p.y;
      if (p.x > maxX) maxX = p.x;
      if (p.y > maxY) maxY = p.y;
      if (i > 0) pathLen += Math.hypot(p.x - pts[i - 1].x, p.y - pts[i - 1].y);
    }
    if (pathLen < 36) return null;
    const first = pts[0], last = pts[pts.length - 1];
    const chord = Math.hypot(last.x - first.x, last.y - first.y);
    const boxW = Math.max(1, maxX - minX), boxH = Math.max(1, maxY - minY);
    const boxDiag = Math.hypot(boxW, boxH);

    // 1. Line
    if (chord > 32 && chord / pathLen > 0.84) {
      let maxDev = 0;
      const dx = last.x - first.x, dy = last.y - first.y;
      for (const p of pts) {
        const dist = Math.abs(dy * p.x - dx * p.y + last.x * first.y - last.y * first.x) / chord;
        if (dist > maxDev) maxDev = dist;
      }
      if (maxDev <= Math.max(14, chord * 0.11)) {
        return { kind: 'line', label: 'Linha perfeita', start: { ...first }, end: { ...last } };
      }
    }

    // 2. Closed: Circle / Ellipse / Rectangle
    if (boxDiag > 42 && chord < Math.max(42, boxDiag * 0.34) && boxW > 18 && boxH > 18) {
      const cx = (minX + maxX) * 0.5, cy = (minY + maxY) * 0.5;
      const rx = boxW * 0.5, ry = boxH * 0.5;
      let ellErr = 0, rectErr = 0;
      for (const p of pts) {
        const nx = (p.x - cx) / rx, ny = (p.y - cy) / ry;
        ellErr += Math.abs(Math.hypot(nx, ny) - 1);
        rectErr += Math.min(Math.abs(p.x - minX) / rx, Math.abs(maxX - p.x) / rx, Math.abs(p.y - minY) / ry, Math.abs(maxY - p.y) / ry);
      }
      ellErr /= pts.length;
      rectErr /= pts.length;
      if (rectErr < ellErr * 0.92) {
        return { kind: 'rect', label: 'Retângulo perfeito', start: { x: minX, y: minY }, end: { x: maxX, y: maxY } };
      }
      if (ellErr < 0.36) {
        const aspect = boxW / boxH;
        if (aspect >= 0.8 && aspect <= 1.25) {
          const r = (rx + ry) * 0.5;
          return { kind: 'ellipse', label: 'Círculo perfeito', start: { x: cx - r, y: cy - r }, end: { x: cx + r, y: cy + r } };
        }
        return { kind: 'ellipse', label: 'Elipse perfeita', start: { x: minX, y: minY }, end: { x: maxX, y: maxY } };
      }
    }
    return null;
  }

  function trySnapSmartShape() {
    if (!isDrawing || !state.smartShapes || state.tool !== 'brush') return;
    const det = analyzeSmartShape(smartPoints);
    if (!det) return;
    snappedSmartShape = det;
    strokeCtx.clearRect(0, 0, state.width, state.height);
    drawShapeOnCtx(strokeCtx, det.kind, det.start, det.end, state.color, state.brushSize, 1, false);
    showToast(`Forma inteligente: ${det.label}!`);
    renderMainCanvas();
  }

  // ==================== SHAPES, TEXT, STICKER, FRAMES, TRANSFORM ====================

  function drawShapeOnCtx(ctx, kind, start, end, color, strokeWidth, opacity, filled) {
    ctx.save();
    ctx.globalAlpha = opacity;
    ctx.strokeStyle = color;
    ctx.fillStyle = color;
    ctx.lineWidth = Math.max(2, strokeWidth);
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';

    const left = Math.min(start.x, end.x), right = Math.max(start.x, end.x);
    const top = Math.min(start.y, end.y), bottom = Math.max(start.y, end.y);
    const w = Math.max(2, right - left), h = Math.max(2, bottom - top);
    const cx = (left + right) * 0.5, cy = (top + bottom) * 0.5;

    ctx.beginPath();
    if (kind === 'line') {
      ctx.moveTo(start.x, start.y); ctx.lineTo(end.x, end.y); ctx.stroke(); ctx.restore(); return;
    } else if (kind === 'rect') {
      ctx.rect(left, top, w, h);
    } else if (kind === 'ellipse') {
      ctx.ellipse(cx, cy, w * 0.5, h * 0.5, 0, 0, Math.PI * 2);
    } else if (kind === 'triangle') {
      ctx.moveTo(cx, top); ctx.lineTo(right, bottom); ctx.lineTo(left, bottom); ctx.closePath();
    } else if (kind === 'star') {
      const rOut = Math.min(w, h) * 0.5, rIn = rOut * 0.44;
      for (let i = 0; i < 10; i++) {
        const r = i % 2 === 0 ? rOut : rIn;
        const a = -Math.PI / 2 + (i * Math.PI) / 5;
        const x = cx + Math.cos(a) * r, y = cy + Math.sin(a) * r;
        if (i === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
      }
      ctx.closePath();
    } else if (kind === 'heart') {
      ctx.moveTo(cx, bottom);
      ctx.bezierCurveTo(left - w * 0.2, cy + h * 0.15, left + w * 0.05, top - h * 0.15, cx, top + h * 0.3);
      ctx.bezierCurveTo(right - w * 0.05, top - h * 0.15, right + w * 0.2, cy + h * 0.15, cx, bottom);
      ctx.closePath();
    } else if (kind === 'arrow') {
      const ang = Math.atan2(end.y - start.y, end.x - start.x);
      const head = Math.max(18, strokeWidth * 2.6);
      ctx.moveTo(start.x, start.y); ctx.lineTo(end.x, end.y);
      ctx.moveTo(end.x, end.y); ctx.lineTo(end.x - head * Math.cos(ang - 0.45), end.y - head * Math.sin(ang - 0.45));
      ctx.moveTo(end.x, end.y); ctx.lineTo(end.x - head * Math.cos(ang + 0.45), end.y - head * Math.sin(ang + 0.45));
      ctx.stroke(); ctx.restore(); return;
    }
    if (filled) ctx.fill(); else ctx.stroke();
    ctx.restore();
  }

  function applyTextAt(pt) {
    const active = getActiveLayer();
    if (!active || active.locked) return showToast('Camada travada!');
    if (!state.text.content.trim()) return showToast('Digite um texto nas Opções primeiro.');
    pushUndo();
    const ov = createLayerCanvas(state.width, state.height);
    const ctx = ov.getContext('2d');
    const style = `${state.text.italic ? 'italic ' : ''}${state.text.bold ? 'bold ' : ''}${state.text.size}px ${state.text.font}`;
    ctx.font = style;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    if (state.text.outline) {
      ctx.strokeStyle = state.text.outlineColor;
      ctx.lineWidth = state.text.outlineW * 2;
      ctx.lineJoin = 'round';
      ctx.strokeText(state.text.content, pt.x, pt.y);
    }
    ctx.fillStyle = state.color;
    ctx.fillText(state.text.content, pt.x, pt.y);
    commitOverlayToLayer(active, ov, state.brushOpacity, false);
    renderMainCanvas();
    renderLayersPanel();
  }

  function applyStickerAt(pt) {
    const active = getActiveLayer();
    if (!active || active.locked) return showToast('Camada travada!');
    pushUndo();
    const ov = createLayerCanvas(state.width, state.height);
    const ctx = ov.getContext('2d');
    ctx.font = `${state.stickerSize}px "Apple Color Emoji","Segoe UI Emoji","Noto Color Emoji",sans-serif`;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(state.sticker, pt.x, pt.y);
    commitOverlayToLayer(active, ov, state.brushOpacity, false);
    renderMainCanvas();
    renderLayersPanel();
  }

  function applyFrame() {
    const active = getActiveLayer();
    if (!active || active.locked) return showToast('Camada travada!');
    pushUndo();
    const ov = createLayerCanvas(state.width, state.height);
    const ctx = ov.getContext('2d');
    ctx.strokeStyle = state.color;
    ctx.lineWidth = state.frameWidth;
    ctx.lineJoin = 'round';
    const m = state.frameMargin;
    const w = state.width - m * 2, h = state.height - m * 2;
    const gap = Math.max(14, state.frameWidth * 1.8);

    if (state.frame === 'simple') {
      ctx.strokeRect(m, m, w, h);
    } else if (state.frame === 'cute') {
      roundRectPath(ctx, m, m, w, h, 36); ctx.stroke();
      ctx.lineWidth = state.frameWidth * 0.45;
      roundRectPath(ctx, m + 16, m + 16, w - 32, h - 32, 24); ctx.stroke();
    } else if (state.frame === 'comic2h') {
      const hw = (w - gap) / 2;
      ctx.strokeRect(m, m, hw, h);
      ctx.strokeRect(m + hw + gap, m, hw, h);
    } else if (state.frame === 'comic2x2') {
      const hw = (w - gap) / 2, hh = (h - gap) / 2;
      ctx.strokeRect(m, m, hw, hh);
      ctx.strokeRect(m + hw + gap, m, hw, hh);
      ctx.strokeRect(m, m + hh + gap, hw, hh);
      ctx.strokeRect(m + hw + gap, m + hh + gap, hw, hh);
    } else if (state.frame === 'comic3v') {
      const sh = (h - gap * 2) / 3;
      for (let i = 0; i < 3; i++) ctx.strokeRect(m, m + i * (sh + gap), w, sh);
    }
    commitOverlayToLayer(active, ov, state.brushOpacity, false);
    renderMainCanvas();
    renderLayersPanel();
    showToast(`Moldura aplicada em "${active.name}"!`);
  }

  function roundRectPath(ctx, x, y, w, h, r) {
    ctx.beginPath();
    ctx.moveTo(x + r, y);
    ctx.arcTo(x + w, y, x + w, y + h, r);
    ctx.arcTo(x + w, y + h, x, y + h, r);
    ctx.arcTo(x, y + h, x, y, r);
    ctx.arcTo(x, y, x + w, y, r);
    ctx.closePath();
  }

  function buildTransformedCanvas(src, draft) {
    const out = createLayerCanvas(state.width, state.height);
    const ctx = out.getContext('2d');
    ctx.save();
    ctx.translate(state.width * 0.5 + draft.ox, state.height * 0.5 + draft.oy);
    ctx.rotate((draft.rot * Math.PI) / 180);
    ctx.scale(draft.scale, draft.scale);
    ctx.drawImage(src, -state.width * 0.5, -state.height * 0.5);
    ctx.restore();
    return out;
  }

  // ==================== SMART BUCKET, EYEDROPPER, MAGIC WAND, LASSO ====================

  function hexToRgb(hex) {
    const v = parseInt(hex.replace('#', ''), 16);
    return [(v >> 16) & 255, (v >> 8) & 255, v & 255];
  }

  function rgbToHex(r, g, b) {
    return '#' + [r, g, b].map((v) => v.toString(16).padStart(2, '0')).join('').toUpperCase();
  }

  function applySmartBucket(pt) {
    const active = getActiveLayer();
    if (!active || active.locked || !active.visible) return showToast('Camada travada ou oculta!');
    const sx = Math.round(pt.x), sy = Math.round(pt.y);
    const w = state.width, h = state.height;
    if (sx < 0 || sx >= w || sy < 0 || sy >= h) return;
    if (state.selectionMask && !state.selectionMask[sy * w + sx]) return;

    pushUndo();
    const refCanvas = createLayerCanvas(w, h);
    const rctx = refCanvas.getContext('2d');
    if (state.bucketRef === 'active') {
      rctx.drawImage(active.canvas, 0, 0);
    } else if (state.bucketRef === 'line') {
      const lineLayers = state.layers.filter((l) => l.visible && /linha|line/i.test(l.name));
      if (lineLayers.length) {
        rctx.drawImage(active.canvas, 0, 0);
        lineLayers.forEach((ll) => { if (ll.id !== active.id) rctx.drawImage(ll.canvas, 0, 0); });
      } else {
        drawLayersWithClipping(rctx, state.layers, w, h);
      }
    } else {
      drawLayersWithClipping(rctx, state.layers, w, h);
    }

    const refData = rctx.getImageData(0, 0, w, h).data;
    const tctx = active.canvas.getContext('2d');
    const dstImg = tctx.getImageData(0, 0, w, h);
    const dst = dstImg.data;
    const sIdx = (sy * w + sx) * 4;
    const sr = refData[sIdx], sg = refData[sIdx + 1], sb = refData[sIdx + 2], sa = refData[sIdx + 3];
    const tol = state.bucketTol;

    const match = (i) => {
      if (state.selectionMask && !state.selectionMask[i]) return false;
      const p = i * 4;
      const ca = refData[p + 3];
      if (sa < 18 && ca < 18) return true;
      return Math.abs(ca - sa) <= tol && Math.abs(refData[p] - sr) <= tol &&
        Math.abs(refData[p + 1] - sg) <= tol && Math.abs(refData[p + 2] - sb) <= tol;
    };

    const filled = new Uint8Array(w * h);
    const stack = [sx, sy];
    let any = false;
    while (stack.length) {
      const y = stack.pop(), x = stack.pop();
      const row = y * w;
      if (filled[row + x] || !match(row + x)) continue;
      let left = x;
      while (left > 0 && !filled[row + left - 1] && match(row + left - 1)) left--;
      let right = x;
      while (right < w - 1 && !filled[row + right + 1] && match(row + right + 1)) right++;
      let upSpan = false, dnSpan = false;
      for (let cx = left; cx <= right; cx++) {
        const idx = row + cx;
        filled[idx] = 1;
        any = true;
        if (y > 0) {
          const ok = !filled[idx - w] && match(idx - w);
          if (!upSpan && ok) { stack.push(cx, y - 1); upSpan = true; }
          else if (upSpan && !ok) upSpan = false;
        }
        if (y < h - 1) {
          const ok = !filled[idx + w] && match(idx + w);
          if (!dnSpan && ok) { stack.push(cx, y + 1); dnSpan = true; }
          else if (dnSpan && !ok) dnSpan = false;
        }
      }
    }
    if (!any) return;

    // 1px expansion under lineart anti-aliasing to avoid white halo
    let finalMask = filled;
    if (state.bucketRef !== 'active') {
      finalMask = new Uint8Array(filled);
      for (let y = 1; y < h - 1; y++) {
        const row = y * w;
        for (let x = 1; x < w - 1; x++) {
          const i = row + x;
          if (!filled[i] && (filled[i - 1] || filled[i + 1] || filled[i - w] || filled[i + w])) {
            if (!state.selectionMask || state.selectionMask[i]) finalMask[i] = 1;
          }
        }
      }
    }

    const [fr, fg, fb] = hexToRgb(state.color);
    const fa = state.brushOpacity;
    for (let i = 0; i < finalMask.length; i++) {
      if (!finalMask[i]) continue;
      const p = i * 4;
      const da = dst[p + 3] / 255;
      if (active.alphaLock && da <= 0.004) continue;
      const outA = active.alphaLock ? da : Math.min(1, fa + da * (1 - fa));
      if (outA <= 0.004) continue;
      dst[p] = Math.round(active.alphaLock ? fr * fa + dst[p] * (1 - fa) : (fr * fa + dst[p] * da * (1 - fa)) / outA);
      dst[p + 1] = Math.round(active.alphaLock ? fg * fa + dst[p + 1] * (1 - fa) : (fg * fa + dst[p + 1] * da * (1 - fa)) / outA);
      dst[p + 2] = Math.round(active.alphaLock ? fb * fa + dst[p + 2] * (1 - fa) : (fb * fa + dst[p + 2] * da * (1 - fa)) / outA);
      dst[p + 3] = Math.round(outA * 255);
    }
    tctx.putImageData(dstImg, 0, 0);
    renderMainCanvas();
    renderLayersPanel();
  }

  function applyEyedropper(pt) {
    const comp = compositeProject(false);
    const x = Math.max(0, Math.min(state.width - 1, Math.round(pt.x)));
    const y = Math.max(0, Math.min(state.height - 1, Math.round(pt.y)));
    const d = comp.getContext('2d').getImageData(x, y, 1, 1).data;
    const hex = d[3] < 10 ? '#FFFFFF' : rgbToHex(d[0], d[1], d[2]);
    setColor(hex);
    showToast(`Cor capturada: ${hex}`);
  }

  function buildSelectionOverlay(mask) {
    const c = createLayerCanvas(state.width, state.height);
    const ctx = c.getContext('2d');
    const img = ctx.createImageData(state.width, state.height);
    const d = img.data;
    const w = state.width, h = state.height;
    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        const i = y * w + x;
        if (!mask[i]) continue;
        const p = i * 4;
        const edge = x === 0 || x === w - 1 || y === 0 || y === h - 1 ||
          !mask[i - 1] || !mask[i + 1] || !mask[i - w] || !mask[i + w];
        if (edge) {
          const dash = ((x + y) >> 3) & 1;
          d[p] = dash ? 224 : 255; d[p + 1] = dash ? 76 : 255; d[p + 2] = dash ? 138 : 255; d[p + 3] = 240;
        } else {
          d[p] = 125; d[p + 1] = 92; d[p + 2] = 230; d[p + 3] = 36;
        }
      }
    }
    ctx.putImageData(img, 0, 0);
    return c;
  }

  function applyMagicWand(pt) {
    const sx = Math.round(pt.x), sy = Math.round(pt.y);
    const w = state.width, h = state.height;
    if (sx < 0 || sx >= w || sy < 0 || sy >= h) return;
    const ref = createLayerCanvas(w, h);
    drawLayersWithClipping(ref.getContext('2d'), state.layers, w, h);
    const data = ref.getContext('2d').getImageData(0, 0, w, h).data;
    const sIdx = (sy * w + sx) * 4;
    const sr = data[sIdx], sg = data[sIdx + 1], sb = data[sIdx + 2], sa = data[sIdx + 3];
    const tol = state.wandTol;
    const mask = new Uint8Array(w * h);
    const match = (i) => {
      const p = i * 4;
      if (sa < 15 && data[p + 3] < 15) return true;
      return Math.abs(data[p + 3] - sa) <= tol && Math.abs(data[p] - sr) <= tol &&
        Math.abs(data[p + 1] - sg) <= tol && Math.abs(data[p + 2] - sb) <= tol;
    };
    const stack = [sx, sy];
    let any = false;
    while (stack.length) {
      const y = stack.pop(), x = stack.pop();
      const row = y * w;
      if (mask[row + x] || !match(row + x)) continue;
      let left = x; while (left > 0 && !mask[row + left - 1] && match(row + left - 1)) left--;
      let right = x; while (right < w - 1 && !mask[row + right + 1] && match(row + right + 1)) right++;
      let up = false, dn = false;
      for (let cx = left; cx <= right; cx++) {
        const i = row + cx;
        mask[i] = 1; any = true;
        if (y > 0) { const ok = !mask[i - w] && match(i - w); if (!up && ok) { stack.push(cx, y - 1); up = true; } else if (up && !ok) up = false; }
        if (y < h - 1) { const ok = !mask[i + w] && match(i + w); if (!dn && ok) { stack.push(cx, y + 1); dn = true; } else if (dn && !ok) dn = false; }
      }
    }
    setSelection(any ? mask : null);
    showToast(any ? 'Área selecionada pela Varinha!' : 'Nenhuma área selecionada.');
  }

  function applyLasso(pts) {
    if (pts.length < 3) return;
    const tmp = createLayerCanvas(state.width, state.height);
    const ctx = tmp.getContext('2d');
    ctx.fillStyle = '#000';
    ctx.beginPath();
    ctx.moveTo(pts[0].x, pts[0].y);
    for (let i = 1; i < pts.length; i++) ctx.lineTo(pts[i].x, pts[i].y);
    ctx.closePath();
    ctx.fill();
    const d = ctx.getImageData(0, 0, state.width, state.height).data;
    const mask = new Uint8Array(state.width * state.height);
    let any = false;
    for (let i = 0; i < mask.length; i++) {
      if (d[i * 4 + 3] > 128) { mask[i] = 1; any = true; }
    }
    setSelection(any ? mask : null);
    showToast(any ? 'Seleção por Laço criada!' : 'Desenhe uma área fechada com o Laço.');
  }

  function setSelection(mask) {
    state.selectionMask = mask;
    state.selectionCanvas = mask ? buildSelectionOverlay(mask) : null;
    document.getElementById('selectionBar').classList.toggle('hidden', !mask);
    renderMainCanvas();
    if (state.activeDockTab === 'options') renderOptionsPanel();
  }

  // ==================== IMAGE FILTERS & IBISPAINT 3-SLIDER EXTRACT LINEART ====================

  function extractLineartCanvas(srcCanvas, whitePct, blackPct, midPct) {
    const w = srcCanvas.width, h = srcCanvas.height;
    const out = createLayerCanvas(w, h);
    const sdata = srcCanvas.getContext('2d').getImageData(0, 0, w, h).data;
    const oimg = out.getContext('2d').createImageData(w, h);
    const od = oimg.data;

    const b = Math.min(0.9, Math.max(0, blackPct / 100));
    const wPt = Math.min(1, Math.max(b + 0.03, whitePct / 100));
    const span = Math.max(0.03, wPt - b);
    const midNorm = Math.min(0.95, Math.max(0.05, midPct / 100));
    const gamma = Math.min(5, Math.max(0.2, Math.log(0.5) / Math.log(1 - midNorm)));

    const lut = new Uint8Array(256);
    for (let v = 0; v < 256; v++) {
      const n = v / 255;
      const lv = n <= b ? 0 : n >= wPt ? 1 : Math.pow((n - b) / span, gamma);
      const a = Math.round((1 - lv) * 255);
      lut[v] = a < 10 ? 0 : a;
    }

    for (let i = 0; i < w * h; i++) {
      const p = i * 4;
      const sa = sdata[p + 3];
      if (sa < 8) continue;
      let lum;
      if (sa === 255) {
        lum = (77 * sdata[p] + 150 * sdata[p + 1] + 29 * sdata[p + 2]) >> 8;
      } else {
        const af = sa / 255;
        const r = sdata[p] * af + 255 * (1 - af);
        const g = sdata[p + 1] * af + 255 * (1 - af);
        const bl = sdata[p + 2] * af + 255 * (1 - af);
        lum = Math.round(0.299 * r + 0.587 * g + 0.114 * bl);
      }
      const oa = lut[Math.min(255, Math.max(0, lum))];
      if (oa > 0) {
        od[p] = 20; od[p + 1] = 16; od[p + 2] = 26; od[p + 3] = oa;
      }
    }
    out.getContext('2d').putImageData(oimg, 0, 0);
    return out;
  }

  function removeBackgroundCanvas(srcCanvas, tol, softEdge) {
    const w = srcCanvas.width, h = srcCanvas.height;
    const out = createLayerCanvas(w, h);
    const octx = out.getContext('2d');
    octx.drawImage(srcCanvas, 0, 0);
    const img = octx.getImageData(0, 0, w, h);
    const d = img.data;
    // Sample dominant border color
    const bins = new Map();
    const addSample = (x, y) => {
      const p = (y * w + x) * 4;
      if (d[p + 3] < 20) return;
      const key = `${d[p] >> 4},${d[p + 1] >> 4},${d[p + 2] >> 4}`;
      bins.set(key, (bins.get(key) || 0) + 1);
    };
    for (let x = 0; x < w; x += Math.max(1, Math.floor(w / 24))) { addSample(x, 0); addSample(x, h - 1); }
    for (let y = 0; y < h; y += Math.max(1, Math.floor(h / 24))) { addSample(0, y); addSample(w - 1, y); }
    let bestKey = '15,15,15', bestCnt = -1;
    bins.forEach((cnt, k) => { if (cnt > bestCnt) { bestCnt = cnt; bestKey = k; } });
    const [br, bg, bb] = bestKey.split(',').map((v) => Number(v) * 16 + 8);
    const tolSq = tol * tol * 3;
    const visited = new Uint8Array(w * h);
    const removed = new Uint8Array(w * h);
    const isBg = (i) => {
      const p = i * 4;
      if (d[p + 3] < 15) return true;
      const dr = d[p] - br, dg = d[p + 1] - bg, db = d[p + 2] - bb;
      return dr * dr + dg * dg + db * db <= tolSq;
    };
    const queue = [];
    const push = (i) => { if (!visited[i] && isBg(i)) { visited[i] = 1; removed[i] = 1; queue.push(i); } };
    for (let x = 0; x < w; x++) { push(x); push((h - 1) * w + x); }
    for (let y = 0; y < h; y++) { push(y * w); push(y * w + w - 1); }
    let head = 0;
    while (head < queue.length) {
      const idx = queue[head++];
      const x = idx % w, y = (idx - x) / w;
      if (x > 0) push(idx - 1);
      if (x < w - 1) push(idx + 1);
      if (y > 0) push(idx - w);
      if (y < h - 1) push(idx + w);
    }
    for (let i = 0; i < removed.length; i++) {
      if (removed[i]) d[i * 4 + 3] = 0;
    }
    if (softEdge) {
      for (let y = 1; y < h - 1; y++) {
        for (let x = 1; x < w - 1; x++) {
          const i = y * w + x;
          if (!removed[i] && (removed[i - 1] || removed[i + 1] || removed[i - w] || removed[i + w])) {
            d[i * 4 + 3] = Math.round(d[i * 4 + 3] * 0.55);
          }
        }
      }
    }
    octx.putImageData(img, 0, 0);
    return out;
  }

  function applyColorFilterCanvas(srcCanvas, brightness, contrast, saturation, hue) {
    const out = createLayerCanvas(srcCanvas.width, srcCanvas.height);
    const ctx = out.getContext('2d');
    ctx.filter = `brightness(${100 + brightness}%) contrast(${100 + contrast}%) saturate(${100 + saturation}%) hue-rotate(${hue}deg)`;
    ctx.drawImage(srcCanvas, 0, 0);
    return out;
  }

  function applyBlurFilterCanvas(srcCanvas, radius) {
    const out = createLayerCanvas(srcCanvas.width, srcCanvas.height);
    const ctx = out.getContext('2d');
    ctx.filter = `blur(${radius}px)`;
    ctx.drawImage(srcCanvas, 0, 0);
    return out;
  }

  function applyPixelateCanvas(srcCanvas, block) {
    const w = srcCanvas.width, h = srcCanvas.height;
    const sw = Math.max(1, Math.round(w / block)), sh = Math.max(1, Math.round(h / block));
    const small = createLayerCanvas(sw, sh);
    small.getContext('2d').drawImage(srcCanvas, 0, 0, sw, sh);
    const out = createLayerCanvas(w, h);
    const octx = out.getContext('2d');
    octx.imageSmoothingEnabled = false;
    octx.drawImage(small, 0, 0, w, h);
    return out;
  }

  function applyOutlineCanvas(srcCanvas, color, thickness) {
    const w = srcCanvas.width, h = srcCanvas.height;
    const out = createLayerCanvas(w, h);
    const ctx = out.getContext('2d');
    const sil = createLayerCanvas(w, h);
    const sctx = sil.getContext('2d');
    sctx.drawImage(srcCanvas, 0, 0);
    sctx.globalCompositeOperation = 'source-in';
    sctx.fillStyle = color;
    sctx.fillRect(0, 0, w, h);
    const steps = 16;
    for (let i = 0; i < steps; i++) {
      const a = (2 * Math.PI * i) / steps;
      ctx.drawImage(sil, Math.cos(a) * thickness, Math.sin(a) * thickness);
    }
    ctx.drawImage(srcCanvas, 0, 0);
    return out;
  }

  function applyInvertCanvas(srcCanvas) {
    const out = createLayerCanvas(srcCanvas.width, srcCanvas.height);
    const ctx = out.getContext('2d');
    ctx.drawImage(srcCanvas, 0, 0);
    const img = ctx.getImageData(0, 0, out.width, out.height);
    const d = img.data;
    for (let i = 0; i < d.length; i += 4) {
      if (d[i + 3] === 0) continue;
      d[i] = 255 - d[i]; d[i + 1] = 255 - d[i + 1]; d[i + 2] = 255 - d[i + 2];
    }
    ctx.putImageData(img, 0, 0);
    return out;
  }

  // ==================== PHOTO IMPORT -> "EXTRAIR DESENHO DE LINHA?" FLOW ====================

  function handleImportedImageFile(file) {
    if (!file) return;
    const url = URL.createObjectURL(file);
    const img = new Image();
    img.onload = () => {
      URL.revokeObjectURL(url);
      // Fit into canvas (max 2048px safe)
      const fitted = createLayerCanvas(state.width, state.height);
      const fctx = fitted.getContext('2d');
      const sc = Math.min(state.width / img.width, state.height / img.height);
      const dw = img.width * sc, dh = img.height * sc;
      fctx.drawImage(img, (state.width - dw) * 0.5, (state.height - dh) * 0.5, dw, dh);
      openAskExtractLineartModal(fitted);
    };
    img.onerror = () => { URL.revokeObjectURL(url); showToast('Não foi possível abrir a foto.'); };
    img.src = url;
  }

  function openAskExtractLineartModal(fittedCanvas) {
    openModal(`
      <div class="modal-head">
        <h2>✏️ Extrair desenho de linha?</h2>
        <button class="mini-btn" id="mClose">✕</button>
      </div>
      <div class="preview-box checker-bg"><img id="askImgPreview" alt="Prévia da foto" /></div>
      <p style="margin:0;font-size:13px;color:var(--muted);">
        Se você importou um desenho feito no papel, escolha <strong>"Sim, extrair linhas"</strong> para remover o papel branco e criar automaticamente a camada <strong>Pintura</strong> logo abaixo da <strong>Linha</strong>!
      </p>
      <div class="modal-actions" style="flex-direction:column;">
        <button id="btnAskYes" class="pill-btn primary-solid" style="width:100%;">✏️ Sim, extrair linhas</button>
        <button id="btnAskNo" class="pill-btn" style="width:100%;">🖼️ Não, manter foto original</button>
      </div>
    `);
    document.getElementById('askImgPreview').src = fittedCanvas.toDataURL('image/png');
    document.getElementById('mClose').onclick = closeModal;
    document.getElementById('btnAskYes').onclick = () => openExtractLineartLevelsModal(fittedCanvas, true);
    document.getElementById('btnAskNo').onclick = () => {
      pushUndo();
      const layer = makeLayer(`Foto ${state.layers.length + 1}`);
      layer.canvas.getContext('2d').drawImage(fittedCanvas, 0, 0);
      state.layers.push(layer);
      state.activeLayerId = layer.id;
      closeModal();
      renderAllUI();
      renderMainCanvas();
      showToast('Foto adicionada como camada!');
    };
  }

  function openExtractLineartLevelsModal(sourceCanvas, isFromImport = false) {
    // Downscale preview for instant smooth slider updates
    const maxPrev = 480;
    const sc = Math.min(1, maxPrev / Math.max(sourceCanvas.width, sourceCanvas.height));
    const small = createLayerCanvas(Math.max(1, Math.round(sourceCanvas.width * sc)), Math.max(1, Math.round(sourceCanvas.height * sc)));
    small.getContext('2d').drawImage(sourceCanvas, 0, 0, small.width, small.height);

    openModal(`
      <div class="modal-head">
        <h2>✏️ Extrair desenho de linha</h2>
        <button class="mini-btn" id="mClose">✕</button>
      </div>
      <div class="preview-box checker-bg"><canvas id="linePreviewCanvas"></canvas></div>
      <div class="help-banner">Diminua o Branco até o papel ficar branco puro; aumente o Preto se a linha estiver fraca.</div>
      <div class="slider-row">
        <div class="slider-head"><span>Branco (remove papel)</span><strong id="lblW">78%</strong></div>
        <input type="range" id="slWhite" min="15" max="100" value="78" />
      </div>
      <div class="slider-row">
        <div class="slider-head"><span>Preto (reforça linha)</span><strong id="lblB">20%</strong></div>
        <input type="range" id="slBlack" min="0" max="85" value="20" />
      </div>
      <div class="slider-row">
        <div class="slider-head"><span>Médio (equilíbrio)</span><strong id="lblM">50%</strong></div>
        <input type="range" id="slMid" min="10" max="90" value="50" />
      </div>
      <div class="modal-actions">
        <button id="btnLineCancel" class="pill-btn">✕ Cancelar</button>
        <button id="btnLineConfirm" class="pill-btn primary-solid" style="flex:1;">✓ Confirmar</button>
      </div>
    `);

    const prevCanvas = document.getElementById('linePreviewCanvas');
    const slW = document.getElementById('slWhite');
    const slB = document.getElementById('slBlack');
    const slM = document.getElementById('slMid');

    const updatePreview = () => {
      let wv = Number(slW.value), bv = Number(slB.value), mv = Number(slM.value);
      if (wv < bv + 5) { wv = bv + 5; slW.value = wv; }
      document.getElementById('lblW').textContent = `${wv}%`;
      document.getElementById('lblB').textContent = `${bv}%`;
      document.getElementById('lblM').textContent = `${mv}%`;
      const res = extractLineartCanvas(small, wv, bv, mv);
      prevCanvas.width = res.width;
      prevCanvas.height = res.height;
      prevCanvas.getContext('2d').drawImage(res, 0, 0);
    };
    slW.oninput = updatePreview;
    slB.oninput = updatePreview;
    slM.oninput = updatePreview;
    updatePreview();

    document.getElementById('mClose').onclick = closeModal;
    document.getElementById('btnLineCancel').onclick = closeModal;
    document.getElementById('btnLineConfirm').onclick = () => {
      const wv = Number(slW.value), bv = Number(slB.value), mv = Number(slM.value);
      pushUndo();
      const lineCanvas = extractLineartCanvas(sourceCanvas, wv, bv, mv);
      const paintLayer = makeLayer('Pintura');
      const lineLayer = makeLayer('Linha');
      lineLayer.canvas.getContext('2d').drawImage(lineCanvas, 0, 0);
      if (isFromImport && state.layers.length === 1 && isCanvasBlank(state.layers[0].canvas)) {
        state.layers = [paintLayer, lineLayer];
      } else {
        state.layers.push(paintLayer, lineLayer);
      }
      state.activeLayerId = paintLayer.id;
      state.tool = 'brush';
      state.bucketRef = 'line';
      closeModal();
      renderAllUI();
      renderMainCanvas();
      showToast('Pinte na camada Pintura, abaixo da Linha!');
    };
  }

  function isCanvasBlank(canvas) {
    const d = canvas.getContext('2d').getImageData(0, 0, canvas.width, canvas.height).data;
    for (let i = 3; i < d.length; i += 64) if (d[i] > 0) return false;
    return true;
  }

  // ==================== POINTER EVENTS ON MAIN CANVAS ====================

  function setColor(hex) {
    state.color = hex.toUpperCase();
    state.recentColors = [state.color, ...state.recentColors.filter((c) => c !== state.color)].slice(0, 12);
    renderBottomBar();
    if (state.activeDockTab === 'color') renderColorPanel();
    if (state.activeDockTab === 'brushes') renderBrushesPanel();
  }

  mainCanvas.addEventListener('pointerdown', (e) => {
    if(e.pointerType==='touch'){
      pinchPointers.set(e.pointerId,{x:e.clientX,y:e.clientY});
      if(pinchPointers.size===2){
        isPinching=true; isDrawing=false; isPanning=false;
        const p=[...pinchPointers.values()];
        pinchDist=Math.hypot(p[0].x-p[1].x,p[0].y-p[1].y);
        pinchMid={x:(p[0].x+p[1].x)/2,y:(p[0].y+p[1].y)/2};
        try{mainCanvas.setPointerCapture(e.pointerId);}catch(err){}
        return;
      }
      if(pinchPointers.size>2) return;
    }
    if(isPinching) return;
    e.preventDefault();
    mainCanvas.setPointerCapture(e.pointerId);
    lastClientX = e.clientX;
    lastClientY = e.clientY;

    // Middle click or Space pan
    if (e.button === 1 || (e.button === 0 && e.altKey)) {
      if (!state.zoomLocked) isPanning = true;
      return;
    }

    const pt = clientToCanvas(e.clientX, e.clientY);

    if (state.tool === 'transform') {
      if (!state.transformDraft) state.transformDraft = { ox: 0, oy: 0, scale: 1, rot: 0 };
      isDraggingTransform = true;
      prevPt = pt;
      return;
    }
    if (state.tool === 'bucket') return applySmartBucket(pt);
    if (state.tool === 'eyedropper') return applyEyedropper(pt);
    if (state.tool === 'text') return applyTextAt(pt);
    if (state.tool === 'sticker') return applyStickerAt(pt);
    if (state.tool === 'wand') return applyMagicWand(pt);
    if (state.tool === 'frame') return;

    if (state.tool === 'lasso') {
      isDraggingLasso = true;
      lassoPoints = [pt];
      renderMainCanvas();
      return;
    }

    const active = getActiveLayer();
    if (!active || active.locked || !active.visible) {
      return showToast(active && active.locked ? `Camada "${active.name}" está travada!` : 'Camada oculta!');
    }

    if (state.tool === 'shape') {
      isDraggingShape = true;
      shapeStart = { ...pt };
      shapeEnd = { ...pt };
      renderMainCanvas();
      return;
    }

    if (state.symmetry === 'straight' && (state.tool === 'brush' || state.tool === 'eraser')) {
      isStraightPreview = true;
      shapeStart = { ...pt };
      shapeEnd = { ...pt };
      renderMainCanvas();
      return;
    }

    // Brush / Eraser / Smudge / Blur
    pushUndo();
    isDrawing = true;
    prevPt = { ...pt };
    lastMid = { ...pt };
    smoothPt = { ...pt };
    snappedSmartShape = null;
    smartPoints = [{ ...pt }];
    clearTimeout(smartHoldTimer);

    prepareSplitCache();
    strokeCtx.clearRect(0, 0, state.width, state.height);

    if (state.tool === 'blur') {
      blurAt(active, pt);
    } else if (state.tool === 'eraser') {
      drawEraserSegmentSym(strokeCtx, pt, pt, { x: pt.x + 0.1, y: pt.y + 0.1 }, state.eraserSize);
    } else if (state.tool === 'brush') {
      drawBrushSegmentSym(strokeCtx, state.brush, pt, pt, { x: pt.x + 0.1, y: pt.y + 0.1 }, state.color, state.brushSize);
    }
    renderMainCanvas();
  });

  mainCanvas.addEventListener('pointermove', (e) => {
    if(e.pointerType==='touch' && pinchPointers.has(e.pointerId)){
      pinchPointers.set(e.pointerId,{x:e.clientX,y:e.clientY});
      if(isPinching && pinchPointers.size>=2){
        const p=[...pinchPointers.values()].slice(0,2);
        const dist=Math.hypot(p[0].x-p[1].x,p[0].y-p[1].y);
        const mid={x:(p[0].x+p[1].x)/2,y:(p[0].y+p[1].y)/2};
        if(pinchDist>0 && pinchMid){
          if(state.zoomLocked){
            state.panX+=mid.x-pinchMid.x; state.panY+=mid.y-pinchMid.y;
          } else {
            const rect=mainCanvas.getBoundingClientRect();
            const oldZoom=state.zoom;
            const newZoom=Math.max(.1,Math.min(16,oldZoom*dist/pinchDist));
            const ratio=newZoom/oldZoom;
            const cx=rect.width*.5+state.panX, cy=rect.height*.5+state.panY;
            state.panX=(mid.x-rect.left)-rect.width*.5-((pinchMid.x-rect.left)-cx)*ratio;
            state.panY=(mid.y-rect.top)-rect.height*.5-((pinchMid.y-rect.top)-cy)*ratio;
            state.zoom=newZoom;
          }
          renderMainCanvas();
        }
        pinchDist=dist; pinchMid=mid;
      }
      return;
    }
    if(isPinching) return;
    if (isPanning && !state.zoomLocked) {
      state.panX += e.clientX - lastClientX;
      state.panY += e.clientY - lastClientY;
      lastClientX = e.clientX;
      lastClientY = e.clientY;
      renderMainCanvas();
      return;
    }

    const pt = clientToCanvas(e.clientX, e.clientY);

    if (isDraggingTransform && state.transformDraft) {
      state.transformDraft.ox += pt.x - prevPt.x;
      state.transformDraft.oy += pt.y - prevPt.y;
      prevPt = pt;
      renderMainCanvas();
      return;
    }
    if (isDraggingShape || isStraightPreview) {
      shapeEnd = { ...pt };
      renderMainCanvas();
      return;
    }
    if (isDraggingLasso) {
      const last = lassoPoints[lassoPoints.length - 1];
      if (!last || Math.hypot(pt.x - last.x, pt.y - last.y) > 5) {
        lassoPoints.push(pt);
        renderMainCanvas();
      }
      return;
    }
    if (!isDrawing) return;

    if (snappedSmartShape) {
      if (snappedSmartShape.kind === 'line') {
        snappedSmartShape.end = { ...pt };
        strokeCtx.clearRect(0, 0, state.width, state.height);
        drawShapeOnCtx(strokeCtx, 'line', snappedSmartShape.start, snappedSmartShape.end, state.color, state.brushSize, 1, false);
        renderMainCanvas();
      }
      return;
    }

    const active = getActiveLayer();
    if (!active) return;

    const alpha = 1 - state.stabilizer * 0.082;
    smoothPt.x += (pt.x - smoothPt.x) * alpha;
    smoothPt.y += (pt.y - smoothPt.y) * alpha;
    if (Math.hypot(smoothPt.x - prevPt.x, smoothPt.y - prevPt.y) < 1) return;

    const mid = { x: (prevPt.x + smoothPt.x) * 0.5, y: (prevPt.y + smoothPt.y) * 0.5 };
    if (smartPoints.length < 400) smartPoints.push({ ...smoothPt });

    if (state.tool === 'smudge') {
      smudgeAt(active, prevPt, smoothPt);
    } else if (state.tool === 'blur') {
      blurAt(active, smoothPt);
    } else if (state.tool === 'eraser') {
      drawEraserSegmentSym(strokeCtx, lastMid, prevPt, mid, state.eraserSize);
    } else {
      drawBrushSegmentSym(strokeCtx, state.brush, lastMid, prevPt, mid, state.color, state.brushSize);
    }

    prevPt = { ...smoothPt };
    lastMid = mid;

    if (state.smartShapes && state.tool === 'brush') {
      if (Math.hypot(e.clientX - lastClientX, e.clientY - lastClientY) > 6) {
        lastClientX = e.clientX;
        lastClientY = e.clientY;
        clearTimeout(smartHoldTimer);
        smartHoldTimer = setTimeout(trySnapSmartShape, 440);
      }
    }
    renderMainCanvas();
  });

  function finishPointer(e) {
    if(e && e.pointerType==='touch'){
      pinchPointers.delete(e.pointerId);
      if(isPinching){
        if(pinchPointers.size<2){isPinching=false; pinchDist=0; pinchMid=null;}
        isDrawing=false; isPanning=false;
        return;
      }
    }
    clearTimeout(smartHoldTimer);
    isPanning = false;
    isDraggingTransform = false;

    if (isDraggingShape) {
      isDraggingShape = false;
      const active = getActiveLayer();
      if (active && !active.locked) {
        pushUndo();
        const ov = createLayerCanvas(state.width, state.height);
        drawShapeOnCtx(ov.getContext('2d'), state.shape, shapeStart, shapeEnd, state.color, state.brushSize, 1, state.shapeFilled);
        commitOverlayToLayer(active, ov, state.brushOpacity, false);
      }
      renderMainCanvas();
      renderLayersPanel();
    }

    if (isStraightPreview) {
      isStraightPreview = false;
      const active = getActiveLayer();
      if (active && !active.locked) {
        pushUndo();
        strokeCtx.clearRect(0, 0, state.width, state.height);
        const mid = { x: (shapeStart.x + shapeEnd.x) * 0.5, y: (shapeStart.y + shapeEnd.y) * 0.5 };
        if (state.tool === 'eraser') drawEraserSegmentSym(strokeCtx, shapeStart, mid, shapeEnd, state.eraserSize);
        else drawBrushSegmentSym(strokeCtx, state.brush, shapeStart, mid, shapeEnd, state.color, state.brushSize);
        commitOverlayToLayer(active, strokeOverlay, state.tool === 'eraser' ? state.eraserOpacity : state.brushOpacity, state.tool === 'eraser');
        strokeCtx.clearRect(0, 0, state.width, state.height);
      }
      renderMainCanvas();
      renderLayersPanel();
    }

    if (isDraggingLasso) {
      isDraggingLasso = false;
      applyLasso(lassoPoints);
      lassoPoints = [];
      renderMainCanvas();
    }

    if (isDrawing) {
      isDrawing = false;
      const active = getActiveLayer();
      if (active && state.tool !== 'smudge' && state.tool !== 'blur') {
        commitOverlayToLayer(active, strokeOverlay, state.tool === 'eraser' ? state.eraserOpacity : state.brushOpacity, state.tool === 'eraser');
        strokeCtx.clearRect(0, 0, state.width, state.height);
      }
      snappedSmartShape = null;
      splitCacheReady = false;
      renderMainCanvas();
      renderLayersPanel();
    }
  }

  mainCanvas.addEventListener('pointerup', finishPointer);
  mainCanvas.addEventListener('pointercancel', finishPointer);
  mainCanvas.addEventListener('wheel', (e) => {
    if (state.zoomLocked) return;
    e.preventDefault();
    const factor = e.deltaY < 0 ? 1.12 : 0.89;
    state.zoom = Math.min(8, Math.max(0.25, state.zoom * factor));
    document.getElementById('btnZoomReset').textContent = `${Math.round(state.zoom * 100)}%`;
    renderMainCanvas();
  }, { passive: false });

  // ==================== UI RENDERERS ====================

  function renderAllUI() {
    renderToolRail();
    renderLayersPanel();
    renderBrushesPanel();
    renderColorPanel();
    renderOptionsPanel();
    renderBottomBar();
    updateHistoryButtons();
    document.getElementById('projectNameInput').value = state.projectName;
    document.getElementById('btnZoomReset').textContent = `${Math.round(state.zoom * 100)}%`;
    document.getElementById('btnZoomLock').textContent = state.zoomLocked ? '🔒' : '🔓';
    document.getElementById('transformBar').classList.toggle('hidden', !state.transformDraft);
  }

  function renderToolRail() {
    toolRail.innerHTML = '';
    TOOLS.forEach((t) => {
      const btn = document.createElement('button');
      btn.className = `tool-btn${state.tool === t.id ? ' active' : ''}`;
      btn.innerHTML = `<span class="t-ico">${t.icon}</span><span>${t.label}</span>`;
      btn.onclick = () => selectTool(t.id);
      toolRail.appendChild(btn);
    });
  }

  function selectTool(toolId) {
    if (state.tool === 'transform' && toolId !== 'transform' && state.transformDraft) applyTransformDraft();
    state.tool = toolId;
    if (toolId === 'transform' && !state.transformDraft) state.transformDraft = { ox: 0, oy: 0, scale: 1, rot: 0 };
    if (['shape', 'text', 'sticker', 'bucket', 'wand', 'lasso', 'frame', 'transform'].includes(toolId)) {
      switchDockTab('options');
    }
    renderToolRail();
    renderOptionsPanel();
    renderBottomBar();
    document.getElementById('transformBar').classList.toggle('hidden', !state.transformDraft);
    renderMainCanvas();
  }

  function switchDockTab(tabName) {
    state.activeDockTab = tabName;
    document.querySelectorAll('.dock-tab').forEach((b) => b.classList.toggle('active', b.dataset.tab === tabName));
    document.querySelectorAll('.dock-panel').forEach((p) => p.classList.remove('active'));
    const map = { layers: 'dockLayers', brushes: 'dockBrushes', color: 'dockColor', options: 'dockOptions' };
    document.getElementById(map[tabName]).classList.add('active');
    if (tabName === 'layers') renderLayersPanel();
    if (tabName === 'brushes') renderBrushesPanel();
    if (tabName === 'color') renderColorPanel();
    if (tabName === 'options') renderOptionsPanel();
  }

  function renderBottomBar() {
    const active = getActiveLayer();
    const brushObj = BRUSHES.find((b) => b.id === state.brush);
    const toolObj = TOOLS.find((t) => t.id === state.tool);
    document.getElementById('bottomToolBtn').textContent =
      state.tool === 'brush' ? `🖌️ ${brushObj.label}` : state.tool === 'eraser' ? `🧽 Borracha ${state.eraserStyle === 'hard' ? 'dura' : 'suave'}` : `${toolObj.icon} ${toolObj.label}`;
    document.getElementById('bottomColorDot').style.background = state.color;
    const sz = state.tool === 'eraser' ? state.eraserSize : state.brushSize;
    const op = Math.round((state.tool === 'eraser' ? state.eraserOpacity : state.brushOpacity) * 100);
    document.getElementById('bottomSizeOpacity').textContent = `${Math.round(sz)}px • ${op}%`;
    document.getElementById('bottomLayerBtn').textContent = `📚 ${active ? active.name : 'Camada'} (${state.layers.length})`;
  }

  // ---- LAYERS PANEL ----
  function renderLayersPanel() {
    const panel = document.getElementById('dockLayers');
    const active = getActiveLayer();
    const activeIdx = state.layers.findIndex((l) => l.id === state.activeLayerId);

    panel.innerHTML = `
      <div class="btn-row">
        <button id="btnAddTransLayer" class="pill-btn primary-solid">+ Transparente</button>
        <button id="btnAddColorLayer" class="pill-btn">+ Cor</button>
        <button id="btnLayerPhoto" class="mini-btn" title="Importar foto">📷</button>
      </div>
      ${active ? `
        <div class="active-layer-box">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
            <strong style="font-size:12px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">Ativa: ${escapeHtml(active.name)}</strong>
            <select id="selLayerBlend" class="select-input" style="width:auto;padding:4px 8px;font-size:11px;">
              ${BLEND_MODES.map((m) => `<option value="${m.id}" ${active.blendMode === m.id ? 'selected' : ''}>${m.label}</option>`).join('')}
            </select>
          </div>
          <div class="chip-row">
            <button id="btnTogLock" class="chip-toggle ${active.locked ? 'active' : ''}">${active.locked ? '🔒 Travada' : '🔓 Travar'}</button>
            <button id="btnTogAlpha" class="chip-toggle ${active.alphaLock ? 'active' : ''}">α Lock</button>
            <button id="btnTogClip" class="chip-toggle ${active.clipping ? 'active' : ''}" ${activeIdx <= 0 ? 'disabled' : ''}>↴ Recorte</button>
          </div>
          <div class="slider-row">
            <div class="slider-head"><span>Opacidade da camada</span><strong>${Math.round(active.opacity * 100)}%</strong></div>
            <input type="range" id="slLayerOpacity" min="0" max="100" value="${Math.round(active.opacity * 100)}" />
          </div>
          <div class="layer-mini-actions">
            <button id="btnLUp">↑ Subir</button>
            <button id="btnLDown">↓ Descer</button>
            <button id="btnLDup">❐ Duplicar</button>
            <button id="btnLMove">✥ Mover</button>
            <button id="btnLFlipH">⇄ Esp. H</button>
            <button id="btnLFlipV">⇅ Esp. V</button>
            <button id="btnLInv">◐ Inverter</button>
            <button id="btnLMerge">⤓ Mesclar</button>
            <button id="btnLClear">🧹 Limpar</button>
            <button id="btnLDel" style="color:var(--danger);">🗑️ Excluir</button>
          </div>
        </div>
      ` : ''}
      <div id="layerList" class="layer-list"></div>
      ${state.layers.length > 1 ? '<button id="btnFlatten" class="pill-btn" style="width:100%;">Achatar todas as camadas</button>' : ''}
      <div style="font-size:12px;font-weight:800;margin-top:4px;">Fundo da tela</div>
      <div class="bg-cards">
        <button id="bgTrans" class="bg-card ${state.bgType === 'transparent' ? 'active' : ''}"><span class="bg-swatch checker-bg"></span>Transparente</button>
        <button id="bgWhite" class="bg-card ${state.bgType === 'white' ? 'active' : ''}"><span class="bg-swatch" style="background:#fff;"></span>Branco</button>
        <button id="bgColor" class="bg-card ${state.bgType === 'color' ? 'active' : ''}"><span class="bg-swatch" style="background:${state.bgColor};"></span>Colorido</button>
      </div>
      ${state.bgType === 'color' ? `<input type="color" id="inpBgColor" value="${state.bgColor}" style="width:100%;height:34px;border-radius:10px;border:1px solid var(--border);" />` : ''}
    `;

    const listEl = panel.querySelector('#layerList');
    [...state.layers].reverse().forEach((l) => {
      const card = document.createElement('div');
      card.className = `layer-card${l.id === state.activeLayerId ? ' active' : ''}`;
      const thumbUrl = l.canvas.toDataURL('image/png');
      const blendLabel = (BLEND_MODES.find((b) => b.id === l.blendMode) || BLEND_MODES[0]).label;
      card.innerHTML = `
        ${l.clipping ? '<span title="Recorte" style="color:var(--primary);font-weight:900;">↴</span>' : ''}
        <img class="layer-thumb" src="${thumbUrl}" alt="${escapeHtml(l.name)}" />
        <div class="layer-info">
          <div class="layer-name">${escapeHtml(l.name)}</div>
          <div class="layer-sub">${blendLabel} • ${Math.round(l.opacity * 100)}% ${l.alphaLock ? '• α' : ''}</div>
        </div>
        <div class="layer-card-btns">
          <button data-act="rename" title="Renomear">✏️</button>
          <button data-act="lock" title="Travar">${l.locked ? '🔒' : '🔓'}</button>
          <button data-act="vis" title="Mostrar/Ocultar">${l.visible ? '👁️' : '🙈'}</button>
        </div>
      `;
      card.onclick = (ev) => {
        const act = ev.target.dataset && ev.target.dataset.act;
        if (act === 'vis') { l.visible = !l.visible; renderLayersPanel(); renderMainCanvas(); return; }
        if (act === 'lock') { l.locked = !l.locked; renderLayersPanel(); return; }
        if (act === 'rename') {
          const nn = prompt('Novo nome da camada:', l.name);
          if (nn && nn.trim()) { l.name = nn.trim().slice(0, 60); renderLayersPanel(); renderBottomBar(); }
          return;
        }
        state.activeLayerId = l.id;
        renderLayersPanel();
        renderBottomBar();
      };
      listEl.appendChild(card);
    });

    panel.querySelector('#btnAddTransLayer').onclick = () => {
      pushUndo();
      const nl = makeLayer(`Camada ${state.layers.length + 1}`);
      const idx = Math.max(0, state.layers.findIndex((l) => l.id === state.activeLayerId));
      state.layers.splice(idx + 1, 0, nl);
      state.activeLayerId = nl.id;
      renderLayersPanel(); renderBottomBar(); renderMainCanvas();
    };
    panel.querySelector('#btnAddColorLayer').onclick = () => {
      pushUndo();
      const nl = makeLayer(`Cor ${state.layers.length + 1}`);
      const ctx = nl.canvas.getContext('2d');
      ctx.fillStyle = state.color; ctx.fillRect(0, 0, state.width, state.height);
      const idx = Math.max(0, state.layers.findIndex((l) => l.id === state.activeLayerId));
      state.layers.splice(idx + 1, 0, nl);
      state.activeLayerId = nl.id;
      renderLayersPanel(); renderBottomBar(); renderMainCanvas();
    };
    panel.querySelector('#btnLayerPhoto').onclick = () => document.getElementById('photoFileInput').click();

    if (active) {
      panel.querySelector('#selLayerBlend').onchange = (e) => { active.blendMode = e.target.value; renderLayersPanel(); renderMainCanvas(); };
      panel.querySelector('#btnTogLock').onclick = () => { active.locked = !active.locked; renderLayersPanel(); };
      panel.querySelector('#btnTogAlpha').onclick = () => { active.alphaLock = !active.alphaLock; renderLayersPanel(); showToast(active.alphaLock ? 'α Lock ativado!' : 'α Lock desativado.'); };
      panel.querySelector('#btnTogClip').onclick = () => { if (activeIdx > 0) { active.clipping = !active.clipping; renderLayersPanel(); renderMainCanvas(); } };
      panel.querySelector('#slLayerOpacity').oninput = (e) => { active.opacity = Number(e.target.value) / 100; renderMainCanvas(); e.target.previousElementSibling.lastElementChild.textContent = `${e.target.value}%`; };
      panel.querySelector('#btnLUp').onclick = () => moveLayer(active.id, 1);
      panel.querySelector('#btnLDown').onclick = () => moveLayer(active.id, -1);
      panel.querySelector('#btnLDup').onclick = () => {
        pushUndo();
        const cp = makeLayer(`${active.name} cópia`);
        cp.canvas.getContext('2d').drawImage(active.canvas, 0, 0);
        cp.blendMode = active.blendMode; cp.opacity = active.opacity; cp.alphaLock = active.alphaLock;
        state.layers.splice(activeIdx + 1, 0, cp);
        state.activeLayerId = cp.id;
        renderLayersPanel(); renderMainCanvas();
      };
      panel.querySelector('#btnLMove').onclick = () => selectTool('transform');
      panel.querySelector('#btnLFlipH').onclick = () => flipLayer(active, true);
      panel.querySelector('#btnLFlipV').onclick = () => flipLayer(active, false);
      panel.querySelector('#btnLInv').onclick = () => {
        if (active.locked) return showToast('Camada travada!');
        pushUndo();
        const inv = applyInvertCanvas(active.canvas);
        active.canvas.getContext('2d').clearRect(0, 0, state.width, state.height);
        active.canvas.getContext('2d').drawImage(inv, 0, 0);
        renderLayersPanel(); renderMainCanvas();
      };
      panel.querySelector('#btnLMerge').onclick = () => {
        if (activeIdx <= 0) return showToast('Não há camada abaixo.');
        const below = state.layers[activeIdx - 1];
        if (below.locked) return showToast('Destrave a camada de baixo.');
        pushUndo();
        const merged = createLayerCanvas(state.width, state.height);
        drawLayersWithClipping(merged.getContext('2d'), [{ ...below, opacity: 1, visible: true }, active], state.width, state.height);
        below.canvas = merged;
        state.layers.splice(activeIdx, 1);
        state.activeLayerId = below.id;
        renderLayersPanel(); renderBottomBar(); renderMainCanvas();
      };
      panel.querySelector('#btnLClear').onclick = () => {
        if (active.locked) return showToast('Camada travada!');
        pushUndo();
        active.canvas.getContext('2d').clearRect(0, 0, state.width, state.height);
        renderLayersPanel(); renderMainCanvas();
      };
      panel.querySelector('#btnLDel').onclick = () => {
        if (state.layers.length <= 1) return showToast('Precisa manter ao menos 1 camada.');
        pushUndo();
        state.layers.splice(activeIdx, 1);
        if (state.layers[0]) state.layers[0].clipping = false;
        state.activeLayerId = state.layers[Math.min(activeIdx, state.layers.length - 1)].id;
        renderLayersPanel(); renderBottomBar(); renderMainCanvas();
      };
    }

    const flatBtn = panel.querySelector('#btnFlatten');
    if (flatBtn) flatBtn.onclick = () => {
      pushUndo();
      const flat = makeLayer('Camada achatada');
      drawLayersWithClipping(flat.canvas.getContext('2d'), state.layers, state.width, state.height);
      state.layers = [flat];
      state.activeLayerId = flat.id;
      renderLayersPanel(); renderBottomBar(); renderMainCanvas();
    };

    panel.querySelector('#bgTrans').onclick = () => { pushUndo(); state.bgType = 'transparent'; renderLayersPanel(); renderMainCanvas(); };
    panel.querySelector('#bgWhite').onclick = () => { pushUndo(); state.bgType = 'white'; renderLayersPanel(); renderMainCanvas(); };
    panel.querySelector('#bgColor').onclick = () => { pushUndo(); state.bgType = 'color'; renderLayersPanel(); renderMainCanvas(); };
    const bgInp = panel.querySelector('#inpBgColor');
    if (bgInp) bgInp.oninput = (e) => { state.bgColor = e.target.value; renderMainCanvas(); };
  }

  function moveLayer(id, delta) {
    const idx = state.layers.findIndex((l) => l.id === id);
    const next = idx + delta;
    if (idx < 0 || next < 0 || next >= state.layers.length) return;
    pushUndo();
    const [item] = state.layers.splice(idx, 1);
    state.layers.splice(next, 0, item);
    if (state.layers[0]) state.layers[0].clipping = false;
    renderLayersPanel(); renderMainCanvas();
  }

  function flipLayer(layer, horiz) {
    if (layer.locked) return showToast('Camada travada!');
    pushUndo();
    const cp = createLayerCanvas(state.width, state.height);
    const ctx = cp.getContext('2d');
    ctx.translate(horiz ? state.width : 0, horiz ? 0 : state.height);
    ctx.scale(horiz ? -1 : 1, horiz ? 1 : -1);
    ctx.drawImage(layer.canvas, 0, 0);
    layer.canvas = cp;
    renderLayersPanel(); renderMainCanvas();
  }

  // ---- BRUSHES PANEL WITH REAL DRAWN STROKE MINIATURES ----
  function renderBrushesPanel() {
    const panel = document.getElementById('dockBrushes');
    const isEraser = state.tool === 'eraser';
    panel.innerHTML = `
      <div class="active-layer-box">
        <div class="slider-row">
          <div class="slider-head"><span>${isEraser ? 'Tamanho da borracha' : 'Espessura do traço'}</span><strong id="bSizeLbl">${Math.round(isEraser ? state.eraserSize : state.brushSize)} px</strong></div>
          <input type="range" id="slBSize" min="2" max="140" value="${Math.round(isEraser ? state.eraserSize : state.brushSize)}" />
        </div>
        <div class="slider-row">
          <div class="slider-head"><span>Opacidade / Transparência</span><strong id="bOpLbl">${Math.round((isEraser ? state.eraserOpacity : state.brushOpacity) * 100)}%</strong></div>
          <input type="range" id="slBOp" min="5" max="100" value="${Math.round((isEraser ? state.eraserOpacity : state.brushOpacity) * 100)}" />
        </div>
        <div class="slider-row">
          <div class="slider-head"><span>Estabilizador</span><strong id="bStabLbl">${state.stabilizer} / 10</strong></div>
          <input type="range" id="slBStab" min="0" max="10" value="${state.stabilizer}" />
        </div>
      </div>
      <div style="font-size:12px;font-weight:800;">Borrachas</div>
      <div class="mini-grid-2">
        <button id="erHard" class="mini-tile ${isEraser && state.eraserStyle === 'hard' ? 'active' : ''}">🧽 Dura</button>
        <button id="erSoft" class="mini-tile ${isEraser && state.eraserStyle === 'soft' ? 'active' : ''}">☁️ Suave</button>
      </div>
      <div style="font-size:12px;font-weight:800;">12 Estilos de Pincel (prévia real)</div>
      <div id="brushList" style="display:flex;flex-direction:column;gap:7px;"></div>
    `;

    panel.querySelector('#slBSize').oninput = (e) => {
      const v = Number(e.target.value);
      if (isEraser) state.eraserSize = v; else state.brushSize = v;
      panel.querySelector('#bSizeLbl').textContent = `${v} px`;
      renderBottomBar();
    };
    panel.querySelector('#slBOp').oninput = (e) => {
      const v = Number(e.target.value);
      if (isEraser) state.eraserOpacity = v / 100; else state.brushOpacity = v / 100;
      panel.querySelector('#bOpLbl').textContent = `${v}%`;
      renderBottomBar();
    };
    panel.querySelector('#slBStab').oninput = (e) => {
      state.stabilizer = Number(e.target.value);
      panel.querySelector('#bStabLbl').textContent = `${state.stabilizer} / 10`;
      document.getElementById('quickStabilizer').value = state.stabilizer;
      document.getElementById('quickStabilizerVal').textContent = state.stabilizer;
    };
    panel.querySelector('#erHard').onclick = () => { state.eraserStyle = 'hard'; selectTool('eraser'); renderBrushesPanel(); };
    panel.querySelector('#erSoft').onclick = () => { state.eraserStyle = 'soft'; selectTool('eraser'); renderBrushesPanel(); };

    const list = panel.querySelector('#brushList');
    BRUSHES.forEach((b) => {
      const card = document.createElement('div');
      card.className = `brush-card${!isEraser && state.brush === b.id ? ' active' : ''}`;
      card.innerHTML = `<div class="brush-card-head"><span>${b.label}</span><small>${b.cat}</small></div><canvas class="brush-preview-canvas" width="260" height="36"></canvas>`;
      const cv = card.querySelector('canvas');
      drawBrushPreviewCanvas(cv, b.id, state.color);
      card.onclick = () => { state.brush = b.id; state.tool = 'brush'; renderToolRail(); renderBrushesPanel(); renderBottomBar(); };
      list.appendChild(card);
    });
  }

  function drawBrushPreviewCanvas(cv, brushId, color) {
    const ctx = cv.getContext('2d');
    ctx.clearRect(0, 0, cv.width, cv.height);
    const steps = 28;
    const wave = (t) => ({ x: 16 + (cv.width - 32) * t, y: cv.height * 0.5 + Math.sin(t * Math.PI * 2) * (cv.height * 0.28) });
    for (let i = 0; i < steps; i++) {
      const p0 = wave(i / steps);
      const p1 = wave((i + 0.5) / steps);
      const p2 = wave((i + 1) / steps);
      drawSingleBrushSegment(ctx, brushId, p0, p1, p2, color, 8);
    }
  }

  // ---- COLOR PANEL ----
  function renderColorPanel() {
    const panel = document.getElementById('dockColor');
    panel.innerHTML = `
      <div style="display:flex;align-items:center;gap:10px;">
        <input type="color" id="inpMainColor" value="${state.color}" style="width:52px;height:46px;border-radius:12px;border:1.5px solid var(--border);cursor:pointer;" />
        <div>
          <strong style="font-size:14px;">Cor atual</strong>
          <div style="font-size:12px;color:var(--muted);">${state.color} • Opacidade ${Math.round(state.brushOpacity * 100)}%</div>
        </div>
      </div>
      <div style="font-size:12px;font-weight:800;">Cores recentes</div>
      <div class="swatch-grid" id="recentSwatches"></div>
      <div style="font-size:12px;font-weight:800;">Paleta fofa Nyart</div>
      <div class="swatch-grid" id="paletteSwatches"></div>
      <div class="slider-row">
        <div class="slider-head"><span>Espessura</span><strong>${Math.round(state.brushSize)} px</strong></div>
        <input type="range" id="slColSize" min="2" max="140" value="${Math.round(state.brushSize)}" />
      </div>
      <div class="slider-row">
        <div class="slider-head"><span>Opacidade</span><strong>${Math.round(state.brushOpacity * 100)}%</strong></div>
        <input type="range" id="slColOp" min="5" max="100" value="${Math.round(state.brushOpacity * 100)}" />
      </div>
    `;
    panel.querySelector('#inpMainColor').oninput = (e) => setColor(e.target.value);
    const fillGrid = (el, arr) => arr.forEach((hex) => {
      const b = document.createElement('button');
      b.className = `swatch-btn${hex.toUpperCase() === state.color ? ' active' : ''}`;
      b.style.background = hex;
      b.title = hex;
      b.onclick = () => setColor(hex);
      el.appendChild(b);
    });
    fillGrid(panel.querySelector('#recentSwatches'), state.recentColors);
    fillGrid(panel.querySelector('#paletteSwatches'), PALETTE);
    panel.querySelector('#slColSize').oninput = (e) => { state.brushSize = Number(e.target.value); renderBottomBar(); e.target.previousElementSibling.lastElementChild.textContent = `${state.brushSize} px`; };
    panel.querySelector('#slColOp').oninput = (e) => { state.brushOpacity = Number(e.target.value) / 100; renderBottomBar(); e.target.previousElementSibling.lastElementChild.textContent = `${e.target.value}%`; };
  }

  // ---- OPTIONS PANEL (SHAPES SVG MINIATURES, TEXT OUTLINE, STICKERS, SMART BUCKET, SELECTION, FRAMES, TRANSFORM) ----
  function shapeSvg(kind, color, filled) {
    const f = filled ? color : 'none';
    const s = color;
    const sw = 2.6;
    const map = {
      line: `<line x1="6" y1="26" x2="26" y2="6" stroke="${s}" stroke-width="${sw}" stroke-linecap="round"/>`,
      rect: `<rect x="5" y="7" width="22" height="18" rx="2" fill="${f}" stroke="${s}" stroke-width="${sw}"/>`,
      ellipse: `<ellipse cx="16" cy="16" rx="11" ry="9" fill="${f}" stroke="${s}" stroke-width="${sw}"/>`,
      triangle: `<polygon points="16,5 27,26 5,26" fill="${f}" stroke="${s}" stroke-width="${sw}" stroke-linejoin="round"/>`,
      star: `<polygon points="16,4 19.5,11.5 28,12.5 21.5,18 23.2,26.5 16,22.2 8.8,26.5 10.5,18 4,12.5 12.5,11.5" fill="${f}" stroke="${s}" stroke-width="${sw}" stroke-linejoin="round"/>`,
      heart: `<path d="M16 27 C8 21 4 15 6 10 C8 6 13 6 16 10 C19 6 24 6 26 10 C28 15 24 21 16 27 Z" fill="${f}" stroke="${s}" stroke-width="${sw}" stroke-linejoin="round"/>`,
      arrow: `<path d="M5 16 H25 M19 10 L26 16 L19 22" fill="none" stroke="${s}" stroke-width="${sw}" stroke-linecap="round" stroke-linejoin="round"/>`,
    };
    return `<svg width="32" height="32" viewBox="0 0 32 32">${map[kind] || ''}</svg>`;
  }

  function frameSvg(kind, color) {
    const s = color;
    const map = {
      simple: `<rect x="4" y="4" width="24" height="24" fill="none" stroke="${s}" stroke-width="2.2"/>`,
      cute: `<rect x="4" y="4" width="24" height="24" rx="6" fill="none" stroke="${s}" stroke-width="2.2"/><rect x="8" y="8" width="16" height="16" rx="3" fill="none" stroke="${s}" stroke-width="1.2" opacity="0.6"/>`,
      comic2h: `<rect x="4" y="4" width="10.5" height="24" fill="none" stroke="${s}" stroke-width="2"/><rect x="17.5" y="4" width="10.5" height="24" fill="none" stroke="${s}" stroke-width="2"/>`,
      comic2x2: `<rect x="4" y="4" width="10.5" height="10.5" fill="none" stroke="${s}" stroke-width="2"/><rect x="17.5" y="4" width="10.5" height="10.5" fill="none" stroke="${s}" stroke-width="2"/><rect x="4" y="17.5" width="10.5" height="10.5" fill="none" stroke="${s}" stroke-width="2"/><rect x="17.5" y="17.5" width="10.5" height="10.5" fill="none" stroke="${s}" stroke-width="2"/>`,
      comic3v: `<rect x="4" y="4" width="24" height="6.5" fill="none" stroke="${s}" stroke-width="2"/><rect x="4" y="12.7" width="24" height="6.5" fill="none" stroke="${s}" stroke-width="2"/><rect x="4" y="21.5" width="24" height="6.5" fill="none" stroke="${s}" stroke-width="2"/>`,
    };
    return `<svg width="32" height="32" viewBox="0 0 32 32">${map[kind] || ''}</svg>`;
  }

  function renderOptionsPanel() {
    const panel = document.getElementById('dockOptions');
    const tObj = TOOLS.find((t) => t.id === state.tool);
    if (state.tool === 'shape') {
      panel.innerHTML = `
        <strong style="font-size:14px;">Opções — Formas</strong>
        <div class="mini-grid-3">${SHAPES.map((s) => `<button class="mini-tile ${state.shape === s.id ? 'active' : ''}" data-shape="${s.id}">${shapeSvg(s.id, state.color, state.shapeFilled)}<span>${s.label}</span></button>`).join('')}</div>
        <label class="quick-toggle"><input type="checkbox" id="chkShFill" ${state.shapeFilled ? 'checked' : ''} /> <span>Forma preenchida</span></label>
        <div class="slider-row"><div class="slider-head"><span>Espessura</span><strong>${Math.round(state.brushSize)}px</strong></div><input type="range" id="slOptSz" min="2" max="100" value="${Math.round(state.brushSize)}" /></div>
        <div class="slider-row"><div class="slider-head"><span>Opacidade</span><strong>${Math.round(state.brushOpacity * 100)}%</strong></div><input type="range" id="slOptOp" min="5" max="100" value="${Math.round(state.brushOpacity * 100)}" /></div>
      `;
      panel.querySelectorAll('[data-shape]').forEach((b) => { b.onclick = () => { state.shape = b.dataset.shape; renderOptionsPanel(); }; });
      panel.querySelector('#chkShFill').onchange = (e) => { state.shapeFilled = e.target.checked; renderOptionsPanel(); };
      panel.querySelector('#slOptSz').oninput = (e) => { state.brushSize = Number(e.target.value); renderBottomBar(); e.target.previousElementSibling.lastElementChild.textContent = `${state.brushSize}px`; };
      panel.querySelector('#slOptOp').oninput = (e) => { state.brushOpacity = Number(e.target.value) / 100; renderBottomBar(); e.target.previousElementSibling.lastElementChild.textContent = `${e.target.value}%`; };
    } else if (state.tool === 'text') {
      panel.innerHTML = `
        <strong style="font-size:14px;">Opções — Texto</strong>
        <input id="inpTxt" class="text-input" value="${escapeHtml(state.text.content)}" placeholder="Digite seu texto..." />
        <select id="selTxtFont" class="select-input">
          <option value="sans-serif" ${state.text.font === 'sans-serif' ? 'selected' : ''}>Padrão</option>
          <option value="Georgia, serif" ${state.text.font.includes('Georgia') ? 'selected' : ''}>Serifada</option>
          <option value="monospace" ${state.text.font === 'monospace' ? 'selected' : ''}>Monoespaçada</option>
          <option value="cursive" ${state.text.font === 'cursive' ? 'selected' : ''}>Cursiva</option>
        </select>
        <div class="chip-row">
          <button id="btnTxtBold" class="chip-toggle ${state.text.bold ? 'active' : ''}">Negrito</button>
          <button id="btnTxtItal" class="chip-toggle ${state.text.italic ? 'active' : ''}">Itálico</button>
          <button id="btnTxtOut" class="chip-toggle ${state.text.outline ? 'active' : ''}">Contorno</button>
        </div>
        ${state.text.outline ? `
          <div style="display:flex;gap:8px;align-items:center;">
            <input type="color" id="inpTxtOutCol" value="${state.text.outlineColor}" />
            <input type="range" id="slTxtOutW" min="2" max="20" value="${state.text.outlineW}" style="flex:1;" />
          </div>` : ''}
        <div class="slider-row"><div class="slider-head"><span>Tamanho</span><strong>${state.text.size}px</strong></div><input type="range" id="slTxtSz" min="20" max="180" value="${state.text.size}" /></div>
        <div class="slider-row"><div class="slider-head"><span>Opacidade</span><strong>${Math.round(state.brushOpacity * 100)}%</strong></div><input type="range" id="slTxtOp" min="5" max="100" value="${Math.round(state.brushOpacity * 100)}" /></div>
        <small style="color:var(--muted);">Clique na tela onde deseja carimbar o texto.</small>
      `;
      panel.querySelector('#inpTxt').oninput = (e) => { state.text.content = e.target.value; };
      panel.querySelector('#selTxtFont').onchange = (e) => { state.text.font = e.target.value; };
      panel.querySelector('#btnTxtBold').onclick = () => { state.text.bold = !state.text.bold; renderOptionsPanel(); };
      panel.querySelector('#btnTxtItal').onclick = () => { state.text.italic = !state.text.italic; renderOptionsPanel(); };
      panel.querySelector('#btnTxtOut').onclick = () => { state.text.outline = !state.text.outline; renderOptionsPanel(); };
      if (state.text.outline) {
        panel.querySelector('#inpTxtOutCol').oninput = (e) => { state.text.outlineColor = e.target.value; };
        panel.querySelector('#slTxtOutW').oninput = (e) => { state.text.outlineW = Number(e.target.value); };
      }
      panel.querySelector('#slTxtSz').oninput = (e) => { state.text.size = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = `${state.text.size}px`; };
      panel.querySelector('#slTxtOp').oninput = (e) => { state.brushOpacity = Number(e.target.value) / 100; renderBottomBar(); e.target.previousElementSibling.lastElementChild.textContent = `${e.target.value}%`; };
    } else if (state.tool === 'sticker') {
      panel.innerHTML = `
        <strong style="font-size:14px;">Opções — Adesivos</strong>
        <div class="sticker-grid">${STICKERS.map((em) => `<button class="sticker-btn ${state.sticker === em ? 'active' : ''}" data-em="${em}">${em}</button>`).join('')}</div>
        <div class="slider-row"><div class="slider-head"><span>Tamanho</span><strong>${state.stickerSize}px</strong></div><input type="range" id="slStSz" min="36" max="260" value="${state.stickerSize}" /></div>
        <div class="slider-row"><div class="slider-head"><span>Opacidade</span><strong>${Math.round(state.brushOpacity * 100)}%</strong></div><input type="range" id="slStOp" min="5" max="100" value="${Math.round(state.brushOpacity * 100)}" /></div>
      `;
      panel.querySelectorAll('[data-em]').forEach((b) => { b.onclick = () => { state.sticker = b.dataset.em; renderOptionsPanel(); }; });
      panel.querySelector('#slStSz').oninput = (e) => { state.stickerSize = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = `${state.stickerSize}px`; };
      panel.querySelector('#slStOp').oninput = (e) => { state.brushOpacity = Number(e.target.value) / 100; renderBottomBar(); e.target.previousElementSibling.lastElementChild.textContent = `${e.target.value}%`; };
    } else if (state.tool === 'bucket') {
      panel.innerHTML = `
        <strong style="font-size:14px;">Balde Inteligente</strong>
        <small style="color:var(--muted);">Preenche áreas fechadas respeitando a camada Linha!</small>
        <div style="display:flex;flex-direction:column;gap:6px;">
          <button class="chip-toggle ${state.bucketRef === 'line' ? 'active' : ''}" data-bref="line">Camada Linha como limite</button>
          <button class="chip-toggle ${state.bucketRef === 'all' ? 'active' : ''}" data-bref="all">Todas as camadas</button>
          <button class="chip-toggle ${state.bucketRef === 'active' ? 'active' : ''}" data-bref="active">Só camada atual</button>
        </div>
        <div class="slider-row"><div class="slider-head"><span>Tolerância</span><strong>${state.bucketTol}</strong></div><input type="range" id="slBTol" min="5" max="100" value="${state.bucketTol}" /></div>
        <div class="slider-row"><div class="slider-head"><span>Opacidade</span><strong>${Math.round(state.brushOpacity * 100)}%</strong></div><input type="range" id="slBOp2" min="5" max="100" value="${Math.round(state.brushOpacity * 100)}" /></div>
      `;
      panel.querySelectorAll('[data-bref]').forEach((b) => { b.onclick = () => { state.bucketRef = b.dataset.bref; renderOptionsPanel(); }; });
      panel.querySelector('#slBTol').oninput = (e) => { state.bucketTol = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = e.target.value; };
      panel.querySelector('#slBOp2').oninput = (e) => { state.brushOpacity = Number(e.target.value) / 100; renderBottomBar(); e.target.previousElementSibling.lastElementChild.textContent = `${e.target.value}%`; };
    } else if (state.tool === 'wand' || state.tool === 'lasso') {
      panel.innerHTML = `
        <strong style="font-size:14px;">Seleção — ${tObj.label}</strong>
        ${state.tool === 'wand' ? `<div class="slider-row"><div class="slider-head"><span>Tolerância</span><strong>${state.wandTol}</strong></div><input type="range" id="slWTol" min="5" max="100" value="${state.wandTol}" /></div>` : '<small style="color:var(--muted);">Arraste em volta da área que quer selecionar.</small>'}
        <div class="btn-row">
          <button id="oSelFill" class="pill-btn primary-solid" ${!state.selectionMask ? 'disabled' : ''}>Preencher</button>
          <button id="oSelErase" class="pill-btn" ${!state.selectionMask ? 'disabled' : ''}>Apagar</button>
        </div>
        <div class="btn-row">
          <button id="oSelInv" class="pill-btn" ${!state.selectionMask ? 'disabled' : ''}>Inverter</button>
          <button id="oSelClr" class="pill-btn" ${!state.selectionMask ? 'disabled' : ''}>Limpar</button>
        </div>
      `;
      const slW = panel.querySelector('#slWTol');
      if (slW) slW.oninput = (e) => { state.wandTol = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = e.target.value; };
      panel.querySelector('#oSelFill').onclick = fillSelection;
      panel.querySelector('#oSelErase').onclick = eraseSelection;
      panel.querySelector('#oSelInv').onclick = invertSelection;
      panel.querySelector('#oSelClr').onclick = () => setSelection(null);
    } else if (state.tool === 'frame') {
      panel.innerHTML = `
        <strong style="font-size:14px;">Molduras & Quadrinhos</strong>
        <div class="mini-grid-2">${FRAMES.map((f) => `<button class="mini-tile ${state.frame === f.id ? 'active' : ''}" data-fr="${f.id}">${frameSvg(f.id, state.color)}<span>${f.label}</span></button>`).join('')}</div>
        <div class="slider-row"><div class="slider-head"><span>Espessura</span><strong>${state.frameWidth}px</strong></div><input type="range" id="slFrW" min="2" max="36" value="${state.frameWidth}" /></div>
        <div class="slider-row"><div class="slider-head"><span>Margem</span><strong>${state.frameMargin}px</strong></div><input type="range" id="slFrM" min="0" max="140" value="${state.frameMargin}" /></div>
        <div class="slider-row"><div class="slider-head"><span>Opacidade</span><strong>${Math.round(state.brushOpacity * 100)}%</strong></div><input type="range" id="slFrOp" min="5" max="100" value="${Math.round(state.brushOpacity * 100)}" /></div>
        <button id="btnApplyFrame" class="pill-btn primary-solid" style="width:100%;">✓ Aplicar moldura</button>
      `;
      panel.querySelectorAll('[data-fr]').forEach((b) => { b.onclick = () => { state.frame = b.dataset.fr; renderOptionsPanel(); }; });
      panel.querySelector('#slFrW').oninput = (e) => { state.frameWidth = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = `${state.frameWidth}px`; };
      panel.querySelector('#slFrM').oninput = (e) => { state.frameMargin = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = `${state.frameMargin}px`; };
      panel.querySelector('#slFrOp').oninput = (e) => { state.brushOpacity = Number(e.target.value) / 100; renderBottomBar(); e.target.previousElementSibling.lastElementChild.textContent = `${e.target.value}%`; };
      panel.querySelector('#btnApplyFrame').onclick = applyFrame;
    } else if (state.tool === 'transform') {
      const d = state.transformDraft || { ox: 0, oy: 0, scale: 1, rot: 0 };
      panel.innerHTML = `
        <strong style="font-size:14px;">Transformar Camada</strong>
        <small style="color:var(--muted);">Arraste na tela para mover e ajuste abaixo:</small>
        <div class="slider-row"><div class="slider-head"><span>Escala</span><strong>${Math.round(d.scale * 100)}%</strong></div><input type="range" id="slTrSc" min="20" max="350" value="${Math.round(d.scale * 100)}" /></div>
        <div class="slider-row"><div class="slider-head"><span>Rotação</span><strong>${Math.round(d.rot)}°</strong></div><input type="range" id="slTrRot" min="-180" max="180" value="${Math.round(d.rot)}" /></div>
        <div class="btn-row">
          <button id="btnTrCancel2" class="pill-btn">✕ Cancelar</button>
          <button id="btnTrApply2" class="pill-btn primary-solid">✓ Aplicar</button>
        </div>
      `;
      panel.querySelector('#slTrSc').oninput = (e) => { d.scale = Number(e.target.value) / 100; state.transformDraft = d; e.target.previousElementSibling.lastElementChild.textContent = `${e.target.value}%`; renderMainCanvas(); };
      panel.querySelector('#slTrRot').oninput = (e) => { d.rot = Number(e.target.value); state.transformDraft = d; e.target.previousElementSibling.lastElementChild.textContent = `${e.target.value}°`; renderMainCanvas(); };
      panel.querySelector('#btnTrApply2').onclick = applyTransformDraft;
      panel.querySelector('#btnTrCancel2').onclick = cancelTransformDraft;
    } else {
      panel.innerHTML = `
        <strong style="font-size:14px;">Réguas, Simetria & Formas Inteligentes</strong>
        <div class="mini-grid-2">${SYMMETRIES.map((s) => `<button class="chip-toggle ${state.symmetry === s.id ? 'active' : ''}" data-sym="${s.id}">${s.label}</button>`).join('')}</div>
        <label class="quick-toggle"><input type="checkbox" id="chkOptSmart" ${state.smartShapes ? 'checked' : ''} /> <span>Formas inteligentes (segurar traço)</span></label>
      `;
      panel.querySelectorAll('[data-sym]').forEach((b) => { b.onclick = () => { state.symmetry = b.dataset.sym; renderOptionsPanel(); renderMainCanvas(); }; });
      panel.querySelector('#chkOptSmart').onchange = (e) => { state.smartShapes = e.target.checked; document.getElementById('chkSmartShapes').checked = state.smartShapes; };
    }
  }

  function applyTransformDraft() {
    const active = getActiveLayer();
    if (!active || !state.transformDraft) return;
    if (active.locked) return showToast('Destrave a camada antes de transformar.');
    pushUndo();
    active.canvas = buildTransformedCanvas(active.canvas, state.transformDraft);
    state.transformDraft = null;
    state.tool = 'brush';
    renderAllUI();
    renderMainCanvas();
    showToast('Transformação aplicada!');
  }

  function cancelTransformDraft() {
    state.transformDraft = null;
    state.tool = 'brush';
    renderAllUI();
    renderMainCanvas();
  }

  function fillSelection() {
    const active = getActiveLayer();
    if (!active || active.locked || !state.selectionMask) return;
    pushUndo();
    const ov = createLayerCanvas(state.width, state.height);
    const ctx = ov.getContext('2d');
    ctx.fillStyle = state.color; ctx.fillRect(0, 0, state.width, state.height);
    commitOverlayToLayer(active, ov, state.brushOpacity, false);
    renderMainCanvas(); renderLayersPanel();
  }

  function eraseSelection() {
    const active = getActiveLayer();
    if (!active || active.locked || !state.selectionMask) return;
    pushUndo();
    const ov = createLayerCanvas(state.width, state.height);
    const ctx = ov.getContext('2d');
    ctx.fillStyle = '#000'; ctx.fillRect(0, 0, state.width, state.height);
    commitOverlayToLayer(active, ov, 1, true);
    renderMainCanvas(); renderLayersPanel();
  }

  function invertSelection() {
    if (!state.selectionMask) return;
    const inv = new Uint8Array(state.selectionMask.length);
    for (let i = 0; i < inv.length; i++) inv[i] = state.selectionMask[i] ? 0 : 1;
    setSelection(inv);
  }

  // ==================== MODALS: FILTERS, CANVAS OPS, SYMMETRY, ALL TOOLS, SAVE AS, GALLERY, NEW PROJECT ====================

  function openModal(html) {
    modalCard.innerHTML = html;
    modalBackdrop.classList.remove('hidden');
  }
  function closeModal() {
    modalBackdrop.classList.add('hidden');
  }
  modalBackdrop.addEventListener('click', (e) => { if (e.target === modalBackdrop) closeModal(); });

  function openFiltersModal(startRemoveBg = false) {
    const active = getActiveLayer();
    if (!active) return;
    const sc = Math.min(1, 380 / Math.max(active.canvas.width, active.canvas.height));
    const small = createLayerCanvas(Math.max(1, Math.round(active.canvas.width * sc)), Math.max(1, Math.round(active.canvas.height * sc)));
    small.getContext('2d').drawImage(active.canvas, 0, 0, small.width, small.height);

    let tab = startRemoveBg ? 'removebg' : 'color';
    openModal(`
      <div class="modal-head">
        <h2>✨ Filtros — ${escapeHtml(active.name)}</h2>
        <button class="mini-btn" id="mClose">✕</button>
      </div>
      <button id="btnFiltExtract" class="pill-btn primary-soft" style="width:100%;">✏️ Extrair desenho de linha (Branco / Preto / Médio)</button>
      <div class="chip-row" id="fTabs">
        <button class="chip-toggle ${tab === 'color' ? 'active' : ''}" data-ft="color">Cor</button>
        <button class="chip-toggle ${tab === 'blur' ? 'active' : ''}" data-ft="blur">Desfoque</button>
        <button class="chip-toggle ${tab === 'outline' ? 'active' : ''}" data-ft="outline">Contorno</button>
        <button class="chip-toggle ${tab === 'pixel' ? 'active' : ''}" data-ft="pixel">Pixelizar</button>
        <button class="chip-toggle ${tab === 'removebg' ? 'active' : ''}" data-ft="removebg">Tirar fundo</button>
        <button class="chip-toggle ${tab === 'invert' ? 'active' : ''}" data-ft="invert">Inverter</button>
      </div>
      <div class="preview-box checker-bg"><canvas id="fltPrev"></canvas></div>
      <div id="fltCtrls"></div>
      <div class="modal-actions">
        <button id="btnFCancel" class="pill-btn">Cancelar</button>
        <button id="btnFApply" class="pill-btn primary-solid">✓ Aplicar filtro</button>
      </div>
    `);

    const params = { br: 0, ct: 0, st: 0, hu: 0, blur: 6, outW: 6, outC: '#1F1626', px: 10, tol: 40, soft: true };
    const runF = (src) => {
      if (tab === 'color') return applyColorFilterCanvas(src, params.br, params.ct, params.st, params.hu);
      if (tab === 'blur') return applyBlurFilterCanvas(src, params.blur);
      if (tab === 'outline') return applyOutlineCanvas(src, params.outC, params.outW);
      if (tab === 'pixel') return applyPixelateCanvas(src, params.px);
      if (tab === 'removebg') return removeBackgroundCanvas(src, params.tol, params.soft);
      return applyInvertCanvas(src);
    };
    const updatePrev = () => {
      const out = runF(small);
      const cv = document.getElementById('fltPrev');
      cv.width = out.width; cv.height = out.height;
      cv.getContext('2d').drawImage(out, 0, 0);
    };
    const renderCtrls = () => {
      const box = document.getElementById('fltCtrls');
      if (tab === 'color') {
        box.innerHTML = `
          <div class="slider-row"><div class="slider-head"><span>Brilho</span><strong>${params.br}</strong></div><input type="range" id="fBr" min="-80" max="80" value="${params.br}" /></div>
          <div class="slider-row"><div class="slider-head"><span>Contraste</span><strong>${params.ct}</strong></div><input type="range" id="fCt" min="-80" max="80" value="${params.ct}" /></div>
          <div class="slider-row"><div class="slider-head"><span>Saturação</span><strong>${params.st}</strong></div><input type="range" id="fSt" min="-100" max="100" value="${params.st}" /></div>
          <div class="slider-row"><div class="slider-head"><span>Matiz</span><strong>${params.hu}°</strong></div><input type="range" id="fHu" min="-180" max="180" value="${params.hu}" /></div>
        `;
        ['Br', 'Ct', 'St', 'Hu'].forEach((k) => {
          const map = { Br: 'br', Ct: 'ct', St: 'st', Hu: 'hu' };
          box.querySelector(`#f${k}`).oninput = (e) => { params[map[k]] = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = e.target.value; updatePrev(); };
        });
      } else if (tab === 'blur') {
        box.innerHTML = `<div class="slider-row"><div class="slider-head"><span>Força</span><strong>${params.blur}px</strong></div><input type="range" id="fBl" min="1" max="24" value="${params.blur}" /></div>`;
        box.querySelector('#fBl').oninput = (e) => { params.blur = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = `${params.blur}px`; updatePrev(); };
      } else if (tab === 'outline') {
        box.innerHTML = `
          <div style="display:flex;gap:10px;align-items:center;"><input type="color" id="fOc" value="${params.outC}" /><input type="range" id="fOw" min="1" max="24" value="${params.outW}" style="flex:1;" /></div>
        `;
        box.querySelector('#fOc').oninput = (e) => { params.outC = e.target.value; updatePrev(); };
        box.querySelector('#fOw').oninput = (e) => { params.outW = Number(e.target.value); updatePrev(); };
      } else if (tab === 'pixel') {
        box.innerHTML = `<div class="slider-row"><div class="slider-head"><span>Tamanho do bloco</span><strong>${params.px}px</strong></div><input type="range" id="fPx" min="3" max="36" value="${params.px}" /></div>`;
        box.querySelector('#fPx').oninput = (e) => { params.px = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = `${params.px}px`; updatePrev(); };
      } else if (tab === 'removebg') {
        box.innerHTML = `
          <div class="slider-row"><div class="slider-head"><span>Tolerância</span><strong>${params.tol}</strong></div><input type="range" id="fTol" min="8" max="120" value="${params.tol}" /></div>
          <label class="quick-toggle"><input type="checkbox" id="fSoft" ${params.soft ? 'checked' : ''} /> <span>Suavizar bordas</span></label>
        `;
        box.querySelector('#fTol').oninput = (e) => { params.tol = Number(e.target.value); e.target.previousElementSibling.lastElementChild.textContent = params.tol; updatePrev(); };
        box.querySelector('#fSoft').onchange = (e) => { params.soft = e.target.checked; updatePrev(); };
      } else {
        box.innerHTML = '<small style="color:var(--muted);">Inverte todas as cores da camada ativa preservando a transparência.</small>';
      }
      updatePrev();
    };

    document.getElementById('mClose').onclick = closeModal;
    document.getElementById('btnFCancel').onclick = closeModal;
    document.getElementById('btnFiltExtract').onclick = () => openExtractLineartLevelsModal(active.canvas, false);
    document.querySelectorAll('#fTabs [data-ft]').forEach((b) => {
      b.onclick = () => {
        tab = b.dataset.ft;
        document.querySelectorAll('#fTabs [data-ft]').forEach((x) => x.classList.toggle('active', x.dataset.ft === tab));
        renderCtrls();
      };
    });
    document.getElementById('btnFApply').onclick = () => {
      if (active.locked) return showToast('Destrave a camada antes de aplicar filtro!');
      pushUndo();
      active.canvas = runF(active.canvas);
      closeModal();
      renderLayersPanel();
      renderMainCanvas();
      showToast('Filtro aplicado!');
    };
    renderCtrls();
  }

  function openCanvasOpsModal() {
    openModal(`
      <div class="modal-head"><h2>🖼️ Tela (Tamanho e Giro)</h2><button class="mini-btn" id="mClose">✕</button></div>
      <div class="btn-row">
        <button id="cRotL" class="pill-btn">↺ Girar −90°</button>
        <button id="cRotR" class="pill-btn">↻ Girar +90°</button>
      </div>
      <div class="btn-row">
        <button id="cFlipH" class="pill-btn">⇄ Espelhar tela H</button>
        <button id="cFlipV" class="pill-btn">⇅ Espelhar tela V</button>
      </div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
        <div><label style="font-size:12px;font-weight:700;">Largura</label><input id="cW" class="text-input" type="number" min="256" max="2560" value="${state.width}" /></div>
        <div><label style="font-size:12px;font-weight:700;">Altura</label><input id="cH" class="text-input" type="number" min="256" max="2560" value="${state.height}" /></div>
      </div>
      <label class="quick-toggle"><input type="checkbox" id="cScale" checked /> <span>Redimensionar a arte junto</span></label>
      <div class="modal-actions">
        <button id="cCancel" class="pill-btn">Fechar</button>
        <button id="cApply" class="pill-btn primary-solid">Aplicar tamanho</button>
      </div>
    `);
    document.getElementById('mClose').onclick = closeModal;
    document.getElementById('cCancel').onclick = closeModal;
    document.getElementById('cRotL').onclick = () => { rotateWholeCanvas(false); closeModal(); };
    document.getElementById('cRotR').onclick = () => { rotateWholeCanvas(true); closeModal(); };
    document.getElementById('cFlipH').onclick = () => { state.layers.forEach((l) => flipLayer(l, true)); closeModal(); };
    document.getElementById('cFlipV').onclick = () => { state.layers.forEach((l) => flipLayer(l, false)); closeModal(); };
    document.getElementById('cApply').onclick = () => {
      const nw = Math.min(2560, Math.max(256, Number(document.getElementById('cW').value) || state.width));
      const nh = Math.min(2560, Math.max(256, Number(document.getElementById('cH').value) || state.height));
      const scaleArt = document.getElementById('cScale').checked;
      pushUndo();
      setSelection(null);
      state.layers.forEach((l) => {
        const nc = createLayerCanvas(nw, nh);
        const ctx = nc.getContext('2d');
        if (scaleArt) ctx.drawImage(l.canvas, 0, 0, nw, nh);
        else ctx.drawImage(l.canvas, (nw - state.width) * 0.5, (nh - state.height) * 0.5);
        l.canvas = nc;
      });
      state.width = nw; state.height = nh;
      syncOverlaySizes();
      closeModal();
      renderAllUI();
      renderMainCanvas();
      showToast(`Tela alterada para ${nw}×${nh}px!`);
    };
  }

  function rotateWholeCanvas(cw) {
    pushUndo();
    setSelection(null);
    const nw = state.height, nh = state.width;
    state.layers.forEach((l) => {
      const nc = createLayerCanvas(nw, nh);
      const ctx = nc.getContext('2d');
      ctx.translate(nw * 0.5, nh * 0.5);
      ctx.rotate(cw ? Math.PI / 2 : -Math.PI / 2);
      ctx.drawImage(l.canvas, -state.width * 0.5, -state.height * 0.5);
      l.canvas = nc;
    });
    state.width = nw; state.height = nh;
    syncOverlaySizes();
    renderAllUI();
    renderMainCanvas();
    showToast(cw ? 'Tela girada +90°!' : 'Tela girada −90°!');
  }

  function openSymmetryModal() {
    openModal(`
      <div class="modal-head"><h2>📐 Réguas, Simetria & Formas Inteligentes</h2><button class="mini-btn" id="mClose">✕</button></div>
      <div class="mini-grid-2">${SYMMETRIES.map((s) => `<button class="chip-toggle ${state.symmetry === s.id ? 'active' : ''}" data-sym="${s.id}" style="min-height:44px;">${s.label}</button>`).join('')}</div>
      <label class="quick-toggle"><input type="checkbox" id="mSmart" ${state.smartShapes ? 'checked' : ''} /> <span>Formas inteligentes (segure o traço para virar linha/círculo/retângulo perfeito)</span></label>
    `);
    document.getElementById('mClose').onclick = closeModal;
    modalCard.querySelectorAll('[data-sym]').forEach((b) => {
      b.onclick = () => { state.symmetry = b.dataset.sym; closeModal(); renderMainCanvas(); showToast(`Régua: ${b.textContent}`); };
    });
    document.getElementById('mSmart').onchange = (e) => { state.smartShapes = e.target.checked; document.getElementById('chkSmartShapes').checked = state.smartShapes; };
  }

  function openAllToolsModal() {
    openModal(`
      <div class="modal-head"><h2>🧰 Todas as Ferramentas</h2><button class="mini-btn" id="mClose">✕</button></div>
      <div class="mini-grid-3">${TOOLS.map((t) => `<button class="mini-tile ${state.tool === t.id ? 'active' : ''}" data-tl="${t.id}" style="min-height:66px;"><span style="font-size:22px;">${t.icon}</span><span>${t.label}</span></button>`).join('')}</div>
      <div class="btn-row">
        <button id="atPhoto" class="pill-btn primary-soft">📷 Adicionar foto</button>
        <button id="atLine" class="pill-btn primary-soft">✏️ Extrair linha</button>
        <button id="atBg" class="pill-btn">🪄 Remover fundo</button>
      </div>
    `);
    document.getElementById('mClose').onclick = closeModal;
    modalCard.querySelectorAll('[data-tl]').forEach((b) => { b.onclick = () => { selectTool(b.dataset.tl); closeModal(); }; });
    document.getElementById('atPhoto').onclick = () => { closeModal(); document.getElementById('photoFileInput').click(); };
    document.getElementById('atLine').onclick = () => { closeModal(); const a = getActiveLayer(); if (a) openExtractLineartLevelsModal(a.canvas, false); };
    document.getElementById('atBg').onclick = () => { closeModal(); openFiltersModal(true); };
  }

  // ==================== SAVE / EXPORT / GALLERY (localStorage + .nyart.json) ====================

  function loadSavedList() {
    try { return JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]'); } catch { return []; }
  }

  function persistSavedList(list) {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(list)); } catch { showToast('Armazenamento do navegador cheio — use Salvar como (.nyart.json)!'); }
  }

  function serializeCurrentProject() {
    const thumb = compositeProject(false);
    const tc = createLayerCanvas(260, Math.max(1, Math.round((260 * state.height) / state.width)));
    tc.getContext('2d').drawImage(thumb, 0, 0, tc.width, tc.height);
    return {
      id: state.projectId,
      name: state.projectName,
      width: state.width,
      height: state.height,
      bgType: state.bgType,
      bgColor: state.bgColor,
      updatedAt: Date.now(),
      thumb: tc.toDataURL('image/png'),
      layers: state.layers.map((l) => ({
        id: l.id, name: l.name, visible: l.visible, locked: l.locked,
        alphaLock: l.alphaLock, clipping: l.clipping, blendMode: l.blendMode,
        opacity: l.opacity, dataUrl: l.canvas.toDataURL('image/png'),
      })),
    };
  }

  function saveCurrentProject(silent = false) {
    const list = loadSavedList().filter((p) => p.id !== state.projectId);
    list.unshift(serializeCurrentProject());
    persistSavedList(list.slice(0, 12));
    if (!silent) showToast(`Projeto "${state.projectName}" salvo!`);
  }

  function duplicateCurrentProject() {
    saveCurrentProject(true);
    state.projectId = uid('nyart');
    state.projectName = `${state.projectName} (cópia)`.slice(0, 80);
    saveCurrentProject(true);
    renderAllUI();
    showToast(`Projeto duplicado: "${state.projectName}"!`);
  }

  function deleteProjectById(id) {
    const list = loadSavedList().filter((p) => p.id !== id);
    persistSavedList(list);
    if (id === state.projectId) {
      createNewBlankProject('Meu Desenho', 1080, 1080, 'transparent', '#FFF0F6');
    }
    showToast('Projeto excluído.');
  }

  function loadSerializedProject(proj) {
    state.projectId = proj.id || uid('nyart');
    state.projectName = proj.name || 'Sem título';
    state.width = proj.width || 1080;
    state.height = proj.height || 1080;
    state.bgType = proj.bgType || 'transparent';
    state.bgColor = proj.bgColor || '#FFF0F6';
    state.undoStack = [];
    state.redoStack = [];
    setSelection(null);
    syncOverlaySizes();
    const promises = (proj.layers || []).map((ld) => new Promise((resolve) => {
      const l = makeLayer(ld.name || 'Camada', state.width, state.height);
      l.id = ld.id || l.id;
      l.visible = ld.visible !== false;
      l.locked = !!ld.locked;
      l.alphaLock = !!ld.alphaLock;
      l.clipping = !!ld.clipping;
      l.blendMode = ld.blendMode || 'source-over';
      l.opacity = typeof ld.opacity === 'number' ? ld.opacity : 1;
      const img = new Image();
      img.onload = () => { l.canvas.getContext('2d').drawImage(img, 0, 0, state.width, state.height); resolve(l); };
      img.onerror = () => resolve(l);
      img.src = ld.dataUrl;
    }));
    Promise.all(promises).then((loaded) => {
      state.layers = loaded.length ? loaded : [makeLayer('Camada 1')];
      state.activeLayerId = state.layers[state.layers.length - 1].id;
      renderAllUI();
      renderMainCanvas();
    });
  }

  function downloadImage(fileName, asJpg) {
    const comp = compositeProject(asJpg);
    const link = document.createElement('a');
    const safe = (fileName || state.projectName || 'Nyart').replace(/[^a-zA-Z0-9À-ÿ _-]/g, '_');
    link.download = `${safe}.${asJpg ? 'jpg' : 'png'}`;
    link.href = comp.toDataURL(asJpg ? 'image/jpeg' : 'image/png', 0.94);
    link.click();
    showToast(asJpg ? 'Imagem JPG baixada!' : 'Imagem PNG baixada (transparência preservada)!');
  }

  function openSaveAsModal() {
    openModal(`
      <div class="modal-head"><h2>💾 Salvar como</h2><button class="mini-btn" id="mClose">✕</button></div>
      <div>
        <label style="font-size:12px;font-weight:700;">Nome do arquivo / projeto</label>
        <input id="saName" class="text-input" value="${escapeHtml(state.projectName)}" />
      </div>
      <div style="display:flex;flex-direction:column;gap:8px;">
        <button id="saPng" class="pill-btn primary-solid" style="width:100%;">⬇️ Baixar PNG (mantém transparência)</button>
        <button id="saJpg" class="pill-btn" style="width:100%;">⬇️ Baixar JPG (fundo branco)</button>
        <button id="saProj" class="pill-btn" style="width:100%;">💾 Salvar cópia na Galeria do navegador</button>
        <button id="saJson" class="pill-btn" style="width:100%;">📦 Exportar arquivo editável (.nyart.json)</button>
      </div>
    `);
    const getName = () => document.getElementById('saName').value.trim() || 'Nyart';
    document.getElementById('mClose').onclick = closeModal;
    document.getElementById('saPng').onclick = () => { downloadImage(getName(), false); closeModal(); };
    document.getElementById('saJpg').onclick = () => { downloadImage(getName(), true); closeModal(); };
    document.getElementById('saProj').onclick = () => {
      const nn = getName();
      if (nn !== state.projectName) state.projectId = uid('nyart');
      state.projectName = nn;
      saveCurrentProject(false);
      renderAllUI();
      closeModal();
    };
    document.getElementById('saJson').onclick = () => {
      const nn = getName();
      state.projectName = nn;
      const blob = new Blob([JSON.stringify(serializeCurrentProject())], { type: 'application/json' });
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = `${nn.replace(/[^a-zA-Z0-9À-ÿ _-]/g, '_')}.nyart.json`;
      a.click();
      closeModal();
      showToast('Arquivo .nyart.json exportado!');
    };
  }

  function openGalleryModal() {
    saveCurrentProject(true);
    const list = loadSavedList();
    openModal(`
      <div class="modal-head"><h2>🎨 Nyart — Minha Galeria</h2><button class="mini-btn" id="mClose">✕</button></div>
      <div class="btn-row">
        <button id="galNew" class="pill-btn primary-solid">+ Nova tela</button>
        <button id="galPhoto" class="pill-btn primary-soft">📷 Importar foto / linha</button>
      </div>
      <div id="galGrid" class="gallery-grid"></div>
    `);
    document.getElementById('mClose').onclick = closeModal;
    document.getElementById('galNew').onclick = openNewProjectModal;
    document.getElementById('galPhoto').onclick = () => { closeModal(); document.getElementById('photoFileInput').click(); };

    const grid = document.getElementById('galGrid');
    if (!list.length) {
      grid.innerHTML = '<p style="color:var(--muted);font-size:13px;">Nenhum desenho salvo ainda. Crie uma nova tela!</p>';
    } else {
      list.forEach((p) => {
        const card = document.createElement('div');
        card.className = 'gallery-card';
        card.innerHTML = `
          <img class="gallery-thumb checker-bg" src="${p.thumb}" alt="${escapeHtml(p.name)}" />
          <div class="gallery-card-foot">
            <div class="gallery-card-title">${escapeHtml(p.name)}</div>
            <div class="gallery-card-sub">${p.width}×${p.height} • ${(p.layers || []).length} cam.</div>
            <div class="gallery-card-actions">
              <button data-g="open">Abrir</button>
              <button data-g="dup">Duplicar</button>
              <button data-g="del" style="color:var(--danger);">Excluir</button>
            </div>
          </div>
        `;
        card.querySelector('.gallery-thumb').onclick = () => { loadSerializedProject(p); closeModal(); };
        card.querySelector('[data-g="open"]').onclick = () => { loadSerializedProject(p); closeModal(); };
        card.querySelector('[data-g="dup"]').onclick = () => {
          const cp = { ...p, id: uid('nyart'), name: `${p.name} (cópia)`, updatedAt: Date.now() };
          const nl = loadSavedList(); nl.unshift(cp); persistSavedList(nl.slice(0, 12));
          openGalleryModal();
        };
        card.querySelector('[data-g="del"]').onclick = () => {
          if (confirm(`Excluir "${p.name}"?`)) { deleteProjectById(p.id); openGalleryModal(); }
        };
        grid.appendChild(card);
      });
    }
  }

  function openNewProjectModal() {
    let selBg = 'transparent';
    let selW = 1080, selH = 1080;
    openModal(`
      <div class="modal-head"><h2>✨ Nova tela Nyart</h2><button class="mini-btn" id="mClose">✕</button></div>
      <input id="npName" class="text-input" value="Meu Desenho" placeholder="Nome do desenho" />
      <div class="mini-grid-2">${PRESETS.map((p, i) => `<button class="chip-toggle ${i === 0 ? 'active' : ''}" data-pre="${i}">${p.label}<br/><small>${p.w}×${p.h}</small></button>`).join('')}</div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
        <div><label style="font-size:12px;font-weight:700;">Largura (personalizado)</label><input id="npW" class="text-input" type="number" min="256" max="2560" value="1080" /></div>
        <div><label style="font-size:12px;font-weight:700;">Altura (personalizado)</label><input id="npH" class="text-input" type="number" min="256" max="2560" value="1080" /></div>
      </div>
      <div style="font-size:12px;font-weight:800;">Fundo inicial</div>
      <div class="bg-cards" id="npBgCards">
        <button class="bg-card active" data-bg="transparent"><span class="bg-swatch checker-bg"></span>Transparente</button>
        <button class="bg-card" data-bg="white"><span class="bg-swatch" style="background:#fff;"></span>Branco</button>
        <button class="bg-card" data-bg="color"><span class="bg-swatch" style="background:#FFF0F6;"></span>Colorido</button>
      </div>
      <input type="color" id="npBgCol" value="#FFF0F6" class="hidden" style="width:100%;height:36px;" />
      <div class="modal-actions">
        <button id="npCancel" class="pill-btn">Cancelar</button>
        <button id="npCreate" class="pill-btn primary-solid">Criar tela</button>
      </div>
    `);
    document.getElementById('mClose').onclick = closeModal;
    document.getElementById('npCancel').onclick = closeModal;
    modalCard.querySelectorAll('[data-pre]').forEach((b) => {
      b.onclick = () => {
        const p = PRESETS[Number(b.dataset.pre)];
        selW = p.w; selH = p.h;
        document.getElementById('npW').value = p.w;
        document.getElementById('npH').value = p.h;
        modalCard.querySelectorAll('[data-pre]').forEach((x) => x.classList.toggle('active', x === b));
      };
    });
    modalCard.querySelectorAll('#npBgCards [data-bg]').forEach((b) => {
      b.onclick = () => {
        selBg = b.dataset.bg;
        modalCard.querySelectorAll('#npBgCards [data-bg]').forEach((x) => x.classList.toggle('active', x === b));
        document.getElementById('npBgCol').classList.toggle('hidden', selBg !== 'color');
      };
    });
    document.getElementById('npCreate').onclick = () => {
      const w = Math.min(2560, Math.max(256, Number(document.getElementById('npW').value) || selW));
      const h = Math.min(2560, Math.max(256, Number(document.getElementById('npH').value) || selH));
      createNewBlankProject(document.getElementById('npName').value.trim() || 'Meu Desenho', w, h, selBg, document.getElementById('npBgCol').value);
      closeModal();
    };
  }

  function createNewBlankProject(name, w, h, bgType, bgColor) {
    state.projectId = uid('nyart');
    state.projectName = name;
    state.width = w;
    state.height = h;
    state.bgType = bgType;
    state.bgColor = bgColor;
    state.zoom = 1;
    state.panX = 0;
    state.panY = 0;
    state.undoStack = [];
    state.redoStack = [];
    setSelection(null);
    const l1 = makeLayer('Camada 1', w, h);
    state.layers = [l1];
    state.activeLayerId = l1.id;
    syncOverlaySizes();
    renderAllUI();
    renderMainCanvas();
  }

  // ==================== FLOATING REFERENCE WINDOW ====================

  const refWin = document.getElementById('referenceWindow');
  const refCanvas = document.getElementById('refCanvas');
  const refCtx = refCanvas.getContext('2d');

  function renderRefCanvas() {
    if (!state.ref.img) return;
    refCanvas.width = 240;
    refCanvas.height = 175;
    refCtx.save();
    refCtx.clearRect(0, 0, refCanvas.width, refCanvas.height);
    if (state.ref.gray) refCtx.filter = 'grayscale(100%)';
    const sc = Math.min(refCanvas.width / state.ref.img.width, refCanvas.height / state.ref.img.height) * state.ref.zoom;
    refCtx.translate(refCanvas.width * 0.5, refCanvas.height * 0.5);
    if (state.ref.flip) refCtx.scale(-1, 1);
    refCtx.drawImage(state.ref.img, -state.ref.img.width * sc * 0.5, -state.ref.img.height * sc * 0.5, state.ref.img.width * sc, state.ref.img.height * sc);
    refCtx.restore();
    document.getElementById('btnRefFlip').classList.toggle('active', state.ref.flip);
    document.getElementById('btnRefGray').classList.toggle('active', state.ref.gray);
  }

  // Drag reference window by header
  let refDrag = null;
  document.getElementById('refHeader').addEventListener('pointerdown', (e) => {
    if (e.target.tagName === 'BUTTON') return;
    refDrag = { sx: e.clientX, sy: e.clientY, ox: refWin.offsetLeft, oy: refWin.offsetTop };
    e.target.setPointerCapture(e.pointerId);
  });
  document.getElementById('refHeader').addEventListener('pointermove', (e) => {
    if (!refDrag) return;
    refWin.style.left = `${Math.max(4, refDrag.ox + e.clientX - refDrag.sx)}px`;
    refWin.style.top = `${Math.max(4, refDrag.oy + e.clientY - refDrag.sy)}px`;
  });
  document.getElementById('refHeader').addEventListener('pointerup', () => { refDrag = null; });

  refCanvas.addEventListener('click', (e) => {
    if (!state.ref.img) return;
    const r = refCanvas.getBoundingClientRect();
    const x = Math.round(((e.clientX - r.left) / r.width) * refCanvas.width);
    const y = Math.round(((e.clientY - r.top) / r.height) * refCanvas.height);
    const d = refCtx.getImageData(x, y, 1, 1).data;
    if (d[3] > 10) {
      const hex = rgbToHex(d[0], d[1], d[2]);
      setColor(hex);
      showToast(`Cor da referência: ${hex}`);
    }
  });

  document.getElementById('refFileInput').onchange = (e) => {
    const file = e.target.files[0];
    e.target.value = '';
    if (!file) return;
    const url = URL.createObjectURL(file);
    const img = new Image();
    img.onload = () => {
      URL.revokeObjectURL(url);
      state.ref.img = img;
      state.ref.visible = true;
      state.ref.zoom = 1;
      refWin.classList.remove('hidden');
      document.getElementById('refEmpty').classList.add('hidden');
      document.getElementById('refPreviewWrap').classList.remove('hidden');
      renderRefCanvas();
      showToast('Imagem de referência carregada! Ela não entra na arte.');
    };
    img.src = url;
  };

  // ==================== WIRE BUTTONS & SHORTCUTS ====================

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, (m) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m]));
  }

  document.getElementById('projectNameInput').oninput = (e) => { state.projectName = e.target.value; };
  document.getElementById('btnGallery').onclick = openGalleryModal;
  document.getElementById('btnUndo').onclick = undo;
  document.getElementById('btnRedo').onclick = redo;
  document.getElementById('btnZoomIn').onclick = () => { if (!state.zoomLocked) { state.zoom = Math.min(8, state.zoom * 1.25); renderAllUI(); renderMainCanvas(); } };
  document.getElementById('btnZoomOut').onclick = () => { if (!state.zoomLocked) { state.zoom = Math.max(0.25, state.zoom / 1.25); renderAllUI(); renderMainCanvas(); } };
  document.getElementById('btnZoomReset').onclick = () => { state.zoom = 1; state.panX = 0; state.panY = 0; renderAllUI(); renderMainCanvas(); };
  document.getElementById('btnZoomLock').onclick = () => { state.zoomLocked = !state.zoomLocked; renderAllUI(); };
  document.getElementById('btnAllTools').onclick = openAllToolsModal;
  document.getElementById('btnSymmetry').onclick = openSymmetryModal;
  document.getElementById('btnFilters').onclick = () => openFiltersModal(false);
  document.getElementById('btnCanvasOps').onclick = openCanvasOpsModal;
  document.getElementById('btnReference').onclick = () => { state.ref.visible = !state.ref.visible; refWin.classList.toggle('hidden', !state.ref.visible); };
  document.getElementById('btnSaveAsTop').onclick = openSaveAsModal;
  document.getElementById('btnToggleLayersMobile').onclick = () => { rightDock.classList.toggle('mobile-open'); switchDockTab('layers'); };

  // Main menu dropdown
  const mainMenu = document.getElementById('mainMenuDropdown');
  document.getElementById('btnMainMenu').onclick = (e) => { e.stopPropagation(); mainMenu.classList.toggle('hidden'); };
  document.addEventListener('click', () => mainMenu.classList.add('hidden'));
  mainMenu.querySelectorAll('[data-menu]').forEach((btn) => {
    btn.onclick = () => {
      mainMenu.classList.add('hidden');
      const act = btn.dataset.menu;
      if (act === 'export-png') downloadImage(state.projectName, false);
      if (act === 'export-jpg') downloadImage(state.projectName, true);
      if (act === 'save') saveCurrentProject(false);
      if (act === 'save-as') openSaveAsModal();
      if (act === 'add-photo') document.getElementById('photoFileInput').click();
      if (act === 'add-camera') document.getElementById('cameraFileInput').click();
      if (act === 'reference') { state.ref.visible = true; refWin.classList.remove('hidden'); }
      if (act === 'canvas-ops') openCanvasOpsModal();
      if (act === 'duplicate') duplicateCurrentProject();
      if (act === 'open-file') document.getElementById('projectFileInput').click();
      if (act === 'toggle-theme') document.body.classList.toggle('dark');
      if (act === 'delete') { if (confirm(`Excluir "${state.projectName}"?`)) deleteProjectById(state.projectId); }
    };
  });

  // Quickbar
  document.getElementById('btnQuickPhoto').onclick = () => document.getElementById('photoFileInput').click();
  document.getElementById('btnQuickCamera').onclick = () => document.getElementById('cameraFileInput').click();
  document.getElementById('btnQuickExtractLine').onclick = () => { const a = getActiveLayer(); if (a) openExtractLineartLevelsModal(a.canvas, false); };
  document.getElementById('btnQuickRemoveBg').onclick = () => openFiltersModal(true);
  document.getElementById('chkSmartShapes').onchange = (e) => { state.smartShapes = e.target.checked; };
  document.getElementById('quickStabilizer').oninput = (e) => { state.stabilizer = Number(e.target.value); document.getElementById('quickStabilizerVal').textContent = state.stabilizer; };
  document.getElementById('btnSelFill').onclick = fillSelection;
  document.getElementById('btnSelErase').onclick = eraseSelection;
  document.getElementById('btnSelInvert').onclick = invertSelection;
  document.getElementById('btnSelClear').onclick = () => setSelection(null);
  document.getElementById('btnTransformApply').onclick = applyTransformDraft;
  document.getElementById('btnTransformCancel').onclick = cancelTransformDraft;

  // Dock tabs & Bottom bar separated taps
  document.querySelectorAll('.dock-tab').forEach((b) => { b.onclick = () => switchDockTab(b.dataset.tab); });
  document.getElementById('bottomToolBtn').onclick = () => { rightDock.classList.add('mobile-open'); switchDockTab(state.tool === 'brush' || state.tool === 'eraser' ? 'brushes' : 'options'); };
  document.getElementById('bottomColorBtn').onclick = () => { rightDock.classList.add('mobile-open'); switchDockTab('color'); };
  document.getElementById('bottomLayerBtn').onclick = () => { rightDock.classList.add('mobile-open'); switchDockTab('layers'); };

  // Reference controls
  document.getElementById('btnRefPickEmpty').onclick = () => document.getElementById('refFileInput').click();
  document.getElementById('btnRefChange').onclick = () => document.getElementById('refFileInput').click();
  document.getElementById('btnRefClose').onclick = () => { state.ref.visible = false; refWin.classList.add('hidden'); };
  document.getElementById('btnRefCollapse').onclick = () => { state.ref.collapsed = !state.ref.collapsed; document.getElementById('refBody').classList.toggle('hidden', state.ref.collapsed); };
  document.getElementById('btnRefZoomIn').onclick = () => { state.ref.zoom = Math.min(3.5, state.ref.zoom * 1.25); renderRefCanvas(); };
  document.getElementById('btnRefZoomOut').onclick = () => { state.ref.zoom = Math.max(0.6, state.ref.zoom / 1.25); renderRefCanvas(); };
  document.getElementById('btnRefFlip').onclick = () => { state.ref.flip = !state.ref.flip; renderRefCanvas(); };
  document.getElementById('btnRefGray').onclick = () => { state.ref.gray = !state.ref.gray; renderRefCanvas(); };

  // File inputs
  document.getElementById('photoFileInput').onchange = (e) => { handleImportedImageFile(e.target.files[0]); e.target.value = ''; };
  document.getElementById('cameraFileInput').onchange = (e) => { handleImportedImageFile(e.target.files[0]); e.target.value = ''; };
  document.getElementById('projectFileInput').onchange = (e) => {
    const f = e.target.files[0]; e.target.value = '';
    if (!f) return;
    const reader = new FileReader();
    reader.onload = () => { try { loadSerializedProject(JSON.parse(reader.result)); showToast('Projeto carregado!'); } catch { showToast('Arquivo inválido.'); } };
    reader.readAsText(f);
  };

  // Keyboard shortcuts
  window.addEventListener('keydown', (e) => {
    if (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA') return;
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'z') { e.preventDefault(); if (e.shiftKey) redo(); else undo(); }
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'y') { e.preventDefault(); redo(); }
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') { e.preventDefault(); saveCurrentProject(false); }
  });

  window.addEventListener('resize', renderMainCanvas);

  // Boot
  buildCheckerPattern();
  createNewBlankProject('Meu Desenho', 1080, 1080, 'transparent', '#FFF0F6');
})();

/* nyartPrintFix v2.3.0 */
(function(){
const PRESETS=[{"name": "Tinta macia", "cat": "Canetas", "base": "dip", "size": 5, "opacity": 100}, {"name": "Tinta dura", "cat": "Canetas", "base": "dip", "size": 8, "opacity": 95}, {"name": "Caneta digital", "cat": "Canetas", "base": "digital", "size": 7, "opacity": 100}, {"name": "Feltro fino", "cat": "Canetas", "base": "eyedropper", "size": 5, "opacity": 90}, {"name": "Feltro grosso", "cat": "Canetas", "base": "eyedropper", "size": 16, "opacity": 85}, {"name": "Caneta de gel", "cat": "Canetas", "base": "digital", "size": 6, "opacity": 95}, {"name": "Esferográfica", "cat": "Canetas", "base": "dip", "size": 4, "opacity": 80}, {"name": "Caligrafia", "cat": "Canetas", "base": "dip", "size": 14, "opacity": 100}, {"name": "Lápis HB", "cat": "Lápis e giz", "base": "pencil", "size": 5, "opacity": 75}, {"name": "Lápis macio", "cat": "Lápis e giz", "base": "pencil", "size": 9, "opacity": 60}, {"name": "Lápis de cor", "cat": "Lápis e giz", "base": "pencil", "size": 8, "opacity": 70}, {"name": "Carvão", "cat": "Lápis e giz", "base": "shape", "size": 18, "opacity": 65}, {"name": "Giz pastel", "cat": "Lápis e giz", "base": "chalk", "size": 20, "opacity": 55}, {"name": "Pincel macio", "cat": "Pintura", "base": "soft", "size": 28, "opacity": 70}, {"name": "Pincel duro", "cat": "Pintura", "base": "oil", "size": 22, "opacity": 95}, {"name": "Aquarela", "cat": "Pintura", "base": "lasso", "size": 30, "opacity": 45}, {"name": "Guache", "cat": "Pintura", "base": "oil", "size": 26, "opacity": 90}, {"name": "Acrílica", "cat": "Pintura", "base": "oil", "size": 20, "opacity": 100}, {"name": "Aerógrafo suave", "cat": "Aerógrafo e spray", "base": "wand", "size": 60, "opacity": 35}, {"name": "Aerógrafo forte", "cat": "Aerógrafo e spray", "base": "wand", "size": 45, "opacity": 65}, {"name": "Spray", "cat": "Aerógrafo e spray", "base": "wand", "size": 70, "opacity": 50}, {"name": "Brilho", "cat": "Efeitos", "base": "text", "size": 18, "opacity": 90}, {"name": "Néon", "cat": "Efeitos", "base": "transform", "size": 12, "opacity": 100}, {"name": "Carimbo flor", "cat": "Efeitos", "base": "sticker", "size": 28, "opacity": 100}];
const dock=document.querySelector('.right-dock');
let lastOpen='';
function closeDock(){if(dock){dock.classList.remove('open','mobile-open');lastOpen='';}}
function openDock(label){if(!dock)return false;if(dock.classList.contains('open')&&lastOpen===label){closeDock();return true;}dock.classList.add('open');lastOpen=label;return false;}
closeDock();
if(dock&&!dock.querySelector('.nyart-close-dock')){const b=document.createElement('button');b.className='nyart-close-dock';b.textContent='✕';b.title='Fechar painel';b.onclick=closeDock;(dock.querySelector('.dock-tabs')||dock).appendChild(b);}
document.addEventListener('click',function(e){const btn=e.target.closest('button');if(!btn||dock&&dock.contains(btn))return;const label=(btn.textContent||'').trim();if(btn.id==='bottomLayerBtn'||btn.id==='btnToggleLayersMobile'||/Camadas/.test(label)){if(openDock('camadas')){e.preventDefault();e.stopPropagation();}}else if(btn.id==='bottomToolBtn'||/Pinc/.test(label)){if(openDock('pincel')){e.preventDefault();e.stopPropagation();}}else if(btn.id==='bottomColorBtn'||/Cores/.test(label)){if(openDock('cores')){e.preventDefault();e.stopPropagation();}}},true);
function addUpdate(){const first=document.querySelector('[data-menu]');const menu=first?first.parentElement:null;if(!menu||menu.querySelector('.nyart-update'))return;const b=document.createElement('button');b.className='nyart-update';b.textContent='🔄 Atualizar aplicativo';b.onclick=async function(){try{if('caches'in window){const ks=await caches.keys();await Promise.all(ks.map(k=>caches.delete(k)));}if(navigator.serviceWorker){const rs=await navigator.serviceWorker.getRegistrations();await Promise.all(rs.map(r=>r.unregister()));}}catch(_){}location.href=location.pathname+'?v=220-'+Date.now();};menu.prepend(b);}
function addTrash(){document.querySelectorAll('.layer-card').forEach(function(card){if(card.querySelector('.nyart-trash'))return;const b=document.createElement('button');b.className='nyart-trash';b.textContent='🗑️';b.title='Excluir esta camada';b.onclick=function(ev){ev.stopPropagation();card.click();setTimeout(function(){const del=document.querySelector('#btnLDel');if(del)del.click();},60);};card.appendChild(b);});}
let applying=false;
function addPresets(){if(applying)return;const item=document.querySelector('.brush-card');if(!item)return;const list=item.parentElement;if(!list||list.querySelector('.nyart-cat'))return;applying=true;const previews={};window.__nyartBrushCards={};const origCards=[...list.querySelectorAll('.brush-card')];origCards.forEach(function(el){const nm=el.querySelector('.brush-card-head span');if(nm)window.__nyartBrushCards[nm.textContent]=el;const img=el.querySelector('img,canvas');const id=el.dataset.id||el.dataset.brush||el.dataset.brushId;if(img&&id)previews[id]=img.src||img.toDataURL();});let html='';let cat='';PRESETS.forEach(function(p,i){if(p.cat!==cat){cat=p.cat;html+='<div class="nyart-cat">'+cat+'</div>';}html+='<button class="nyart-preset" data-i="'+i+'"><b>'+p.name+'</b><small>'+p.size+'px • '+p.opacity+'%</small>'+(previews[p.base]?'<img src="'+previews[p.base]+'" alt="">':'')+'</button>';});list.innerHTML=html;const stash=document.createElement('div');stash.style.display='none';origCards.forEach(c=>stash.appendChild(c));list.appendChild(stash);list.querySelectorAll('.nyart-preset').forEach(function(btn){const p=PRESETS[+btn.dataset.i];const cv=document.createElement('canvas');cv.width=260;cv.height=34;cv.style.width='100%';cv.style.height='34px';btn.appendChild(cv);const c=cv.getContext('2d');c.strokeStyle='#e04c8a';c.globalAlpha=p.opacity/100;c.lineWidth=Math.max(1,Math.min(18,p.size/3));c.lineCap='round';c.beginPath();for(let x=8;x<=252;x+=4){const y=17+Math.sin(x/38)*8;if(x===8)c.moveTo(x,y);else c.lineTo(x,y);}c.stroke();});list.querySelectorAll('.nyart-preset').forEach(function(btn){btn.onclick=function(){const p=PRESETS[+btn.dataset.i];list.querySelectorAll('.nyart-preset').forEach(x=>x.classList.remove('active'));btn.classList.add('active');const LABELS={dip:'Caneta de pena',digital:'Caneta digital',pencil:'Lápis',soft:'Pincel macio',oil:'Pincel de óleo',charcoal:'Carvão',chalk:'Giz',marker:'Marcador',airbrush:'Aerógrafo',heart:'Carimbo Coração',star:'Carimbo Estrela',flower:'Carimbo Flor'};const orig=(window.__nyartBrushCards||{})[LABELS[p.base]];if(orig)orig.click();const ranges=document.querySelectorAll('#dockBrushes input[type=range]');if(ranges[0]){ranges[0].value=p.size;ranges[0].dispatchEvent(new Event('input',{bubbles:true}));}if(ranges[1]){ranges[1].value=p.opacity;ranges[1].dispatchEvent(new Event('input',{bubbles:true}));}};});applying=false;}
function fix(){addUpdate();addTrash();addPresets();}
fix();
})();

/* nyartToolFlyout v2.3.0: clicar Pincel/lapis/borracha etc na lateral abre os tipos AO LADO da ferramenta, nao so embaixo. Rosinha; camadas escondidas; menu atualizado. */
(function(){
var TITLES={brush:'🖌️ Tipos de pincel e lápis',eraser:'🧽 Tipos de borracha',smudge:'👆 Esfumar',blur:'💧 Desfoque',bucket:'🪣 Tipos de preenchimento',eyedropper:'💉 Conta-gotas',wand:'🪄 Varinha mágica',lasso:'➰ Laço',transform:'🔄 Transformar camada',text:'🔤 Tipos de letra',shape:'⬜ Tipos de forma',sticker:'⭐ Adesivos',frame:'🖼️ Tipos de moldura'};
var BRUSH_TOOLS={brush:1,eraser:1,smudge:1,blur:1};
var fly=document.createElement('div');fly.id='toolFlyout';fly.hidden=true;fly.setAttribute('role','dialog');fly.setAttribute('aria-label','Tipos da ferramenta');document.body.appendChild(fly);
var aberto=null,ancora=null;
function dockEscondido(){var d=document.querySelector('.right-dock');if(d)d.classList.remove('open','mobile-open');}
function fechar(){fly.hidden=true;aberto=null;document.querySelectorAll('.tool-btn.flyout-open').forEach(function(b){b.classList.remove('flyout-open');b.setAttribute('aria-expanded','false');});}
function posicionar(){if(!ancora||fly.hidden)return;var rail=document.getElementById('toolRail');var rr=rail?rail.getBoundingClientRect():ancora.getBoundingClientRect();var br=ancora.getBoundingClientRect();fly.style.left=Math.min(rr.right+8,Math.max(96,window.innerWidth-140))+'px';var maxTop=Math.max(60,window.innerHeight-fly.offsetHeight-82);fly.style.top=Math.max(60,Math.min(br.top,maxTop))+'px';}
function abrir(tool,btn){
if(!TITLES[tool]||!btn){fechar();return;}
dockEscondido();aberto=tool;ancora=btn;fly.dataset.tool=tool;fly.innerHTML='';
var head=document.createElement('div');head.className='fly-head';
var tit=document.createElement('b');tit.textContent=TITLES[tool];head.appendChild(tit);
var x=document.createElement('button');x.className='fly-close';x.type='button';x.textContent='✕';x.setAttribute('aria-label','Fechar tipos');x.addEventListener('click',function(e){e.stopPropagation();fechar();});head.appendChild(x);fly.appendChild(head);
var src=document.getElementById(BRUSH_TOOLS[tool]?'dockBrushes':'dockOptions');
var body=document.createElement('div');body.className='fly-body';
if(src&&src.innerHTML.trim()){body.innerHTML=src.innerHTML;}else{body.innerHTML='<div class="fly-note">Toque na tela para usar esta ferramenta.</div>';}
fly.appendChild(body);
var origBtns=src?src.querySelectorAll('button'):[];
body.querySelectorAll('button').forEach(function(b,i){b.addEventListener('click',function(e){e.stopPropagation();e.preventDefault();var o=origBtns[i];if(o)o.click();setTimeout(function(){if(aberto===tool&&!fly.hidden)abrir(tool,btn);},30);});});
var origInputs=src?src.querySelectorAll('input,select,textarea'):[];
body.querySelectorAll('input,select,textarea').forEach(function(inp,i){var o=origInputs[i];if(!o)return;inp.removeAttribute('id');var sync=function(){if(inp.type==='checkbox'||inp.type==='radio')o.checked=inp.checked;else o.value=inp.value;o.dispatchEvent(new Event('input',{bubbles:true}));o.dispatchEvent(new Event('change',{bubbles:true}));};inp.addEventListener('input',sync);inp.addEventListener('change',sync);});
body.querySelectorAll('[id]').forEach(function(el){el.removeAttribute('id');});
document.querySelectorAll('.tool-btn').forEach(function(b){b.classList.toggle('flyout-open',b===btn);b.setAttribute('aria-expanded',b===btn?'true':'false');});
fly.hidden=false;posicionar();
}
document.querySelectorAll('#toolRail .tool-btn').forEach(function(btn){if(TITLES[btn.dataset.tool]){btn.classList.add('has-types');btn.setAttribute('aria-haspopup','dialog');btn.setAttribute('aria-expanded','false');}});
document.addEventListener('click',function(e){
var btn=e.target.closest?e.target.closest('#toolRail .tool-btn'):null;
if(btn&&TITLES[btn.dataset.tool]){if(aberto===btn.dataset.tool&&!fly.hidden){fechar();}else{setTimeout(function(){abrir(btn.dataset.tool,btn);},0);}return;}
if(!fly.hidden&&!(e.target.closest&&e.target.closest('#toolFlyout')))fechar();
});
document.addEventListener('keydown',function(e){if(e.key==='Escape')fechar();});
window.addEventListener('resize',posicionar);
var rail=document.getElementById('toolRail');if(rail)rail.addEventListener('scroll',posicionar,{passive:true});
function addMenu(){
var dd=document.getElementById('mainMenuDropdown');if(!dd||dd.querySelector('[data-menu="tool-types"]'))return;
var item=document.createElement('button');item.type='button';item.dataset.menu='tool-types';item.textContent='🖌️ Tipos da ferramenta';
item.addEventListener('click',function(e){e.stopPropagation();dd.classList.add('hidden');var btn=document.querySelector('#toolRail .tool-btn.active')||document.querySelector('#toolRail .tool-btn');if(btn)abrir(btn.dataset.tool,btn);});
var help=dd.querySelector('[data-menu="help"]');if(help)dd.insertBefore(item,help);else dd.appendChild(item);
}
addMenu();
var bt=document.getElementById('bottomToolBtn');if(bt)bt.title='Tipos da ferramenta (também abre ao lado da ferramenta na lateral)';
dockEscondido();
})();

/* nyartToolFlyoutFix: botoes da lateral nao tem data-tool e sao recriados; identificar pelo rotulo e clicar nos cartoes originais. */
(function(){
var old=document.getElementById('toolFlyout');if(old)old.remove();
var oldItem=document.querySelector('[data-menu="tool-types"]');if(oldItem)oldItem.remove();
var LABELS=[['Pincel','brush','🖌️ Tipos de pincel e lápis'],['Borracha','eraser','🧽 Tipos de borracha'],['Borrar','smudge','👆 Esfumar'],['Desfoque','blur','💧 Desfoque'],['Balde','bucket','🪣 Tipos de preenchimento'],['Conta-gotas','eyedropper','💉 Conta-gotas'],['Varinha','wand','🪄 Varinha mágica'],['Laço','lasso','➰ Laço'],['Laco','lasso','➰ Laço'],['Transformar','transform','🔄 Transformar camada'],['Texto','text','🔤 Tipos de letra'],['Forma','shape','⬜ Tipos de forma'],['Adesivo','sticker','⭐ Adesivos'],['Moldura','frame','🖼️ Tipos de moldura']];
var BRUSH_TOOLS={brush:1,eraser:1,smudge:1,blur:1};
function toolOf(btn){if(!btn)return null;var t=btn.textContent||'';for(var i=0;i<LABELS.length;i++){if(t.indexOf(LABELS[i][0])>=0)return LABELS[i];}return null;}
function btnOf(tool){var found=null;document.querySelectorAll('#toolRail .tool-btn').forEach(function(b){var info=toolOf(b);if(info&&info[1]===tool)found=b;});return found;}
var fly=document.createElement('div');fly.id='toolFlyout';fly.hidden=true;fly.setAttribute('role','dialog');fly.setAttribute('aria-label','Tipos da ferramenta');document.body.appendChild(fly);
var aberto=null;
function dockEscondido(){var d=document.querySelector('.right-dock');if(d)d.classList.remove('open','mobile-open');}
function marcar(){document.querySelectorAll('#toolRail .tool-btn').forEach(function(b){var info=toolOf(b);b.classList.add('has-types');b.setAttribute('aria-haspopup','dialog');var on=!!(info&&info[1]===aberto&&!fly.hidden);b.classList.toggle('flyout-open',on);b.setAttribute('aria-expanded',on?'true':'false');});}
function fechar(){fly.hidden=true;aberto=null;marcar();}
function posicionar(){if(fly.hidden||!aberto)return;var btn=btnOf(aberto);if(!btn)return;var rail=document.getElementById('toolRail');var rr=rail?rail.getBoundingClientRect():btn.getBoundingClientRect();var br=btn.getBoundingClientRect();fly.style.left=Math.min(rr.right+8,Math.max(96,window.innerWidth-140))+'px';var maxTop=Math.max(60,window.innerHeight-fly.offsetHeight-82);fly.style.top=Math.max(60,Math.min(br.top,maxTop))+'px';}
function abrir(info){
if(!info){fechar();return;}
var tool=info[1];dockEscondido();aberto=tool;fly.dataset.tool=tool;fly.innerHTML='';
var head=document.createElement('div');head.className='fly-head';
var tit=document.createElement('b');tit.textContent=info[2];head.appendChild(tit);
var x=document.createElement('button');x.className='fly-close';x.type='button';x.textContent='✕';x.setAttribute('aria-label','Fechar tipos');x.addEventListener('click',function(e){e.stopPropagation();fechar();});head.appendChild(x);fly.appendChild(head);
var src=document.getElementById(BRUSH_TOOLS[tool]?'dockBrushes':'dockOptions');
var body=document.createElement('div');body.className='fly-body';
if(src&&src.innerHTML.trim())body.innerHTML=src.innerHTML;else body.innerHTML='<div class="fly-note">Toque na tela para usar esta ferramenta.</div>';
fly.appendChild(body);
var SEL='button,.brush-card,.mini-tile,.swatch-btn';
var orig=src?src.querySelectorAll(SEL):[];
body.querySelectorAll(SEL).forEach(function(el,i){el.addEventListener('click',function(e){e.stopPropagation();e.preventDefault();var o=orig[i];if(o)o.click();setTimeout(function(){if(aberto===tool&&!fly.hidden)abrir(info);},40);});});
var origInputs=src?src.querySelectorAll('input,select,textarea'):[];
body.querySelectorAll('input,select,textarea').forEach(function(inp,i){var o=origInputs[i];if(!o)return;var sync=function(){if(inp.type==='checkbox'||inp.type==='radio')o.checked=inp.checked;else o.value=inp.value;o.dispatchEvent(new Event('input',{bubbles:true}));o.dispatchEvent(new Event('change',{bubbles:true}));};inp.addEventListener('input',sync);inp.addEventListener('change',sync);});
body.querySelectorAll('[id]').forEach(function(el){el.removeAttribute('id');});
fly.hidden=false;marcar();posicionar();
}
document.addEventListener('click',function(e){
var btn=e.target.closest?e.target.closest('#toolRail .tool-btn'):null;
if(btn){var info=toolOf(btn);if(info){if(aberto===info[1]&&!fly.hidden)fechar();else setTimeout(function(){abrir(info);},0);}return;}
if(!fly.hidden&&!(e.target.closest&&e.target.closest('#toolFlyout')))fechar();
});
document.addEventListener('keydown',function(e){if(e.key==='Escape')fechar();});
window.addEventListener('resize',posicionar);
var rail=document.getElementById('toolRail');if(rail)rail.addEventListener('scroll',posicionar,{passive:true});
function addMenu(){
marcar();
var dd=document.getElementById('mainMenuDropdown');if(!dd||dd.querySelector('[data-menu="tool-types"]'))return;
var item=document.createElement('button');item.type='button';item.dataset.menu='tool-types';item.textContent='🖌️ Tipos da ferramenta';
item.addEventListener('click',function(e){e.stopPropagation();dd.classList.add('hidden');var btn=document.querySelector('#toolRail .tool-btn.active')||document.querySelector('#toolRail .tool-btn');abrir(toolOf(btn));});
var help=dd.querySelector('[data-menu="help"]');if(help)dd.insertBefore(item,help);else dd.appendChild(item);
}
addMenu();
var railEl=document.getElementById('toolRail');if(railEl)
var ddEl=document.getElementById('mainMenuDropdown');if(ddEl)
dockEscondido();
})();

;/* NYART231 clicar Pincel na esquerda abre tipos colados nela; direito so Cores/Camadas */
(function(){
 if(window.__ny231) return; window.__ny231=1;
 var dock=null, fly=null, aberto=null;
 var MAP=[['Pincel','brushes','Tipos de pincel'],['Borracha','brushes','Borracha'],['Esfumar','brushes','Esfumar'],['Desfoque','brushes','Desfoque'],['Linha','options','Linha'],['Forma','options','Forma'],['Preencher','options','Preencher'],['Texto','options','Texto'],['Mover','options','Mover'],['Conta-gotas','options','Conta-gotas']];
 function $(i){return document.getElementById(i);}
 function esconderDock(){if(dock){dock.classList.remove('open','mobile-open','ny-open');dock.setAttribute('aria-hidden','true');}}
 function mostrarDock(){if(dock){dock.classList.remove('open','mobile-open');dock.classList.add('ny-open');dock.removeAttribute('aria-hidden');}}
 function fecharFly(){if(fly)fly.hidden=true;aberto=null;}
 function infoDe(btn){var t=(btn&&btn.textContent)||'';for(var i=0;i<MAP.length;i++)if(t.indexOf(MAP[i][0])>-1)return MAP[i];return null;}
 function abrir(info,btn){
   if(!fly||!info)return;
   if(aberto===info[0]&&!fly.hidden){fecharFly();esconderDock();return;}
   aberto=info[0];
   var src=$(info[1]==='brushes'?'dockBrushes':'dockOptions');
   fly.innerHTML='<div class="ny-fly-head"><strong>'+info[2]+'</strong><button type="button" class="ny-fly-x" aria-label="Fechar">X</button></div><div class="ny-fly-body"></div>';
   var body=fly.querySelector('.ny-fly-body'); if(src)body.innerHTML=src.innerHTML;
   var SEL='button,.brush-card,input,select'; var orig=src?src.querySelectorAll(SEL):[];
   fly.querySelectorAll(SEL).forEach(function(el,idx){var o=orig[idx];if(!o)return;
     if(el.tagName==='INPUT'||el.tagName==='SELECT'){el.value=o.value;el.addEventListener('input',function(){o.value=el.value;o.dispatchEvent(new Event('input',{bubbles:true}));o.dispatchEvent(new Event('change',{bubbles:true}));});}
     else el.addEventListener('click',function(ev){ev.stopPropagation();o.click();if(el.classList.contains('brush-card')||(el.closest&&el.closest('.brush-card'))){setTimeout(function(){fecharFly();esconderDock();},60);}else{setTimeout(function(){if(aberto){aberto=null;abrir(info,btn);}},80);}});});
   fly.querySelector('.ny-fly-x').addEventListener('click',function(ev){ev.stopPropagation();fecharFly();});
   fly.hidden=false;
   var rail=$('toolRail'),rr=rail?rail.getBoundingClientRect():{right:58,top:52};
   var br=btn?btn.getBoundingClientRect():{top:rr.top+8};
   var left=Math.round(rr.right+6); fly.style.left=left+'px';
   fly.style.width=Math.min(304,Math.max(210,window.innerWidth-left-8))+'px';
   var top=Math.max(56,Math.min(br.top,window.innerHeight-200)); fly.style.top=top+'px';
   fly.style.maxHeight=Math.max(220,window.innerHeight-top-76)+'px'; esconderDock();
 }
 function init(){
   dock=$('rightDock');if(!dock)return;
   var old=$('toolFlyout');if(old)old.remove();
   fly=document.createElement('section');fly.id='nyBrushFlyout';fly.hidden=true;document.body.appendChild(fly);
   esconderDock();setTimeout(esconderDock,300);setTimeout(esconderDock,1200);
   new MutationObserver(function(){if(dock.classList.contains('open')||dock.classList.contains('mobile-open')){dock.classList.remove('open','mobile-open');if(!dock.classList.contains('ny-open'))dock.setAttribute('aria-hidden','true');}}).observe(dock,{attributes:true,attributeFilter:['class']});
   document.addEventListener('click',function(ev){var t=ev.target;
     var railBtn=t.closest?t.closest('#toolRail .tool-btn, #toolRail button'):null;
     if(railBtn){var info=infoDe(railBtn);if(info)setTimeout(function(){abrir(info,railBtn);},0);else{fecharFly();esconderDock();}return;}
     if(t.closest&&t.closest('#bottomToolBtn')){ev.preventDefault();ev.stopPropagation();var active=document.querySelector('#toolRail .tool-btn.active');var info2=(active&&infoDe(active))||MAP[0];var anchor=active||document.querySelector('#toolRail .tool-btn');setTimeout(function(){abrir(info2,anchor);},0);return;}
     if(t.closest&&t.closest('#bottomColorBtn,#bottomLayerBtn,#btnToggleLayersMobile')){fecharFly();setTimeout(mostrarDock,0);return;}
     if(t.closest&&t.closest('.nyart-close-dock')){setTimeout(esconderDock,0);return;}
     if(fly&&!fly.hidden&&!(t.closest&&t.closest('#nyBrushFlyout')))fecharFly();
   },true);
 }
 if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',init);else init();
})();

/* v2.4.0: painel lateral encaixado (X fecha, arrastar encolhe) */
(()=>{
  function init(){
    if(document.getElementById('nySidePanel')) return true;
    const workspace=document.querySelector('.workspace');
    const rail=document.querySelector('.tool-rail');
    const stage=document.querySelector('.canvas-stage');
    const flyouts=['nyBrushFlyout','nyBrushFlyout'].map(id=>document.getElementById(id)).filter(Boolean).filter((el,i,arr)=>!arr.some(o=>o!==el&&o.contains(el)));
    if(!workspace||!flyouts.length) return false;
    const panel=document.createElement('div');
    panel.id='nySidePanel'; panel.hidden=true;
    let w=252;
    try{ w=parseInt(localStorage.getItem('nyPanelW')||'',10)||Math.min(252,Math.max(180,Math.round(innerWidth*0.48))); }catch(e){}
    function setW(v,save){
      const max=Math.max(170,Math.round(workspace.clientWidth*0.68));
      w=Math.max(140,Math.min(max,Math.round(v)));
      panel.style.setProperty('--ny-panel-w',w+'px');
      panel.classList.toggle('ny-narrow',w<205);
      if(save){ try{localStorage.setItem('nyPanelW',String(w));}catch(e){} }
    }
    setW(w,false);
    if(rail&&rail.parentElement===workspace) rail.after(panel);
    else if(stage&&stage.parentElement===workspace) stage.before(panel);
    else workspace.prepend(panel);
    flyouts.forEach(f=>{f.classList.add('ny-docked-flyout');panel.appendChild(f);});
    const x=document.createElement('button');
    x.type='button'; x.className='ny-panel-x'; x.textContent='\u2715';
    x.title='Fechar'; x.setAttribute('aria-label','Fechar opcoes da ferramenta');
    const drag=document.createElement('div');
    drag.className='ny-panel-drag'; drag.title='Arraste para encolher ou aumentar';
    drag.setAttribute('aria-label','Arraste para encolher o painel');
    panel.append(x,drag);
    function visible(f){ return !f.hidden && getComputedStyle(f).display!=='none'; }
    let wasOpen=false;
    function sync(){
      const open=flyouts.some(visible);
      panel.hidden=!open;
      if(open!==wasOpen){ wasOpen=open; setTimeout(()=>void 0,60); }
    }
    function fechar(){
      flyouts.forEach(f=>{ const b=f.querySelector('[data-close]'); if(b) b.click(); f.hidden=true; });
      sync();
    }
    x.addEventListener('click',e=>{e.stopPropagation();fechar();}); panel.addEventListener('click',e=>{if(!flyouts.some(f=>f.contains(e.target)))e.stopPropagation();});
    drag.addEventListener('pointerdown',e=>{
      e.preventDefault(); e.stopPropagation();
      const startX=e.clientX, startW=w; let raf=0, fechou=false;
      try{drag.setPointerCapture(e.pointerId);}catch(err){}
      function move(ev){
        const raw=startW+(ev.clientX-startX);
        if(raw<112){ fechou=true; fechar(); cleanup(); return; }
        setW(raw,false);
        if(!raf) raf=requestAnimationFrame(()=>{raf=0;void 0;});
      }
      function cleanup(){ removeEventListener('pointermove',move); removeEventListener('pointerup',up); removeEventListener('pointercancel',up); }
      function up(){ cleanup(); setW(w,true); if(!fechou)setTimeout(()=>{flyouts.forEach(f=>{f.hidden=false;});sync();},80); }
      addEventListener('pointermove',move); addEventListener('mousemove',move);
      addEventListener('pointerup',up);
      addEventListener('pointercancel',up);
    });
    drag.addEventListener('click',e=>{e.stopPropagation();e.preventDefault();}); drag.addEventListener('dblclick',e=>{e.stopPropagation();setW(252,true);void 0;});
    const obs=new MutationObserver(sync);
    flyouts.forEach(f=>obs.observe(f,{attributes:true,attributeFilter:['hidden','class','style']}));
    sync();
    return true;
  }
  if(!init()){
    let tries=0;
    const t=setInterval(()=>{ if(init()||++tries>50) clearInterval(t); },100);
    document.addEventListener('DOMContentLoaded',init);
  }
})();

/* NY241-PAINEL-ENCAIXADO: move o antigo painel direito para dentro da area de
   trabalho, logo apos a barra de ferramentas da esquerda. Ele passa a ocupar
   espaco proprio (o desenho encolhe ao lado, nada fica por cima), abre ao
   clicar numa ferramenta, fecha no X e encolhe arrastando a borda direita. */
(function(){
  function init(){
    var dock=document.getElementById('rightDock');
    var rail=document.getElementById('toolRail');
    var stage=document.getElementById('canvasStage');
    if(!dock||!rail||!stage||dock.dataset.ny241)return;
    dock.dataset.ny241='1';
    dock.classList.remove('open','mobile-open','ny-open');
    dock.classList.add('ny-docked');
    stage.parentNode.insertBefore(dock,stage);
    var head=document.createElement('div');
    head.className='ny-dock-head';
    var title=document.createElement('span');
    title.id='nyDockTitle';title.textContent='Opções';
    var close=document.createElement('button');
    close.type='button';close.className='ny-dock-close';
    close.textContent='✕';close.title='Fechar painel';
    close.setAttribute('aria-label','Fechar painel');
    head.appendChild(title);head.appendChild(close);
    dock.insertBefore(head,dock.firstChild);
    var grip=document.createElement('div');
    grip.className='ny-dock-resize';grip.textContent='⋮';
    grip.title='Arraste para encolher ou alargar o painel';
    dock.appendChild(grip);
    var fly=document.getElementById('toolFlyout');
    if(fly)fly.style.display='none';
    var labels={brush:'Pincel',eraser:'Borracha',smudge:'Borrar',blur:'Desfoque',bucket:'Balde',eyedropper:'Conta-gotas',wand:'Varinha',lasso:'Laço',transform:'Transformar',text:'Texto',shape:'Formas',sticker:'Adesivos',frame:'Moldura'};
    function refit(){try{if(typeof fitCanvas==='function')fitCanvas();}catch(e){} try{window.dispatchEvent(new Event('resize'));}catch(e){}}
    function show(tab,label){
      dock.classList.remove('open','mobile-open','ny-open');
      dock.classList.add('ny-show');
      if(label)title.textContent=label;
      var tb=dock.querySelector('.dock-tab[data-tab="'+tab+'"]');if(tb)tb.click();
      try{if(tab==='options'&&typeof renderToolOptions==='function')renderToolOptions();}catch(e){}
      try{if(tab==='brushes'&&typeof renderBrushDock==='function')renderBrushDock();}catch(e){}
      try{if(tab==='layers'&&typeof renderLayers==='function')renderLayers();}catch(e){}
      setTimeout(refit,30);
    }
    function hide(){dock.classList.remove('ny-show','open','mobile-open','ny-open');setTimeout(refit,30);}
    close.addEventListener('click',function(ev){ev.preventDefault();ev.stopPropagation();hide();});
    function openForTool(tool){
      var tab=(tool==='brush'||tool==='eraser')?'brushes':'options';
      show(tab,'Opções — '+(labels[tool]||tool));
    }
    function toolFromBtn(btn){if(!btn)return 'brush';var t=btn.getAttribute('data-tool');if(t)return t;var txt=(btn.textContent||'')+' '+(btn.title||'');for(var k in labels){if(txt.indexOf(labels[k])>=0)return k;}return 'brush';}
    rail.addEventListener('click',function(ev){
      var btn=ev.target.closest?ev.target.closest('button'):null;
      if(!btn)return;
      var tool=toolFromBtn(btn);
      setTimeout(function(){openForTool(tool);},0);
    });
    var bt=document.getElementById('bottomToolBtn');
    if(bt)bt.addEventListener('click',function(){setTimeout(function(){openForTool(toolFromBtn(document.querySelector('#toolRail button.active')));},0);});
    var bc=document.getElementById('bottomColorBtn');
    if(bc)bc.addEventListener('click',function(){setTimeout(function(){show('color','Cor');},0);});
    var bl=document.getElementById('bottomLayersBtn');
    if(bl)bl.addEventListener('click',function(){setTimeout(function(){show('layers','Camadas');},0);});
    new MutationObserver(function(){
      if(dock.classList.contains('open')||dock.classList.contains('mobile-open')||dock.classList.contains('ny-open')){
        dock.classList.remove('open','mobile-open','ny-open');
        if(!dock.classList.contains('ny-show')){dock.classList.add('ny-show');setTimeout(refit,30);}
      }
    }).observe(dock,{attributes:true,attributeFilter:['class']});
    var dragging=false,startX=0,startW=252;
    grip.addEventListener('pointerdown',function(ev){
      dragging=true;startX=ev.clientX;startW=dock.getBoundingClientRect().width;
      try{grip.setPointerCapture(ev.pointerId);}catch(e){}
      ev.preventDefault();ev.stopPropagation();
    });
    grip.addEventListener('pointermove',function(ev){
      if(!dragging)return;
      var max=Math.min(440,Math.floor(window.innerWidth*0.64));
      var w=Math.max(150,Math.min(max,startW+(ev.clientX-startX)));
      dock.style.setProperty('--ny-dock-w',w+'px');
    });
    function endDrag(){if(dragging){dragging=false;refit();}}
    grip.addEventListener('pointerup',endDrag);
    grip.addEventListener('pointercancel',endDrag);
    hide();
  }
  if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',init);
  else init();
})();
