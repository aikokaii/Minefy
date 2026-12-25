# Minefy

Play Minecraft's soundtrack and music discs from the title screen or the pause menu. Build playlists, save favorites, and change the music volume while you play. Minefy reads the original tracks from your installed copy of Minecraft. It includes no recordings and downloads no music.

**[Download Minefy 1.0.0](https://github.com/aikokaii/Minefy/releases/download/v1.0.0/minefy-1.0.0.jar)** · [Release notes](https://github.com/aikokaii/Minefy/releases/tag/v1.0.0) · [Source code](https://github.com/aikokaii/Minefy/tree/v1.0.0)

![Minefy showing a playing song, the timeline, and the music volume slider](docs/player.png)

## Installation

Use the same **minefy-1.0.0.jar** for every Minecraft Java Edition release in the table. Install it on your client with **Fabric Loader 0.20.1 or later** and **Java 25**. You can use Minefy without Fabric API or a server mod.

| Supported Minecraft releases | Soundtrack | Music discs | Total |
| --- | ---: | ---: | ---: |
| 26.1, 26.1.1, 26.1.2 | 65 | 21 | 86 |
| 26.2, 26.3 | 70 | 22 | 92 |
| 26.4, 26.4.1 | 70 | 23 | 93 |

These counts come from the vanilla asset indexes. Snapshots, pre-releases, release candidates, and future versions are outside this build's compatibility list.

1. Close the game and install [Fabric Loader](https://fabricmc.net/use/installer/) for your Minecraft version.
2. Open the game directory for that launcher profile. The default Windows mods folder is `%APPDATA%\.minecraft\mods`. Create the `mods` folder if needed.
3. Remove any older Minefy JARs from that folder. Place one copy of [minefy-1.0.0.jar](https://github.com/aikokaii/Minefy/releases/download/v1.0.0/minefy-1.0.0.jar) there. Keep source archives outside the folder.
4. Launch your Fabric profile. Click the **music note** at the top right of the title screen. In a world, press **Esc** and click the note beside **Back to Game**.

## Listening

Click a track to start a queue from the current list. Search by title or artist to narrow it down, or open **Music Discs** to queue only discs. Closing Minefy leaves the queue playing. Click **Stop** to return control to Minecraft's automatic music player.

| Control | Action |
| --- | --- |
| Heart | Save or remove a track in **Liked Songs**. |
| **+** next to a track | Add the track to one or more playlists. Click a checked playlist to remove it. |
| **+** next to **Playlists** | Create an empty playlist. Open a playlist and click the pencil to rename or delete it. |
| Shuffle | Mix the remaining songs while keeping the current song playing. |
| Previous, Play/Pause, Next | Move through the queue or pause and resume the current song. |
| Repeat | Cycle through **Off**, **All**, and **One**. **Next** still skips a song in Repeat One. |

Scroll in the sidebar or song list to see more items. Editing a playlist leaves the active queue intact. Start the playlist again to hear your changes.

### Now Playing

When a song starts, its title and artist slide in from the right and fade into view. The notification stays fully visible for about 3.4 seconds, then slides back out as it fades. Each transition takes 0.6 seconds.

Skipping to another song updates the same notification. Seeking, resuming, and repeating the same song leave the timer alone. Use the **Now Playing** switch at the bottom of the sidebar to turn notifications off or back on. Minefy enables them by default and remembers your choice.

![Now Playing notification](docs/now-playing.png)

### Music volume

Drag the slider beside the speaker to change **Music** from 0% to 100%. Click the speaker to mute. Click it again to restore the last level from this session, or 50% if the session started muted. With the slider focused, the Left and Right arrow keys adjust the level in five percentage point steps.

Minefy shares Minecraft's **Music** setting. Changes apply as you drag and are saved when you release the slider. They also affect background music after you stop Minefy. **Master Volume** still applies. Sound effects and in-world jukeboxes keep their own levels. Discs played inside Minefy use the music slider.

### Seeking

The left clock shows elapsed time. The right clock counts down. **3:18** and **-0:10** mean ten seconds remain in a 3:28 song. Click the timeline to jump, or drag to preview a position and release to seek. The arrow keys move five seconds when the timeline has focus. Seeking while paused keeps the song paused.

## Your library

Minefy saves likes, playlists, shuffle, repeat, and your notification preference in `config/minefy.json` inside the game profile. Copy that file to share a library between profiles. Tracks missing from a game version stay saved and reappear when available. Playback position resets between sessions.

If a library file is unreadable, Minefy shows a warning and leaves the file untouched. Close Minecraft before restoring a backup.

If no songs appear, check that the launcher finished installing the vanilla assets for your version. If a song appears to play silently, check the speaker in Minefy and Minecraft's Master Volume.

## Build from source

Install Python 3.9 or later and JDK 25. Set `JAVA_HOME` or put `java` and `javac` on your PATH. From the repository root, run

```sh
python build.py
```

The build downloads the code dependencies listed in `dependencies.json` from Mojang and Fabric, checks their SHA-256 hashes, and runs the tests for each of the four client API versions. The result is `build/minefy-1.0.0.jar`. Run `python build.py --offline` to reuse a populated cache. Use `--cache PATH` to choose a different cache directory.

See the [testing guide](docs/testing.md) for the in-game checks and test environment.

### How it works

- The build compiles shared sources into separate Java packages for the four Minecraft API versions. The Mixin plugin selects the matching package before loading game classes. The screen callbacks and vanilla resource access differ across releases.
- The player lists the built-in pack's `sounds/music` and `sounds/records` entries and reads track labels from the English language file. Resource packs and servers cannot add tracks to this list.
- While a queue is active, Minefy suspends Minecraft's automatic music selection. It uses the game's audio channels and [LWJGL Vorbis decoder](https://javadoc.lwjgl.org/org/lwjgl/stb/STBVorbis.html). Only the current compressed track stays in memory. Seeking opens a new decoder at the requested sample.
- The timeline follows a monotonic clock started by the playback thread. Output latency can cause a small difference between the clock and the audio.

## License

The [MIT License](LICENSE) covers Minefy's code. Minecraft and its soundtrack belong to their respective rights holders. Minefy is an independent project and is not affiliated with Mojang or Microsoft.
