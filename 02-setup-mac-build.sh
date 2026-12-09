#!/bin/bash
# script to setup local.properties and build APK on macOS Terminal

echo "Setting up sdk.dir in local.properties..."
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties

echo "Granting execution permissions to gradlew..."
chmod +x gradlew

echo "Building Debug APK..."
./gradlew assembleDebug

echo "Done! APK location: app/build/outputs/apk/debug/app-debug.apk"
