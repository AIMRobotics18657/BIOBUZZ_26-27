# BIOBUZZ 2026-27

FTC robot code built on **Pedro Pathing 3.0**. Read this before changing anything.

| Component | Version |
|---|---|
| FTC SDK | 12.0.0 |
| `com.pedropathing:core` / `:revhub` | 3.0.1 |
| `com.pedropathing:tuning` | 1.0.1 |
| AGP / Gradle | 8.8.1 / 9.1.0 |

## Build and verify

There is no JDK on `PATH`; use the one bundled with Android Studio.

```sh
export JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :TeamCode:compileDebugJavaWithJavac
```

Do not use `--offline`; `aapt2` is fetched from the network on a cold build. The `source/target 8`
deprecation warnings are pre-existing and expected.

**Never report work as done without a successful compile.** There is no test suite and no way to
run OpModes off-robot, so compilation is the only automated signal available.

## Architecture

```
TeamCode/src/main/java/org/firstinspires/ftc/teamcode/
├── MiniBots/MiniMech.java
├── MiniBots/MiniTank.java
├── MiniBots/Minibots.java
├── Settings/ConfigInfo.java          Robot-dependent values, incl. Launcher shot regression
├── Settings/GamepadSettings.java
├── Settings/InputHandler.java
├── Settings/InputModification.java
├── Settings/Interpolator.java        Distance → speed table lookup
├── Subsystems/Drivebase.java
├── Subsystems/Flower.java
├── Subsystems/Flywheels.java         isReady(): main wheel within 1% for 100 ms
├── Subsystems/Gate.java
├── Subsystems/Intake.java
├── Subsystems/Robot.java             Teleop robot: auto-aim, auto-shoot
├── Subsystems/ScoringAssembly.java   getVelocity(distance): the shot regression
├── TeleOpConstants.java
├── TestGate.java
├── Tests/BangBangFlywheelTest.java
├── Tests/LimelightTest.java
├── Tests/PinpointDiagnostic.java
├── Tests/PinpointPoweredDiagnostic.java
├── Tests/ShooterTesting.java
├── Tests/driftTest.java
├── Tests/pedroDrift.java
├── Tests/ratioShooting.java
├── autos/AutoBase.java               Shared poses, shoot/Flower actions and OpMode lifecycle for the autos
├── autos/BlueAutoLeft.java           @Autonomous: rear-wall start; poses, Paths and buildAuto() sequence
├── autos/BlueAutoRight_EXPERIMENTAL.java
│                                     @Autonomous: audience-wall start, directly across from Left
├── autos/RedAutoLeft.java            BlueAutoLeft rotated 180° about the field centre
├── autos/RedAutoRight_EXPERIMENTAL.java
│                                     BlueAutoRight_EXPERIMENTAL rotated 180° about the field centre
├── autos/actions/                    Roadrunner-style Action: sequential/follow/sleep/waitUntil/turnTo/instant
├── opmode/BasicLocalizer.java
├── opmode/ExampleAuto.java           Pedro Ivy command example (not previewed by PathViewer)
├── opmode/LimelightAimTest.java      Hold right bumper to center a ball
├── opmode/MotorSpeedTest.java        Single-motor bench test
├── opmode/Teleop.java
├── opmode/TestAndZero.java
├── pedro/Constants.java
├── pedro/OpModeStorage.java          Carries the auto end pose into teleop
├── pedro/Tuning.java
├── pedro/procedures/                 Pedro autotune procedures
├── vision/Limelight.java
├── vision/LimelightCamera.java       Limelight 3A wrapper. Pure data, never touches the follower.
├── vision/TargetLock.java            Tracks a selected detection across frames

PathViewer/                           Desktop path preview (MeepMeep equivalent): ./gradlew :PathViewer:run
└── src/main/java/org/firstinspires/ftc/teamcode/pathviewer/
    ├── PathViewer.java               Window, playback, step list, checks, sim knobs
    ├── Auto.java                     Finds every TeamCode @Autonomous and flattens its buildAuto() tree
    ├── FieldPanel.java               Field, path and robot rendering
    ├── FieldMap.java                 BIOBUZZ field elements from the Competition Manual (rotatable)
    ├── Timeline.java                 Time-parameterises the real Pedro paths (estimated profile)
    ├── PathChecks.java               Continuity, field-element collision and G304 start-rule warnings
    └── SimSettings.java              Viewer-only speed/footprint estimates
```

Each autonomous is one OpMode in `autos/`. It has a public no-argument method (by convention
`buildAuto()`) that returns its whole sequence as an `Action`, built from `autos/actions/Actions`.
`start()` builds that action and `loop()` calls `action.run(follower)` until it returns false.
PathViewer runs with TeamCode's compiled classes and the RobotCore, AIMLib and Pedro Ivy jars on its classpath. For every
`@Autonomous` it finds, it constructs the OpMode (without calling `init()`, so there is no
hardware), calls the `Action`-returning method, and simulates the tree. There is nothing to register.
Consequences:
- `autos/actions` must use only Pedro core, never the FTC SDK or `Settings`.
- Field initialisers in an auto must not touch hardware. Hardware is set up in `init()`, including
  `Subsystems` objects such as `ScoringAssembly`.
- `instant(...)` takes a lambda that is not run while the tree is built. Write
  `() -> intake.start()`, not `intake::start`, which dereferences the null field early.
- Custom `Action` classes run on the robot, but the viewer flags them as not simulated.

Dependency direction is strictly one way: `opmode` -> `vision` -> `Settings`, and
`pedro` -> `Settings`. Neither `Settings` nor the vision data classes may import an OpMode.
The vision data classes report measurements and the OpMode decides how to use them.

## Rules

**Verify library APIs against the real sources, never from memory.** Pedro 3.0 is a rewrite and
differs sharply from 2.x — `Follower` is constructed `(Localizer, Drivetrain, Algorithm)`, config is
`ConfigVar`/`Configuration` lambdas, and `FollowerConstants`/`setConstants` no longer exist. To
check a signature:

```sh
# revhub and tuning ship sources in the Gradle cache
find ~/.gradle/caches -ipath "*pedropathing*" -name "*-sources.jar"
# core does not; pull it from Maven Central
curl -sSLO https://repo1.maven.org/maven2/com/pedropathing/core/3.0.0/core-3.0.0-sources.jar
```

**`ConfigInfo` is the single source of truth for anything robot-dependent.** Hardware names,
directions, offsets and tuner output live there and nowhere else. `Constants.java` contains no
numeric or string literals — it only wires `ConfigInfo` into Pedro configs.

**Placeholder discipline cuts both ways.** `ConfigInfo.PLACEHOLDER` marks a *measurement that
cannot exist until the robot is physically built* — pod offsets, achievable velocities, braking
behaviour. Anything with a sensible convention gets a real value instead: config names, the standard
mecanum motor directions, pod type, driver preferences. Do not scatter placeholders over things that
can simply be set.

Equally, never invent a plausible-looking number in place of a real measurement. Pedro marks all 17
Foresight parameters `ConfigVar.required()` with no fallback and publishes no starting values, so
there is nothing legitimate to put there until ForesightTuner runs.

Note that `Foresight`'s constructor eagerly calls `naturalForwardDeceleration.get()`, so these
`ConfigVar`s cannot simply be left unset — doing so throws at `Constants.create()` and breaks
teleop init, not just autonomous.

**Comment sparingly.** Explain why, not what. No comment restating the code beside it.

**Ask before inventing subsystems.** This is a starter repo; do not scaffold mechanisms, autonomous
routines, or hardware that has not been described.

## Keep these current

These documentation updates are part of the work — include applicable updates in the same commit.

1. **Append to `docs/PROGRESS.md`** after any substantive change: what changed, why, what was
   verified, and what is still a placeholder. Newest entry at the top.
2. **Update the Architecture tree above** whenever a package or top-level file is added, removed, or
   repurposed, so it never drifts from the filesystem.
3. **Update the placeholder status table** in the latest `docs/PROGRESS.md` entry whenever a tuner is
   run or a measurement is filled in, so it is always clear what is still unmeasured.
4. **When adding an action type to `autos/actions`, teach `PathViewer/Auto.flatten` and
   `Timeline` to simulate it**, or the viewer will flag it as not simulated.
5. **Keep `PathViewer/FieldMap.java` in step with the Competition Manual.** Re-check it when a new
   Team Update changes field dimensions or element placement, and update the version cited in its
   header.
6. **Keep `CLAUDE.md` pointing here** so Claude reads the same repository guidance. Maintain shared
   rules in this file rather than duplicating them in `CLAUDE.md`.

If you add a new kind of artefact that future agents will need to keep in step — another doc, a
generated file, a config that must mirror the hardware — add it to this list rather than assuming
the next agent will notice.

Keep the [Pinpoint debugging report](docs/PINPOINT_DEBUGGING.md), diagnostic OpModes and
[CSV analyzer](tools/analyze_pinpoint.py) in sync if the diagnostic controls or CSV fields change.
