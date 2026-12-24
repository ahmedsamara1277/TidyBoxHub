import os, json, sys

root = os.getcwd()
checks = {
    "web_index": os.path.isfile(os.path.join(root, "web", "index.html")),
    "desktop_entry": os.path.isfile(os.path.join(root, "desktop", "filecraft_desktop.py")),
    "workflow": os.path.isfile(os.path.join(root, ".github", "workflows", "build-all.yml")),
    "android_gradle_or_flutter": any(
        os.path.exists(os.path.join(root, p))
        for p in ["mobile/pubspec.yaml", "gradlew", "app/build.gradle.kts", "app/build.gradle", "mobile/android/build.gradle"]
    ),
    "ios_xcode_or_flutter": any(
        os.path.exists(os.path.join(root, p))
        for p in ["mobile/ios/Runner.xcodeproj/project.pbxproj", "ios/Runner.xcodeproj/project.pbxproj"]
    ),
    "mobile_src_exists": os.path.isdir(os.path.join(root, "mobile", "src")),
}

print(json.dumps({"commit": os.popen("git rev-parse --short HEAD").read().strip(), "checks": checks}, indent=2))
sys.exit(0 if checks["web_index"] and checks["desktop_entry"] and checks["workflow"] else 1)
