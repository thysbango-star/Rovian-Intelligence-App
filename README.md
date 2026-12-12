# Rovian

The Rovian app for Android: every Rovian app in one place, in the Rovian design pattern (the "Hey, Catherine" screens).

- **Home**: "Hey, you", your shelves (All, Installed, Updates, Coming soon) and each app as a big card with Install, Open or Update, its download size, and a heart to pin it.
- **All apps**: every app in a flower frame with its size and where it stands; pick several and install them together.
- **Release calendar**: the days each app had a release, from its real GitHub releases.
- **You**: your name (kept on the phone until Rovian ID sign-in is ready) and where the catalogue comes from.

The list of apps is the Rovian catalogue (`rovian-catalog.json` on FORMA's `catalog` branch), built from each app's real GitHub release with its size and SHA-256, and attested by GitHub. Rovian downloads an APK, checks it against that SHA-256, and hands it to Android's own installer, which asks you to confirm.

CI builds the APK on every push and records a film of the screens to the `film` branch. A signed release needs a keystore at `signing/rovian.jks` and the `ROVIAN_KEY_PASSWORD` secret.

Fonts: Inter (SIL Open Font License, `third_party/Inter-OFL.txt`).
