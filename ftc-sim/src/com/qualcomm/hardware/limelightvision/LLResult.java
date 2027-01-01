package com.qualcomm.hardware.limelightvision;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class LLResult {
    protected LLResult(Placeholder none) { }
    public long getControlHubTimeStamp() { throw new NotInSimulatorException("LLResult.getControlHubTimeStamp()"); }
    public long getControlHubTimeStampNanos() { throw new NotInSimulatorException("LLResult.getControlHubTimeStampNanos()"); }
    public long getStaleness() { throw new NotInSimulatorException("LLResult.getStaleness()"); }
    public java.util.List<com.qualcomm.hardware.limelightvision.LLResultTypes.BarcodeResult> getBarcodeResults() { throw new NotInSimulatorException("LLResult.getBarcodeResults()"); }
    public java.util.List<com.qualcomm.hardware.limelightvision.LLResultTypes.ClassifierResult> getClassifierResults() { throw new NotInSimulatorException("LLResult.getClassifierResults()"); }
    public java.util.List<com.qualcomm.hardware.limelightvision.LLResultTypes.DetectorResult> getDetectorResults() { throw new NotInSimulatorException("LLResult.getDetectorResults()"); }
    public java.util.List<com.qualcomm.hardware.limelightvision.LLResultTypes.FiducialResult> getFiducialResults() { throw new NotInSimulatorException("LLResult.getFiducialResults()"); }
    public java.util.List<com.qualcomm.hardware.limelightvision.LLResultTypes.ColorResult> getColorResults() { throw new NotInSimulatorException("LLResult.getColorResults()"); }
    public double getFocusMetric() { throw new NotInSimulatorException("LLResult.getFocusMetric()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getBotpose() { throw new NotInSimulatorException("LLResult.getBotpose()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getBotpose_MT2() { throw new NotInSimulatorException("LLResult.getBotpose_MT2()"); }
    public double[] getStddevMt1() { throw new NotInSimulatorException("LLResult.getStddevMt1()"); }
    public double[] getStddevMt2() { throw new NotInSimulatorException("LLResult.getStddevMt2()"); }
    public int getBotposeTagCount() { throw new NotInSimulatorException("LLResult.getBotposeTagCount()"); }
    public double getBotposeSpan() { throw new NotInSimulatorException("LLResult.getBotposeSpan()"); }
    public double getBotposeAvgDist() { throw new NotInSimulatorException("LLResult.getBotposeAvgDist()"); }
    public double getBotposeAvgArea() { throw new NotInSimulatorException("LLResult.getBotposeAvgArea()"); }
    public double[] getPythonOutput() { throw new NotInSimulatorException("LLResult.getPythonOutput()"); }
    public double getCaptureLatency() { throw new NotInSimulatorException("LLResult.getCaptureLatency()"); }
    public java.lang.String getPipelineType() { throw new NotInSimulatorException("LLResult.getPipelineType()"); }
    public double getTx() { throw new NotInSimulatorException("LLResult.getTx()"); }
    public double getTy() { throw new NotInSimulatorException("LLResult.getTy()"); }
    public double getTxNC() { throw new NotInSimulatorException("LLResult.getTxNC()"); }
    public double getTyNC() { throw new NotInSimulatorException("LLResult.getTyNC()"); }
    public double getTa() { throw new NotInSimulatorException("LLResult.getTa()"); }
    public int getPipelineIndex() { throw new NotInSimulatorException("LLResult.getPipelineIndex()"); }
    public double getTargetingLatency() { throw new NotInSimulatorException("LLResult.getTargetingLatency()"); }
    public double getTimestamp() { throw new NotInSimulatorException("LLResult.getTimestamp()"); }
    public boolean isValid() { throw new NotInSimulatorException("LLResult.isValid()"); }
    public double getParseLatency() { throw new NotInSimulatorException("LLResult.getParseLatency()"); }
    protected static org.firstinspires.ftc.robotcore.external.navigation.Pose3D createPose3DRobot(double[] arg0) { throw new NotInSimulatorException("LLResult.createPose3DRobot()"); }
}
