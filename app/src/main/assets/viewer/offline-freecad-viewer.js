(function () {
  function selectedFile () {
    if (!window.FreeCadViewer) {
      return { available: false };
    }
    try {
      return JSON.parse(window.FreeCadViewer.getSelectedFile());
    } catch (error) {
      return { available: false };
    }
  }

  const file = selectedFile();
  if (file.available && file.localUrl) {
    window.location.hash = "model=" + file.localUrl;
  }

  window.addEventListener("load", function () {
    const selectedFileElement = document.getElementById("selected-file");
    if (!selectedFileElement) {
      return;
    }

    if (file.available) {
      selectedFileElement.textContent =
        "Loaded local cache file: " + file.displayName + " (" + file.sizeBytes + " bytes)";
    } else {
      selectedFileElement.textContent = "Waiting for .FCStd file...";
    }
  });
})();
