(function () {
  const status = document.getElementById("asset-status");
  if (status) {
    status.textContent = "Local JavaScript asset loaded";
  }

  const selectedFile = document.getElementById("selected-file");
  if (!selectedFile || !window.FreeCadViewer) {
    return;
  }

  try {
    const file = JSON.parse(window.FreeCadViewer.getSelectedFile());
    if (file.available) {
      selectedFile.textContent =
        "Selected local cache file: " + file.displayName + " (" + file.sizeBytes + " bytes)";
    }
  } catch (error) {
    selectedFile.textContent = "Selected file metadata is unavailable.";
  }
})();
