@echo off
echo Building TidyBoxHub for Windows x64...
python -m pip install --upgrade pip wheel
python -m pip install --only-binary=pymupdf,PyMuPDFb -r requirements.txt
python -m PyInstaller --noconfirm --onefile --windowed --name "TidyBoxHub" --icon="tidyboxhub_icon.ico" --add-data "tidyboxhub_icon.png;." filecraft_desktop.py
echo Build complete! Executable available at dist\TidyBoxHub.exe
