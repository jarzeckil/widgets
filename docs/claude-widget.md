# Claude widget

One resizable widget with quick actions for the [Claude](https://play.google.com/store/apps/details?id=com.anthropic.claude) app. Its layout follows its size:

| Size | Layout |
| --- | --- |
| One row (e.g. 5x1) | Logo (new chat), camera, then your buttons, as many as the width holds |
| Small (2x2) | Logo and camera on top, two of your buttons below |
| Wide or tall (4x2, 4x3) | "Ask Claude" bar with a camera button, then your buttons that the bar does not already cover |

Settings (open the app, or long-press the widget and reconfigure):
- Buttons 1 to 4: Chats, Artifacts, Code, Camera, or New chat.
- Round shapes like Claude's widget (round logo and camera buttons, pill-shaped bar), or the corner settings everywhere.
- Widget corners and button corners, 0 to 40 dp and 0 to 32 dp.
- Claude logo in its own color, or in your wallpaper colors. The logo is read from the Claude app on the phone (its launcher icon: the white mark takes the icon's background colour). If Claude is missing or its icon has no usable mark, the widget shows a spark drawn for this app.

Settings apply to every Claude widget on the home screen.

## How buttons open Claude

Each button sends `ACTION_VIEW` with a link, restricted to the Claude package. If that fails, it opens Claude. The app's settings screen shows what each button does on your phone, with a Test button.

| Button | Link |
| --- | --- |
| New chat | `https://claude.ai/new` (`claude://new` does not work: "new" becomes the host) |
| Chats | `claude://chats` |
| Artifacts | `claude://artifacts` |
| Code | `claude://code` (`https://claude.ai/code` opens a new-session form instead of the list) |
| Camera | No link: the system camera takes a photo, then it is shared to Claude |

Checked on a phone against Claude 1.261211.19 (Android 17), from a stopped and from a running Claude. Claude's exported link handler accepts these links. Claude may open chats and artifacts links in the browser while chat is off or a voice call runs.

Not offered, because Claude opens them only from inside the app:
- Voice mode, dictation and Claude's own camera mode. Claude reads its start-mode extra only in an activity other apps cannot start; its public entry points ignore the mode.
- The Projects list. Claude has links for one project (`/project/<id>`) but none for the list.

Claude's recent chats list is not available either: other apps cannot read Claude's data.
