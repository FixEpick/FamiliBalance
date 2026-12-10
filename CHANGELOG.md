# Changelog

## [2.4.8] — 2026-12-09

### 🐛 Child Registration & Sync Resilience
- **Reliable child registration** via `register_child_profile` RPC.
- **Retry registration** button on waiting screen.
- **Robust error handling** and coroutine cancellation fix.

## [2.4.7] — 2026-12-08

### 🎨 Light themes & navigation
- **Background "noise" removed** — decorative glows, patterns and silhouettes strongly muted in light themes.
- **Crisp cards** — opaque surface, thin outline and soft shadow; higher-contrast muted text.
- **No-fine streak card** — all 7 day icons on a dedicated full-width row, frames removed.
- **Nav & header contrast** — clearer active/inactive colors in bottom nav and top bar.

### 📊 Level history & clean names
- **Large XP history dialog** — ~92% screen with pinned header (level, rank, XP progress, multiplier), smooth scrolling list and fixed Close button.
- **Clean names** — "(Player)" suffix removed for all profiles; header shows plain name.

### ⚙️ Reset settings & Fix profile
- **Reset section rework** — per-item "Clear" buttons with confirmation dialogs plus factory reset (level 1, 0 XP, default theme) behind parent PIN.
- **Test profile Fix** — local sandbox child with debug console on the child screen, 🧪 chip in admin header and delete button; never synced to cloud.

## [2.4.6] — 2026-12-08

### 🏆 Rewards
- **Unclaimed rewards no longer expire** — quests awaiting reward claim survive day/week rollover for ONCE, DAILY and WEEKLY frequencies.
- **Smart post-claim status** — quests submitted in a past period become available again immediately after claiming.

### 📊 Level & XP history
- **Dedicated XP history dialog** — XP/multiplier entries moved out of the main history feed into a dialog opened from the level badge on the child home screen.

### 🎨 UI & sync
- **Streak icons contrast** — day icons in the "no-fine streak" card are now clearly visible in light themes.
- **Faster reset on resume** — quest resets run on pull-to-refresh/app resume without restart.

## [2.4.5] — 2026-12-08

### 🔥 Sync reliability
- **Atomic profile save** via `save_profile_state` RPC — `state_json` is applied in a single server-side transaction.
- **Safe profile approval** via `approve_child_profile` RPC — approval and status change are atomic.
- **Smart merge on version conflict** — client merges fields instead of overwriting newer remote state.
- **`pushMutex` send queue** — all Supabase pushes are serialized, eliminating race conditions.
- **Server-side guard** — trigger protects system fields (`state_version`, `updated_at`) from direct writes.
- **Supabase Realtime** — profile changes propagate to other devices instantly.

## [1.9.5] — 2026-11-19
