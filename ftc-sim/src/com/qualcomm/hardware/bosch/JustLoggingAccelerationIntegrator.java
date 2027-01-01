package com.qualcomm.hardware.bosch;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class JustLoggingAccelerationIntegrator implements com.qualcomm.hardware.bosch.BNO055IMU.AccelerationIntegrator {
    protected JustLoggingAccelerationIntegrator(Placeholder none) { }
    public JustLoggingAccelerationIntegrator() { throw new NotInSimulatorException("JustLoggingAccelerationIntegrator"); }
    public void initialize(com.qualcomm.hardware.bosch.BNO055IMU.Parameters arg0, org.firstinspires.ftc.robotcore.external.navigation.Position arg1, org.firstinspires.ftc.robotcore.external.navigation.Velocity arg2) { throw new NotInSimulatorException("JustLoggingAccelerationIntegrator.initialize()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Position getPosition() { throw new NotInSimulatorException("JustLoggingAccelerationIntegrator.getPosition()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Velocity getVelocity() { throw new NotInSimulatorException("JustLoggingAccelerationIntegrator.getVelocity()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Acceleration getAcceleration() { throw new NotInSimulatorException("JustLoggingAccelerationIntegrator.getAcceleration()"); }
    public void update(org.firstinspires.ftc.robotcore.external.navigation.Acceleration arg0) { throw new NotInSimulatorException("JustLoggingAccelerationIntegrator.update()"); }
}
