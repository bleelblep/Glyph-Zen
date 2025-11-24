# GitHub Actions Workflows

This directory contains GitHub Actions workflows for automatically building the Glyph Zen APK.

## Available Workflows

### 1. `build-apk.yml` - Continuous Integration
**Triggers:**
- Push to `main` or `master` branch
- Pull requests to `main` or `master`
- Manual trigger via "Actions" tab

**What it does:**
- Builds debug APK
- Attempts to build release APK (unsigned)
- Uploads both as artifacts

**Access builds:**
1. Go to the "Actions" tab on GitHub
2. Click on the latest workflow run
3. Scroll down to "Artifacts" section
4. Download `glyph-zen-debug-apk` or `glyph-zen-release-apk`

### 2. `release.yml` - Release Build
**Triggers:**
- Pushing a version tag (e.g., `v1.0.0`)
- Manual trigger via "Actions" tab

**What it does:**
- Builds release APK
- Creates a GitHub Release with the APK attached
- Generates release notes automatically

**Create a release:**
```bash
git tag v1.0.0
git push origin v1.0.0
```

The APK will appear in the "Releases" section on GitHub.

## Setting Up Signed Releases (Optional)

To sign your release APKs, you need to:

### 1. Generate a signing key
```bash
keytool -genkey -v -keystore glyph-zen.keystore -alias glyph-zen -keyalg RSA -keysize 2048 -validity 10000
```

### 2. Encode keystore to Base64
```bash
base64 glyph-zen.keystore > keystore.txt
```

### 3. Add secrets to GitHub
Go to your repository: **Settings → Secrets and variables → Actions → New repository secret**

Add these secrets:
- `KEYSTORE_BASE64`: Contents of `keystore.txt`
- `KEYSTORE_PASSWORD`: Your keystore password
- `KEY_ALIAS`: Your key alias (e.g., `glyph-zen`)
- `KEY_PASSWORD`: Your key password

### 4. Update `app/build.gradle.kts`

Add signing configuration:
```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file("../release.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            // ... rest of release config
        }
    }
}
```

### 5. Update workflow to decode keystore

Add this step before building in `release.yml`:
```yaml
    - name: Decode Keystore
      run: |
        echo "${{ secrets.KEYSTORE_BASE64 }}" | base64 --decode > release.keystore

    - name: Build Release APK
      env:
        KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
        KEY_ALIAS: ${{ secrets.KEY_ALIAS }}
        KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}
      run: ./gradlew assembleRelease
```

## Manual Trigger

Both workflows can be triggered manually:
1. Go to "Actions" tab
2. Select the workflow
3. Click "Run workflow"
4. Choose the branch and click "Run workflow"

## Build Status Badge

Add this badge to your README.md:
```markdown
[![Build APK](https://github.com/bleelblep/Glyph-Zen/actions/workflows/build-apk.yml/badge.svg)](https://github.com/bleelblep/Glyph-Zen/actions/workflows/build-apk.yml)
```

Result:
[![Build APK](https://github.com/bleelblep/Glyph-Zen/actions/workflows/build-apk.yml/badge.svg)](https://github.com/bleelblep/Glyph-Zen/actions/workflows/build-apk.yml)
