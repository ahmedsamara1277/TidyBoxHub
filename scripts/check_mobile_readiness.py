import os, json

checks = {
    "web_dist_or_index": os.path.isfile("web/index.html"),
    "android_gradle": os.path.isfile("gradlew") or os.path.isfile("app/build.gradle.kts") or os.path.isfile("app/build.gradle"),
    "flutter_pubspec": os.path.isfile("mobile/pubspec.yaml"),
    "ios_xcodeproj": os.path.isfile("mobile/ios/Runner.xcodeproj/project.pbxproj") or os.path.isfile("ios/Runner.xcodeproj/project.pbxproj"),
    "capacitor_config": os.path.isfile("capacitor.config.json") or os.path.isfile("capacitor.config.ts"),
}
print(json.dumps(checks, indent=2))
