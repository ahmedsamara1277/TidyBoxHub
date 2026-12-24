#!/usr/bin/env bash
set -euo pipefail

echo "Building TidyBoxHub for macOS (.app + .dmg)..."

PYTHON_BIN=""
for candidate in \
  python3.12 \
  /Library/Frameworks/Python.framework/Versions/3.12/bin/python3.12 \
  /opt/homebrew/bin/python3.12 \
  /usr/local/bin/python3.12 \
  python3.11 \
  python3 \
  /opt/homebrew/bin/python3; do
  if command -v "$candidate" >/dev/null 2>&1; then
    if "$candidate" -c "import tkinter, tomllib, ensurepip" >/dev/null 2>&1; then
      PYTHON_BIN="$candidate"
      break
    fi
  fi
done

if [ -z "$PYTHON_BIN" ]; then
  echo "ERROR: No healthy Python 3.11+ with tkinter & standard library found."
  echo "Install Python 3.12 from https://www.python.org/downloads/macos/ (or: brew install python@3.12 python-tk@3.12)"
  exit 1
fi

echo "Using Python: $PYTHON_BIN ($("$PYTHON_BIN" --version))"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [ ! -f tidyboxhub_icon.png ]; then
  if [ -f tidyboxhub_icon.ico ]; then
    "$PYTHON_BIN" - <<'PY'
from PIL import Image
img = Image.open("tidyboxhub_icon.ico")
img = img.convert("RGBA")
img.save("tidyboxhub_icon.png")
print("Generated tidyboxhub_icon.png from .ico")
PY
  else
    echo "ERROR: tidyboxhub_icon.png (or .ico) is required."
    exit 1
  fi
fi

rm -rf .venv build dist
"$PYTHON_BIN" -m venv .venv
source .venv/bin/activate

python -m pip install --upgrade pip wheel
python -m pip install -r requirements-build.txt

python -m PyInstaller --noconfirm --windowed --name "TidyBoxHub" \
  --osx-bundle-identifier "com.tidyboxhub.desktop" \
  --icon="tidyboxhub_icon.png" \
  --add-data "tidyboxhub_icon.png:." \
  --add-data "tidyboxhub_icon.ico:." \
  filecraft_desktop.py

rm -f "dist/TidyBoxHub.dmg"
hdiutil create -volname "TidyBoxHub" \
  -srcfolder "dist/TidyBoxHub.app" \
  -ov -format UDZO \
  "dist/TidyBoxHub.dmg"

echo "Build complete! App bundle: dist/TidyBoxHub.app | DMG: dist/TidyBoxHub.dmg"
