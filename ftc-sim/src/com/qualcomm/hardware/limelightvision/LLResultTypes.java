package com.qualcomm.hardware.limelightvision;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class LLResultTypes {
    protected LLResultTypes(Placeholder none) { }
    public LLResultTypes() { throw new NotInSimulatorException("LLResultTypes"); }
    public static class CalibrationResult {
        protected CalibrationResult(Placeholder none) { }
        public CalibrationResult() { throw new NotInSimulatorException("LLResultTypes.CalibrationResult"); }
        public CalibrationResult(java.lang.String arg0, double arg1, double arg2, double arg3, double[] arg4, double[] arg5) { throw new NotInSimulatorException("LLResultTypes.CalibrationResult"); }
        public boolean isValid() { throw new NotInSimulatorException("LLResultTypes.CalibrationResult.isValid()"); }
        public java.lang.String getDisplayName() { throw new NotInSimulatorException("LLResultTypes.CalibrationResult.getDisplayName()"); }
        public double getResX() { throw new NotInSimulatorException("LLResultTypes.CalibrationResult.getResX()"); }
        public double getResY() { throw new NotInSimulatorException("LLResultTypes.CalibrationResult.getResY()"); }
        public double getReprojectionError() { throw new NotInSimulatorException("LLResultTypes.CalibrationResult.getReprojectionError()"); }
        public double[] getCamMatVector() { throw new NotInSimulatorException("LLResultTypes.CalibrationResult.getCamMatVector()"); }
        public double[] getDistortionCoefficients() { throw new NotInSimulatorException("LLResultTypes.CalibrationResult.getDistortionCoefficients()"); }
    }
    public static class ColorResult {
        protected ColorResult(Placeholder none) { }
        public java.util.List<java.util.List<java.lang.Double>> getTargetCorners() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetCorners()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getCameraPoseTargetSpace() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getCameraPoseTargetSpace()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getRobotPoseFieldSpace() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getRobotPoseFieldSpace()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getRobotPoseTargetSpace() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getRobotPoseTargetSpace()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getTargetPoseCameraSpace() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetPoseCameraSpace()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getTargetPoseRobotSpace() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetPoseRobotSpace()"); }
        public double getTargetArea() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetArea()"); }
        public double getTargetXPixels() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetXPixels()"); }
        public double getTargetYPixels() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetYPixels()"); }
        public double getTargetXDegrees() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetXDegrees()"); }
        public double getTargetYDegrees() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetYDegrees()"); }
        public double getTargetXDegreesNoCrosshair() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetXDegreesNoCrosshair()"); }
        public double getTargetYDegreesNoCrosshair() { throw new NotInSimulatorException("LLResultTypes.ColorResult.getTargetYDegreesNoCrosshair()"); }
    }
    public static class FiducialResult {
        protected FiducialResult(Placeholder none) { }
        public int getFiducialId() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getFiducialId()"); }
        public java.lang.String getFamily() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getFamily()"); }
        public java.util.List<java.util.List<java.lang.Double>> getTargetCorners() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetCorners()"); }
        public double getSkew() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getSkew()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getCameraPoseTargetSpace() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getCameraPoseTargetSpace()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getRobotPoseFieldSpace() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getRobotPoseFieldSpace()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getRobotPoseTargetSpace() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getRobotPoseTargetSpace()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getTargetPoseCameraSpace() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetPoseCameraSpace()"); }
        public org.firstinspires.ftc.robotcore.external.navigation.Pose3D getTargetPoseRobotSpace() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetPoseRobotSpace()"); }
        public double getTargetArea() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetArea()"); }
        public double getTargetXPixels() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetXPixels()"); }
        public double getTargetYPixels() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetYPixels()"); }
        public double getTargetXDegrees() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetXDegrees()"); }
        public double getTargetYDegrees() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetYDegrees()"); }
        public double getTargetXDegreesNoCrosshair() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetXDegreesNoCrosshair()"); }
        public double getTargetYDegreesNoCrosshair() { throw new NotInSimulatorException("LLResultTypes.FiducialResult.getTargetYDegreesNoCrosshair()"); }
    }
    public static class DetectorResult {
        protected DetectorResult(Placeholder none) { }
        public java.lang.String getClassName() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getClassName()"); }
        public int getClassId() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getClassId()"); }
        public double getConfidence() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getConfidence()"); }
        public java.util.List<java.util.List<java.lang.Double>> getTargetCorners() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getTargetCorners()"); }
        public double getTargetArea() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getTargetArea()"); }
        public double getTargetXPixels() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getTargetXPixels()"); }
        public double getTargetYPixels() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getTargetYPixels()"); }
        public double getTargetXDegrees() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getTargetXDegrees()"); }
        public double getTargetYDegrees() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getTargetYDegrees()"); }
        public double getTargetXDegreesNoCrosshair() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getTargetXDegreesNoCrosshair()"); }
        public double getTargetYDegreesNoCrosshair() { throw new NotInSimulatorException("LLResultTypes.DetectorResult.getTargetYDegreesNoCrosshair()"); }
    }
    public static class ClassifierResult {
        protected ClassifierResult(Placeholder none) { }
        public java.lang.String getClassName() { throw new NotInSimulatorException("LLResultTypes.ClassifierResult.getClassName()"); }
        public int getClassId() { throw new NotInSimulatorException("LLResultTypes.ClassifierResult.getClassId()"); }
        public double getConfidence() { throw new NotInSimulatorException("LLResultTypes.ClassifierResult.getConfidence()"); }
    }
    public static class BarcodeResult {
        protected BarcodeResult(Placeholder none) { }
        public java.lang.String getFamily() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getFamily()"); }
        public java.lang.String getData() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getData()"); }
        public double getTargetXPixels() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getTargetXPixels()"); }
        public double getTargetYPixels() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getTargetYPixels()"); }
        public double getTargetXDegrees() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getTargetXDegrees()"); }
        public double getTargetYDegrees() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getTargetYDegrees()"); }
        public double getTargetXDegreesNoCrosshair() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getTargetXDegreesNoCrosshair()"); }
        public double getTargetYDegreesNoCrosshair() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getTargetYDegreesNoCrosshair()"); }
        public double getTargetArea() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getTargetArea()"); }
        public java.util.List<java.util.List<java.lang.Double>> getTargetCorners() { throw new NotInSimulatorException("LLResultTypes.BarcodeResult.getTargetCorners()"); }
    }
}
