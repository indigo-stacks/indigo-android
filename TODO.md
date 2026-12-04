# TODO

Mirror of the Tasker project `indigo-android`. Goal order (owner): #582, #588,
#583, #585, #584, #586, #581, #589, #587. A task is ready only when every task in
its **Blocked by:** line is done.

## Ready

No ready goal tasks. All goal tasks are done.

## Not ready

- Tasker #579 — paused: Add a Room migration test harness
- Tasker #580 — paused: Add Compose UI tests for screen content

## Done

- [x] Generate a full brand color scheme and make dynamic color opt-in (Tasker #582) (Goal ebe4d55eb74e)
  Problem: minSdk is 31, so the `Build.VERSION_CODES.S` check in `components/IndigoTheme.kt` is always true and dynamic color always replaces the brand palette. LightColors/DarkColors set only primary, onPrimary and secondary; other roles fall back to the Material baseline purple.
  Scope: generate complete light and dark ColorSchemes (all roles, including surface containers) from seed #4F46A5 with Material Theme Builder; keep them in components. Default `dynamicColor` to false and document how a clone turns it on. Remove the redundant SDK check. Keep previews on the static scheme. #583 reuses the background/surface values for the window background, so keep one Color definition per role.
  Acceptance: previews and the app show the indigo scheme on API 31+ in light and dark; contrast is acceptable for text roles; `./gradlew build` passes.
  Blocked by: none
- [x] Design a real launcher icon (Tasker #588) (Goal ebe4d55eb74e)
  Scope: adaptive foreground (density-bucketed WebP or PNG) made from the Indigo hyacinth artwork (owner decision: `indigo-fullstack/public/icon.png`, no other artwork), a background, and a dedicated monochrome silhouette layer, all inside the safe zone; optional Play Store 512 px icon. Reuse it for the splash icon.
  Acceptance: icon looks right with circle, squircle and themed-icon masks on the lane emulator; release build includes it.
- [x] Remove the white launch flash in dark mode and add a splash screen (Tasker #583) (Goal ebe4d55eb74e)
  Scope: parent `android:Theme.DeviceDefault.DayNight` (no Material Components dependency) with a window background color that has a `values-night` variant equal to the #582 background roles; use the same color for `windowSplashScreenBackground`. Add core-splashscreen with `Theme.Indigo.Starting` (postSplashScreenTheme = Theme.Indigo), call `installSplashScreen()` in MainActivity, get the activity-scoped RootViewModel with `by viewModels()`, and keep the splash while its state is `AuthState.Loading`. Move the existing `windowSplashScreenAnimatedIcon` (`@mipmap/ic_launcher`, shared with the launcher per AGENTS.md) into the starting theme; no new artwork. Remove `windowLightStatusBar=false`.
  Acceptance: cold start in dark mode shows no white frame (lane emulator); light mode unchanged; splash shows the hyacinth and ends when the session leaves Loading; `:app:assembleRelease` passes.
- [x] Offer Undo after deleting a note (Tasker #585) (Goal ebe4d55eb74e)
  Problem: deleting from the notes list (overflow menu or accessibility action) removes the note at once with no way back.
  Scope: after delete, show a Snackbar "Note deleted" with an Undo action from the notes list Scaffold, as a Channel-backed `NotesListEvent` collected in `repeatOnLifecycle`. Undo restores the same note (same id, createdAt, updatedAt) with the existing `NotesRepository.upsert(note)`; no new repository method. Strings in `notes_list_` resources. Decision: list delete only; editor delete stays as is.
  Acceptance: delete then Undo brings the note back in the same sort position; snackbar text is accessible; `./gradlew build` passes.
  Blocked by: none
- [x] Show notes list and editor side by side on large screens (Tasker #584) (Goal ebe4d55eb74e)
  Goal: a list-detail layout on tablets, foldables and desktop windows with the Navigation 3 adaptive scene strategy (material3-adaptive-navigation3 `ListDetailSceneStrategy`).
  Scope: mark NotesListRoute as the list pane and the editor route as the detail pane via entry metadata in feature/root (features stay unaware of each other). Add a placeholder detail pane ("Select a note", `root_` string) when no note is open. Opening another note replaces the editor entry. On compact width, behavior and back stack stay as now. Root keeps owning the saved back stack. Add the dependency through the version catalog and the root build file only.
  Decision (after #585): the editor loads its note once, so deleting the open note from the list in two panes would leave it editable and Save would re-create it. Add a list callback (for example `onNoteDeleted(id)`) that root connects; when the id is the open editor's note, root removes that editor entry and the detail pane shows the placeholder. Undo still restores the note in the list.
  Acceptance: on a large-screen emulator the list and editor show together; opening another note replaces the detail pane; deleting the open note from the list closes the detail pane; back and predictive back work; rotation and process death keep the open note; phone layout unchanged; `./gradlew build` passes.
  Blocked by: none
- [x] Add a New note launcher shortcut (Tasker #586) (Goal ebe4d55eb74e)
  Scope: `app/res/xml/shortcuts.xml` with one shortcut (label in app strings, monochrome icon) on MainActivity. MainActivity reads the intent (onCreate and onNewIntent) and hands a start destination to IndigoRoot; root builds [NotesListRoute, new-note route]. No general deep-link router.
  Decision (after #584): keep the default launch mode; static shortcuts start with NEW_TASK | CLEAR_TASK, so the destination arrives in onCreate. Apply it only when `savedInstanceState == null`, so rotation and process death restore the saved stack. Reuse root's rule that replaces a top NoteEditorRoute. Keep the action constant in app. `shortcuts.xml` holds literal `com.example.indigo` names; #589 rewrites them.
  Acceptance: the shortcut opens a new note from a cold and a warm start; back goes to the list; a second launch does not stack duplicate editors; rotation and process death keep the editor without opening another; `./gradlew build` passes.
  Blocked by: none
- [x] Add optional release signing from Gradle properties (Tasker #581) (Goal ebe4d55eb74e)
  Problem: `:app:assembleRelease` makes an unsigned APK, and README only says to configure signing before distribution.
  Scope: create a release signingConfig only when all four of `indigo.signing.storeFile`, `indigo.signing.storePassword`, `indigo.signing.keyAlias`, `indigo.signing.keyPassword` are set (Gradle properties, with env fallbacks `INDIGO_SIGNING_STORE_FILE`, `INDIGO_SIGNING_STORE_PASSWORD`, `INDIGO_SIGNING_KEY_ALIAS`, `INDIGO_SIGNING_KEY_PASSWORD`). Unsigned stays the default. Never commit secrets; test with a throwaway keystore outside the worktree. Document the names and a keytool command in README.
  Acceptance: release builds unsigned without properties and signed with them (`apksigner verify`); `./gradlew build` passes.
  Blocked by: none
- [x] Add a script that renames the template package (Tasker #589) (Goal ebe4d55eb74e)
  Scope: `scripts/rename` (POSIX sh or small script, no extra installs) that validates the new package, updates IndigoConfig, moves source and test directories, rewrites package/import lines, renames `core/schemas/com.example.indigo.core.data.IndigoDatabase`, updates the app label, refuses if already renamed, and prints what changed. Also rewrite literal package names in resource XML (`shortcuts.xml` action, targetPackage, targetClass), the `ACTION_NEW_NOTE` string in `MainActivity.kt`, and ProGuard rules. Document in README Setup step 3 and AGENTS.md Configuration. Test only on a temporary copy.
  Acceptance: on a fresh copy, run the script, then `./gradlew spotlessApply build :app:assembleRelease` pass and `grep -r com.example.indigo` finds nothing outside docs.
  Blocked by: none
- [x] Add screenshots to the README (Tasker #587) (Goal ebe4d55eb74e)
  Scope: capture the notes list, note editor, auth screen and large-screen list-detail view in light and dark from the lane emulator with sample notes; store under `docs/images` (compressed PNG or WebP); add a short gallery near the top of README.md.
  Acceptance: images render on GitHub in both themes (`<picture>` with prefers-color-scheme or side-by-side pairs); total image size stays small.
  Decisions: capture only on the lane device `loop-indigo-android` (large screen via `wm size 2560x1600` + `wm density 320`, then reset). Make sample notes through the app UI or adb input; commit no seed code. Signed out, the account button opens the auth screen; do not start a backend. Use `<picture>` with prefers-color-scheme; WebP about 360 px wide for phone shots and about 900 px for the large-screen shot; keep docs/images under about 1 MB. No notifications or debug overlays in shots. Alt text on each image. Validate with `mise exec -- ./gradlew spotlessApply build` and a GitHub render check of README.
  Blocked by: none (#582, #583, #584 done)
