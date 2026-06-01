(function () {
  const state = {
    selectedFile: null,
    viewer: null,
    loadTimeout: null,
    debug: false
  };

  function detectDebugBuild () {
    if (!window.FreeCadViewer || typeof window.FreeCadViewer.isDebugBuild !== "function") {
      return false;
    }

    try {
      return window.FreeCadViewer.isDebugBuild() === true;
    } catch (error) {
      return false;
    }
  }

  function debugLog (message) {
    if (state.debug) {
      console.log(message);
    }
  }

  function debugError (message) {
    if (state.debug) {
      console.error(message);
    }
  }

  function setText (id, text) {
    const element = document.getElementById(id);
    if (element) {
      element.textContent = text;
    }
  }

  function showOverlay (status, title, details) {
    debugLog("OfflineFreeCadViewer overlay: " + JSON.stringify({ status, title, details }));
    setText("offline-overlay-status", status);
    setText("offline-overlay-title", title);
    setText("offline-overlay-details", details || "");
    const overlay = document.getElementById("offline-overlay");
    if (overlay) {
      overlay.classList.remove("is_hidden");
    }
  }

  function hideOverlay () {
    const overlay = document.getElementById("offline-overlay");
    if (overlay) {
      overlay.classList.add("is_hidden");
    }
  }

  function showError (message, details) {
    debugError("OfflineFreeCadViewer error: " + JSON.stringify({ message, details }));
    clearLoadTimeout();
    showOverlay("Viewer Error", message, details || "");
    document.body.classList.add("offline_error_visible");
  }

  function clearLoadTimeout () {
    if (state.loadTimeout !== null) {
      clearTimeout(state.loadTimeout);
      state.loadTimeout = null;
    }
  }

  function selectedFile () {
    if (!window.FreeCadViewer) {
      return { available: false, error: "Could not pass file to viewer." };
    }

    try {
      return JSON.parse(window.FreeCadViewer.getSelectedFile());
    } catch (error) {
      return { available: false, error: "Could not pass file to viewer." };
    }
  }

  function selectedFileIsSupported (file) {
    return file &&
      file.available === true &&
      typeof file.displayName === "string" &&
      file.displayName.toLowerCase().endsWith(".fcstd") &&
      typeof file.localUrl === "string";
  }

  function modelStats () {
    const model = state.viewer && state.viewer.GetModel ? state.viewer.GetModel() : null;
    if (!model) {
      return null;
    }

    return {
      meshCount: model.MeshCount(),
      meshInstanceCount: model.MeshInstanceCount(),
      vertexCount: model.VertexCount(),
      triangleCount: model.TriangleCount(),
      lineCount: model.LineCount()
    };
  }

  function canvasDiagnostics () {
    const canvas = document.querySelector("#viewer-host canvas");
    if (!canvas) {
      return { canvas: null, webgl: null };
    }

    const rect = canvas.getBoundingClientRect();
    let webgl = null;
    try {
      const context = canvas.getContext("webgl2") || canvas.getContext("webgl");
      webgl = {
        available: Boolean(context),
        drawingBufferWidth: context ? context.drawingBufferWidth : null,
        drawingBufferHeight: context ? context.drawingBufferHeight : null,
        renderer: context ? context.getParameter(context.RENDERER) : null,
        vendor: context ? context.getParameter(context.VENDOR) : null
      };
    } catch (error) {
      webgl = {
        available: false,
        error: error.message
      };
    }

    return {
      canvas: {
        width: Math.round(rect.width),
        height: Math.round(rect.height),
        attrWidth: canvas.getAttribute("width"),
        attrHeight: canvas.getAttribute("height")
      },
      webgl
    };
  }

  function sizeViewerHost () {
    const host = document.getElementById("viewer-host");
    if (!host) {
      return null;
    }

    const width = Math.max(1, window.innerWidth || document.documentElement.clientWidth || 1);
    const height = Math.max(1, window.innerHeight || document.documentElement.clientHeight || 1);
    host.style.width = width + "px";
    host.style.height = height + "px";
    return host;
  }

  function logViewerState (phase) {
    debugLog("OfflineFreeCadViewer state: " + JSON.stringify({
      phase,
      viewport: {
        width: window.innerWidth,
        height: window.innerHeight
      },
      host: {
        width: document.getElementById("viewer-host").clientWidth,
        height: document.getElementById("viewer-host").clientHeight
      },
      model: modelStats(),
      canvas: canvasDiagnostics()
    }));
  }

  function resizeAndRender () {
    if (!state.viewer) {
      return;
    }

    sizeViewerHost();
    state.viewer.Resize();
    const viewer = state.viewer.GetViewer ? state.viewer.GetViewer() : null;
    if (viewer && typeof viewer.Render === "function") {
      viewer.Render();
    }
    logViewerState("resize_render");
  }

  function onModelLoaded () {
    clearLoadTimeout();
    const stats = modelStats();
    debugLog("OfflineFreeCadViewer embedded model loaded: " + JSON.stringify(stats));

    if (!stats || (stats.triangleCount === 0 && stats.lineCount === 0 && stats.vertexCount === 0)) {
      showError(
        "No visible geometry was found.",
        "The file may contain FreeCAD features not supported by this viewer."
      );
      return;
    }

    document.body.classList.remove("offline_error_visible");
    showOverlay(
      "Model Loaded",
      "FreeCAD model loaded",
      "Use one finger to rotate, pinch to zoom, and drag with two fingers to pan."
    );

    requestAnimationFrame(resizeAndRender);
    setTimeout(resizeAndRender, 150);
    setTimeout(resizeAndRender, 600);
    setTimeout(hideOverlay, 1400);
  }

  function onModelLoadFailed () {
    showError(
      "The model could not be parsed.",
      "The file may contain FreeCAD features not supported by this viewer."
    );
  }

  function startLoadTimeout () {
    clearLoadTimeout();
    state.loadTimeout = setTimeout(function () {
      showError(
        "The model could not be parsed.",
        "Loading did not finish. The file may contain FreeCAD features not supported by this viewer."
      );
    }, 30000);
  }

  function startViewer () {
    state.debug = detectDebugBuild();
    const file = selectedFile();
    state.selectedFile = file;

    if (!file.available) {
      showError("Could not pass file to viewer.", file.error || "No selected .FCStd file was provided.");
      return;
    }

    if (!selectedFileIsSupported(file)) {
      showError("The file format is unsupported.", "This MVP opens FreeCAD .FCStd files only.");
      return;
    }

    if (!window.OV || typeof window.OV.EmbeddedViewer !== "function") {
      showError("Could not load viewer.", "The bundled Online3DViewer runtime did not initialize.");
      return;
    }

    const host = sizeViewerHost();
    showOverlay(
      "Offline Viewer Loaded",
      "Loading .FCStd model...",
      "Loading local cache file: " + file.displayName + " (" + file.sizeBytes + " bytes)"
    );

    debugLog("OfflineFreeCadViewer selected file: " + JSON.stringify(file));
    state.viewer = new window.OV.EmbeddedViewer(host, {
      backgroundColor: new window.OV.RGBAColor(31, 41, 55, 255),
      defaultColor: new window.OV.RGBColor(255, 193, 7),
      defaultLineColor: new window.OV.RGBColor(255, 255, 255),
      edgeSettings: new window.OV.EdgeSettings(true, new window.OV.RGBColor(255, 255, 255), 1),
      environmentSettings: new window.OV.EnvironmentSettings([
        "assets/envmaps/fishermans_bastion/posx.jpg",
        "assets/envmaps/fishermans_bastion/negx.jpg",
        "assets/envmaps/fishermans_bastion/posy.jpg",
        "assets/envmaps/fishermans_bastion/negy.jpg",
        "assets/envmaps/fishermans_bastion/posz.jpg",
        "assets/envmaps/fishermans_bastion/negz.jpg"
      ], false),
      onModelLoaded,
      onModelLoadFailed
    });

    startLoadTimeout();
    logViewerState("before_load");
    state.viewer.LoadModelFromUrlList([file.localUrl]);
  }

  window.addEventListener("load", startViewer);
  window.addEventListener("resize", resizeAndRender);
})();
