# Phase 23 — simpler Settings, shuffle, video picker (version 1.9.0)

## Changed
- **Settings** is now a menu: Screen time, Home screen and videos, Quiz and games, Drive and sync, Parent lock,
  App and storage, Parent dashboard. One Save button stores every page; a wrong value opens its page.
- Unsaved changes are no longer lost when you open the quiz editor, PIN, dashboard or updates from Settings.

## Added
- **Shuffle** for offline videos (on by default): a new order every time.
- **Video picker**: a grid of pictures taken from the videos, with "Play all". Can be switched off.
- **Show / hide** each home card: YouTube (hidden by default), Offline videos, Pictures, Quiz, Matching.
- **Sync status card** (Settings > Drive and sync): last sync, result, new / removed / failed, what is stored, free space.
- **Update downloads** run with WorkManager and resume with HTTP Range after a broken connection.

## Fixed
- The home screen's offline video count no longer includes unfinished downloads.

## Test on the phone
1. After updating, the YouTube card is gone. Turn it on in Settings > Home screen and videos.
2. Open Offline videos: pick a picture, swipe, go back, pick again; the order should differ.
3. Switch shuffle off: the order is by file name.
4. Run a sync, then look at the status card.
5. The next update after this one: start the download, turn on airplane mode, turn it off; it should continue.
