<div align="center">
  <a href="../README.md"><img src="assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Releasing

A person decides to make a release. The workflow does the rest, and it does
nothing until a tag tells it to.

Each big milestone of the build plan ends with a release.

## Before a release

Each item must be true, not only probably true.

- CI is green on the commit that the tag will name.
- `versionCode` in `app/build.gradle.kts` is higher than in the last release.
  Android refuses an update with the same or a lower number.
- `versionName` in `app/build.gradle.kts` is the version of the release.
- [CHANGELOG.md](../CHANGELOG.md) has a section for the version, such as
  `## 0.1.0 (2026-12-20)`. The workflow makes the notes of the release from
  it.
- The repository has the four secrets of the release key:
  `INLAY_KEYSTORE_BASE64`, `INLAY_STORE_PASSWORD`, `INLAY_KEY_PASSWORD`, and
  `INLAY_KEY_ALIAS`.

## Cut a release

1. Set `versionCode` and `versionName` in `app/build.gradle.kts`, and add the
   section to `CHANGELOG.md`. Commit. The commit subject names no version
   number.
2. Push, and wait for CI to pass on that commit.
3. Tag the commit and push the tag:

       git tag -a v0.1.0 -m "Inlay 0.1.0"
       git push origin v0.1.0

4. The `release` job builds the APKs, checks that the release key signed each
   one, and makes the GitHub release with them.

## After a release

- Open the release page and check that it has all the APKs.
- Install the arm64 APK over the old version on a phone. It must install as
  an update, with no removal first.
- Check that the widgets on the home screen still show and update.

## If a release goes wrong

Delete the release and the tag on GitHub, fix the cause, and tag again:

    gh release delete v0.1.0 --yes --cleanup-tag
    git tag -d v0.1.0

Never use a `versionCode` again after a phone installed it.
