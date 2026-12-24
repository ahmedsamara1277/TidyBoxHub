#!/usr/bin/env python3
import os
import json

checks = {
    "web_dist_or_index": os.path.isfile("web/index.html"),
    "android_gradle": (
        os.path.isfile("gradlew")
        or os.path.isfile("app/build.gradle.kts")
        or os.path.isfile("app/build.gradle")
    ),
    "flutter_pubspec": (
        os.path.isfile("mobile/pubspec.yaml")
        or os.path.isfile("mobile_flutter/pubspec.yaml")
    ),
    "flutter_platforms_android": os.path.isdir("mobile_flutter/android") or os.path.isdir("mobile/android"),
    "flutter_platforms_ios": (
        os.path.isfile("mobile_flutter/ios/Runner.xcodeproj/project.pbxproj")
        or os.path.isfile("mobile/ios/Runner.xcodeproj/project.pbxproj")
        or os.path.isfile("ios/Runner.xcodeproj/project.pbxproj")
    ),
    "capacitor_config": os.path.isfile("capacitor.config.json") or os.path.isfile("capacitor.config.ts"),
}
print(json.dumps(checks, indent=2))
missing = [k for k, v in checks.items() if not v and k != "android_gradle"]
# soft report only
