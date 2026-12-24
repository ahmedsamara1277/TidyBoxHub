import hashlib
import json
import os
from pathlib import Path
from typing import Dict

LICENSE_FILE = Path.home() / ".tidyboxhub" / "license.json"
SALT = os.getenv("TBH_LICENSE_SALT", "TBH_PROD_SALT_V1")

def compute_sha256(file_path: str) -> str:
    h = hashlib.sha256()
    with open(file_path, "rb") as f:
        for chunk in iter(lambda: f.read(1048576), b""):
            h.update(chunk)
    return h.hexdigest()

def generate_key(email: str) -> str:
    normalized = email.strip().lower()
    digest = hashlib.sha256(f"{SALT}:{normalized}".encode("utf-8")).hexdigest().upper()
    return "-".join(digest[i:i + 4] for i in range(0, 16, 4))

def activate_license(email: str, key: str) -> Dict[str, object]:
    expected = generate_key(email)
    if key.strip().upper() != expected:
        return {"valid": False, "plan": "free", "error": "INVALID_LICENSE_KEY"}
    LICENSE_FILE.parent.mkdir(parents=True, exist_ok=True)
    payload = {"email": email.strip().lower(), "key": key.strip().upper(), "plan": "pro"}
    LICENSE_FILE.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")
    return {"valid": True, "plan": "pro", "email": payload["email"]}

def get_plan_limits() -> Dict[str, object]:
    if LICENSE_FILE.exists():
        try:
            data = json.loads(LICENSE_FILE.read_text(encoding="utf-8"))
            if data.get("key") == generate_key(data.get("email", "")):
                return {"plan": "pro", "dry_run": True, "undo_log": True, "batch_limit": None, "export_formats": ["json", "csv", "xlsx"]}
        except Exception:
            pass
    return {"plan": "free", "dry_run": True, "undo_log": True, "batch_limit": 500, "export_formats": ["json"]}
