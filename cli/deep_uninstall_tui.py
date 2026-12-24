#!/usr/bin/env python3
from __future__ import annotations

import json
import sys
from dataclasses import asdict
from datetime import datetime, timezone
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent
if str(ROOT_DIR) not in sys.path:
    sys.path.insert(0, str(ROOT_DIR))

from core.deep_uninstaller import inspect_app, uninstall_app

LOG_DIR = ROOT_DIR / "logs" / "uninstall_backups"


def list_installed_apps() -> list[Path]:
    roots = [Path("/Applications"), Path.home() / "Applications"]
    apps: list[Path] = []
    for root in roots:
        if not root.exists():
            continue
        for entry in sorted(root.iterdir(), key=lambda p: p.name.lower()):
            if entry.suffix == ".app":
                apps.append(entry)
    return apps


def human_size(num_bytes: int) -> str:
    size = float(num_bytes)
    for unit in ("B", "KB", "MB", "GB"):
        if size < 1024:
            return f"{size:.1f} {unit}"
        size /= 1024
    return f"{size:.1f} TB"


def save_manifest(app_name: str, bundle_id: str | None, items: list[dict[str, object]]) -> Path:
    LOG_DIR.mkdir(parents=True, exist_ok=True)
    ts = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    safe_name = "".join(c if c.isalnum() or c in ("-", "_") else "_" for c in app_name)
    out_path = LOG_DIR / f"{safe_name}_{ts}.json"
    payload = {
        "created_at_utc": ts,
        "app_name": app_name,
        "bundle_id": bundle_id,
        "items": items,
    }
    out_path.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")
    return out_path


def run_tui() -> None:
    apps = list_installed_apps()
    if not apps:
        print("No .app bundles found in /Applications or ~/Applications.")
        return

    print("=== TidyBoxHub macOS Deep Uninstaller TUI ===")
    for idx, app in enumerate(apps, start=1):
        print(f"{idx:>3}. {app}")

    choice = input("\nSelect app number or paste .app path (q to quit): ").strip()
    if choice.lower() in ("q", "quit", "exit"):
        return

    if choice.isdigit():
        idx = int(choice)
        if not (1 <= idx <= len(apps)):
            print("Invalid selection.")
            return
        app_input = str(apps[idx - 1])
    else:
        app_input = choice

    app_path, bundle_id, items = inspect_app(app_input)
    total_bytes = sum(i.size_bytes for i in items if i.exists)
    print(f"\nApp: {app_path.stem} | Bundle ID: {bundle_id or 'N/A'} | Total: {human_size(total_bytes)}")
    for item in items:
        print(f"  - [{item.kind}] {item.path} ({human_size(item.size_bytes)})")

    manifest_path = save_manifest(app_path.stem, bundle_id, [asdict(i) for i in items])
    print(f"\nBackup manifest saved: {manifest_path}")

    confirm = input("Type DELETE to permanently uninstall (anything else cancels): ").strip()
    if confirm != "DELETE":
        print("Cancelled (dry-run only).")
        return

    allow_sudo = input("Allow sudo fallback on permission errors? (y/N): ").strip().lower() == "y"
    report = uninstall_app(str(app_path), apply=True, allow_sudo=allow_sudo, quit_running=True)
    for res in report.results:
        print(f"{res['status']}: {res['path']}")


if __name__ == "__main__":
    run_tui()
