# 🔐 Signed Release Setup Guide

Complete guide to set up signed APK releases for Glyph Zen.

## Prerequisites
- Java/keytool installed on your machine
- Access to your GitHub repository settings

---

## Step 1: Generate Your Signing Key

### On Linux/Mac:
```bash
keytool -genkey -v -keystore glyph-zen.keystore \
  -alias glyph-zen \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

### On Windows:
```cmd
keytool -genkey -v -keystore glyph-zen.keystore -alias glyph-zen -keyalg RSA -keysize 2048 -validity 10000
```

### Important Prompts:
You'll be asked to provide:
1. **Keystore password**: Choose a strong password (e.g., `MyStr0ngP@ssw0rd`)
2. **Key password**: Can be same as keystore password or different
3. **Your details**: Name, organization, city, state, country

**⚠️ CRITICAL:** Save these passwords securely! You'll need them forever.

**Example:**
```
Enter keystore password: MyStr0ngP@ssw0rd
Re-enter new password: MyStr0ngP@ssw0rd
What is your first and last name?
  [Unknown]:  Your Name
What is the name of your organizational unit?
  [Unknown]:  Dev
What is the name of your organization?
  [Unknown]:  Glyph Zen
...
Enter key password for <glyph-zen>
  (RETURN if same as keystore password): [Press Enter]
```

This creates `glyph-zen.keystore` in your current directory.

---

## Step 2: Convert Keystore to Base64

You need to encode your keystore for GitHub secrets:

### Linux/Mac:
```bash
base64 glyph-zen.keystore > keystore-base64.txt
```

### Windows (PowerShell):
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("glyph-zen.keystore")) | Out-File -Encoding ASCII keystore-base64.txt
```

### Windows (Git Bash):
```bash
base64 glyph-zen.keystore > keystore-base64.txt
```

---

## Step 3: Add Secrets to GitHub

1. Go to your GitHub repository
2. Click **Settings** → **Secrets and variables** → **Actions**
3. Click **New repository secret**

Add these 4 secrets:

### Secret 1: KEYSTORE_BASE64
- **Name:** `KEYSTORE_BASE64`
- **Value:** Open `keystore-base64.txt` and copy entire contents (it's one long string)

### Secret 2: KEYSTORE_PASSWORD
- **Name:** `KEYSTORE_PASSWORD`
- **Value:** Your keystore password (e.g., `MyStr0ngP@ssw0rd`)

### Secret 3: KEY_ALIAS
- **Name:** `KEY_ALIAS`
- **Value:** `glyph-zen` (or whatever alias you used)

### Secret 4: KEY_PASSWORD
- **Name:** `KEY_PASSWORD`
- **Value:** Your key password (same as keystore if you pressed Enter)

---

## Step 4: Test the Setup

### Option A: Push to main branch
```bash
git push origin main
```
- Go to **Actions** tab
- Wait for build to complete
- Download signed APK from Artifacts

### Option B: Create a test release
```bash
git tag v1.0.0-test
git push origin v1.0.0-test
```
- Go to **Releases** section
- Find your test release with signed APK attached

---

## Step 5: Verify APK is Signed

### Method 1: Using apksigner (Android SDK)
```bash
apksigner verify --print-certs app-release.apk
```

### Method 2: Using jarsigner
```bash
jarsigner -verify -verbose -certs app-release.apk
```

### Method 3: Check in Android Studio
1. Build → Analyze APK
2. Open the APK
3. Check META-INF folder for signature files

**What to look for:**
- ✅ `jar verified.` message
- ✅ Certificate with your details
- ✅ Valid signature algorithm (RSA with SHA-256)

---

## Troubleshooting

### Issue: "Keystore was tampered with, or password was incorrect"
**Solution:** Double-check your `KEYSTORE_PASSWORD` secret matches exactly

### Issue: "Alias not found"
**Solution:** Verify `KEY_ALIAS` matches the alias you used in keytool (default: `glyph-zen`)

### Issue: Build succeeds but APK is unsigned
**Solution:**
1. Check all 4 secrets are set correctly
2. Look at build logs for signing-related errors
3. Verify `KEYSTORE_BASE64` is the complete base64 string

### Issue: "Cannot decode keystore"
**Solution:** Re-encode your keystore:
```bash
# Make sure there are no line breaks
base64 -w 0 glyph-zen.keystore > keystore-base64.txt
```

---

## Security Best Practices

### ✅ DO:
- Store keystore file in a secure location (password manager, encrypted drive)
- Back up keystore to multiple secure locations
- Use strong, unique passwords
- Keep passwords in password manager
- Add keystore to `.gitignore`

### ❌ DON'T:
- Commit keystore to git
- Share keystore file publicly
- Use weak passwords
- Store passwords in code
- Forget to backup keystore

### .gitignore entry:
```
# Signing keystores
*.keystore
*.jks
keystore-base64.txt
```

---

## What Happens Now

### Automatic Signing:
- **Every push to main**: Builds signed debug + release APK
- **Every tag push**: Creates signed release + GitHub Release
- **Every PR**: Builds debug APK only

### Manual Releases:
```bash
# Create and push a release tag
git tag v1.0.1
git push origin v1.0.1

# GitHub Actions will:
# 1. Build signed APK
# 2. Create GitHub Release
# 3. Attach APK to release
```

---

## Important Notes

### Losing Your Keystore = Losing Your App
If you lose your keystore, you **CANNOT** update your app on Play Store or distribute signed updates. Users will need to uninstall and reinstall as a new app.

### Backup Strategy:
1. **Primary:** Encrypted USB drive
2. **Secondary:** Password manager (attach file)
3. **Tertiary:** Secure cloud storage (encrypted)
4. **Record:** Write down passwords separately

### Version Bumping:
Update `app/build.gradle.kts` before each release:
```kotlin
versionCode = 2  // Increment for each release
versionName = "1.0.1"  // User-facing version
```

---

## Quick Reference

### Commands:
```bash
# Generate keystore
keytool -genkey -v -keystore glyph-zen.keystore -alias glyph-zen -keyalg RSA -keysize 2048 -validity 10000

# Encode to base64
base64 glyph-zen.keystore > keystore-base64.txt

# Verify signed APK
apksigner verify --print-certs app-release.apk

# Create release
git tag v1.0.0 && git push origin v1.0.0
```

### GitHub Secrets Required:
- `KEYSTORE_BASE64` - Base64 encoded keystore
- `KEYSTORE_PASSWORD` - Keystore password
- `KEY_ALIAS` - Key alias (default: glyph-zen)
- `KEY_PASSWORD` - Key password

---

## Support

If you encounter issues:
1. Check GitHub Actions logs for detailed error messages
2. Verify all secrets are set correctly
3. Test signing locally first
4. Consult [Android documentation](https://developer.android.com/studio/publish/app-signing)

**Remember:** Never share your keystore or passwords publicly!
