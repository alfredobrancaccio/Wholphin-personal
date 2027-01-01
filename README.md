# Wholphin Personal - an unofficial version of Wholphin for Jellyfin

> "Never half-phin two jellies. Always wholphin one jelly."

Wholphin Personal is an **unofficial, personal version** of [Wholphin](https://github.com/damontecres/Wholphin), the open-source Android TV client for Jellyfin by [damontecres](https://github.com/damontecres). It follows the official project closely and adds the changes its owner wants on a Fire TV.

It is not made, endorsed or supported by the Wholphin project. **Please do not report problems with this version to the official project.**

Like Wholphin, this is not a fork of the [official Jellyfin client](https://github.com/jellyfin/jellyfin-androidtv), and it plays media using either ExoPlayer or MPV. It installs next to Wholphin, with its own name, icon, settings and sign-in.

![Home in the new interface](personal/docs/app-ui/nuovo-stile-correzioni/home_evidenza.jpg)

<sub>The pictures on this page are drawn by the app's tests with placeholder artwork, in Italian.</sub>

## What's different from Wholphin

The redesigned interface is the only one: there is no setting to go back to Wholphin's screens. Music, Live TV and photos have never been tried on a real TV. Changed defaults apply to new installs only; saved settings are never changed. New texts are in English and Italian.

**†** = not yet tried on a real TV. See [What has been tried on a TV](#what-has-been-tried-on-a-tv).

### New features and changes

#### New interface

- Photos and home videos have a full screen viewer with named keys, color adjustments with a wheel, albums that really shuffle, and photos that open from Home and Search. †
- Customize Home shows your rows next to a live preview of your real Home: press OK on a row to move, edit or remove it, and you are asked before unsaved changes are lost. †
- Music library, artist, album, song and playlist pages match the rest of the new interface. †
- Now playing shows the cover and song in the middle, named keys, and the queue and view options in panels, with lyrics and visualizer at the sides. †
- Live TV has a guide readable from the couch with what is on air highlighted, a clear program window to watch or record, scheduled recordings, and a player that shows the current program on live channels. †
- Keys and list rows have a smooth continuous curve in place of rounded corners, in the player and in the new pages. †
- A new look for Home, movies, series, libraries, collections, playlists, Discover, search, people, settings, sign-in and dialogs, with full-screen artwork and buttons that always show their name.
- A main menu that opens as a panel over the page, in place of the icon column; Back on Home opens it and never closes the app.
- The main menu shows an icon beside every entry, with equal-width rows and a soft shade that leaves the page visible. †
- Library icons in the main menu are picked from the name, the content and the type (anime, cartoons, documentaries, family films), or by hand from 25 drawings. †
- Wherever the focused title is described at the top (film, series and person pages, collections and libraries with details on, music suggestions), covers have no text under them. †
- On a film or series page, Back from a lower row returns to the top of the page as it opened; a second Back leaves. †
- In the main menu, Settings sits at the bottom of the screen. †
- The ☰ button opens and closes the main menu from anywhere you browse, except on the episodes of a series page, where it opens the episode's menu. †
- A title's menu opens next to the card you pressed.
- Choose an app theme for the page background, separately from the secondary color.
- Very long titles of featured films and series stay within the width of the plot. †
- Featured titles in "Dynamic" order can show why each one is there, as small text above the title; off by default. †
- The focus stays on the button you chose when other buttons appear or disappear around it. †
- Smoother scrolling at a steady speed while a direction is held, with images prepared ahead.
- Values with an order (numbers, qualities, levels) are scrolled on their own line like an alarm clock wheel, with a live preview where there is one; other choices open in a side panel. Long titles and explanations are never cut off. †
- Settings show only titles and values; the explanation opens inside the line you are on. †

#### Home

- The first row features a few titles on the whole screen, with Play and Details (can be turned off).
- The plot and details of the focused card are shown above the rows.
- Choose which libraries, types, minimum rating and quality, year and number of titles are featured, or unwatched only, on a page in four groups that says how many titles are left. †
- Featured titles can also be filtered by audio and subtitle language, and "Reset all" restores every choice. †
- Filter featured titles by age rating and by the minimum size of the backdrop image. †
- Choose how long each featured title stays (5 to 30 seconds, or never), and draw new titles on demand with the random and "Dynamic" orders. †
- The minimum quality offers only the qualities your film libraries have, and the minimum year is picked on a table of decades. †
- Pick the genres to show and those never to show on a single popup. †
- Share the featured places between libraries: balanced (default), proportional to their size, or without distinction. †
- Order the featured titles by recently added, rating, random or "Dynamic", which mixes new titles, series you follow and suggestions and says why each one is there. †
- Random and "Dynamic" featured titles change to ones not shown for a while, as often as you choose (every 4 hours by default, never while you are on the Home screen). †
- Each audio and subtitle language appears once, named in the app's language, however files write it; preferred languages can be searched by name or code. †
- "Continue watching" combined with "Next up" shows each series once, also on the Android TV home screen. †

#### Movies, series and people

- A series and its episodes share one page, with seasons as tabs; single episode and season pages are gone.
- Home and library rows show the series in place of loose episodes or seasons; playlists and collections keep the episodes you put in them, and choosing one opens its series on that episode. †
- A movie page has one row for each collection the movie is in.
- A collection row shows everything in the collection, episodes and videos too; only a full row that leaves something out ends with "View more", which opens the collection. On a title's page the smallest collection comes first. †
- On a series page, the focus on an episode shows its whole plot above the seasons in place of the buttons, with its quality, audio and subtitles. †
- Covers, windows and panels have softly curved corners. †
- The progress line on Resume is visible from the very edge of the button, however little was watched. †
- The episode details slide gently in the direction you move; fast scrolling changes them instantly. †
- Right on a season's last episode goes on to the next season, left on its first one back to the previous one. †
- Collections are shown and played in their own order (release date, name or list order), unless you choose another on the collection's page. †
- Cast is in the More menu, and each episode has its own cast.
- Search and person pages show the series in place of single episodes.

#### Libraries and Discover

- Libraries show the number of titles, the sort order and the filters in use next to their name, with tabs and buttons on one line; "Clear filters" is always there. †
- Filter movie and series libraries by audio and subtitle language. †
- The "Recommended" tab of movie and series libraries looks like Home.
- Discover has one button that follows a title's state, a side panel for requests, and asks before cancelling a request or excluding a title.

#### Next up and episodes

- "Next up" also for movies in a collection, following the TMDb collection (on by default).
- Auto play next can be off, episodes only, or episodes and movies (**off by default**).
- "Adaptive" next up (default): it appears when the credits start if nothing comes after them, otherwise at the end.
- Skip recaps only when you are continuing the series. †
- The title you leave for the next one is marked watched if you were near its end. †
- Pass out protection asks "Are you still watching?" instead of only stopping. †

#### Player

- A redesigned player: separate named buttons, side panels instead of dialogs, a white progress bar without a playhead dot, controls that slide in from the top and bottom.
- A short press on left or right skips; holding it scrubs through the previews at high speed.
- Back cancels scrubbing, and Back while paused leaves only the picture.
- A pause screen with the logo of the movie or series.
- Pausing from the remote shows just the round Play/Pause button.
- A single Skip button, in the same place with and without the controls.
- The full queue, including what you have already watched.
- Subtitle search and download inside the player.
- A new Up Next screen: the episode picture expands to full screen, movies cross-fade.
- Preview images are downloaded ahead to the disk cache.
- Sleep timer: a number of minutes, or the end of the episode or movie. †

#### Watch together

- Jellyfin SyncPlay as "Watch together": create a group from a film or episode, or join one from the main menu; play, pause, seeking and the next episode apply to everyone, including people in a browser or on a phone. †
- In a group, automatic skips become a button, playback speed is hidden, and leaving the player leaves the group without stopping the others. †
- If the connection drops the video goes on, and you can reconnect or continue without the group. †

#### Audio and subtitles

- Hold OK (or press ☰) on the Subtitles button to turn full subtitles off and on. †
- When you change the audio language, subtitles follow it (default), use your preferred language, or stay as they are. †
- Audio in the original language of the title (**off by default**). †
- Show subtitles for a moment when you rewind with the full ones off (**off by default**; ExoPlayer and MPV, also with subtitle files and converted video, except picture-only subtitles on converted video). You choose the longest skip which turns them on, 1:00 to start, among values that follow your "skip back" setting. †
- Forced subtitles are recognised from their title or file name, not only from the flag in the file. †
- Different codes for the same language (`it`, `ita`, `it-IT`) are treated as one. †

#### Settings and performance

- No spoilers: blurred pictures and no plot for episodes not watched yet, with an option to hide their titles too (**both off by default**). †
- "Reduce video memory" in the ExoPlayer options (**off by default**). †
- A new "Audio and subtitles" group, with related settings moved next to each other. †

#### Privacy and security

- Profile PINs are stored encrypted, and repeated wrong PINs have to wait. †
- The database and sign-in data are left out of Android backups and device transfers. †
- Tokens and passwords are removed from logs and crash reports. †
- The Android TV home screen loads images only from your saved servers. †
- The permissions needed only by the in-app updater are removed. †

#### App

- Its own name ("Wholphin Personal"), app ID, dolphin icon and TV banner.
- The in-app updater is disabled.

### Bug fixes

These are problems of the official app, fixed here. None of these fixes is confirmed on a real TV yet.

- "Resume" could start far from where you left, or an old point could be saved over the right one: reports reach the server in order, a skip is sent at once, and "Resume" asks the server for the point. †
- Leaving while the video was still loading, or changing player, could mark a title as watched or lose its point. †
- Pages and search results kept the old progress after playback; now only the card you played is updated. †
- On movies with several versions, the point is now saved for the version you actually played. †

- On slow servers a long queue could time out, leaving no next episode.
- A chosen audio or subtitle track could change after the server added a subtitle file.
- Voice search could stay stuck after returning its result.
- A missing external subtitle could make a converted video retry forever; it now plays without it.
- Signing in to Seerr with a password sent an empty password.
- Saved sign-ins could be lost at first start, or become unusable if the encryption key was lost.
- The keyboard could stay open after a search on Fire TV.
- Theme music at the highest volume was far louder than intended.
- Excluding a movie in Discover excluded it as a series.
- "View more" for a Discover genre could show titles outside that genre.
- A slow, older answer could replace newer results in libraries, search and Discover.
- A Seerr error during a search now shows a message.

## Features

Everything Wholphin offers that this version keeps.

### User interface

- Customize the home page to see the content you are interested in
    - Use poster or thumb images, show/hide titles, add/remove/re-order different types of rows!
    - Option to combine the Continue Watching & Next Up into a single row
    - Pin collections, playlists, favorites, genres, and studios
    - Remove series from next up
- Quick access to libraries, favorites, search, and settings from almost anywhere in the app
- Integration with [Seerr](https://github.com/seerr-team/seerr) to discover new movies and TV shows
- Customize library display
  - Option to show Movie/TV Show titles
  - Choose image types & size
  - Choose from grid or list layouts
- Play theme music, if available
- Customize subtitle style for plain text subtitles with separate HDR settings
- Search & download subtitles (requires compatible server plugin such as [OpenSubtitles](https://github.com/jellyfin/jellyfin-plugin-opensubtitles))
- Multiple app color themes
- Protect user profile switches with PIN code or require server login
- Change the user interface language per user
- In-app & Android OS screensaver support

### Playback

- Different media playback engines:
  - **ExoPlayer** w/ optional extra audio, SSA/ASS, & AV1 software decoding
  - **MPV** for direct playing anything with great SSA/ASS subtitle support
- Plex inspired playback controls:
  - Using D-Pad left/right for seeking during playback
  - Quickly access video chapters & queue during playback
  - Optionally skip back a few seconds when resuming playback
- Live TV & DVR support
- Music & music video support
- Cinema mode/pre-roll intro support (requires compatible server plugin such as [Intros](https://github.com/jellyfin/jellyfin-plugin-intros))
- Auto play next episodes with pass out protection
- Option for automatic refresh rate & resolution switching on supported displays
- Trickplay (video preview) support

## Installation

This version is not in any app store, and no ready-made APK is published here. You build the APK and install it by hand.

### Building the APK

You need JDK 21, the Android SDK (`platforms;android-37.1`, `build-tools;37.0.0`) and your own signing key.

1. Clone this repository with its full history and switch to the branch with these changes, `feature/app-ui-redesign`.
2. Fetch the official version tags, which the version number is made from:

```bash
git remote add upstream https://github.com/damontecres/Wholphin
```

```bash
git fetch upstream --tags
```

3. Copy `personal/signing.properties.example` to `personal/signing.properties` and fill in your key.
4. Add MPV and the extra decoders, as explained in [wholphin-extensions](https://github.com/damontecres/wholphin-extensions). Without them the build still succeeds, but MPV does not work and fewer formats are supported.
5. Build:

```bash
./gradlew assembleDefaultRelease
```

The file to install is the one in `app/build/outputs/apk/default/release/` without an architecture suffix.

### Installing

1. Allow apps from unknown sources on your TV.
2. Copy the APK to the TV with a USB stick, a network share or a file transfer app, and open it. Or install it from a computer with [ADB](https://developer.android.com/tools/adb):

```bash
adb install -r Wholphin-Personal-default-release-<version>.apk
```

### Upgrading the app

There is no automatic update. Install the new APK over the old one: it must be signed with the same key and have a higher `PERSONAL_REVISION` (in `personal/version.properties`) or more official tags. Settings and sign-ins are kept.

## Compatibility

Requires Android 7+ (or Fire TV OS 6+) and Jellyfin server `12.0` or newer.

This version is made for Fire TV. Other Android TV devices may work but have not been tried.

Seerr integration is generally tested with the latest stable version. The Seerr server should be configured with integration to your Jellyfin server for full compatibility.

On the tested Fire TV (Stick 4K, Fire OS 6) the launcher shows a square icon with grey bars instead of the wide banner, as it does for other sideloaded apps.

### What has been tried on a TV

- Earlier builds of the new interface and player went through several rounds of testing on a real Fire TV, and were corrected afterwards.
- The latest changes, everything marked † and the bug fixes have only been checked by automated tests. The current build as a whole has not been tried on a TV. The list of checks still to do is in [`PROVA_TV.md`](personal/docs/PROVA_TV.md) (in Italian).

## Contributions

This version is maintained for its owner's own use, with no promise of support. Contributions to Wholphin itself belong in the [official project](https://github.com/damontecres/Wholphin), after reproducing the problem with the official app.

The technical notes (in Italian) are in [`PERSONAL_CHANGES.md`](PERSONAL_CHANGES.md) and [`UPSTREAM_SYNC.md`](UPSTREAM_SYNC.md).

## License

[GNU GPL v2](LICENSE), the same as Wholphin.

## Acknowledgements

- Thanks to [damontecres](https://github.com/damontecres) and the Wholphin contributors: this version is their app with some changes on top
- Thanks to the Jellyfin team for creating and maintaining such a great open-source media server
- Thanks to the official Jellyfin Android TV client developers, some code for creating the device direct play profile is adapted from there
- Thanks to the Jellyfin Kotlin SDK developers for making it easier to interact with the Jellyfin server API
- Thanks to numerous other libraries that make app development even possible

## Additional screenshots

### Series page
![Series page](personal/docs/app-ui/nuovo-stile-correzioni/serie.jpg)

### Movie library
![Movie library](personal/docs/app-ui/stile-altre-pagine/01_libreria.jpg)
