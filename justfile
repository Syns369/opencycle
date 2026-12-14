# SPDX-License-Identifier: AGPL-3.0-or-later
# OpenCycle tooling. Run `just --list`.
set windows-shell := ["powershell.exe", "-NoLogo", "-NoProfile", "-Command"]

export JAVA_HOME := `(Get-ChildItem "C:/Program Files/Eclipse Adoptium/jdk-17*" | Select-Object -First 1).FullName`
export ANDROID_HOME := env_var_or_default("ANDROID_HOME", env_var("LOCALAPPDATA") + "/Android/Sdk")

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

# Fail if the merged debug manifest requests INTERNET or ACCESS_NETWORK_STATE
check-manifest:
    ./gradlew.bat processDebugMainManifest
    $m = Get-ChildItem app/build -Recurse -Filter AndroidManifest.xml | Where-Object { $_.FullName -match 'merged_manifests.debug' } | Select-Object -First 1; if (-not $m) { throw 'merged manifest not found' }; foreach ($p in 'android.permission.INTERNET','android.permission.ACCESS_NETWORK_STATE') { if (Select-String -Path $m.FullName -SimpleMatch $p -Quiet) { throw "$p found in merged manifest" } }; Write-Host "OK: no INTERNET/ACCESS_NETWORK_STATE in $($m.FullName)"

# Build the unsigned, minified release APK (signing is done outside the repo)
release:
    ./gradlew.bat assembleRelease

# Release APK signed with the local DEBUG key, installed on the phone: to test the R8 build on a device (not for publishing)
release-test: release
    $bt = "{{ANDROID_HOME}}/build-tools/36.1.0"; $out = "app/build/outputs/apk/release/app-release-debugsigned.apk"; & "$bt/zipalign.exe" -f -p 4 app/build/outputs/apk/release/app-release-unsigned.apk "$out.tmp"; & "$bt/apksigner.bat" sign --ks "$env:USERPROFILE/.android/debug.keystore" --ks-pass pass:android --key-pass pass:android --out $out "$out.tmp"; Remove-Item "$out.tmp"; & "{{adb}}" install -r $out

# Play Store bundle (AAB), signed with the upload key named by OPENCYCLE_SIGNING (see app/build.gradle.kts)
bundle:
    if (-not $env:OPENCYCLE_SIGNING) { throw 'Set OPENCYCLE_SIGNING to the signing .properties file (kept outside the repo)' }
    ./gradlew.bat bundleRelease
    Write-Host "AAB: app/build/outputs/bundle/release/app-release.aab"

# Release APK for GitHub releases, signed with the separate GitHub key named by OPENCYCLE_GITHUB_SIGNING (not the Play upload key)
apk-github version:
    $f = [Environment]::GetEnvironmentVariable('OPENCYCLE_GITHUB_SIGNING','User'); if ($env:OPENCYCLE_GITHUB_SIGNING) { $f = $env:OPENCYCLE_GITHUB_SIGNING }; if (-not $f) { throw 'Set OPENCYCLE_GITHUB_SIGNING to the GitHub signing .properties file (kept outside the repo)' }; $env:OPENCYCLE_SIGNING = $f; ./gradlew.bat assembleRelease; if ($LASTEXITCODE) { exit 1 }
    New-Item -ItemType Directory -Force D:/keys/release | Out-Null; Copy-Item app/build/outputs/apk/release/app-release.apk "D:/keys/release/opencycle-{{version}}.apk" -Force
    & "{{ANDROID_HOME}}/build-tools/36.1.0/apksigner.bat" verify --print-certs "D:/keys/release/opencycle-{{version}}.apk" | Select-String 'DN'

# Start the test emulator (AVD "shots"); its system image lives in the Android Studio SDK under LOCALAPPDATA
emulator:
    $sdk = "$env:LOCALAPPDATA/Android/Sdk"; $env:ANDROID_SDK_ROOT = $sdk; $env:ANDROID_HOME = $sdk; Start-Process "$sdk/emulator/emulator.exe" -ArgumentList '-avd','shots','-no-snapshot','-no-audio','-no-boot-anim','-gpu','swiftshader_indirect'

# Print the permissions of the debug and release APKs (fails on INTERNET or ACCESS_NETWORK_STATE)
permissions: build release
    $bt = Get-ChildItem "{{ANDROID_HOME}}/build-tools/36.1.0/aapt2.exe"; foreach ($a in 'app/build/outputs/apk/debug/app-debug.apk','app/build/outputs/apk/release/app-release-unsigned.apk') { Write-Host "== $a"; $out = & $bt.FullName dump permissions $a; $out; foreach ($p in 'android.permission.INTERNET','android.permission.ACCESS_NETWORK_STATE') { if ($out | Select-String $p -SimpleMatch) { throw "$p found in $a" } } }
