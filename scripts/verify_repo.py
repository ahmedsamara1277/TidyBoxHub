#!/usr/bin/env python3
import os
import json
import sys

root = os.getcwd()
checks = {
    "web_index": os.path.isfile(os.path.join(root, "web", "index.html")),
    "desktop_entry": os.path.isfile(os.path.join(root, "desktop", "filecraft_desktop.py")),
    "desktop_icon_png": os.path.isfile(os.path.join(root, "desktop", "tidyboxhub_icon.png")),
    "desktop_icon_ico": os.path.isfile(os.path.join(root, "desktop", "tidyboxhub_icon.ico")),
    "workflow": os.path.isfile(os.path.join(root, ".github", "workflows", "build-all.yml")),
    "android_gradle_or_flutter": any(
        os.path.exists(os.path.join(root, p))
        for p in [
            "mobile/pubspec.yaml",
            "mobile_flutter/pubspec.yaml",
            "gradlew",
            "app/build.gradle.kts",
            "app/build.gradle",
            "mobile/android/build.gradle",
        ]
    ),
    "ios_xcode_or_flutter": any(
        os.path.exists(os.path.join(root, p))
        for p in [
            "mobile/ios/Runner.xcodeproj/project.pbxproj",
            "mobile_flutter/ios/Runner.xcodeproj/project.pbxproj",
            "ios/Runner.xcodeproj/project.pbxproj",
        ]
    ),
    "mobile_src_exists": (
        os.path.isdir(os.path.join(root, "mobile", "src"))
        or os.path.isdir(os.path.join(root, "mobile_flutter", "lib"))
    ),
    "core_uninstaller": os.path.isfile(os.path.join(root, "core", "deep_uninstaller.py")),
}

commit = ""
try:
    commit = os.popen("git rev-parse --short HEAD 2>/dev/null").read().strip()
except Exception:
    pass

print(json.dumps({"commit": commit, "checks": checks}, indent=2))
required_ok = checks["web_index"] and checks["desktop_entry"] and checks["workflow"]
sys.exit(0 if required_ok else 1)
