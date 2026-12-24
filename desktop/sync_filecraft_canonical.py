import hashlib
import json
import shutil
from pathlib import Path

CANDIDATE_PRIMARY = Path("/Users/mac/Downloads/TidyBoxHub-main/desktop/filecraft_desktop.py")
SECONDARY_ROOT = Path("/Users/mac/Desktop/TidyApp/TidyBoxHub-main")
SNAPSHOT_MD = SECONDARY_ROOT / "PROJECT_CODEBASE_SNAPSHOT.md"
CANONICAL_DIR = Path("/Users/mac/FileCraft_Canonical")


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def main() -> None:
    src_dir = CANONICAL_DIR / "src"
    src_dir.mkdir(parents=True, exist_ok=True)

    secondary_matches = [str(p) for p in SECONDARY_ROOT.rglob("*filecraft*.py")]
    snapshot_hits = 0
    if SNAPSHOT_MD.exists():
        txt = SNAPSHOT_MD.read_text(encoding="utf-8", errors="ignore")
        snapshot_hits = txt.lower().count("filecraft_desktop")

    primary_exists = CANDIDATE_PRIMARY.exists()
    primary_hash = sha256_file(CANDIDATE_PRIMARY) if primary_exists else ""
    primary_size = CANDIDATE_PRIMARY.stat().st_size if primary_exists else 0

    if primary_exists:
        shutil.copy2(CANDIDATE_PRIMARY, src_dir / "filecraft_desktop.py")

    manifest = {
        "canonical_source": str(CANDIDATE_PRIMARY),
        "exists": primary_exists,
        "size": primary_size,
        "sha256": primary_hash,
        "live_app_bin_sha256": "4bac5c6b33977cd1848d43e6b0b3ce853e6e4fbaa3293efdbbe17525a3dbdf77",
        "secondary_filecraft_py": secondary_matches,
        "snapshot_mentions": snapshot_hits,
    }

    manifest_path = CANONICAL_DIR / "canonical_manifest.json"
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"PRIMARY_EXISTS={primary_exists}")
    print(f"PRIMARY_SHA256={primary_hash}")
    print(f"SECONDARY_MATCHES={len(secondary_matches)}")
    print(f"SNAPSHOT_MENTIONS={snapshot_hits}")
    print(f"MANIFEST={manifest_path}")


if __name__ == "__main__":
    main()