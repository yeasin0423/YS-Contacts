# YS-Contacts

A standalone Android contacts app written in Kotlin with Jetpack Compose, styled
with a Samsung One UI-inspired interface.

`com.ys.contacts` · minSdk 26 · targetSdk 34 · launcher label **Contacts**

YS-Contacts reads and writes the platform address book through
`ContactsContract`. It keeps no second database: contacts created here appear in
every other contacts app, contacts synced by other accounts appear here, and
uninstalling the app leaves the address book untouched.

## Screens

| Contacts | Contact | Editor |
|---|---|---|
| ![contacts](app/src/test/snapshots/images/com.ys.contacts.ui_ScreenshotTest_homeContactsLight_01-home-contacts-light.png) | ![detail](app/src/test/snapshots/images/com.ys.contacts.ui_ScreenshotTest_detailLight_05-detail-light.png) | ![editor](app/src/test/snapshots/images/com.ys.contacts.ui_ScreenshotTest_editorEditLight_07-editor-edit-light.png) |

| Favorites | Labels | Dark |
|---|---|---|
| ![favorites](app/src/test/snapshots/images/com.ys.contacts.ui_ScreenshotTest_homeFavoritesLight_03-home-favorites-light.png) | ![groups](app/src/test/snapshots/images/com.ys.contacts.ui_ScreenshotTest_homeGroupsLight_04-home-groups-light.png) | ![dark](app/src/test/snapshots/images/com.ys.contacts.ui_ScreenshotTest_detailDark_06-detail-dark.png) |

| Landscape | Tablet dual-pane |
|---|---|
| ![landscape](app/src/test/snapshots/images/com.ys.contacts.ui_LandscapeScreenshotTest_homeLandscape_20-home-landscape.png) | ![tablet](app/src/test/snapshots/images/com.ys.contacts.ui_TabletScreenshotTest_dualPaneTablet_31-tablet-dual-pane.png) |

These are real Compose renders produced on the JVM by Paparazzi
(`./gradlew recordPaparazziDebug`), not mockups.

## Features

**Contacts**

- Contact list grouped alphabetically, showing names only, with a favourites
  tab that also surfaces frequently contacted people
- Search by name, company, phone number or email, with a shortcut to create a
  contact from an unmatched query
- Multi-select from a long press: delete, add to label, favourite/unfavourite,
  share as vCard
- Contact details: phone, email, company/title, addresses, dates, websites, IM,
  SIP, relationships, nickname, notes and labels
- A number or email stored in several linked profiles (Device + WhatsApp +
  Google) is listed once, with the provider shown under it (for example
  `Mobile · Device, WhatsApp`), and linked accounts are grouped per account
- Opens from the dialer and other system apps: quick-contact and view intents
  declare the contact MIME types Android resolves for `content://` lookup URIs,
  so tapping a contact in the dialer opens it here instead of reporting that no
  contacts app is available
- Actions: call (hands the number to the system dialer with `ACTION_CALL`, the
  way AOSP Contacts does, so the dialer places the call and asks which SIM to
  use when several are active; `CALL_PHONE` is requested on first use and a
  refusal falls back to the dialpad prefilled), message, email, map, web,
  calendar event, copy fields, share or export a vCard, pin a launcher shortcut,
  set a custom ringtone, send calls to voicemail
- Linked profiles: join two contacts or unlink an individual raw contact
- Editor: structured name and phonetic name, multiple phones/emails/addresses,
  events, websites, IM, notes, relationships, SIP, nickname, labels, per-account
  raw contact editing, photo from gallery or camera with downscaling and EXIF
  rotation, photo removal
- Read-only protection for raw contacts from accounts that do not permit edits

**Labels and accounts**

- Create, rename, delete labels and add or remove members
- Respects label membership rows per raw contact
- Lists installed writable accounts for new contacts, groups and imports;
  defaults to the local device account when none is configured
- Settings for light/dark/system theme, accent colour, wallpaper-based dynamic
  colour on Android 12+, sort order, display-name order, phonetic-name display
  and default account

**Import, export and interoperability**

- vCard import from a document, shared text or an incoming `VIEW`/`SEND`/NFC
  intent, with a preview and account choice; handles 2.1, 3.0 and common 4.0
  cards, including `tel:`/`mailto:` URI values, data-URI photos, quoted-printable
  folding and AOSP `X-ANDROID-CUSTOM` relations
- vCard export/share for all contacts, favourites, selected contacts or a single
  contact; linked raw contacts (Device + WhatsApp + Google) are aggregated and
  deduplicated into one vCard, so a number stored in several accounts is
  exported once (local and E.164 spellings are matched)
- SIM phonebook import (Android 13+ `SimPhonebookContract` with legacy ICC
  fallback) with duplicate detection against existing numbers
- Intent handling for `PICK`, `GET_CONTENT`, `INSERT`, `INSERT_OR_EDIT`, `EDIT`,
  `VIEW`, `SEARCH`, `JOIN_CONTACT`, `SHOW_OR_CREATE_CONTACT`, `QUICK_CONTACT`,
  `ATTACH_DATA`, `CREATE_SHORTCUT` and the `com.android.contacts.action.LIST_*`
  family
- App shortcuts for adding a contact and opening search

**Interface and form factor**

- Hand-built One UI-style components: 30sp left-aligned titles, rounded cards,
  circular icon buttons, rounded-square FAB, accent pill navigation
- Light/dark themes and dynamic colour; every icon is a hand-drawn vector (no
  `material-icons-extended` dependency)
- Responsive layout: bottom navigation on phones, navigation rail on wide
  screens, and a dual-pane list/detail or list/editor layout on tablets and in
  landscape

## Works as a user app and as a priv-app

The default build is an ordinary user app: install the APK, grant Contacts
permission, and it works.

For a ROM or root install, the same APK can be dropped into `/system/priv-app/`
together with the allowlist in `privapp/privapp-permissions-com.ys.contacts.xml`.
The only privileged extra requested is `GET_ACCOUNTS_PRIVILEGED`; it is an
optional accelerator for listing accounts and is never required for the user-app
build.

```bash
# Example for a writable system partition / rooted device
adb push app/build/outputs/apk/release/app-release.apk /system/priv-app/YS-Contacts/YS-Contacts.apk
adb push privapp/privapp-permissions-com.ys.contacts.xml /system/etc/permissions/
adb reboot
```

The APK must be signed with a key the platform trusts (or the ROM's test key) for
a priv-app install; a locally signed build is fine for development devices with
a matching platform key, otherwise sign with the ROM key.

## Building

```bash
export ANDROID_HOME=/path/to/android-sdk
export JAVA_HOME=/path/to/jdk17

./gradlew :app:assembleDebug                 # debug APK
./gradlew :app:assembleRelease               # minified, unsigned APK
./gradlew :app:assembleRelease -Pys.sign=true   # signed with bundled keystore
./gradlew :app:testDebugUnitTest             # JVM unit tests
./gradlew recordPaparazziDebug               # JVM screenshots -> app/src/test/snapshots
```

The default release build is **unsigned** and writes
`app/build/outputs/apk/release/app-release-unsigned.apk`, already zipaligned:

```bash
apksigner sign --ks my-release.jks --out YS-Contacts.apk app-release-unsigned.apk
adb install -r YS-Contacts.apk
```

`keystore/ys-contacts.jks` (alias `ys`, store/key password `yscontacts`) is
included in the downloadable source zip so a local `-Pys.sign=true` build is
installable. It is git-ignored on purpose and therefore excluded from the CI
source archive. Do not publish that key: it is a convenience key, not a secret
worth trusting for wide distribution. `-Pys.unsigned=true` always wins and
produces an unsigned APK, which is what CI uses.

### Continuous integration

`.github/workflows/build-release.yml` runs on pushes to `main`/`master`, on
`v*` tags and on `workflow_dispatch`. It runs the non-screenshot JVM tests,
builds the unsigned release APK, verifies with `apksigner` that it is unsigned
and with `zipalign -c -p 4` that it is aligned, packages the source with
`git archive`, and uploads the APK, source zip, checksums and R8 mapping as
workflow artifacts.

## Architecture

```
com.ys.contacts
├── MainActivity.kt            single activity, Compose host
├── YsContactsApp.kt           Application + repository/settings locator
├── core/
│   ├── IntentRouter.kt        every accepted intent -> in-app route
│   ├── LaunchRequest.kt       picker/insert/edit route models
│   └── ContactActions.kt      call (ACTION_CALL), SMS, email, map, web, share, shortcuts
├── data/
│   ├── Models.kt              account, contact, field and draft models
│   ├── ContactsRepository.kt  all ContactsContract reads and writes
│   ├── ContactMerge.kt        collapses duplicate phones/emails, tracks providers
│   ├── VCardCodec.kt          vCard 2.1/3.0/4.0 reader, 3.0 writer, dedupe
│   ├── SimRepository.kt       SIM phonebook import
│   ├── FieldLabels.kt         localized field type labels
│   ├── PhotoLoader.kt         bounded content-URI photo cache + editor prep
│   └── SettingsRepository.kt  DataStore preferences
└── ui/
    ├── AppNav.kt              saved navigation stack + result mode
    ├── AppRoot.kt             adaptive shell, permission gate, route host
    ├── CallAction.kt          ACTION_CALL + runtime CALL_PHONE request
    ├── ContactsViewModel.kt   address book + search state
    ├── theme/Theme.kt         One UI tokens, typography, accents
    ├── components/            OneUi.kt, YsIcons.kt, TextInputs.kt
    └── screens/               home, detail, editor, search, groups, settings,
                               picker, vCard/SIM import, show-or-create
```

No Room database, no Hilt/Koin, no Coil/Glide, no `material-icons-extended`.
The provider is the source of truth; dependencies are Compose, activity,
lifecycle, DataStore, ExifInterface, core-ktx and coroutines.

## Verification

- `./gradlew :app:assembleDebug :app:assembleRelease` — both build successfully
- `./gradlew :app:testDebugUnitTest` — 41 JVM tests pass (vCard codec including
  linked-contact deduplication and vCard 4.0 inputs, account parsing, name
  formatting, phone normalisation, field labels, draft emptiness, contact-card
  merging of duplicate numbers/emails with provider labels, manifest checks
  for the dialer's quick-contact intent, and 18 Paparazzi snapshots across
  light/dark, phone/tablet/landscape)
- No emulator or physical device was available in the build environment, so the
  runtime flows were not instrumented on-device. That is a real gap, not a
  formality: content-provider edge cases and OEM variations should be checked on
  a device before treating this as production-ready.

## Known limitations

- **vCard scope.** Import handles 2.1, 3.0 and common 4.0 cards (N/FN, phones,
  emails, addresses, org/title, notes, websites, IM, events, relationships,
  nickname, phonetic names, categories, base64/data-URI photos, quoted-printable
  and RFC folding). vCard 4.0-only properties such as `KIND`, `GENDER` and remote
  `PHOTO` URIs are skipped; export writes vCard 3.0 and one photo per contact.
- **SIM is import-only.** No writing back to or deleting from the SIM phonebook.
- **No account creation or sync.** The app edits contacts in accounts already
  registered on the device by other apps; it is not a sync adapter.
- **Join is manual.** There are no duplicate/merge suggestions; joining is via
  the picker from a contact's menu.
- **No widgets or quick-contact popup overlay.** The quick-contact intent opens
  the contact detail screen rather than a floating card.
- **No AOSP-style alphabet fast scroller** in the contact list.
- **English only.** Strings live in `resources` but no translations are included.
- Legacy AOSP features tied to Google-specific backup/account services are not
  reimplemented.

## Credits

- Functional reference: AOSP Contacts / ProjectInfinity-X `packages_apps_Contacts`
  branch 16, read to define the required behaviour; the implementation here is
  an independent Kotlin/Compose rewrite against the public `ContactsContract`
  APIs.
- Design language and project conventions follow YS-Messages.
- App icon is the supplied Samsung Contacts (`Samsung_Contacts_OUI7.svg`) mark,
  recut for Android adaptive icons, legacy mipmaps and launcher shortcuts.

## License

GPL-3.0. See [LICENSE](LICENSE).
