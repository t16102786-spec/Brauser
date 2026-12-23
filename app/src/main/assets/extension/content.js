(function () {
  // GeckoView не передаёт конфиг из Kotlin напрямую в JS.
  // Используем prefs, установленные в GeckoRuntimeSettings, или
  // детерминированный seed из localStorage-подобного хранилища.
  // Для MVP — фиксированный конфиг; для продакшена пробрасывайте seed через prefs.

  const c = {
    platform: "Linux armv8l",
    hardwareConcurrency: 8,
    deviceMemory: 4,
    locale: "en-US",
    languages: ["en-US", "en"],
    screenWidth: 1080,
    screenHeight: 2400,
    devicePixelRatio: 2.625,
    timezone: "Europe/Berlin",
    webglVendor: "Qualcomm",
    webglRenderer: "Adreno (TM) 740",
    canvasSeed: 123456,
    audioSeed: 654321
  };

  const def = (obj, p, v) => {
    try { Object.defineProperty(obj, p, { get: () => v, configurable: true }); } catch (e) {}
  };

  def(Navigator.prototype, 'platform', c.platform);
  def(Navigator.prototype, 'hardwareConcurrency', c.hardwareConcurrency);
  def(Navigator.prototype, 'deviceMemory', c.deviceMemory);
  def(Navigator.prototype, 'language', c.locale);
  def(Navigator.prototype, 'languages', c.languages);

  def(Screen.prototype, 'width', c.screenWidth);
  def(Screen.prototype, 'height', c.screenHeight);
  def(Screen.prototype, 'availWidth', c.screenWidth);
  def(Screen.prototype, 'availHeight', c.screenHeight - 48);
  def(window, 'devicePixelRatio', c.devicePixelRatio);

  try {
    const OrigDTF = Intl.DateTimeFormat;
    const tz = c.timezone;
    Intl.DateTimeFormat = function (locales, opts) {
      opts = Object.assign({}, opts, { timeZone: tz });
      return new OrigDTF(locales, opts);
    };
    Intl.DateTimeFormat.prototype = OrigDTF.prototype;
  } catch (e) {}

  try {
    const seed = c.canvasSeed;
    const rnd = (i) => { const x = Math.sin(seed + i) * 10000; return x - Math.floor(x); };
    const orig = CanvasRenderingContext2D.prototype.getImageData;
    CanvasRenderingContext2D.prototype.getImageData = function (x, y, w, h) {
      const data = orig.call(this, x, y, w, h);
      const d = data.data;
      for (let i = 0; i < d.length; i += 4) {
        const n = rnd(i) * 2 - 1;
        d[i] = Math.max(0, Math.min(255, d[i] + n));
        d[i+1] = Math.max(0, Math.min(255, d[i+1] + n));
        d[i+2] = Math.max(0, Math.min(255, d[i+2] + n));
      }
      return data;
    };
  } catch (e) {}

  try {
    const patchGL = (proto) => {
      if (!proto) return;
      const orig = proto.getParameter;
      proto.getParameter = function (p) {
        if (p === 0x1F00) return c.webglVendor;
        if (p === 0x1F01) return c.webglRenderer;
        return orig.call(this, p);
      };
    };
    patchGL(window.WebGLRenderingContext && WebGLRenderingContext.prototype);
    patchGL(window.WebGL2RenderingContext && WebGL2RenderingContext.prototype);
  } catch (e) {}

  try {
    const seed = c.audioSeed;
    const noise = (i) => (Math.sin(seed + i) * 10000 % 1) * 1e-7;
    const orig = AnalyserNode.prototype.getFloatFrequencyData;
    AnalyserNode.prototype.getFloatFrequencyData = function (arr) {
      orig.call(this, arr);
      for (let i = 0; i < arr.length; i++) arr[i] += noise(i);
    };
  } catch (e) {}
})();
