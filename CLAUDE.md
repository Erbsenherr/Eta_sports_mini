# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

**Eta Sports mini** is a small Android training app for push-ups, pull-ups, plank,
squats (a ladder up to the pistol squat) and ankle mobility.
It reminds the user when to train, prescribes each day's sets from a progression plan,
asks for a benchmark set every two weeks, judges progress from those benchmarks, and
plots everything over time. The UI is in German.

It copies the look and the stack of **Eta**, the user's productivity app at
`D:\Privatumgebung\Programmieren\Erik_2` (`Erik_2.lnk` in this folder points there).
Eta's `CLAUDE.md` and `.claude/rules/*.md` explain that stack in depth. Look there
before reinventing something Eta already solved.

`instructions.txt` holds the user's latest request; the original brief is summarized
under *The training plan* below.

## Build

`JAVA_HOME` is not set globally on this machine:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "C:\Users\paul_\AppData\Local\Android\Sdk"
```

`local.properties` (`sdk.dir`) is untracked. Without it the build fails at
configuration time with "SDK location not found".

- Build: `.\gradlew.bat assembleDebug`
- Unit tests: `.\gradlew.bat testDebugUnitTest`
- Single test class: `.\gradlew.bat testDebugUnitTest --tests "*.TrainingPlanTest"`
- Lint: `.\gradlew.bat lint`. It has no errors, only dependency-version warnings.
  Findings are in `app/build/reports/lint-results-debug.sarif`.

Gradle does not print the pass count. Results are in
`app/build/test-results/testDebugUnitTest/*.xml`. Run `assembleRelease` before
trusting a change: it compiles from scratch, while incremental builds can hide errors.

**Nothing here has been seen running.** It is verified only by the compiler, the unit
tests, `assembleRelease` and `lint`. **Do not install on, drive or otherwise touch the
emulator or phone unless asked.** The user tests on them themselves.

## Session end: APK, patch notes, push, release

As in Eta, every session that changed code ends with these steps, without being asked:

1. Make sure the tests, `assembleRelease` and `lint` are green.
2. Build and sign the APK: `$stamp = .\tools\build-apk.ps1`. It builds the release with
   `-PetaStamp=<stamp>` and signs it with the **debug keystore** into
   `dist\eta-sports-release-<stamp>.apk`. Always build through the script: without the
   stamp, the version and the file name disagree. The key must stay the same, because
   Android only installs an update over an app signed with the same key.
3. If the user can see a change, write `patchnotes/<stamp>.md`. Write it in German, for
   the people using the app, with the sections *Neu*, *Geändert*, *Behoben* and
   *Gut zu wissen* as they apply. It becomes the release text, which the app's update
   page shows. Don't read old patch notes for context.
4. Commit on `main` and push to `origin`
   (`github.com/Erbsenherr/Eta_sports_mini`, public). `dist/` is ignored.
5. Publish the release: `.\tools\publish-release.ps1 $stamp`. The tag is the stamp and
   the APK is attached. This needs `gh`, signed in as `Erbsenherr`.

## The update mechanism (copied from Eta's step 50)

- The **build stamp** `yyyy-MM-dd-HHmm` is the `versionName`. The `versionCode` is
  derived from it in `app/build.gradle.kts` (`versionCodeOf`).
- `data/update/UpdateService` reads `releases/latest` of the public repository with no
  sign-in. `domain/update/AppUpdate.isNewer` compares stamps as strings.
- **The app looks, the browser fetches.** "Herunterladen" opens the APK's download URL
  with `ACTION_VIEW`. **Never add `REQUEST_INSTALL_PACKAGES` or an in-app download**:
  Play Protect flagged Eta as a dropper when it had both.
- Nothing is fetched until the button on the settings page is pressed.

## The training plan

The rules live in `domain/plan/TrainingPlan.kt` (`prescribe`). The push-up plan is from
the brief, and pull-ups and plank are built the same way:

- 3–4 training days a week, with a rest day between them (`hasRestBetween`; with 4 days,
  one pair may touch).
- **Volumentag:** 5 sets at 65 % of the max (a 6th if it went easily), 1–2 min rest.
- **Maximaltag:** 1 set near failure, then 2–3 sets at 50 %, shorter rest.
- **Krafttag:** a harder variant chosen by the max, 4 × 6–10.
- **Grease the Groove:** single easy sets at 50 % through the day.
- **A test every 14 days** (`TEST_INTERVAL_DAYS`). The newest benchmark is the max that
  every set size derives from.

Exercise-specific choices that were not in the brief:

- **Pull-ups** rest longer. Below 3 reps (`PULLUP_BEGINNER_MAX`) every day type uses
  negatives instead.
- **Plank** counts seconds. The values step by 5.
- **The rotation follows what was trained, not the calendar.** Today's type is the
  type of today's sets, or the one after the last trained day (`dayTypeFor`), so a
  skipped day does not skip a type. The user can also pick the type by hand until the
  first set is logged.
- **A Maximaltag first set above the max becomes a benchmark** (`BenchmarkSource.MAX_DAY`).
  It does not reset the two-week test clock; only `START` and `TEST` benchmarks do.
- **Progress** comes from `domain/progress/Progress.kt` (`assess`). It works on
  real numbers, because pull-up tests on a band are compared as their estimated
  equivalent without one. It fits a
  least-squares trend to the last 6 tests and treats a change under 3 % (and under one
  unit) as a plateau. If the trend is rising, it projects the date the goal will be
  reached.

### Squats and the ankle (`domain/plan/Squats.kt`)

The user's goal is the pistol squat, and their left ankle limits it.

- **Squats climb `SQUAT_LADDER`.** It has 8 stages, from Kniebeugen through split
  squats, box pistols, assisted, counterweight and negative pistols to the pistol. Each
  stage has an `advanceAt` for the weaker leg. A test is entered *on a stage*
  (`Benchmark.level`). `squatStanding` moves up a stage once its threshold is reached.
- **One number for progress:** `squatScore`. It counts stages below zero and pistols
  from zero, and it is continuous across stages. The squat goal counts pistols per leg.
- **Day types for squats.** The Krafttag trains the *next* stage in low reps. GtG is a
  deep squat hold.
- **The ankle is its own exercise**, measured with the knee-to-wall test in cm
  (`Measure.CM`).
  - It is trained every training day: rocks, end-range holds, and loaded split squats.
  - The weaker side gets one extra set (`PlannedSet.label` "nur links").
  - Below `ANKLE_DEPTH_CM`, the deep squat stages are done with the heel raised.
- **Tests by side.** `Exercise.perSide` exercises store the left side in `value` and the
  right side in `rightValue`. `Benchmark.weaker()` is the value that counts. Maximaltag
  sets never become benchmarks for them, because a set says nothing about the other side.
- **Dumbbells** (`domain/plan/Dumbbells.kt`, `Settings.dumbbells`, a list of kg).
  - The Krafttag loads the *current* stage instead of practising the next one. This
    applies only where `SquatLevel.loadedName` says a dumbbell fits, which excludes the
    assisted, counterweight and negative stages.
  - `dumbbellFor` picks the heaviest dumbbell that still gives 8 reps (5 on the pistol),
    using Epley with 85 % of body weight as the moved mass. As the max grows, the choice
    moves to a heavier dumbbell.
  - The counterweight stage names the dumbbell to hold (`counterweightOf`).
  - Tests and the Volumentag stay without weight.
- `progressValue` (`domain/progress/ProgressValue.kt`) turns any benchmark into its
  goal's unit. Use it for anything that compares or charts tests.

### Goals reached

- `goalsToCelebrate` lists the goals that are reached and have not been congratulated
  on yet. `Settings.celebrated` holds the goal last congratulated on, per exercise.
- `GoalReachedDialog` offers two choices:
  - **Niveau halten** (`Settings.maintain`): Volumen- and Krafttag drop to
    `MAINTAIN_SETS`, and tests come every `MAINTAIN_TEST_INTERVAL_DAYS`.
  - **a new goal.**

### Variations (`domain/plan/Variations.kt`)

The catalog `Variations.all` holds three kinds per exercise:

- **HARDER:** a ladder ordered easy to hard, each rung with a `fromMax`. The Krafttag
  uses the hardest rung that is switched on and that the max has reached
  (`strengthVariation`).
- **ACCESSORY:** movements for other muscle groups. On Volumen- and Krafttag each
  exercise gets one *Ergänzung* of 2 sets after the main sets (`accessoryFor`, logged
  as `DayType.ACCESSORY`). It rotates one step per training day, using
  `PlanContext.trainingDaysBefore`, which counts distinct days with rotation sets
  before today. Each exercise is offset by its ordinal. An Ergänzung can count in its
  own unit (`Prescription.measure`), for example Dead Hang in seconds, so it is kept
  out of the weekly volume chart.
- **GRIP:** pull-up grips, rotated on the Volumentag. `gripFactor` scales the set size;
  the wide grip is 0.8. The Maximaltag always uses the overhand grip so that the
  values stay comparable.

A variation's `id` is what `Settings.disabledVariations` stores, so ids must never be
renamed. Variations that need equipment most people lack are `offByDefault`;
currently that is the neutral grip and the band ankle mobilisation. `SettingsStore`
remembers which ids it has seen (`seenVariations`), so a new `offByDefault`
variation also starts off for existing users.

### Resistance bands (`domain/plan/Bands.kt`)

- The user lists their bands as name plus help in kg (`Settings.bands`), together with
  their body weight. Two bands can be used together (`bandSetups`).
- A pull-up benchmark records the band it was done on (`Benchmark.assistKg` and
  `assistLabel`, added in schema v2).
- Strength is estimated with **Epley**: `(bodyweight − help) × (1 + reps/30)`
  (`pullStrength`). `repsAt` turns that strength back into the reps possible with any
  amount of help.
- **Progression is automatic.** Each day type trains on the *lightest* setup that still
  allows its target reps (`lightestSetupFor`; 6 for volume, 5 for strength, 4 for GtG).
  As the strength grows, the choice moves to a lighter band.
- Bands are used when fewer than 3 pull-ups are possible without help; on the
  Volumentag they are used below 5. Without bands, the plan falls back to negatives.
- The Maximaltag stays on the band of the last test, so that results compare.
- These numbers are estimates for choosing a band, not measurements. A band helps
  unevenly through the movement.

## Architecture

Package `com.example.etasports`, laid out like Eta:

- `domain/` is pure Kotlin and holds everything worth unit-testing: the plan,
  `dayOverview` (what a day holds), progress, the reminder schedule (`nextReminder`)
  and the update comparison. Room entities (`Benchmark`, `SetEntry`) live in
  `domain/model` with their annotations, as in Eta.
- `data/local/SportsDatabase` uses Room 3, with schemas exported to `app/schemas`.
  Version 2 added `benchmarks.assistKg` and `assistLabel` (`MIGRATION_1_2`). Version 3
  added `level` and `rightValue` (`MIGRATION_2_3`). New `Exercise` entries go at the end
  of the enum. A new
  column with a SQL default needs a matching `@ColumnInfo(defaultValue = …)`, or Room's
  validation fails on upgrade; compare against the exported JSON. There is no session table: a day's training is its `SetEntry` rows.
  Dates are stored as epoch days and moments as epoch milliseconds, so no converters
  are needed. A schema change needs a migration; never fall back to destructive
  migration.
- `data/settings/SettingsStore` keeps the settings in SharedPreferences, because the
  brightness has to be known before the first frame. Bands are encoded with the ASCII
  unit and record separators (`encodeBands`).
- `di/AppContainer` wires everything by hand, with no DI framework. The clock comes
  from the container.
- `alarm/Reminders.kt` holds **one** alarm, always aimed at the next training or GtG
  reminder. It is re-aimed on app start, boot, every settings change, every new
  benchmark and every ring. The notification text is computed from the records at
  ring time, through the same `dayOverview` the Heute tab uses. `DayOverview.context`
  (`PlanContext`) carries everything a prescription needs besides the max, so always
  prescribe through `overview.prescription(…)` and `overview.accessory(…)`.
- `ui/` has one `AppViewModel` that feeds four tabs (Heute, Plan, Verlauf,
  Einstellungen) and the onboarding, which runs until `Settings.onboarded`. Charts are
  drawn on a hand-made `Canvas` (`ui/components/Charts.kt`).

### Design system

The design system is Compose **Foundation only, with no Material**. It uses Eta's "Eta"
design (white or warm near-black, brand red `#E5322D`) in `ui/theme`, plus
light/dark/follow-the-phone brightness. Components are ported from Eta's `ui/components`.

The logo is η with LaTeX-style nested subscripts, `η_{sports_{mini}}`:

- `SportsLogo` in `ui/root/LaunchScreen.kt` places the parts by baseline.
  `GLYPH_BASELINE` is where the η stands in `eta_glyph.png`.
- The launcher and notification icons are PNGs generated with PIL from the same glyph,
  using Cambria for the text. If the logo changes, regenerate them rather than editing
  them by hand.

## Toolchain traps (inherited from Eta)

- AGP 9 has built-in Kotlin, so there is no `kotlin-android` plugin.
  `android.disallowKotlinSourceSets=false` is set for KSP.
- Room 3 is `androidx.room3`, and its API differs from the Room 2 tutorials. Use
  `@ColumnTypeConverter` and `@Relation(... arrays)`. A wrong import surfaces as
  `[MissingType]`.
- Computed properties on entities need `@get:Ignore`.
- Core library desugaring is required, because kotlinx-datetime needs `java.time` on
  minSdk 24.
- Don't read composition state inside a `pointerInput` lambda.
- A list of stateful cards needs `key(id)`.
- A property that an `init` coroutine writes to must be declared above the `init`.
