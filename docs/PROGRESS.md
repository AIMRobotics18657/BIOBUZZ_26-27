# Progress Log

Newest first. One entry per substantive change: what changed, why, what was verified, what is still
a placeholder. See `AGENTS.md` for the rules this log is part of.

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
