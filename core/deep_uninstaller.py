#!/usr/bin/env python3
from __future__ import annotations

import argparse
import json
import plistlib
import shutil
import subprocess
from dataclasses import asdict, dataclass
from pathlib import Path


@dataclass
class UninstallItem:
    path: str
    kind: str
    size_bytes: int
    exists: bool


@dataclass
class UninstallReport:
    app_name: str
    app_path: str
    bundle_id: str | None
    mode: str
    items: list[UninstallItem]
    results: list[dict[str, object]]


def get_bundle_id(app_path: Path) -> str | None:
    plist_path = app_path / "Contents" / "Info.plist"
    if not plist_path.exists():
        return None
    try:
        with plist_path.open("rb") as f:
            data = plistlib.load(f)
        bundle_id = data.get("CFBundleIdentifier")
        return str(bundle_id) if bundle_id else None
    except Exception:
        return None


def compute_size(target: Path) -> int:
    if not target.exists() and not target.is_symlink():
        return 0
    if target.is_symlink() or target.is_file():
        try:
            return target.lstat().st_size
        except OSError:
            return 0
    total = 0
    for root, dirs, files in target.walk(on_error=lambda _: None):
        for name in files + dirs:
            p = Path(root) / name
            try:
                if p.is_file() or p.is_symlink():
                    total += p.lstat().st_size
            except OSError:
                continue
    return total


def quit_app_if_running(app_name: str) -> None:
    subprocess.run(
        ["osascript", "-e", f'tell application "{app_name}" to quit'],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
        check=False,
    )


def build_needles(app_name: str, bundle_id: str | None) -> set[str]:
    base = app_name.lower().strip()
    needles = {base, base.replace(" ", ""), base.replace("-", "")}
    if bundle_id:
        bid = bundle_id.lower().strip()
        needles.add(bid)
        parts = [p for p in bid.split(".") if p]
        if len(parts) >= 2:
            needles.add(parts[-1])
    return {n for n in needles if len(n) >= 2}


def find_related_paths(app_path: Path, bundle_id: str | None) -> list[Path]:
    home = Path.home()
    search_roots = [
        home / "Library" / "Application Support",
        home / "Library" / "Caches",
        home / "Library" / "Preferences",
        home / "Library" / "Containers",
        home / "Library" / "Group Containers",
        home / "Library" / "Saved Application State",
        home / "Library" / "Logs",
        home / "Library" / "LaunchAgents",
        Path("/Library/Application Support"),
        Path("/Library/Caches"),
        Path("/Library/Preferences"),
        Path("/Library/LaunchAgents"),
        Path("/Library/LaunchDaemons"),
    ]
    needles = build_needles(app_path.stem, bundle_id)
    matches: list[Path] = []
    seen: set[str] = {str(app_path.resolve())}

    for root in search_roots:
        if not root.exists():
            continue
        try:
            entries = list(root.iterdir())
        except PermissionError:
            continue
        for entry in entries:
            name_l = entry.name.lower()
            if any(needle in name_l for needle in needles):
                key = str(entry.resolve()) if entry.exists() else str(entry)
                if key not in seen:
                    seen.add(key)
                    matches.append(entry)
    return matches


def inspect_app(app_input: str) -> tuple[Path, str | None, list[UninstallItem]]:
    app_path = Path(app_input).expanduser()
    if not app_path.exists():
        raise FileNotFoundError(f"App not found: {app_path}")
    bundle_id = get_bundle_id(app_path)
    targets = [app_path] + find_related_paths(app_path, bundle_id)
    items = [
        UninstallItem(
            path=str(t),
            kind="app" if t == app_path else ("symlink" if t.is_symlink() else ("file" if t.is_file() else "dir")),
            size_bytes=compute_size(t),
            exists=t.exists() or t.is_symlink(),
        )
        for t in targets
    ]
    return app_path, bundle_id, items


def remove_path(target: Path, dry_run: bool, allow_sudo: bool = False) -> dict[str, object]:
    if not target.exists() and not target.is_symlink():
        return {"path": str(target), "ok": False, "status": "SKIP_MISSING"}
    if dry_run:
        return {"path": str(target), "ok": True, "status": "DRY_RUN"}
    try:
        if target.is_symlink() or target.is_file():
            target.unlink()
        else:
            shutil.rmtree(target)
        return {"path": str(target), "ok": True, "status": "REMOVED"}
    except PermissionError:
        if allow_sudo:
            res = subprocess.run(
                ["sudo", "rm", "-rf", str(target)],
                capture_output=True,
                text=True,
                check=False,
            )
            if res.returncode == 0:
                return {"path": str(target), "ok": True, "status": "REMOVED_SUDO"}
        return {"path": str(target), "ok": False, "status": "FAILED_PERMISSION"}
    except Exception as exc:
        return {"path": str(target), "ok": False, "status": f"FAILED_{type(exc).__name__}"}


def uninstall_app(
    app_input: str,
    apply: bool = False,
    allow_sudo: bool = False,
    quit_running: bool = True,
) -> UninstallReport:
    app_path, bundle_id, items = inspect_app(app_input)
    dry_run = not apply
    if apply and quit_running:
        quit_app_if_running(app_path.stem)
    results = [remove_path(Path(item.path), dry_run=dry_run, allow_sudo=allow_sudo) for item in items]
    return UninstallReport(
        app_name=app_path.stem,
        app_path=str(app_path),
        bundle_id=bundle_id,
        mode="APPLY" if apply else "DRY_RUN",
        items=items,
        results=results,
    )


def main() -> None:
    parser = argparse.ArgumentParser(description="Deep uninstall a macOS application for TidyBoxHub.")
    parser.add_argument("app", nargs="?", help="Path to .app bundle")
    parser.add_argument("--apply", action="store_true", help="Actually delete files")
    parser.add_argument("--sudo", action="store_true", help="Fallback to sudo rm -rf on permission errors")
    parser.add_argument("--json", action="store_true", help="Output result as JSON")
    args = parser.parse_args()

    app_input = args.app or input("Enter app path (e.g. /Applications/Example.app): ").strip()
    report = uninstall_app(app_input, apply=args.apply, allow_sudo=args.sudo)
    if args.json:
        print(json.dumps(asdict(report), ensure_ascii=False, indent=2))
        return
    print(f"App: {report.app_name} | Bundle ID: {report.bundle_id or 'N/A'} | Mode: {report.mode}")
    for res in report.results:
        print(f"{res['status']}: {res['path']}")


if __name__ == "__main__":
    main()
