# Privacy Policy

**Tasbih Master (TASBI)**

_Last updated: December 4, 2026_

Tasbih Master is designed to work entirely on your device. This policy explains what stays on your phone, what leaves it, and why.

## Offline-first by design

Tasbih Master works without an internet connection. Your counters, counts, rounds, session history, reminder settings, theme, font and language choices are stored only on your device, in the app's private storage (Room database and DataStore preferences). We do not run a server that receives your dhikr data.

## No account, ads, analytics or tracking

The app requires no account and includes no advertising, analytics, crash-reporting or tracking SDKs. We do not collect device identifiers, location, contacts, or usage statistics.

## Optional update checks

When you tap "Check for updates", the app sends an HTTPS request to the public GitHub REST API to read the latest release of the project. The request contains a standard User-Agent header and your device's network address, which GitHub processes under GitHub's own privacy policy. No counters, notes or other personal content are sent. If you never tap the option, the app does not contact GitHub.

## Optional cloud backup (Google Sign-In and Firebase)

Backup is optional and only runs when you explicitly tap **"Back up now"** after signing in with your Google account.

- Signing in uses Google authentication to create an app account id.
- Backup stores your app settings as a single document in **Google Cloud Firestore**, the database of the developer's Firebase project, under that id.
- Firestore security rules allow only your own signed-in account to read or write its document.
- Restoring overwrites your local settings with the stored backup.
- The backup uses the **Firebase free Spark plan**, which has limited storage and daily read/write quotas; if those quotas are exhausted the backup or restore may be temporarily unavailable, and the service is provided as-is and may change.
- Your dhikr counts and history are **not** uploaded — only the settings listed above.
- You can simply not sign in, or stay in offline mode, and nothing ever leaves your device.

## Data sharing

We do not sell, rent or share your data. The only network communication is the optional GitHub update check described above, together with the optional Google/Firebase backup described above, which you trigger yourself.

## Data retention and deletion

Your data remains on your device until you delete it. You can reset counters, delete history, clear the app's storage in Android Settings, or uninstall the app. Uninstalling removes all locally stored app data.

If you use the optional Firebase backup, the stored document remains in the developer's Firebase project until it is deleted; you can request deletion by opening an issue in the project repository, and signing out of the app stops any further backup activity.

## Children's privacy

The app does not knowingly collect personal information from anyone, including children. Because no personal data is collected, the app is suitable for all ages.

## Changes to this policy

If this policy changes, the updated version will be published with the app and in the project repository, with a new last-updated date. Continued use after an update means you accept the revised policy.

## Contact

Questions about privacy? Open an issue at <https://github.com/faisalrahman19901026-lab/Tasbih-Master>.
