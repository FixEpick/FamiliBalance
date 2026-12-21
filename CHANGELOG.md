# Changelog

## [2.6.3] — 2026-12-21

### 🛡 Session & sync
- **Anonymous sign-in no longer overwrites the stored session.** `ensureSession()` reads storage first: when a session exists, `signInAnonymously()` is skipped and `Initializing` is awaited up to 20 s (the SDK network cycle: `requestTimeout 10 s + retryDelay 10 s`). The old 5-second timeout was too short, so anonymous sign-in issued a new `auth.uid()` over the parent session.
- **Fast path in `ensureSession()`.** With a user in memory and a token valid for more than 2 minutes the call takes no mutex and writes no log — 1 call instead of 7 on cold start.
- **Fewer redundant pulls.** Removed the duplicate full pull from `MainViewModel.init` and the pull from `startRealtimeSync`; `refreshFromCloud` requests are deduplicated and debounced (`PullScheduler`, 150 ms window): a general pull supersedes targeted ones and duplicate `onlyChildId` values collapse.

### 🌐 Network & Realtime
- **OkHttp timeouts:** connect 15 s (was 10 — on slow Wi-Fi Realtime failed with `SocketTimeoutException`), read/write 30 s, WebSocket keep-alive ping 20 s.
- **Faster Realtime reconnect:** `reconnectDelay` 3 s instead of 7 s (verified live: `Connected` ~3.4 s after a drop, airplane mode and background return).
- **Background Realtime is best-effort:** TECNO freezes the process and the WS dies by ~40 s; the SDK reconnects on foreground return, background updates arrive via FCM (comment updated in `AppSessionEffects`).

### 🧰 Logging
- **`uk.uuid.slf4j:slf4j-android:2.0.20-0`** replaces `slf4j-nop`: the “No SLF4J providers were found” warning is gone and slf4j logs go to logcat via `android.util.Log`.

### 🧪 Tests
- New: `SessionBootstrapPolicyTest` (16), `PullSchedulerTest` (5).
- **544 unit tests**, 0 failures (was 523).

## [2.6.2] — 2026-12-21

### 🔄 Sync reliability
- **Fixed “child profile never reaches the cloud”.** After a session reset `signInAnonymously()` issued a new `auth.uid()` while the `family_profiles` row kept the old one, `save_profile_state` answered `auth_mismatch` and the dirty flag was never cleared (`isSynced = false`). Added a **device secret** (32 random bytes, sha256 stored server-side in the client-inaccessible `child_devices` table): `rebind_child_session` re-links `auth_user_id` to the current session. The secret is never logged.
- **`ensureSession()` race.** Parallel calls (app start, push, pull, push-token registration) created **two** anonymous sessions within a millisecond — the last one won. Now serialised with a mutex + double-check, and an almost-expired access token is refreshed proactively.
- **Incremental pull via an `updated_at` cursor.** `SyncStatus` persists `last_pull_at`, so forceSync no longer downloads every `state_json`. A full pull runs on cold start and on account switch (cursor reset).
- **Cloud profile deletions reach the device.** A Realtime `DELETE` drops the local copy instead of letting the next upsert resurrect it.
- **Dirty profiles are pushed after a full pull** (`onCloudRefresh`) instead of waiting for the next swipe or restart.
- **Version no longer drifts on merge.** A PIN login with a dirty local profile merges through `ProfileMerge` and yields `cloud.stateVersion + 1`, and the push receives the ready version (`updateChildProfileWithReadyVersion`) — no more false version conflicts.
- **Single activation path** (`applyActivatedChildProfile`): local state + clean flag + disk save, shared by admin request approval and the child login.
- `NetworkMonitor`: thread-safe listeners plus a new `removeListener`.

### 🧹 Code structure
- **`ProfileSync.kt` unloaded** (was 600+ lines): push moved to `ProfilePush.kt`, rebinding to `ProfileRebind.kt`, remote state application to `RemoteStateApplier.kt`.
- **Supabase migrations in the repo:** `schema_baseline`, `schema_sync_live`, `save_profile_state_reason`, `child_device_secret`, `register_child_profile_hardening`; `schema.sql` documents the actual apply order.

### 🧪 Tests
- New: `ProfileRebindTest`, `ProfileRebindSecretTest`, `MergeCloudWithLocalTest`; extended: `ProfileSyncTest`, `SyncConflictTest`, `SyncStatusTest`.
- **523 unit tests**, 0 failures (was 497).

## [2.6.1] — 2026-12-15

### ⚡ Compose performance
- **Scrolling the home screen no longer recomposes the whole screen.** The balance badge position is stored in a plain field (`OffsetRef`) instead of Compose state: `onGloballyPositioned` used to write it on every scroll frame and invalidate `MainChildScreen`.
- **Coin flight runs in the Draw phase.** Animation progress is read inside `Canvas`, so the 700 ms flight triggers no recompositions.
- **Streak flash no longer recomposes 7 cells:** `glowAlpha` is passed as a lambda and read in `Canvas`.
- **Button and camera preview alpha** (`GameButton`, `CameraCaptureScreen`) moved to `graphicsLayer` — the animation does not recompose content.
- **Screen-time progress animation** is read in the indicator's Draw phase (lambda provider) instead of the card composition.
- **Pill offsets** (auth tabs, onboarding dots) moved to the Layout phase via `offset { }`.
- **Quest/achievement button coordinates** are plain fields instead of `mutableStateOf`.

### 🗂 Lists
- **History:** the main list got a `key` (date|time|type|index) and `contentType` — items are reused while scrolling and not recreated on filtering; chips also use `key` + `contentType`.
- `contentType` added to the style shop lists (themes, avatars, frames), admin lists (custom quests, pending requests) and the XP history dialog.

- **497 unit tests**.

## [2.6.0] — 2026-12-15

### 📦 APK size
- **Icons converted to WebP:** 44 files in `drawable-xxxhdpi` — 947 KB → 329 KB (−65 %). No icon got larger; alpha and quality preserved.
- **Release APK slimmed down:** 14.14 MB → **13.57 MB**.

### 🧹 Code cleanup
- **Removed the dead vector renderer for section icons** (−624 lines): `drawClayIcon` and 15 orphaned `draw*Icon` functions. `ClayIcon` is now a thin wrapper over `FixIcon`; the vector engine remains only for game icons (`GameIcon`) and the clay icon plate.
- **`EconomyBottomSheet.kt`:** three nearly identical row functions (themes / frames / avatars) merged into one — back within the 400-line limit (399 lines).
- Removed the local `supabase.exe` (137 MB) from the repo root.

### 🛠 Versioning
- **New rule: three single-digit parts (X.Y.Z).** After `1.3.9` comes `1.4.0`, never `1.3.10`; after `2.9.9` comes `3.0.0`. Documented in `AGENTS.md`.
- **497 unit tests**.

## [2.5.17] — 2026-12-15

### 🎨 New icons
- **44 raster icons** in the glass style: 24 from the `fix_all_icons_complete` set (navigation, home cards, tasks, rates and rewards) and 20 from `fix_missing_icons` (coin, star, trophy, camera, eye, pencil, trash, check, cross, lock, bank card).
- **New `FixIcon` component** — a single entry point: colour icons keep their gradients (no tinting), while 9 mono versions (check, cross, lock, star, coin, trophy, pencil, trash, camera) are tinted via `ColorFilter.tint` so they match the text next to them.
- **`ClayIcon` now delegates to raster** — icons updated at once across the child area, the parent dashboard, onboarding and the auth screens; the vector renderer remains a fallback for confetti.
- **Rates and rewards:** all 20 rows got icons (tasks, XP, streak, perfect day, chest, level, multiplier, 30/60/90 minutes, coupons, penalties, honest admission, parent fine) plus the “Themes”, “Avatars” and “Balance card frames” section headers.
- **Style shop:** icons on the “Themes / Avatars / Frames” tabs.
- **Balance card:** icons on the level chip and multiplier chip; chest icon in the bonus dialog.
- **New `EconomyRow.kt`** — the economy row was extracted from the sheet (file length limit).
- **497 unit tests** (+6): icon type → drawable mapping, 9 mono versions, `fixIconFor` coverage.

## [2.5.16] — 2026-12-15

### 🐞 Balance and sync
- **Balance can no longer go negative.** When the history sum drifts from the balance (a version-conflict merge, for instance), saving the profile clamps the balance to 0, adjusts the ledger base to keep the invariant and logs a warning.
- **Fixed profile merge on version conflict.** History was merged by the “date + time” key, collapsing every entry created by a single action into one — diary grade entries disappeared and the balance could go negative. History is now merged as a multiset and `balance` / `balanceBase` stay consistent.
- **“Reset everything”** now also clears the diary grade counters.

### 📘 Diary in history
- **One “Diary” row with the total amount** and an expandable breakdown (▼/▲, same accordion as the admin settings): “Grade 5 ×2 +100 ₽”, “Grade 4 ×1 +30 ₽”, fines for 3 and 2, “Level & streak bonus ×1.10 +8 ₽”.
- **Fines are explained as they were charged:** full fine, “50% honest-admission discount” or “🛡 Honesty Shield — 0 ₽”.
- **The “New level!” entry** stays as a separate row.
- **Eye button with the diary report right on the home screen**, before the “Claim” button.
- The diary report shows the actual fines after shields and discounts.
- The diary verification card takes the grade-5 rate from the economy settings instead of a hardcoded 50 ₽.

### 🛍 Style shop
- **Tapping a card only selects it.** Apply and purchase moved to the bottom bar: “Apply” for an unlocked item, or “Buy” (+ eye) for a locked one.
- **The eye button starts the 30-second preview** of a theme or frame: the sheet closes and the preview runs on the home screen.
- **Fixed avatar purchases:** a paid avatar is no longer applied for free — a confirmation dialog comes first.
- **“Done” → “Apply”**; themes also got a purchase confirmation dialog now.
- Removed the emoji from the “Avatars” tab so all three tabs look the same.
- **491 unit tests** (+19): profile merge and balance ledger, diary summary entry, fine calculation (shield/discount), style shop selection.

## [2.5.15] — 2026-12-15

### 🖼 Balance card frames
- **Eight new frames:** Neon tech, Fire, Royal crown, Space galaxy, Forest wood, Ice crystal, Purple wings, Green vines — plus “No frame”.
- **Frames now wrap the balance card:** the artwork stretches to the full width while the card itself sits inside its transparent window using measured geometry; the mascot peeks out over the frame.
- **Compact balance card:** “BALANCE” and the level chip share one row, the amount is 27 sp, multiplier + XP bar + counter fit one row, the cash-out button is 34 dp — the same height with and without a frame.
- **Unlock rules:** Neon tech and Fire cost 150 ₽; Forest wood, Ice crystal and Space galaxy unlock at levels 5, 10 and 15; Green vines, Royal crown and Purple wings require the last “Diary”, “Wardrobe” and “Room” achievements.
- **Live preview like themes:** tapping a locked frame tries it on the balance card straight away, a bar with the buy button and ✕ appears above the navigation, 30-second timer.
- **Style shop:** the preview and the 3×3 grid show each frame on a mini balance card, the “No frame” tile matches the others in size, and “Done” is pinned to the bottom of the sheet instead of sliding under the system navigation bar.
- **Fixed frame purchases:** the shop was not receiving the selected frame or the child’s level, so buying and selecting did nothing.
- **Backwards compatibility:** legacy frame IDs (NEON, GUARDIAN, ROYAL_GOLD, STAR_LEGEND) resolve to the new frames and profiles migrate automatically.
- Vector ring frames around the avatar are gone.
- **472 unit tests** (+14): frame rules and aliases, profile migration, window geometry.

## [2.5.14] — 2026-12-15

### 🖼 New character avatars
- **Nine new illustrations:** Kitty, Panda, Alien, Unicorn, Robot, Ninja, Pirate, Astronaut and Dragon replace the code-drawn figures.
- **Business logic untouched:** the same character IDs, prices, achievement unlocks, selection and cloud sync — existing profiles render exactly as before.
- **Careful fitting:** every character has its own scale and visual centring, so all nine look equally large in the 3×3 grid; proportions are never stretched and no ears, tails or accessories are cut.
- **Locked avatars** are still desaturated, and the selected one gets its check badge plus a slight tilt instead of the vector facial expression.
- **Frames** are drawn as a soft aura behind the character.
- **The old vector artwork is kept intact** — a single constant (`AvatarArtwork.mode`) switches between the two renderings.
- **458 unit tests** (+8): character → artwork mapping, fit coefficients, artwork mode switch.

## [2.5.13] — 2026-12-15

### 🎯 Dream goal is now a separate jar
- **Free balance and savings are split:** the “Dream goal” card no longer derives progress from the wallet — screen-time purchases and parent top-ups leave it intact.
- **Manual deposit and return:** a jar sheet with quick amounts 10/25/50 and “All”, plus “Set aside” / “Return” buttons.
- **Correct goal closing:** the saved sum is not deducted from the balance again (money already left the wallet on deposit); any surplus returns to the wallet.
- **Ledger history:** “Saved for the dream”, “Returned from the dream”, “Dream claimed” — localized in RU/EN.
- **Existing profiles:** savings are migrated into the jar once, automatically.

### 🔥 No-penalty streak
- **Single source of truth:** counter, cell fill, glow and status badge all derive from one state snapshot.
- **Status badge:** “Streak is alive” / “The streak breaks if you do not check in today” / “Streak broken”.
- **Fixed check-in at 7/7 with no mark today:** the scale starts a new week so there is a tap target again.

### 🎮 Level and multiplier
- **The ×N multiplier is a separate badge on its own row** (always shown, ×1 included): it never wraps or squeezes with long rank names or two-digit levels.

### 📋 Quests and screen time
- **“Done N of M” counts only parent-confirmed quests;** submitted ones are shown with a separate yellow “under review” note.
- **Reward and frequency badge** in a quest card wrap to a new row instead of being ellipsized.
- **Screen time tariffs:** an unavailable package explains why — “Not enough money” or “Does not fit the daily limit”; the limit is enforced in the ViewModel too.

### 🏆 Achievements
- **A completed achievement (1/1) no longer sticks in “In progress”** — it moves to the Hall (claimable / claimed).

### 🕘 History
- **Filter chips** are no longer clipped at the screen edges; the scroll fade appears only when there is something to scroll.
- **Empty filter:** a centered placeholder with an icon and a higher-contrast message.
- **App version** is now a tidy service line with a divider at the bottom of the tab.
- **Level & XP history:** duplicates and duplicate row keys removed.

### 🎨 Style shop, theme and language
- **Live preview shows the child’s real balance;** the demo value is labelled explicitly.
- **Preview banner** got spacing above the bottom navigation.
- **Light themes:** top-bar buttons take their colour from the theme (no black fills), the header and bottom bar use theme tokens.
- **Theme switching** recolours the whole screen graph at once (the whole palette animates, secondary accent included).
- **Language:** the locale tag is normalized and always persisted, so it no longer rolls back after a restart.
- **Returning from the parent cabinet** re-reads the family state, so screens do not keep stale values.

### 🔐 Sign-in and registration
- **Field errors** appear after focus loss instead of on the first typed character.
- **Shared field state holder** — consistent behaviour across sign-in, registration and password reset forms.

### 🛠 Misc
- **Debug builds** got an amber badge on the launcher icon and their own app name.
- **Bottom sheets:** top content padding added, rules no longer stick to the top edge; the lock icon appears only on real blocking (e.g. an active cash-out request).
- **450 unit tests**, including 14 new ones for the jar and the balance ledger invariant.

## [2.5.12] — 2026-12-14

### 🧱 Clay-style icons
- **One material with the mascots:** volume, top-left highlight, bevel and outline instead of flat Material glyphs.
- **27 section icons:** home, tasks, achievements, history, goal, screen time, streak, wallet, closet, room, diary, gift, settings, theme shop, honest cat, coin, star, trophy, camera, eye, lock, check, cross, celebration, info, pencil, trash.
- **24 game icons** (`GameIconType`): rocket, family, gamepad, person, phone, globe, arrows, refresh, warning, list. Where the meaning matches a section, the same drawing is reused.
- **Utility icons** (arrows, eye, refresh, language, list) use a bold silhouette without gloss: at 16 dp in input fields the highlight hurt legibility.
- **Badges and plates** inside cards are now volumetric: settings, goal, honest cat, gifts, screen time, palette.

### 🔥 No-penalty streak
- **Redrawn end to end:** clay medallions with a flame instead of flat gradients, hard borders and `shadow` glow.
- **“Today”** is a hollow raised tile with an accent edge and a soft halo, so it clearly invites a tap.
- **Future days** are quiet tiles without gloss or bevel: the row keeps its rhythm without competing with active days.
- **7/7 badge** uses a clay party popper in the streak's warm tone; spring animation, haptics and check-in logic are untouched.

### 🚫 Emoji removed from the UI
- **~40 strings** in RU/EN: section headers, buttons, dialog titles, statuses, economy legends.
- **Camera, offline status, crosses, checks, coins, shields, onboarding particles** now use clay icons.
- **`systemTitle()` understands titles without emoji**, so records already stored in the database keep being localized.

### 🧹 Code cleanup
- Removed the `emoji` parameters from `TaskCard`, `EmptyState`, `IconBadge` and the `TodayTaskItem` field.
- Deleted the now unused `EmojiIcon` and `ThemedIconBadge` components.

### 🌗 Readability and tests
- Icon palette is derived from the theme with a guaranteed contrast; the bottom navigation still distinguishes selected and unselected tabs.
- **424 unit tests**, including contrast checks for streak cells and the icon palette across all 8 themes.

## [2.5.11] — 2026-12-19

### 🎬 Onboarding
- **Role selection** is now two character cards with icon, subtitle and chevron; tapping presses the card in perspective and the hero icon tilts with the device.
- **Role → slides transition** is a directed slide instead of an instant screen swap.
- **Slide scene** gained depth: rings, orb and particles move at different speeds, the orb tilts with the phone.
- **Step indicator** — an accent pill physically travels to the active step.
- **Finale** — confetti before moving to sign-in.
- **Slides audited against the app:** the 4th child slide now covers the Style shop (it used to promise prizes that do not exist); copy of the 2nd child and 3rd parent slides refined.

### 🔐 Sign-in and registration
- **Login / Register switch** — a travelling pill plus a directional slide between forms.
- **Focused field** glows and lifts above the panel.
- **Server error** makes the panel spring-shake briefly.
- **Successful sign-in** shows a check mark with expanding rings and a fanfare instead of an instant jump.
- **Pending approval screen** — pulsing hourglass and running dots, so polling is visible.
- **Auth background is alive:** the grid drifts, light spots breathe and turn red on error, green on success.

### 🏠 Child screen
- **Lists** — task, achievement and history cards now appear, disappear and reorder smoothly.
- **Balance hero card:** slow gradient sheen, the level block presses on tap, the XP bar fills with a spring, and on level-up the badge flashes and pops.
- **Bottom navigation** — the selected icon springs.
- **Achievements**: when one becomes claimable the card pulses and emits particles.
- **Style shop** — product tiles press in perspective.

### 🎨 Themes
- **Secondary accent** for every theme: background glows and confetti are no longer monochrome.
- **Pattern density** is now a theme parameter (0.07–0.11 instead of near-invisible 0.04–0.06).
- **Corner character:** Pixel Craft gets almost square corners, Bubble Gum the roundest ones; bottom sheets follow the theme.
- **Second surface level** — sheets no longer blend into the screen background.
- **Light themes stopped being twins:** each has its own card tint.
- **Invisible borders fixed:** Galaxy Sunset, Pixel Craft, Bubble Gum, Sunny Citrus.
- **Wave** in the new accent colour when the theme changes.
- **Palette protection:** WCAG contrast tests across all themes plus a colour snapshot test.

### 🖼 Icons
- **A completely new set** — outline vector glyphs instead of drawn “cloud” artwork: equally readable on light and dark themes and at any size.
- **In the navigation bar** — compact mode with the colour taken from the bar itself, so selected and unselected tabs always contrast.
- **No emoji left in the UI:** tasks, streak, achievements, history, coupons, shop, empty states.

### ⚙️ Infrastructure
- **“Remove animations” system setting** is honoured by every new effect.
- **Skeletons** while data loads instead of a “No data” text.
- **Unified empty state** component.
- **Glow works on Android 7–8**: the system ignored coloured shadows there, so halos vanished.
- **Typography:** seven styles instead of one.

### ✅ Tests
- **409 unit tests** (+13): WCAG contrast for all themes, palette snapshot, reduced-motion handling.

## [2.5.10] — 2026-12-13

### 🦸 Mascots
- **Depth:** all nine characters got contact shadows (ambient occlusion) at the joints — ears, paws, horns, antennas and visor edges no longer look pasted onto a sphere.
- **Separation from the dark card:** a soft theme-coloured rim on the right edge (18% alpha) keeps the silhouette readable without a neon halo.
- **Single light model:** light direction, highlights and shadows moved into shared design tokens, so every character is lit the same way.

### 🛍 Style shop
- **Four avatar card states** are now distinguishable without colour: selected (green check + “Selected”), unlocked (“Unlocked”), locked by price (price + savings progress bar), locked by achievement (its title + trophy).
- **Only the selected card glows** — the 3×3 grid is no longer a garland.
- **Locked avatars** are dimmed and desaturated while staying recognisable, so the goal remains visible.
- Tapping a locked card gives a short shake plus a hint toast.
- **Every shop icon is a vector** (lock, trophy, star, check, coin) — identical on all devices, no emoji.

### 🖼 Live preview
- A **pattern “loupe” strip** under the palette shows the background texture (stars, cyber grid, dragon scales), not just the accent colour.
- **Smoother theme switching:** background and cards transition in 320 ms, the accent in 220 ms, the pattern cross-fades separately.
- The “Preview” chip is now a soft fill and no longer covers the preview on light themes.

### ✨ Polish
- Sheet scrim is a tinted theme colour instead of pure black.
- Style shop: “Done” pinned to the bottom, equal-height tabs, 3×3 avatar grid.
- The “Style & themes” card icon now matches the other cards.

### ✅ Tests
- **389 unit tests** (+76): card state model, design tokens, locked-avatar desaturation.

## [2.5.9] — 2026-12-13

### 🏠 Home screen
- **Header:** only the nickname remains (19sp, single line, 16 dp from the right edge); the avatar is gone. The “?” and “Settings” icons are larger (26 dp icon, 44 dp touch target) and use vector glyphs that stay readable in any theme.
- **Balance card:** the mascot fills the right half and is vertically centred; the level/XP block is limited to the left half (50%); tapping the mascot no longer opens the style shop.
- **Streak “fire cards”:** seven cells instead of tiny glyphs — completed days get a warm gradient and a flame, today's cell shows a “Tap” hint, future days are translucent. Check-in has haptics, a spring scale animation and an animated counter. At 7/7 the block flashes and shows “A whole week without penalties!”.
- **Removed the duplicate** “All tasks” button at the bottom of the list.

### 🎨 Icons
- Material Rounded vector icons replace character illustrations: bottom navigation (Home/Tasks/Achievements/History), header gear, “Dream goal” (target), “Screen time” (hourglass), “Honest admission” (shield check).
- The mascot now lives only in the balance card and on profile/avatar screens.

### ✅ Tests
- **313 unit tests** — all green.

## [2.5.8] — 2026-12-13

### 🎬 Animations & transitions
- **Tab switching** now uses a directional slide + fade (220 ms) instead of overlapping cross-fade.
- **Quest card** slides in from the right and slides out on the way back.
- **Style shop:** tabs cross-fade and the sheet height animates; the block no longer jumps.
- **Confetti** fades in and dissolves, particles scatter from the centre.
- **Task progress bar** is animated.
- **Predictive back disabled** — the floating screenshot card no longer appears over the app.

### 🪟 Bottom sheets
- All 7 sheets now share one wrapper: same theme background, drag handle, scrim and paddings.
- The keyboard no longer covers buttons and fields — IME padding is built into dialogs and sheets.

### 🏠 Home & tasks
- **Compact balance card:** amount moved up, avatar pinned to the right edge, nickname and level moved into the top bar.
- **Rejected task:** tapping “Rejected” shows the parent’s comment with a “Retake” action instead of jumping straight to re-shooting.
- Tasks tab gained a compact progress header with an “under review” counter.

### 🎨 Appearance
- Every row in “Rates & rewards” has a matching icon; “Gifts for parent” renamed to “Coupons”; achievements collapsed into a single “from … to …” range.
- Avatars tab: “Done” button moved to the top, matching Themes and Frames.
- Status bar fixed: on light themes the clock and network icons are readable again.
- Disabled buttons got better contrast.

### 🐞 Fixed
- Wrong “Invalid email, nickname or PIN” message on an empty child sign-in form.
- Light flash on cold start and the abrupt splash → role-select transition.
- Black frame when opening the camera.
- Truncated push-notification title for photo reports.

### ✅ Tests
- **313 unit tests** (+7): task progress and child sign-in form validation.

## [2.5.7] — 2026-12-13

### 🔐 Account security
- **Child PIN is now verified server-side.** Previously anyone who knew the parent email and the child name could read the profile without a PIN. Wrong PINs are rate-limited (5 attempts → 15-minute lock).
- **The PIN hash is no longer stored in the profile.** It lives in a separate table (`child_pins`, RLS without policies) that the client cannot read, and it no longer travels with the synced state.
- **Child linking is limited to your own email.** An arbitrary `child_id` could previously be re-linked to another parent.
- **Password-reset deep links are ignored while a session is active** — protection against session fixation.

### 🖼 Children’s photos are private
- **The storage bucket was public.** Anyone with a link could open a photo, and anyone with the anon key could delete them all. Access is now restricted to the family, links are signed and expire.
- **Proper cleanup:** deleting a profile or an account removes the whole child folder, not just the URLs present in the state.
- **Removed 64 orphaned photos** left behind by deleted profiles (they were publicly reachable).

### 👤 Accounts and data
- **Account switch clears local data:** benchmark/demo profiles no longer appear for real parents or get pushed to the cloud.
- **Verified end-to-end** with a real parent account: profile load, verification card, photo upload and rendering.

### ⌨️ Input and UI
- **The keyboard no longer covers fields and buttons** on sign-in, sign-up and quest delivery screens.
- **Tapping empty space dismisses the keyboard** app-wide.
- **Fixed the child sign-in hint:** parents cannot view a PIN, they set a new one.

### ⚡️ Performance
- **Cold-start splash:** 2.4 s → 0.9 s.
- **Removed per-frame work** (status-bar appearance re-application).
- **Dependency updates:** Compose BOM, Ktor, Coil, Firebase, MockK; removed an unused library.

### 🐞 Fixed
- **Saving an existing profile failed with a SQL error** (`uuid = text`), blocking profile sync.
- **The “Test profile” button and test hooks** no longer ship in release builds.
- **`schema.sql` is now documentation only** — re-running it no longer weakens RLS or reverts RPC hardening.

### ✅ Tests
- **286 unit tests** (+15): photo path parsing, signed-URL cache, folder cleanup.
- **End-to-end checks:** correct/wrong PIN, client access to the PIN table denied, Storage privacy (signed 200 / public 400).

## [2.5.6] — 2026-12-13

### 🔄 Sync — critical fixes
- **Child changes are no longer lost:** daily check-in, quests, rewards and fines used to apply locally only and never reached the cloud. They now persist on the server and appear on every device.
- **Child sign-in from any device:** after a sign-out/reinstall/device change the profile is re-bound to the current session by PIN. Previously the server silently rejected every write, and the app still reported “all synced”.
- **Version self-healing:** when the local revision counter drifts from the server (long offline, failed pushes) the client re-anchors to the server version and re-sends — no data loss, no endless conflict loop.
- **Pull-to-refresh** reliably pulls fresh cloud data.

### 🗑️ Account deletion
- **Fixed:** deleting a child account left the profile row orphaned in the cloud. The profile, PIN attempt counters and the auth user are now all removed.

### 🛡️ Guard against “empty” builds
- **Release build now fails** when `SUPABASE_URL` / `SUPABASE_ANON_KEY` are missing. This is exactly why v2.5.5 shipped without server access at all.

### ✅ Tests
- **271 unit tests** (new: child sign-in response contract, PIN hash interop, push version invariant, merge version anchoring).
- **End-to-end sync smoke test** (`supabase/tools/sync-smoke.ps1`): register → approve → push → re-login → push → delete. 13 checks.

## [2.5.5] — 2026-12-15

### 🚀 Splash screen hang fixed
- **No more endless splash:** when Supabase could not restore the session on a cold start (offline, slow DNS, expired refresh token) the app stayed on the splash screen forever. `RefreshFailure` is now treated as “no session” and the sign-in screen opens.
- **Hard watchdog:** regardless of network or local storage state, the splash screen lives at most 8 seconds (`SPLASH_MAX_MS`) and the app always continues.
- **Tests:** 253 unit tests passing.

## [2.5.4] — 2026-12-14

### 🔄 Auto-Update: endless install fixed
- **No more stuck update dialog:** the installer step is now an explicit `Installing` state tracked by the ViewModel; a failed or dismissed installer can be retried without restarting the app.
- **Return from installer resets the flow:** after the app comes back from background, the dialog falls back to the active "Update" button.
- **Stalled download recovery:** a dead download coroutine no longer leaves a spinning progress bar.
- **Instant retry:** an already downloaded APK is reused from cache after SHA-256 verification.
- **More reliable installer launch:** `ClipData` is attached so the read grant reaches the installer on MIUI/OneUI, with an `ACTION_INSTALL_PACKAGE` fallback and a clear error message when no installer is available.
- **Tests:** 253 unit tests passing (10 new update-state tests).

## [2.5.3] — 2026-12-13

### 🔄 Auto-Sync & Push Updates
- **Parent screen auto-refresh:** incoming push notifications trigger a background cloud pull (`pullFromCloud`), instantly updating the parent's requests and reports list without manual refresh.
- **Task status persistence:** guaranteed `stateVersion` increment and local `dirty` state persistence prevent completed tasks from rolling back after app restart.
- **Bottom Sheets & UI Polish:** added `skipPartiallyExpanded = true`, vertical scrolling, and navigation bar insets across all modal sheets; theme preview pinned above grid; demo balance sample label.
- **Security (`FLAG_SECURE`):** disabled in `DEBUG` builds to allow screenshots and debugging.
- **Tests:** 243 unit tests passing successfully.

## [2.5.2] — 2026-12-12

### 🏠 Child Home Redesign
- **Premium dashboard:** larger balance hero, compact streak strip, today's tasks preview and clear section hierarchy.
- **Today's tasks on home:** progress, up to three priority tasks and direct reward claim.
- **Less noise:** empty cashout state and duplicate avatar/bank badge removed; cashout banners only appear for active requests.
- **Goals, screen time and gifts** are secondary sections; coupons open in a bottom sheet.
- **More air:** 20 dp screen padding, 16 dp between cards, 24 dp between sections.

### 🔐 Auth Forms
- **Submit buttons require valid input:** email format validation, 4-digit PIN and minimum password length on registration.
- **Lock disappears on valid forms**, disabled buttons stay dimmed.
- **Correct keyboards:** PIN `NumberPassword` + Done, email `Email`, numeric fields `Number`, nicknames `Text`.

### 🧹 Internal
- Home screen logic split into reusable components; RU/EN strings added; 171 unit tests pass.

## [2.5.1] — 2026-12-12

### 🔐 Form Validation
- Auth submit buttons are now enabled only for valid input: parent email + child name + 4-digit PIN; parent email + password.
- Password reset requires a confirmed recovery session, a 6+ character password and matching confirmation.
- PIN fields use `NumberPassword` with `ImeAction.Done`; nickname uses an explicit text keyboard.

### 🔒 UI
- Animated lock icon and dimmed content for a disabled `GameButton` (`showLock`).

### 🎨 Onboarding
- Larger slide icon (160 dp) and title (30 sp).

### 🧹 Chore
- Removed unused code; documented the release process in AGENTS.md.

## [2.5.0] — 2026-12-12

### 🔄 Sync
- Fixed Pull-to-Refresh data update: child client now correctly pulls latest state from server when parent adds/removes quests.

### 📝 Custom Quests
- Fixed quest description display on photo report screen (now above camera, standard hint in comment field).

### 🎨 Design & Light Theme
- New gamified "No-Fine Streak" block with reward multiplier and 7-day scale.
- Light theme reworked: all cards, top and bottom bars are now solid white for maximum readability, transparency effects removed.

## [2.4.9] — 2026-12-10

### 🚀 Sync, Honest Shields & Admin Rework
- **Versioned state synchronization** via `state_version` and atomic RPCs avoiding clock drift and race conditions.
- **🛡 Honesty Shields** — every 3 approved confessions convert into 1 Shield protecting against the next fine and preserving streaks.
- **Coupons & keyboard** — family coupons grid (2×3), comment auto-scroll above keyboard and numeric keypad for cashout.
- **Admin & resets** — child login button restricted to verification tab, drop-down quick fines and quest selectors in achievement editor, reset section expanded to 10 granular items.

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

## [1.9.0] — 2026-11-18

### ✨ Новое
- **Онбординг для новых пользователей**: 8 страниц HorizontalPager с описанием возможностей (квесты, монеты, достижения, дневник, награды, экранное время) и выбором роли — родитель или ребёнок. Показывается один раз, флаг `onboarding_done` хранится в `app_prefs`; существующие пользователи с активной сессией проходят его автоматически.

### 🌍 Локализация
- **EN-локаль доведена до конца**: заголовки истории (`HistoryData.type` + `localizedHistoryTitle()`), строки ошибок ViewModel переведены на `UiText` (Admin/Auth), fallback для legacy-записей истории.

### 🐛 Исправления
- **OCR дневника**: результат сканирования применяется только к тому ребёнку, для которого выполнялось сканирование (`LaunchedEffect(scanState, childId)` + проверка `success.childId`).
- Удалён неиспользуемый код `createAchievement()` из `AchievementsAdminScreen`.
- Удалён запрос `POST_NOTIFICATIONS` и rationale-диалог — push-уведомления в приложении не реализованы, разрешение не требовалось.

## [1.8.2] — 2026-11-18

### 🧪 Test
- Test release for in-app auto-update verification.

## [1.8.1] — 2026-11-18

### 🐛 Hotfix
- **Критические падения на экранах админа**: пустой список детей больше не вызывает `NoSuchElementException` — все обращения к `children` используют `firstOrNull()` с UI-плейсхолдером.
- **Падение при запуске обновления**: `startActivity` в `UpdateDialog` вызывается с `FLAG_ACTIVITY_NEW_TASK` — работает из любого контекста (application context), установщик APK и настройки разрешений открываются без `AndroidRuntimeException`.

## [1.8.0] — 2026-11-18

### ✨ Новое
- **Встроенная камера (CameraX)** для отправки фотоотчётов — приложение больше не уходит в системную камеру, поэтому ОС не убивает процесс и не происходит рестарта на главном экране. Переключение фронтальной/основной камеры, даунскейл фото до 1080px.

### 🌍 Локализация
- **Полная поддержка английского языка (EN)**: история операций с типизированными заголовками, фильтры истории, экраны ачивок, настройки, Toast-сообщения ViewModel через `UiText`, plurals для корректных форм («1 minute / 2 minutes», «ждёт / ждут»).
- Локализованный fallback имени ребёнка (`default_child_name`) — data-слой больше не содержит захардкоженных строк.

### 🐛 Исправления
- **Критический баг «битых фото»**: при сбое загрузки в Supabase Storage push теперь прерывается до upsert — в облако никогда не попадают локальные `content://`/`file://` URI. Профиль остаётся dirty и досылается при восстановлении сети.
- **Дублирование записей в истории и балансе**: approve бонус-/кастом-квестов больше не пишет `+reward` в историю до фактического начисления — история и баланс обновляются синхронно при «Забрать награду».
- **Очистка памяти**: локальные файлы фото удаляются после успешной загрузки в Storage и при approve/reject/удалении квеста — `filesDir` не забивается.
- Локализованы ошибки сканирования дневника и прочие системные сообщения.

### ♻️ Рефакторинг
- ViewModel разделён на изолированные action-модули (`viewmodel/actions/*`).
- Легаси-экраны админки перенесены в `feature/admin`, компоненты камеры — в `feature/child/components`.
- Удалён мёртвый код: неиспользуемые ресурсы (15 шт.), поле `name` из `AppThemePalette`, захардкоженная русская строка в `ChildProfile.fromDto`.

---
