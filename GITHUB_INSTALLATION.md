# Build and install MAD BLOCKER from GitHub

## Automatic APK build

1. Upload the complete project to a GitHub repository.
2. Ensure the default branch is named `main` or `master`.
3. Open the repository's **Actions** tab.
4. Select **Build MAD BLOCKER APK** and press **Run workflow**, or push a commit to the default branch.
5. When the workflow succeeds, open its run and download the `MAD-BLOCKER-APK` artifact.
6. Extract `MAD-BLOCKER-debug.apk` on your Android phone and install it. Android may ask you to allow installation from that source.

The workflow uses GitHub-hosted runners and does not require a paid server or a local Android Studio installation.

## Create a permanent GitHub Release download

After a successful build, create and push a version tag, for example:

```bash
git tag v1.0.1
git push origin v1.0.1
```

The workflow builds the debug APK and attaches it to a GitHub Release for that tag. The debug APK is signed with the standard Android debug signing key, so it is suitable for personal testing and sideload installation, not Play Store publication.

## Important

- GitHub Pages cannot install or run a native Android app. Use GitHub Actions artifacts or GitHub Releases to distribute the APK.
- A debug APK is for testing. Before public distribution, create a private release signing key, keep it out of GitHub, and configure secure GitHub Actions secrets for release signing.
- The first workflow run may fail if the source has compile errors or dependency incompatibilities. Fix the reported build errors and run it again.
