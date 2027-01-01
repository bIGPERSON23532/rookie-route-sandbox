package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface OrientationSensor {
    java.util.Set<org.firstinspires.ftc.robotcore.external.navigation.Axis> getAngularOrientationAxes();
    org.firstinspires.ftc.robotcore.external.navigation.Orientation getAngularOrientation(org.firstinspires.ftc.robotcore.external.navigation.AxesReference arg0, org.firstinspires.ftc.robotcore.external.navigation.AxesOrder arg1, org.firstinspires.ftc.robotcore.external.navigation.AngleUnit arg2);
}
