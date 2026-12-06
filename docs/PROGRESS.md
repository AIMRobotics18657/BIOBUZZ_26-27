# Progress Log

Newest first. One entry per substantive change: what changed, why, what was verified, what is still
a placeholder. See `AGENTS.md` for the rules this log is part of.

---

## 2026-12-05 — Left and Right autos

- Renamed `BlueAuto` to `BlueAutoLeft` ("Blue Auto Left") and `RedAuto` to `RedAutoLeft`
  ("Red Auto Left"). Left's behaviour is unchanged.
- The shared constants, poses, actions (`shoot`, `spinUpFor`, `retrieveFromFlower`, intake and
  scooper helpers) and the OpMode lifecycle moved into the new abstract `AutoBase`.
- New `BlueAutoRight_EXPERIMENTAL` ("Blue Auto Right_EXPERIMENTAL") starts against the audience wall, directly across the
  field from Left. The Garden and Flowers aren't mirror-symmetric across the field, so it uses
  mirrored path shapes on the real elements, in the opposite order to Left:
  1. Shoots the pre-loads at the audience CELL.
  2. Pulls 4 POLLEN from the audience-wall Flower, using the same scooper-down, 1 s settle and
     final-approach sequence as Left, then shoots them at the audience CELL from (84.75, 16).
  3. Sweeps the Garden with a 2 s dwell and shoots at the rear CELL from (84.75, 131), facing -90°.
  4. Parks in the Loading Zone.
- `RedAutoRight_EXPERIMENTAL` is `BlueAutoRight_EXPERIMENTAL` rotated 180° about the field centre, like `RedAutoLeft`.
- Right-specific geometry:
  - The audience-wall Flower at (96, 2.4) blocks a start on the Hive axis: at x = 84.75 the robot
    touches it (G304.D). The start is therefore x = 83.5, square to the wall. While leaving the wall
    the robot turns onto the exact heading to the audience CELL point (about 88.4°), and the first
    shot fires there. The flywheels spin up during that move.
  - It approaches the Flower from y = 21 (Left uses 26), the Garden exit is y = 124, and it parks
    facing -90° with no turn. All three are needed to fit 30 s.
- The Right autos carry `_EXPERIMENTAL` in their class and Driver Station names until they are tested
  on the robot.
- Verified: `:TeamCode:compileDebugJavaWithJavac` and `:PathViewer:classes` pass. The headless
  simulation found no issues for all four autos. Worst cases: Left 28.3 s, Right 29.6 s.
- Still unmeasured: the same feed, retrieve and spin-up times as Left. Right's margin is only
  0.45 s, so measure those times on the robot first.

---

## 2026-12-05 — Flower (scooper) servo positions fixed

- `Flower.UP` was -0.7, and the FTC SDK clamps servo positions to 0–1, so it became 0.0, the same
  as `DOWN`. The scooper therefore never moved, in teleop or in auto. The team set measured values:
  `UP` 0.4 and `DOWN` 0.49. Teleop and both autos use them through `setUp()`/`setDown()`.
- Verified: `:TeamCode:compileDebugJavaWithJavac` and `:PathViewer:classes` pass.

---

## 2026-12-05 — Scooper only for Flower pickups, settle pause before final approach

- The Garden pickup no longer lowers the scooper (`Flower` servos); it runs the intake only.
- For the Flower pickup, the scooper lowers before the drive to the approach pose. The robot then
  holds there for `SCOOPER_SETTLE_SECONDS` (1 s) so the scooper is fully down. Only then does the
  intake start and the robot make its final approach. The scooper rises after retrieval.
- Spin-up waits are now per shot. The first shot, from rest, keeps the 2.0 s cap. The later two
  use `RECOVERY_TIMEOUT_SECONDS` (1.0 s), because the wheels were already commanded while driving.
  This keeps the worst case inside 30 s with the new pause.
- Verified: `:TeamCode:compileDebugJavaWithJavac` and `:PathViewer:classes` pass. The headless
  simulation of both autos found no issues and totalled 28.3 s in the worst case.

---

## 2026-12-05 — Garden pickup fixes from on-robot testing

- `intoGarden` drove into the rear wall and stalled, because a path ending in the wall never
  completes. It now stops `GARDEN_WALL_GAP` (2 in) short. The start pose still touches the wall.
- The scooper (`Flower` servos) now lowers together with the intake before the Garden turn, and
  rises when the 2 s dwell ends. Before, only Flower pickups lowered it.
- The Garden pickup moved 2 in left (`GARDEN_X` 135 → 133). It had come in too far right, against
  the side wall.
- RedAuto inherits all three fixes through the rotation.
- Verified: `:TeamCode:compileDebugJavaWithJavac` and `:PathViewer:classes` pass. The headless
  simulation of both autos found no issues and totalled 29.3 s.
- Tuning: `GARDEN_WALL_GAP` and `GARDEN_X` are first corrections from testing, so adjust them on
  the field if needed.

---

## 2026-12-05 — BlueAuto and RedAuto

- Renamed `NewAuto` to `BlueAuto` ("Blue Auto"). Added `RedAuto` ("Red Auto"), which extends it
  and overrides `isRed()`.
- Every pose goes through `at(x, y, heading)`, which on red rotates the pose 180° about (72, 72).
  The field is 180° symmetric: blue's up rear CELL maps to red's up audience CELL (Figure 10-2),
  and the Gardens, Flowers and Loading Zones map onto each other. Red runs the same sequence with
  the same shot distances, so there is one copy of the auto logic.
- Verified: `:TeamCode:compileDebugJavaWithJavac` and `:PathViewer:classes` pass. The headless
  simulation lists both autos.

---

## 2026-12-05 — Blue auto rebuilt from the manual and Field Setup Guide

- Sources: Competition Manual TU12 and the Event Field Setup Guide.
  - **Hive geometry (Figures 9-9 to 9-11):** hives are 25.5 in centre to centre (x = 59.25 and
    84.75). Each tilts 30°. A CELL's opening is its outer end face, facing along the Hive axis,
    53.5–65.6 in above the tiles.
  - **Tip calibration (Setup Guide §12):** every CELL tips at 3 NECTAR + 3 POLLEN or at 8 POLLEN.
  - **Setup (Figure 10-2):** blue's rear CELL starts up, holding 3 NECTAR.
- The robot details came from the team: 18 × 18 in, the launcher fires out the front on the
  centreline, the shot regression is `mainSpeed = 1.30068 · 1.00815^d`, and the robot takes POLLEN
  from the ground and from a Flower's bottom. The regression constants are now in
  `ConfigInfo.Launcher`, and `ScoringAssembly.getVelocity(distance)` implements the old stub. `d`
  is measured to the same CELL points `Robot.getDistanceOdo` uses.
- `NewAuto` (blue) does the following:
  1. Starts centred on the Hive axis with its back against the rear wall, and shoots the 4
     pre-loads at the rear CELL straight away. That is 3 NECTAR + 4 POLLEN, so TIP 1.
  2. Sweeps the 4 Garden POLLEN, then holds there 2 s with the intake running.
  3. Shoots them at the audience CELL from (84.75, 16), on the axis facing 90°.
  4. Pulls 4 POLLEN from the audience-wall Flower and shoots them. That makes 8 POLLEN, so TIP 2.
  5. Parks in the Loading Zone.

  Both shots are square to their CELL opening. The flywheels spin up while driving.
- New `Actions.waitUntil(label, condition, timeout)` is used for "flywheels at speed".
  `Flywheels.isReady()` uses the `ratioShooting` criterion: main wheel within 1% for 100 ms.
  PathViewer simulates `waitUntil` at its full timeout.
- `FieldMap` Hive x positions are now exact (59.25 and 84.75).
- Verified: `:TeamCode:compileDebugJavaWithJavac` and `:PathViewer:classes` pass. A headless
  simulation found no issues and totalled 29.4 s with every spin-up at its 2.0 s timeout.
  The timeout was lowered from 2.5 s to make room for the 2 s Garden pause. Only the first spin-up
  starts from rest; the other two happen while driving.
- Dropped: a third load from the side-wall Flower before parking. It pushed the worst case to
  35.6 s and risked the park.
- Not yet measured:
  - `FEED_SECONDS` (1.5): time to fire 4 POLLEN.
  - `RETRIEVE_SECONDS` (1.5): time to pull 4 from a Flower.
  - Real spin-up time. The 2.0 s timeout is a safety cap.

  The viewer's drive speeds (50 in/s, 40 in/s²) are estimates. Pedro's measured maximums, after
  the ccf0ac4 retune, are 68.2 forward and 54.9 strafe.
- Merged with `ccf0ac4` (distance tracking and regressions). Android Studio's Update Project had
  shelved these local changes and did not restore them. They were 3-way merged back, keeping Pedro
  Ivy and `ExampleAuto`.
  - `Robot.autoShoot` now delegates to `ScoringAssembly.getVelocity`, so teleop and auto share one
    regression.
  - `NewAuto` feeds at `IntakeMode.STALLED` with the gate open, matching teleop.

---

## 2026-12-03 — Add flywheel feedforward to the bang-bang test

- Each wheel gets full power below its target and a reduced holding command at or above
  target. The holding command uses the configured motor's rated RPM and the 90% scale
  from the [WPILib bang-bang guide](https://docs.wpilib.org/en/stable/docs/software/advanced-controls/controllers/bang-bang.html).
  Driver Station telemetry shows fractional motor power.
- Verified with `:TeamCode:compileDebugJavaWithJavac`. The holding power is an estimate
  that still needs on-robot verification. No placeholder measurements were filled in.

---

## 2026-12-02 — Add gate and intake to the bang-bang test

- Reused the Gate and Intake subsystems to test feeding with the bang-bang flywheels.
  Hold A to open the gate, right trigger to intake, and left trigger to reverse.
  Forward intake uses the reduced power setting while the gate is open.
  Stopping the OpMode closes the gate and cuts power to the intake and flywheels.
- Verified with `:TeamCode:compileDebugJavaWithJavac`. On-robot behavior still needs verification.
  No placeholder measurements were filled in.

---

## 2026-12-02 — Add bang-bang flywheel test

- Added a flywheel-only OpMode to try full-power and coast control on each wheel independently.
  It reuses the teleop target ratio, main wheel selection, and D-pad adjustments. Hold right
  bumper to run the wheels and release it to cut power.
- Verified with `:TeamCode:compileDebugJavaWithJavac`. On-robot behavior still needs verification.
  No placeholder measurements were filled in.

---

## 2026-12-02 — Apply auto-aim toggle immediately

- Run the selected drive mode on the Y press loop so Pedro does not reuse the previous command.
- Show the aim point, target heading, wrapped error used, and turn command on Driver Station telemetry.
- Verified the drive argument order and turn sign against Pedro 3.0.1 sources and compiled
  with `:TeamCode:compileDebugJavaWithJavac`. On-robot behavior and the physical starting
  pose still need verification. No placeholder measurements were filled in.

---

## 2026-12-02 — Wrap auto-aim heading error

- Wrapped the heading error to the shortest signed angle across the angle boundary.
- Verified `:TeamCode:compileDebugJavaWithJavac`. On-robot behavior remains unverified.
- No placeholder measurements were filled in. See the previous entry for their status.

---

## 2026-12-01 — Roadrunner-style buildAuto() sequences inside each auto

- Added `autos/actions`: an `Action` interface plus `Actions.sequential`, `follow(path)`,
  `sleep(seconds)`, `turnTo(headingRad)` and `instant(label, runnable)`. It uses Pedro core only.
  `turnTo` holds the current position at the new heading via `follower.hold(...)`, and finishes
  within 2° (Pedro 3 has no turn API).
- `NewAuto` now defines `public Action buildAuto()`, which is `follow(pushOffWall)` then
  `sleep(5)`. It runs that action each loop. This replaces the `PATHS` list and the hand-written
  switch.
- PathViewer constructs each discovered `@Autonomous` (verified safe on desktop with RobotCore
  only; no `init()`), calls its `Action`-returning method, and flattens the tree. Waits, turns
  (animated) and instant markers now appear in the step list and on the timeline. Path labels come
  from field names (static or instance), and inline paths are numbered. Unknown action types are
  flagged as not simulated.
- Verification: `:TeamCode:compileDebugJavaWithJavac` passed and `./gradlew :PathViewer:run`
  launched. A temporary probe auto used every action type, a nested `sequential`, an inline path,
  and an `instant` capturing a hardware field that is null in the viewer. It simulated correctly
  (pose at 45° halfway through a 90° turn) and its deliberately disconnected last path was flagged.
  The probe was then deleted.
- No placeholder status changed. The `turnTo` tolerance (2°) is a choice, not a measurement;
  adjust it on the robot if needed.

---

## 2026-12-01 — Self-contained autos, discovered automatically by PathViewer

- Each auto is now a single OpMode in `teamcode/autos/` (moved `NewAuto` there). Its poses,
  `Path`s and `PATHS` (driving order) are `public static final` fields beside its plain Pedro
  state machine. The separate `:AutoPaths` module and `NewAutoPaths` were removed.
- PathViewer now runs with TeamCode's compiled classes and FTC `RobotCore` (unpacked from the AAR
  by the `ftcSdkJars` task) on its runtime classpath. `Auto.discover()` lists every `@Autonomous`
  with `PATHS` by its Driver Station name, so the `AUTOS` registration list is gone. It reads static
  fields only and never instantiates an OpMode. `:PathViewer:run` builds TeamCode first.
- Verified that a desktop JVM can load and statically initialise an OpMode subclass with only
  RobotCore on the classpath. A temporary second auto was discovered alongside New Auto, sorted
  by name, and flagged for hitting the Frame foot; it was then deleted. The existing
  `Tests/pedroDrift` auto has no `PATHS` and is skipped with a console note.
- Builds: `:TeamCode:compileDebugJavaWithJavac` passed. `./gradlew :PathViewer:run` launched the
  viewer with New Auto loaded. The `installDist` bundle flattens the TeamCode class directory and
  is not a supported way to run the viewer.
- No placeholder status changed. The `.turn()` step from the previous entry is still pending a
  target heading.

---

## 2026-12-01 — Auto back to plain Pedro; PathViewer reads paths directly

- Removed the custom `Routine`, `RoutineRunner` and `Routines` classes. `NewAuto` is now an
  ordinary Pedro OpMode with a `pathState` switch, a `Timer` and `follower.follow(...)`.
- Renamed the shared module `:Routines` to `:AutoPaths`. `NewAutoPaths` holds only Pedro types:
  poses, `Path` fields, and `PATHS` (a `List<Path>` in driving order). TeamCode and PathViewer
  both read it, so there is still one copy of the paths.
- PathViewer loads each class in `PathViewer.AUTOS` by reflection (`Auto.java`) and labels paths
  by their field names. It no longer shows waits, because those now live in the OpMode's state
  machine. `RoutineChecks` was renamed `PathChecks`.
- Kept the user's latest poses (start (81, 9, 90°), push off the wall to (86, 20, 90°), then 5 s
  pause). The `.turn()` step the user had started is **not implemented**: it has no target heading,
  and Pedro 3 has no turn API. A turn in place is `follower.hold(pose.withHeading(...))` plus a
  heading-error check.
- Verification: `:AutoPaths:compileJava`, `:PathViewer:installDist` and
  `:TeamCode:compileDebugJavaWithJavac` passed. The viewer loaded `NewAutoPaths` (label
  `pushOffWall`, 12.1 in, ending at (86, 20, 90°)). No checks fired, and it launched without errors.
- No placeholder status changed. See the table in the PathViewer entry below.

---

## 2026-12-01 — Sync retuned Pinpoint offsets

- Moved the supplied Pedro offsets (+4.489 in, −1.407 in) to ConfigInfo so the
  diagnostic and follower use the same values. Updated the report predictions.
- Verified `:TeamCode:compileDebugJavaWithJavac`. No measurements were inferred.

| Where | What | Status |
|---|---|---|
| Pinpoint | Retuned offsets | Entered. Physical pivot, straight-line scale and spin residuals remain unverified |
| Mecanum | Physical directions and pivot | Unverified |
| Foresight | Existing checkout values | No new measurements |

---

## 2026-12-01 — Pinpoint rotation diagnostics

- Traced Basic Localizer and Pedro to the FTC SDK 12.0.0 Pinpoint driver.
  Moved their existing offset values into ConfigInfo so the diagnostic profiles
  reproduce them exactly. The current profiles differ, including the Y offset sign.
- Added a passive Pinpoint diagnostic and a separate driver-commanded powered
  comparison. Both record wheel ticks, device pose, offsets and residuals to CSV.
  The [debugging report](PINPOINT_DEBUGGING.md) includes the test procedure and
  analysis instructions. Removed a stray character in InputHandler that blocked
  the final compile.
- Verified with `:TeamCode:compileDebugJavaWithJavac` using JBR 17 and checked the
  resolved compile classpath. Exercised the analyzer with synthetic CW, CCW and
  stationary fixtures. Physical testing remains pending.

| Where | What | Status |
|---|---|---|
| Pinpoint | Existing pod offsets, directions and 4-bar preset | Values present in checkout. Physical center, offsets, scale, offset readback and yaw still need verification |
| Mecanum | Existing drive motor names and directions | Physical direction and pivot location remain unverified |
| Foresight | Existing numeric config in the working tree | This change supplies no measurements |

---

## 2026-11-21 — Teleop gate hold

- Keep the gate open while gamepad 1 holds A. AIMLib reports the initial press and
  subsequent held loops separately. Using only the initial press closed the gate
  again on the next loop.
- Verified AIMLib 0.3.3's button logic in its source jar and compiled with
  `:TeamCode:compileDebugJavaWithJavac`. Physical servo travel remains unverified.
- No placeholder measurements were filled in. See the previous entry for their status.

---

## 2026-11-21 — PathViewer: MeepMeep-style preview driven by the real Pedro paths

- New plain-Java module `:Routines` holds autonomous routines as data (start pose plus path and
  wait steps). It depends only on `com.pedropathing:core:3.0.1`, which is a pure JVM jar.
  `NewAuto` now builds `NewAutoRoutine` and runs it through `RoutineRunner`. The behaviour is
  unchanged: the same eight paths, the same heading interpolation, and the same 5 s pause after
  path 3. Each step still advances when the follower leaves `FOLLOW` mode.
- New desktop module `:PathViewer` (`./gradlew :PathViewer:run`, or run
  `PathViewer.main` from Android Studio). It samples the *same* `Path` objects the robot follows,
  so unlike MeepMeep there is no second copy of the paths to drift. Features: play/pause/scrub/
  speed/loop, a step list with per-step times (click to jump), path end ghosts, hover coordinates
  and click to copy `poseFactory.of(x, y, 0)`, and checks for path start discontinuities, heading
  snaps, zero-length paths and the robot footprint leaving the field. An optional backdrop
  `PathViewer/field.png` (or a path passed as the first argument) is drawn over the 144 in field.
- BIOBUZZ field elements (`FieldMap`) are drawn and checked, taken from Competition Manual TU10 §9
  and the Event Field Setup Guide V1.0. They include the Alliance Areas, both Loading Zones
  (23 × 11 in; red in A5, blue in F2), both Gardens (23 × 2 in; red in A1, blue in F6), the Hive
  Frame (49.46 × 38.95 in, centred), the four Hive cells with their AprilTag IDs (30–45), the four
  Flowers, and the alliance centre line. A few values had no number in the text and were read off
  the manual's figures: Flower positions on the tile seams, Hive cell x-centres, and the 2 in
  Frame foot thickness. These are marked "from figure" in the source.
- The manual frame (audience at the bottom, red on the left) can be rotated 0/90/180/270° to match
  the team's Pedro axes. **That orientation has not been chosen yet.**
- New checks: the robot footprint colliding with Flowers or Frame feet along any step, and G304
  start rules (own alliance side, touching the wall, not in a Loading Zone, not contacting a
  Flower). The Hive cells are elevated, so they are drawn but not treated as obstacles.
- **Finding:** with an 18 in footprint, New Auto's path 1 through path 4 (including the pause at
  (93, 12)) overlap the Flower at (96, 2.4). The four Flowers are 90°-rotationally symmetric, so
  this holds for every field rotation. The robot is at y = 12, so its edge is 3 in from the wall,
  inside the Flower.
- Timing is an estimate: a trapezoidal profile limited by whichever of translation or rotation is
  slower. The knobs are viewer-only, are not read by the robot, and are not measurements.
- Verification: `:Routines:compileJava`, `:PathViewer:compileJava` and
  `:TeamCode:compileDebugJavaWithJavac` all passed. Launched the viewer with no errors, and
  rendered New Auto offscreen at all rotations and compared it against manual Figures 9-2, 9-5
  and 10-2. The poses matched the routine (for example, (104, 12, 90°) halfway along path 4), and
  the estimated total was 21.7 s.

| Where | What | Status |
|---|---|---|
| PathViewer | Speed/accel/turn limits | Viewer estimates — replace with ForesightTuner results once measured |
| PathViewer | Robot footprint | 18 × 18 in sizing limit — set to the built robot's size |
| PathViewer | Field rotation vs Pedro axes | Not chosen — pick and keep consistent with localizer origin |
| PathViewer | Flower positions, Hive cell x, Frame foot width | From manual figures (±1 in) — confirm against Onshape field CAD |
| Localization | X/Y pod offsets | **PLACEHOLDER** — run PinpointTuner |
| Foresight | All 17 measurements | **PLACEHOLDER** — run ForesightTuner |

---

## 2026-11-21 — Fix NewAuto compile errors

- `NewAuto` was written against the Ivy command library (`sequential`, `follow`, `waitMs`,
  `Scheduler`), which is no longer a dependency, and it imported `java.nio.file.Path`. It also had
  no package declaration and extended `Teleop`. Rewrote it as a plain `OpMode` that steps through
  the same eight paths and the 5 s pause after path 3. Each step starts when the follower leaves
  `FOLLOW` mode. Poses and heading interpolation are unchanged. The end pose is still saved to
  `OpModeStorage` on stop.
- Verification: `:TeamCode:compileDebugJavaWithJavac` passed. No measurements or placeholders
  were added. The Foresight parameters must be tuned before this auto can actually run.

---

## 2026-11-17 — Restore Limelight ball aiming

- Restored `limelight_test` against the current `Settings` package and Pedro 3.0.1 drivetrain.
  Hold right bumper to acquire the ball closest to the crosshair and turn using its individual
  `tx`. Turn power drops to zero within 1° or when the locked ball is out of view.
  Release the bumper to resume manual turning. Translation stays on the sticks.
- Pipeline 0 must be configured for ball detection or color tracking. Driver Station telemetry
  shows the pipeline, number of detections, selected `tx`, and commanded turn power.
- Restored the AIMLib dependency and updated the single-motor test's old imports so TeamCode
  builds with the current source layout.
- Verification: `:TeamCode:compileDebugJavaWithJavac` passed. No measurements or placeholders
  were added. Verify the pipeline, turn direction, and starting turn gains on the robot.

---

## 2026-11-12 — Basic Pedro Drift autonomous

- Registered `pedroDrift` as an iterative autonomous OpMode. It follows the existing
  (0, 0, 0°) -> (0, 48, 0°) path once (a left strafe), displays pose and endpoint
  distance, and stops at completion or Stop. Removed undefined park/scheduler code.
- Restored the commented follower factory using the existing hardware interface names,
  all four motor directions, Pinpoint localization, and Foresight configuration.
- Restored missing measurement fields in ConfigInfo with NaN placeholders and an explicit
  preflight error before hardware construction. No tuner measurements were invented.
- API signatures verified against cached Pedro core/revhub 3.0.1 source jars.
- Verification: `:TeamCode:compileDebugJavaWithJavac` succeeded with local JBR 17.
  Robot path execution remains unverified and blocked by
  missing measurements. Updated architecture inventory and dependency versions in AGENTS.md.

| Where | What | Status |
|---|---|---|
| Drive | Existing flDrive/frDrive/blDrive/brDrive names; standard motor directions | Verify on robot |
| Localization | Pinpoint name, 4-bar pods and forward encoder directions | Verify on robot |
| Localization | X/Y pod offsets | **PLACEHOLDER** — run PinpointTuner |
| Foresight | All 17 measurements | **PLACEHOLDER** — run ForesightTuner |

---


## 2026-11-08 — Shooter velocity error telemetry

- Added target-minus-measured velocity error for both shooter motors in rad/s, so tuning
  shows underspeed and overspeed directly. Each measured velocity is read once per loop
  and shared by the measured-speed and error displays.
- Verified the error calculation and units by inspection; compile result is reported with delivery.
  On-robot validation remains pending. Recovery timing was discussed only, not implemented.
- Placeholder status: no robot measurements or configuration values changed; existing
  localization offsets and Foresight measurements remain unmeasured as listed below.

---

## 2026-11-10 — Lock onto one target when several are in frame

**Changed**

- `LimelightCamera.targets()` returns every fiducial, detection and colour target in the frame,
  each with its own tx, ty, area and ID (tag ID, class ID, or `NO_ID` for colour).
- Added `vision/TargetLock.java`. On the first loop of a bumper press it picks the target with the
  smallest |tx|, then keeps following that one: same ID if it has one, and nearest to where it
  should be after the robot's heading change, within `MAX_JUMP_DEG`. If it is unseen for
  `LOCK_TIMEOUT_MS` the lock drops and the next loop picks the nearest-to-centre target again.
- `limelight_test` aims on the locked target instead of the pipeline's primary `tx`. While locked
  but briefly unseen it commands zero turn rather than handing turning back to the stick. A
  heading reset also resets the lock.
- Added `ConfigInfo.Aim.MAX_JUMP_DEG` and `LOCK_TIMEOUT_MS`.

**Why**

The pipeline's primary `tx` is whichever target the Limelight ranks first (by default the
largest), which can flip between targets frame to frame, so the robot would swing between them.

**Verified**

- `:TeamCode:compileDebugJavaWithJavac` succeeds.
- `LLResultTypes` getters read from `Hardware-12.0.0-sources.jar`.
- Not run on hardware. Two identical targets with no ID (colour blobs, or detections of the same
  class) can only be told apart by position, so if they sit within `MAX_JUMP_DEG` of each other
  the lock may swap between them.

**Placeholder status**

| Where | What | Status |
|---|---|---|
| `Drive` | Config names and motor directions | Unchanged conventions; verify on robot |
| `Test` | `MOTOR` name and direction | Convention; must match the RC config |
| `Localization` | Pod type and directions | Unchanged conventions; verify with PinpointTuner |
| `Localization` | `X_POD_OFFSET`, `Y_POD_OFFSET` | **PLACEHOLDER** — measure on built robot |
| `Foresight` | All 17 values | **PLACEHOLDER** — run ForesightTuner |
| `Vision` | Field origin offsets | Set to 72 inches; field-map alignment unverified |
| `Aim` | `KP`, `MIN_TURN`, `MAX_TURN`, `TOLERANCE_DEG` | Conservative starting gains; tune on robot |
| `Aim` | `MAX_JUMP_DEG`, `LOCK_TIMEOUT_MS` | Starting values; tune on robot |

---

## 2026-11-05 — Limelight aim teleop

**Changed**

- Added `opmode/LimelightAimTest.java` (driver station name `limelight_test`): the normal teleop,
  plus holding right bumper while a target is visible replaces the turn stick with a proportional
  controller that drives Limelight `tx` to 0. Translation stays on the sticks, field centric still
  applies, and releasing the bumper or losing the target hands turning back to the driver.
- Added `ConfigInfo.Aim` (`KP`, `MIN_TURN`, `MAX_TURN`, `TOLERANCE_DEG`) and the `AIM` binding in
  `GamepadSettings`.

**Why**

Aiming needs to be checked against a real target before it is built into a mechanism or an auto.
It steers on `tx` directly instead of through Follower heading control, because heading control
depends on the Foresight constants that have not been measured yet.

**Verified**

- `:TeamCode:compileDebugJavaWithJavac` succeeds.
- `DrivePowers` accessors and `ManualDrive.fieldCentric` (which passes `turn` through unchanged)
  read from `core-3.0.0-sources.jar`.
- Not run on hardware. The turn sign assumes Limelight `tx` is positive to the right of the
  crosshair; if the robot turns away from the target, flip the sign in `aimTurn`.

**Placeholder status**

| Where | What | Status |
|---|---|---|
| `Drive` | Config names and motor directions | Unchanged conventions; verify on robot |
| `Test` | `MOTOR` name and direction | Convention; must match the RC config |
| `Localization` | Pod type and directions | Unchanged conventions; verify with PinpointTuner |
| `Localization` | `X_POD_OFFSET`, `Y_POD_OFFSET` | **PLACEHOLDER** — measure on built robot |
| `Foresight` | All 17 values | **PLACEHOLDER** — run ForesightTuner |
| `Vision` | Field origin offsets | Set to 72 inches; field-map alignment unverified |
| `Aim` | `KP`, `MIN_TURN`, `MAX_TURN`, `TOLERANCE_DEG` | Conservative starting gains; tune on robot |

---

## 2026-10-15 — Single-motor bench test with AIMPad

**Changed**

- Added `opmode/MotorSpeedTest.java`: `A` toggles the motor between running and stopped and
  applies 25% from a standstill, holding dpad up/down ramps the commanded power at 0.5 per second
  over [-1, 1], and telemetry shows run state, setpoint, applied power and measured velocity.
- Added `ConfigInfo.Test` with the motor's RC config name (`LR`) and direction.
- Added `com.github.AIMRobotics18657:AIMLib:0.3.3` and the jitpack repository, declared
  non-transitive.
- Updated the `AGENTS.md` version table, which had drifted from `build.dependencies.gradle`
  (SDK 12.0.0, revhub 3.0.1, tuning 1.0.1), and the architecture tree.

**Why**

A motor needs to be checked at varying power before it is wrapped in a mechanism. The OpMode never
constructs the follower, so it runs with nothing but one motor in the RC config. AIMLib's `AIMPad`
supplies the edge detection the toggle needs; its POM pins SDK 9.0.1 and TFOD, so pulling it in
transitively would put a second, older copy of the SDK on the runtime classpath — this project
already declares the SDK it wants.

**Verified**

- `:TeamCode:compileDebugJavaWithJavac` succeeds with AIMLib on the classpath.
- `AIMPad` API read from `AIMLib-0.3.3-sources.jar`, not memory. Its `isXHeld()` requires the button
  down on two consecutive loops, so the ramp counts `isDPadUpPressed()` as well, or a short tap
  would move nothing.
- Not run on hardware. `LR` has to exist in the RC config, and `measured velocity` reads 0 unless
  the motor's encoder is wired to the same port.

**Placeholder status**

| Where | What | Status |
|---|---|---|
| `Drive` | Config names and motor directions | Unchanged conventions; verify on robot |
| `Test` | `MOTOR` name and direction | Convention; must match the RC config |
| `Localization` | Pod type and directions | Unchanged conventions; verify with PinpointTuner |
| `Localization` | `X_POD_OFFSET`, `Y_POD_OFFSET` | **PLACEHOLDER** — measure on built robot |
| `Foresight` | All 17 values | **PLACEHOLDER** — run ForesightTuner |
| `Vision` | Field origin offsets | Set to 72 inches; field-map alignment unverified |

---

## 2026-09-19 — Iterative Teleop and shared agent instructions

**Changed**

- Converted `Teleop` from `LinearOpMode` to `OpMode`, using `init()`, `start()`, and `loop()`.
- Refresh localization at Start; call `follower.stop()` and `follower.update()` in `stop()`.
- Moved the full repository guidance into root `AGENTS.md` and made `CLAUDE.md` import it;
  updated the architecture description to match iterative Teleop.

**Why**

Use the iterative lifecycle for driver controls and make the existing repository rules discoverable
by Codex without maintaining duplicate instructions.

**Verified**

- `:TeamCode:compileDebugJavaWithJavac` succeeds with Pedro 3.0.0.
- Inspected the installed Pedro 3.0.0 bytecode for manual drive, field-centric conversion,
  localization, and stopping. `stop()` selects IDLE; the next `update()` stops the drivetrain.
- Checked Pedro's official TeleOp guide and OpenAI's official `AGENTS.md` discovery documentation.
- Robot testing remains pending; controls and input shaping are unchanged.

**Placeholder status**

| Where | What | Status |
|---|---|---|
| `Drive` | Config names and motor directions | Unchanged conventions; verify on robot |
| `Localization` | Pod type and directions | Unchanged conventions; verify with PinpointTuner |
| `Localization` | `X_POD_OFFSET`, `Y_POD_OFFSET` | **PLACEHOLDER** — measure on built robot |
| `Foresight` | All 17 values | **PLACEHOLDER** — run ForesightTuner |
| `Vision` | Field origin offsets | Set to 72 inches; field-map alignment unverified |

---

## 2026-09-17 — Limelight 3A support

**Changed**

- Added `vision/LimelightCamera.java`, a wrapper over the SDK `Limelight3A`.
- Added `opmode/LimelightTest.java`, a camera-only check that does not need the drivetrain.
- Added `ConfigInfo.Vision` (device name, pipeline, poll rate, staleness limit, field origin offset).

**Why**

Vision needs a seam that is testable without a working chassis. The wrapper is pure data — it reads
the camera and reports results, and never touches the follower — so an OpMode decides what to do
with a pose estimate rather than the camera silently moving the robot.

**Verified**

- `:TeamCode:compileDebugJavaWithJavac` succeeds, which is what confirms the signatures below.
- API checked against `Hardware-11.2.1.aar` and the SDK's `SensorLimelight3A` sample, not memory:
  `updateRobotOrientation(double)` takes degrees, `getBotpose_MT2()`, `getBotposeTagCount()`,
  `getStaleness()`, `setPollRateHz(int)`, and `Position.x/.y` after `toUnit(DistanceUnit.INCH)`.
- The SDK sample calls `result.isValid()` without a null check; `getLatestResult()` returns null
  before `start()` and when no data has arrived. The wrapper null-checks and also rejects results
  older than `MAX_STALENESS_MS`.

**Not done on purpose**

- The Limelight is **not** wired into `Teleop`. Doing so would make teleop fail to initialize
  whenever the camera is unplugged or renamed. To use it there: construct `LimelightCamera`, call
  `start()` after `waitForStart()`, and call `camera.update(follower.pose().heading())` in the loop.
- No automatic relocalization. `fieldPose()` returns an estimate; nothing feeds it to
  `follower.setPose()` until the field map and origin convention are confirmed on a real field.
- No camera mounting offsets in code — "Camera Pose in Robot Space" is configured in the Limelight
  web UI, so constants here would be dead code.

**Needs checking on a field**

`FIELD_ORIGIN_OFFSET_X/Y` are 72.0, half of a 144 in field, to shift Limelight's field-centre origin
to a corner. Whether the axes and origin line up with the season's paths depends on the uploaded
field map and cannot be confirmed off the field. Verify before trusting `fieldPose()`.

---

## 2026-09-17 — Teleop and input stack scaffolded

**Changed**

- Added `config/ConfigInfo.java`, `config/GamepadSettings.java`, `input/InputModification.java`,
  `input/InputHandler.java`, `opmode/Teleop.java`.
- Filled in `pedro/Constants.java`, which previously returned `null`.
- Added `CLAUDE.md` and this log.

**Why**

Starter repo needed a working teleop and a place for robot-dependent values that is not scattered
through the OpModes. `ConfigInfo` is now the single source of truth; `Constants.java` holds no
literals.

**Verified**

- `:TeamCode:compileDebugJavaWithJavac` succeeds.
- API surface checked against `core-3.0.0-sources.jar` (Maven Central) and the `revhub`/`tuning`
  sources jars in the Gradle cache, not from memory. Two corrections came out of that:
  - The stub comment in `Constants.java` had the argument order wrong. The real signature is
    `Follower(Localizer, Drivetrain, Algorithm)`.
  - `DrivePowers` is `(forward, strafe, turn)`, and `ManualDrive.fieldCentric` maps forward->x,
    strafe->y, so positive strafe is **left**. Stick bindings negate accordingly.
- Gamepad edge-detection methods (`optionsWasPressed`, `shareWasPressed`) confirmed present in
  `RobotCore-11.2.1.aar` rather than assumed.

**Placeholder scope**

`PLACEHOLDER` is reserved for measurements that cannot exist until the robot is physically built.
Anything with a sensible convention is set for real.

| Where | What | Status |
|---|---|---|
| `Drive` | 4 config name strings | set — team convention |
| `Drive` | motor directions, left side `REVERSE` | set — standard mecanum layout; MecanumTuner confirms |
| `Localization` | pod type `goBILDA_4_BAR_POD`, pod directions `FORWARD` | set — conventional; PinpointTuner confirms |
| `Localization` | `X_POD_OFFSET`, `Y_POD_OFFSET` | **PLACEHOLDER** — measured off the built robot |
| `Foresight` | all 17 values | **PLACEHOLDER** — ForesightTuner |

Pedro marks every Foresight parameter `ConfigVar.required()` with no fallback, and publishes no
starting values — AutoTune generates all of them. So there is nothing reasonable to set there until
the robot drives, and inventing numbers would only disguise an untuned robot as a tuned one.

`GamepadSettings` defaults are neutral — expo `0.0`, `SLEW_RATE` infinity, turn scale `1.0` — so the
shaping code is wired but inert until a driver dials it in. These are preferences, not measurements.

**Next**

- Run MecanumTuner, PinpointTuner, ForesightTuner; replace the placeholders above.
- Register tuners in `pedro/Tuning.java` (left untouched).
