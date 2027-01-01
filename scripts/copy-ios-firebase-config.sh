#!/bin/sh
# Xcode build phase: put the Firebase file of this environment into the app.
# iosApp/Firebase/<st|prod>/GoogleService-Info.plist. Local dev builds use the prod file,
# because they carry the PROD bundle ID.
set -eu
environment="${DN_ENVIRONMENT:-prod}"
source="$SRCROOT/Firebase/$environment/GoogleService-Info.plist"
if [ ! -f "$source" ]; then
  echo "error: Missing Firebase configuration for $environment: $source"
  exit 1
fi
bundle=$(/usr/libexec/PlistBuddy -c 'Print :BUNDLE_ID' "$source")
if [ "$bundle" != "$PRODUCT_BUNDLE_IDENTIFIER" ]; then
  echo "error: Firebase configuration is for $bundle, this build is $PRODUCT_BUNDLE_IDENTIFIER"
  exit 1
fi
cp "$source" "$TARGET_BUILD_DIR/$UNLOCALIZED_RESOURCES_FOLDER_PATH/GoogleService-Info.plist"
