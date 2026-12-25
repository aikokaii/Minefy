# Testing Minefy 1.0.0

## Automated checks

Run `python build.py` with JDK 25. Each client API build runs the same checks in [Checks.java](../src/test/java/dev/minefy/Checks.java). They cover queue order, shuffle boundaries, repeat modes, title and artist search, playlist persistence, notification preferences, time labels, seeking, and the coordinates shared by the timeline and volume slider. A failed check stops the build.

## In-game verification

Use a separate launcher profile for each supported client. Put the same release JAR in each profile. Keep a backup of the profile's settings if you want to restore them later. A fresh profile makes it easier to detect changes to preferences.

| Check | Expected result |
| --- | --- |
| Start the client with Fabric Loader 0.20.1 and Java 25 | The title screen shows a note in the top right. Clicking it opens Minefy. |
| Browse All Songs and Music Discs | Counts match the version table in the [README](../README.md). |
| Click a heart, then add that track to a new playlist | The track appears in Liked Songs and the new playlist. |
| Enable Shuffle and cycle Repeat twice | The selected song stays in place and Repeat shows a small 1. |
| Set Music to 0%, 100%, then an intermediate value | The percentage follows the slider. The game saves the value on release. Master Volume and Blocks remain unchanged. |
| Start a track, then skip to the next one | The top-right notification shows the new title and artist. Rapid skips replace the previous notification. |
| Let a notification finish | The card slides and fades in for 0.6 seconds, stays at full opacity for 3.4 seconds, then slides and fades out for 0.6 seconds. The title, artist, and artwork fade together. |
| Switch Now Playing off in the sidebar | The current notification slides and fades away. Further song changes show no notification. Reopening the player retains the setting. |
| Turn Now Playing back on and wait for a different song | The next track is announced. Seeking or resuming the same track does not repeat the notification. |
| Start a track and move the volume slider | The music level changes during the drag. Playback continues. |
| Mute and unmute with the speaker | The level falls to 0% and returns to its previous value. |
| Click and drag the timeline | The two time labels follow the preview. Playback jumps on release. |
| Stop and enter a world, press Esc, then open Minefy | The note is available beside Back to Game. The previous Music setting is retained. |
| Play a track, pause, change the volume, and seek twice | The position stays at the last selected time until Resume. The new level applies when playback resumes. |
| Use Next and Previous | The queue moves and the timeline switches to the selected track. |
| Seek near the end with Repeat One, then with Repeat Off | The first run restarts the same track. The second advances to the next track if one is queued. |
| Click Stop, then close Minefy | Control returns to the game music scheduler and the original menu. |

We tested Minefy 1.0.0 in isolated Windows demo profiles with locally generated silent Vorbis files. The tests checked the player’s channel level, saved preferences, and timeline transitions. They compared each notification to the active track, sampled opacity during entry and exit, checked that turning the switch off dismissed the card, and confirmed that seeking and resuming left the notification timer unchanged.

These checks do not assess perceived loudness, output device latency, or compatibility with third-party audio mods. The release JAR contains no test audio or game assets.
