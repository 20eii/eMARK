# eMARK Release Configuration

## Build variants

- `debug`: installable diagnostic build; minification and resource shrinking remain enabled.
- `release`: non-debuggable, R8 minification, resource shrinking, and mandatory release signing.

## Versioning

The defaults remain `versionCode=1` and `versionName=1.0.0` until the release owner chooses the first public version. Override them with Gradle properties:

```bash
./gradlew assembleRelease bundleRelease -PemarkVersionCode=2 -PemarkVersionName=1.0.1
```

The manual GitHub Actions workflow accepts the same values as inputs. Android requires each published `versionCode` to be greater than the previous published version.

## Signing key

Create and safeguard a dedicated upload/release keystore outside this repository. Never commit the keystore, passwords, or private key. Configure these GitHub Actions repository secrets:

- `RELEASE_KEYSTORE_BASE64`: base64 encoding of the JKS/PKCS12 keystore file.
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Example to encode a keystore locally (keep the output private):

```bash
base64 -w 0 emark-release.jks
```

The workflow writes the decoded key only to the ephemeral runner temp directory and removes it at the end. The workflow fails before building if any signing secret is missing. Do not use a debug key for public releases.

## Release workflow and artifact checks

Run **eMARK Signed Release** manually from the intended release branch/tag after the four secrets are configured. It builds both `assembleRelease` and `bundleRelease`, then checks:

- APK signature with `apksigner`.
- AAB JAR signature with `jarsigner`.
- AAB structure with `bundletool validate`.
- APK application ID, version code/name, min SDK and target SDK.
- SHA-256 checksums for both distributables.

Artifacts and inspection reports are retained for 30 days. The workflow is manual-only; pushing this configuration does not launch a release build.

## Important

A successful build and signature check do not replace real-device smoke tests, camera/recording validation, Play Console pre-launch checks, or a review of the final release candidate. Keep the signing keystore backed up securely; losing it can prevent updates to an app distributed under that signing identity.
