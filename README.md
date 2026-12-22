# Rookie Route Sandbox

A free desktop app for trying out FTC (FIRST Tech Challenge) robot code without a robot. Write Java, press INIT and START on the Driver Station, and drive a 3D robot around the field.

This is an early version. It has three ready-made robots: one that takes in balls and launches them into a tipping goal, one with an arm and a claw that can grab and stack blocks, and a simple tank-drive robot. Building your own robot comes later.

## What works

- `DcMotor` and `DcMotorEx` with encoders, run modes, velocity and PIDF, `Servo`, `CRServo`, `IMU`, distance, color and touch sensors, `ElapsedTime`, `telemetry`, `gamepad1` and `gamepad2`. Other parts of the SDK say "not in the simulator yet".
- `LinearOpMode` and `OpMode`, several files in a project, and a robot configuration with your own names.
- The editor suggests code as you type, like Android Studio. Enter or Tab takes a suggestion, Escape closes the list, and Ctrl+Space opens it.
- History keeps older versions of your code, shows what changed, and brings one back.
- Your keyboard is gamepad 1. A real gamepad works too: the first one is gamepad 1 and the second is gamepad 2. Start + A or Start + B switches them, as on a real Driver Station.

## Run it

Unzip the download and open **Rookie Route Sandbox.exe**. There is nothing to install, and it works without internet. It needs 64-bit Windows 10 or 11.

The first time, Windows may say "Windows protected your PC", because the app isn't signed. If you downloaded it from this page, click **More info**, then **Run anyway**.

Your projects are ordinary folders in `Documents\Rookie Route Sandbox`. The `.java` file in each one can be copied into Android Studio. To share a project, send its folder.

Student code is a normal program: it can open and change files on your computer. The app asks before it runs a project that wasn't made on your computer.

**Speed test.exe** checks whether your computer draws the app smoothly. It takes about 45 seconds.

## Build it

You need a Java 17 JDK.

    gradlew :app:run            start the app
    gradlew check               run every test (a window opens for a few seconds)
    gradlew :app:download       make the zip, in app/build/distributions
    gradlew :app:screenshots    save pictures of the window, in app/build/screenshots

- `ftc-sim`: the simulated FTC library. Same packages, classes and methods as the real SDK, for the parts it covers.
- `sim`: the robot, its clock, and compiling and running student code in a Java process of its own.
- `app`: the window, editor, 3D view and Driver Station.

## License

MIT, see [LICENSE](LICENSE). Work by others is listed in [THIRD-PARTY-NOTICES.txt](THIRD-PARTY-NOTICES.txt).

The launcher robot's hardware names match goBILDA's 2026-27 StarterBot program, which is included as a test. Not made or endorsed by goBILDA or *FIRST*.
