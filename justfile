# SPDX-License-Identifier: AGPL-3.0-or-later
# OpenClue tooling. Run `just --list`.
set windows-shell := ["powershell.exe", "-NoLogo", "-NoProfile", "-Command"]

export JAVA_HOME := `(Get-ChildItem "C:/Program Files/Eclipse Adoptium/jdk-17*" | Select-Object -First 1).FullName`
export ANDROID_HOME := "C:/Users/Syns/AppData/Local/Android/Sdk"

adb := ANDROID_HOME + "/platform-tools/adb.exe"
apk := "app/build/outputs/apk/debug/app-debug.apk"

# Build the debug APK
build:
    ./gradlew.bat assembleDebug

# Run JVM unit tests
test:
    ./gradlew.bat testDebugUnitTest

# Install the debug APK on the connected phone
install: build
    & "{{adb}}" install -r {{apk}}

# Android lint (errors fail)
lint:
    ./gradlew.bat lintDebug

# Tests + lint + build + check the merged manifest has no INTERNET permission
gate: test lint build check-manifest

# Fail if the merged debug manifest requests INTERNET
check-manifest:
    ./gradlew.bat processDebugMainManifest
    $m = Get-ChildItem app/build -Recurse -Filter AndroidManifest.xml | Where-Object { $_.FullName -match 'merged_manifests.debug' } | Select-Object -First 1; if (-not $m) { throw 'merged manifest not found' }; if (Select-String -Path $m.FullName -SimpleMatch 'android.permission.INTERNET' -Quiet) { throw 'INTERNET permission found in merged manifest' }; Write-Host "OK: no INTERNET in $($m.FullName)"

# Build the unsigned, minified release APK (signing is done outside the repo)
release:
    ./gradlew.bat assembleRelease

# Print the permissions of the debug and release APKs (must not include INTERNET)
permissions:
    $bt = Get-ChildItem "{{ANDROID_HOME}}/build-tools/36.1.0/aapt2.exe"; foreach ($a in 'app/build/outputs/apk/debug/app-debug.apk','app/build/outputs/apk/release/app-release-unsigned.apk') { Write-Host "== $a"; & $bt.FullName dump permissions $a; if (& $bt.FullName dump permissions $a | Select-String 'android.permission.INTERNET' -SimpleMatch) { throw "INTERNET found in $a" } }
