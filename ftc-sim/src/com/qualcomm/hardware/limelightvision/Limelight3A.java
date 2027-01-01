package com.qualcomm.hardware.limelightvision;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class Limelight3A implements com.qualcomm.robotcore.hardware.HardwareDevice {
    protected Limelight3A(Placeholder none) { }
    public void start() { throw new NotInSimulatorException("Limelight3A.start()"); }
    public void pause() { throw new NotInSimulatorException("Limelight3A.pause()"); }
    public void stop() { throw new NotInSimulatorException("Limelight3A.stop()"); }
    public boolean isRunning() { throw new NotInSimulatorException("Limelight3A.isRunning()"); }
    public void setPollRateHz(int arg0) { throw new NotInSimulatorException("Limelight3A.setPollRateHz()"); }
    public long getTimeSinceLastUpdate() { throw new NotInSimulatorException("Limelight3A.getTimeSinceLastUpdate()"); }
    public boolean isConnected() { throw new NotInSimulatorException("Limelight3A.isConnected()"); }
    public com.qualcomm.hardware.limelightvision.LLResult getLatestResult() { throw new NotInSimulatorException("Limelight3A.getLatestResult()"); }
    public com.qualcomm.hardware.limelightvision.LLStatus getStatus() { throw new NotInSimulatorException("Limelight3A.getStatus()"); }
    public boolean reloadPipeline() { throw new NotInSimulatorException("Limelight3A.reloadPipeline()"); }
    public boolean pipelineSwitch(int arg0) { throw new NotInSimulatorException("Limelight3A.pipelineSwitch()"); }
    public boolean captureSnapshot(java.lang.String arg0) { throw new NotInSimulatorException("Limelight3A.captureSnapshot()"); }
    public boolean deleteSnapshots() { throw new NotInSimulatorException("Limelight3A.deleteSnapshots()"); }
    public boolean deleteSnapshot(java.lang.String arg0) { throw new NotInSimulatorException("Limelight3A.deleteSnapshot()"); }
    public boolean updatePythonInputs(double arg0, double arg1, double arg2, double arg3, double arg4, double arg5, double arg6, double arg7) { throw new NotInSimulatorException("Limelight3A.updatePythonInputs()"); }
    public boolean updatePythonInputs(double[] arg0) { throw new NotInSimulatorException("Limelight3A.updatePythonInputs()"); }
    public boolean updateRobotOrientation(double arg0) { throw new NotInSimulatorException("Limelight3A.updateRobotOrientation()"); }
    public boolean uploadPipeline(java.lang.String arg0, java.lang.Integer arg1) { throw new NotInSimulatorException("Limelight3A.uploadPipeline()"); }
    public boolean uploadPython(java.lang.String arg0, java.lang.Integer arg1) { throw new NotInSimulatorException("Limelight3A.uploadPython()"); }
    public com.qualcomm.hardware.limelightvision.LLResultTypes.CalibrationResult getCalDefault() { throw new NotInSimulatorException("Limelight3A.getCalDefault()"); }
    public com.qualcomm.hardware.limelightvision.LLResultTypes.CalibrationResult getCalFile() { throw new NotInSimulatorException("Limelight3A.getCalFile()"); }
    public com.qualcomm.hardware.limelightvision.LLResultTypes.CalibrationResult getCalEEPROM() { throw new NotInSimulatorException("Limelight3A.getCalEEPROM()"); }
    public com.qualcomm.hardware.limelightvision.LLResultTypes.CalibrationResult getCalLatest() { throw new NotInSimulatorException("Limelight3A.getCalLatest()"); }
    public void shutdown() { throw new NotInSimulatorException("Limelight3A.shutdown()"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("Limelight3A.getManufacturer()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("Limelight3A.getDeviceName()"); }
    public java.lang.String getConnectionInfo() { throw new NotInSimulatorException("Limelight3A.getConnectionInfo()"); }
    public int getVersion() { throw new NotInSimulatorException("Limelight3A.getVersion()"); }
    public void resetDeviceConfigurationForOpMode() { throw new NotInSimulatorException("Limelight3A.resetDeviceConfigurationForOpMode()"); }
    public void close() { throw new NotInSimulatorException("Limelight3A.close()"); }
}
