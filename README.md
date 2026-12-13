# Widgets

A personal Android app for home-screen widgets, in Material You colors. Android 12 or newer.

## Claude widget

One resizable widget with quick actions for the [Claude](https://play.google.com/store/apps/details?id=com.anthropic.claude) app. Its layout follows its size:

| Size | Layout |
| --- | --- |
| One row (e.g. 5x1) | Logo, voice mode, camera, then your buttons, as many as fit |
| Small (2x2) | Logo and voice mode on top, buttons 1 and 2 below |
| Wide or tall (4x2, 4x3) | "Ask Claude" bar with camera and voice mode, then buttons 1 to 4 |

Settings (open the app, or long-press the widget and reconfigure):
- Buttons 1 to 4: Dictation, Code, Chats, Artifacts, Projects, Camera, Voice mode, or New chat.
- Round shapes like Claude's widget (round logo and voice buttons, pill-shaped bar), or the corner settings everywhere.
- Widget corners and button corners, 0 to 40 dp and 0 to 32 dp.
- Claude logo in its own color, or in your wallpaper colors.

Settings apply to every Claude widget on the home screen.

### How buttons open Claude

Claude documents only a few links, so each button tries a list of ways and uses the first one Android can resolve. The last resort is always opening Claude. The app's settings screen shows which way each button uses on your phone, with a Test button.

| Button | First choice | Evidence | Fallback |
| --- | --- | --- | --- |
| New chat | Claude start mode `DEFAULT` | Used by third-party apps that launch Claude | `claude://claude.ai/new` |
| Voice mode | Start mode `BELL_MODE`, entry source `APP_INTENT` | Used by third-party apps that launch Claude's voice mode | Open Claude |
| Dictation | Start mode containing `DICTAT`, if Claude has one | Read from the installed Claude app | New chat |
| Camera | Start mode containing `CAMERA` or `PHOTO`, if Claude has one | Read from the installed Claude app | System camera, then the photo is shared to Claude |
| Chats | Start mode containing `CHAT_LIST`, `CHATS`, `RECENT` or `HISTORY`, if any | Read from the installed Claude app | `claude://claude.ai/recents` |
| Code | `claude://code` | [Claude's mobile link docs](https://support.claude.com/en/articles/14898120-open-the-claude-mobile-app-with-a-link) | `https://claude.ai/code` |
| Artifacts | Start mode containing `ARTIFACT`, if any | Read from the installed Claude app | `https://claude.ai/artifacts`, `claude://claude.ai/artifacts` |
| Projects | Start mode containing `PROJECT`, if any | Read from the installed Claude app | `https://claude.ai/projects`, `claude://claude.ai/project` ([desktop link docs](https://support.claude.com/en/articles/14729294-open-claude-desktop-with-a-link): no project id opens the list) |

Start modes are sent as an explicit intent to Claude's `MainActivity` with the extra `com.anthropic.claude.intent.extra.START_CHAT_MODE` and the action `com.anthropic.claude.intent.action.START_CHAT` when the installed Claude defines it (version 0.1.0 sent `ACTION_MAIN`, and Claude ignored the mode).

"Read from the installed Claude app": the app reads Claude's APK file (Android lets any app read another app's APK) and lists the start-mode names Claude's own code knows, next to `BELL_MODE`. This runs once per Claude version and adapts when Claude changes. These internal modes are undocumented, so a Claude update can change them.

Claude's recent chats list is not available: other apps cannot read Claude's data.

## Build

```sh
bash scripts/make-dex-fixture.sh   # test fixture, needs Android build-tools
./gradlew testDebugUnitTest assembleDebug
```

Releases: push a tag `vX.Y.Z` matching `versionName`. The release workflow needs the secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`.

## Notes

Not affiliated with Anthropic. Claude and the Claude logo are trademarks of Anthropic; the spark icon here is drawn in its style for a personal, non-commercial project. Icons: [Material Symbols](https://fonts.google.com/icons), Apache License 2.0.

MIT License.
