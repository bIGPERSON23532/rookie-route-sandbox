# Rookie Route Sandbox

A free desktop app for trying out FTC (FIRST Tech Challenge) robot code without a robot. Write Java, press INIT and START on the Driver Station, and drive a 3D robot around the field.

You can play a whole BIOBUZZ™ match with your robot alone, on a field with the official sizes, or practice on two simpler fields. There are four ready-made robots: a launcher, a launcher with a lift and claw, an arm robot and a simple tank-drive robot. Sizes, wheels, motors, gears, ports and names can be changed.

## What works

- **Match:** 30 seconds of AUTO, the transition and two minutes of TELEOP, with a live score that says what every point is for, ranking points and warnings about rules. Red or blue. Press N to enter a NECTAR. Practice mode has no clock, and you can drag the robot and the pieces.
- **Debugger:** breakpoints with conditions, stepping, and changing a value while the match stands still.
- **Runs:** tries an autonomous up to 1,000 times with a slightly different start, battery, grip and ball weight, and shows what happens how often. It can also try ranges of your `@Config` values, and save checks such as "at least 24 points in 95 of 100 runs".
- **Logs:** opens WPILOG, RLOG and CSV files from a real robot, and plays them as a ghost beside the simulated one. Runs can be saved for AdvantageScope.
- **Camera:** your own `VisionProcessor` and EasyOpenCV pipelines get pictures of the 3D field, with real OpenCV. Your computer's camera works too, if you allow it in the settings. Nothing is recorded or sent.
- **Tuning:** change `@Config` values while the program runs, graph motors and telemetry, and look back at a run on the timeline.
- Pedro Pathing 3.0.2 and FTC Dashboard's `@Config`, telemetry and field drawings.
- Packages, renaming a method or variable everywhere, finding where something is used, and projects as zips that the sandbox on rookieroute.org opens too.
- `DcMotor` and `DcMotorEx` with encoders, run modes, velocity and PIDF, `Servo`, `CRServo`, `IMU`, distance, color and touch sensors, the goBILDA Pinpoint, a webcam that finds AprilTags and colors and shows what it sees, `ElapsedTime`, `telemetry`, `gamepad1` and `gamepad2`. All of the SDK's sample programs compile. Parts that aren't simulated say "not in the simulator yet" when a program uses them.
- `LinearOpMode` and `OpMode`, several files in a project, and a robot configuration with your own names.
- The editor suggests code as you type, like Android Studio. Enter or Tab takes a suggestion, Escape closes the list, and Ctrl+Space opens it.
- History keeps older versions of your code, shows what changed, and brings one back.
- Your keyboard is gamepad 1. A real gamepad works too: the first one is gamepad 1 and the second is gamepad 2. Start + A or Start + B switches them, as on a real Driver Station.

## Run it

Unzip the download and open **Rookie Route Sandbox.exe**. There is nothing to install, and it works without internet. It needs 64-bit Windows 10 or 11.

The first time, Windows may say "Windows protected your PC", because the app isn't signed. If you downloaded it from this page, click **More info**, then **Run anyway**.

Your projects are ordinary folders in `Documents\Rookie Route Sandbox`. The `.java` file in each one can be copied into Android Studio. To share a project, save it as a zip.

Student code is a normal program: it can open and change files on your computer. The app asks before it runs a project that wasn't made on your computer.

**Check autos.exe** tries a project's saved checks without a window, for example after every change: `"Check autos.exe" "path\to\project" --runs 200`. It ends with 0 if they all hold, 1 if one doesn't, and 2 if it couldn't try.

**Speed test.exe** checks whether your computer draws the app smoothly. It takes about a minute.

## Build it

You need a Java 17 JDK.

    gradlew :app:run            start the app
    gradlew check               run every test (a window opens for a few seconds)
    gradlew :app:download       make the zip, in app/build/distributions
    gradlew :app:screenshots    save pictures of the window, in app/build/screenshots

- `ftc-sim`: the simulated FTC library. Same packages, classes and methods as the real SDK, for the parts it covers.
- `game`: the BIOBUZZ field's sizes, its scoring and rules. What FIRST doesn't publish, such as how much a ball weighs, is an estimate in `estimates.properties`.
- `vision-sim`: the camera's pictures, and OpenCV.
- `team-libs`: Pedro Pathing and FTC Dashboard.
- `sim`: the robot, its clock, and compiling and running student code in a Java process of its own.
- `app`: the window, editor, 3D view and Driver Station.

## License

MIT, see [LICENSE](LICENSE). Work by others is listed in [THIRD-PARTY-NOTICES.txt](THIRD-PARTY-NOTICES.txt).

The launcher robot's hardware names match goBILDA's 2026-27 StarterBot program, which is included as a test. Not made or endorsed by goBILDA.

FIRST®, FIRST® Robotics Competition, and FIRST® Tech Challenge, are registered trademarks of FIRST® (www.firstinspires.org) which is not overseeing, involved with, or responsible for this activity, product, or service.
