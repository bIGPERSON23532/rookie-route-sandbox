package com.qualcomm.hardware.lynx;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class LynxModule extends com.qualcomm.hardware.lynx.LynxCommExceptionHandler implements com.qualcomm.hardware.lynx.LynxModuleIntf, com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier, com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.Callback, com.qualcomm.robotcore.hardware.Blinker, com.qualcomm.robotcore.hardware.VisuallyIdentifiableHardwareDevice {
    public static final java.lang.String TAG = "LynxModule";
    public static com.qualcomm.hardware.lynx.LynxModule.BlinkerPolicy blinkerPolicy;
    protected static final int msInitialContact = 500;
    protected static final int msKeepAliveTimeout = 2500;
    protected static final byte moduleStatusPersistentBits = (byte)0x1c;
    protected final java.lang.Object addrAndSerialLock;
    protected int moduleAddress;
    protected java.util.concurrent.atomic.AtomicInteger nextMessageNumber;
    protected boolean isParent;
    protected volatile boolean isSystemSynthetic;
    protected volatile boolean isUserModule;
    protected int systemOperationCounter;
    protected boolean isEngaged;
    protected final java.lang.Object engagementLock;
    protected volatile boolean isOpen;
    protected volatile boolean isNotResponding;
    protected final java.lang.Object startStopLock;
    protected final java.lang.Object i2cLock;
    protected java.util.ArrayList<com.qualcomm.robotcore.hardware.Blinker.Step> currentSteps;
    protected java.util.Deque<java.util.ArrayList<com.qualcomm.robotcore.hardware.Blinker.Step>> previousSteps;
    protected boolean isVisuallyIdentifying;
    protected java.util.concurrent.ScheduledExecutorService executor;
    protected java.util.concurrent.Future<?> pingFuture;
    protected final java.lang.Object pingFutureLock;
    protected java.util.concurrent.Future<?> moduleStatusFuture;
    protected boolean attentionRequiredPreviously;
    protected int previousModuleStatus;
    protected final java.lang.Object moduleStatusLock;
    protected boolean ftdiResetWatchdogActive;
    protected boolean ftdiResetWatchdogActiveWhenEngaged;
    protected final java.lang.Object bulkCachingLock;
    protected com.qualcomm.hardware.lynx.LynxModule.BulkCachingMode bulkCachingMode;
    protected com.qualcomm.hardware.lynx.LynxModule.BulkData lastBulkData;
    protected LynxModule(Placeholder none) { super((Placeholder) null); addrAndSerialLock = null; engagementLock = null; startStopLock = null; i2cLock = null; pingFutureLock = null; moduleStatusLock = null; bulkCachingLock = null; }
    protected java.lang.String getTag() { throw new NotInSimulatorException("LynxModule.getTag()"); }
    public void close() { throw new NotInSimulatorException("LynxModule.close()"); }
    public boolean isOpen() { throw new NotInSimulatorException("LynxModule.isOpen()"); }
    public boolean isUserModule() { throw new NotInSimulatorException("LynxModule.isUserModule()"); }
    public void setUserModule(boolean arg0) { throw new NotInSimulatorException("LynxModule.setUserModule()"); }
    public boolean isSystemSynthetic() { throw new NotInSimulatorException("LynxModule.isSystemSynthetic()"); }
    public void setSystemSynthetic(boolean arg0) { throw new NotInSimulatorException("LynxModule.setSystemSynthetic()"); }
    public int getRevProductNumber() { throw new NotInSimulatorException("LynxModule.getRevProductNumber()"); }
    public int getModuleAddress() { throw new NotInSimulatorException("LynxModule.getModuleAddress()"); }
    public void setNewModuleAddress(int arg0) { throw new NotInSimulatorException("LynxModule.setNewModuleAddress()"); }
    protected byte getNewMessageNumber() { throw new NotInSimulatorException("LynxModule.getNewMessageNumber()"); }
    public void setAttentionRequired(boolean arg0) { throw new NotInSimulatorException("LynxModule.setAttentionRequired()"); }
    protected void noteDatagramReceived() { throw new NotInSimulatorException("LynxModule.noteDatagramReceived()"); }
    public void noteNotResponding() { throw new NotInSimulatorException("LynxModule.noteNotResponding()"); }
    public boolean isNotResponding() { throw new NotInSimulatorException("LynxModule.isNotResponding()"); }
    protected void warnIfClosed() { throw new NotInSimulatorException("LynxModule.warnIfClosed()"); }
    protected void stopAttentionRequired() { throw new NotInSimulatorException("LynxModule.stopAttentionRequired()"); }
    protected void sendGetModuleStatusAndProcessResponse(boolean arg0) { throw new NotInSimulatorException("LynxModule.sendGetModuleStatusAndProcessResponse()"); }
    protected void forgetLastKnown() { throw new NotInSimulatorException("LynxModule.forgetLastKnown()"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("LynxModule.getManufacturer()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("LynxModule.getDeviceName()"); }
    public java.lang.String getFirmwareVersionString() { throw new NotInSimulatorException("LynxModule.getFirmwareVersionString()"); }
    public java.lang.String getNullableFirmwareVersionString() { throw new NotInSimulatorException("LynxModule.getNullableFirmwareVersionString()"); }
    public java.lang.String getConnectionInfo() { throw new NotInSimulatorException("LynxModule.getConnectionInfo()"); }
    public int getVersion() { throw new NotInSimulatorException("LynxModule.getVersion()"); }
    public void resetDeviceConfigurationForOpMode() { throw new NotInSimulatorException("LynxModule.resetDeviceConfigurationForOpMode()"); }
    public java.util.List<java.lang.String> getGlobalWarnings() { throw new NotInSimulatorException("LynxModule.getGlobalWarnings()"); }
    public static java.lang.String getHealthStatusWarningMessage(com.qualcomm.robotcore.hardware.HardwareDeviceHealth arg0) { throw new NotInSimulatorException("LynxModule.getHealthStatusWarningMessage()"); }
    public com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.ARMINGSTATE getArmingState() { throw new NotInSimulatorException("LynxModule.getArmingState()"); }
    public void registerCallback(com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.Callback arg0, boolean arg1) { throw new NotInSimulatorException("LynxModule.registerCallback()"); }
    public void unregisterCallback(com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.Callback arg0) { throw new NotInSimulatorException("LynxModule.unregisterCallback()"); }
    public void onModuleStateChange(com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier arg0, com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.ARMINGSTATE arg1) { throw new NotInSimulatorException("LynxModule.onModuleStateChange()"); }
    public void engage() { throw new NotInSimulatorException("LynxModule.engage()"); }
    public void disengage() { throw new NotInSimulatorException("LynxModule.disengage()"); }
    public boolean isEngaged() { throw new NotInSimulatorException("LynxModule.isEngaged()"); }
    public void visuallyIdentify(boolean arg0) { throw new NotInSimulatorException("LynxModule.visuallyIdentify()"); }
    public int getBlinkerPatternMaxLength() { throw new NotInSimulatorException("LynxModule.getBlinkerPatternMaxLength()"); }
    public void setConstant(int arg0) { throw new NotInSimulatorException("LynxModule.setConstant()"); }
    public void stopBlinking() { throw new NotInSimulatorException("LynxModule.stopBlinking()"); }
    public void setPattern(java.util.Collection<com.qualcomm.robotcore.hardware.Blinker.Step> arg0) { throw new NotInSimulatorException("LynxModule.setPattern()"); }
    public java.util.Collection<com.qualcomm.robotcore.hardware.Blinker.Step> getPattern() { throw new NotInSimulatorException("LynxModule.getPattern()"); }
    protected void resendCurrentPattern() { throw new NotInSimulatorException("LynxModule.resendCurrentPattern()"); }
    public void pushPattern(java.util.Collection<com.qualcomm.robotcore.hardware.Blinker.Step> arg0) { throw new NotInSimulatorException("LynxModule.pushPattern()"); }
    protected void internalPushPattern(java.util.Collection<com.qualcomm.robotcore.hardware.Blinker.Step> arg0) { throw new NotInSimulatorException("LynxModule.internalPushPattern()"); }
    public boolean patternStackNotEmpty() { throw new NotInSimulatorException("LynxModule.patternStackNotEmpty()"); }
    public boolean popPattern() { throw new NotInSimulatorException("LynxModule.popPattern()"); }
    public boolean isParent() { throw new NotInSimulatorException("LynxModule.isParent()"); }
    protected void initializeLEDS() { throw new NotInSimulatorException("LynxModule.initializeLEDS()"); }
    protected void ping() { throw new NotInSimulatorException("LynxModule.ping()"); }
    protected int getMsModulePingInterval() { throw new NotInSimulatorException("LynxModule.getMsModulePingInterval()"); }
    protected void startPingTimer() { throw new NotInSimulatorException("LynxModule.startPingTimer()"); }
    protected void stopPingTimer(boolean arg0) { throw new NotInSimulatorException("LynxModule.stopPingTimer()"); }
    protected void startFtdiResetWatchdog() { throw new NotInSimulatorException("LynxModule.startFtdiResetWatchdog()"); }
    protected void stopFtdiResetWatchdog() { throw new NotInSimulatorException("LynxModule.stopFtdiResetWatchdog()"); }
    protected void stopFtdiResetWatchdog(boolean arg0) { throw new NotInSimulatorException("LynxModule.stopFtdiResetWatchdog()"); }
    protected void setFtdiResetWatchdog(boolean arg0) { throw new NotInSimulatorException("LynxModule.setFtdiResetWatchdog()"); }
    protected void startExecutor() { throw new NotInSimulatorException("LynxModule.startExecutor()"); }
    protected void stopExecutor() { throw new NotInSimulatorException("LynxModule.stopExecutor()"); }
    public com.qualcomm.hardware.lynx.LynxModule.BulkData getBulkData() { throw new NotInSimulatorException("LynxModule.getBulkData()"); }
    public com.qualcomm.hardware.lynx.LynxModule.BulkCachingMode getBulkCachingMode() { throw new NotInSimulatorException("LynxModule.getBulkCachingMode()"); }
    public void setBulkCachingMode(com.qualcomm.hardware.lynx.LynxModule.BulkCachingMode arg0) { throw new NotInSimulatorException("LynxModule.setBulkCachingMode()"); }
    public void clearBulkCache() { throw new NotInSimulatorException("LynxModule.clearBulkCache()"); }
    public void attemptFailSafeAndIgnoreErrors() { throw new NotInSimulatorException("LynxModule.attemptFailSafeAndIgnoreErrors()"); }
    public double getCurrent(org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit arg0) { throw new NotInSimulatorException("LynxModule.getCurrent()"); }
    public double getGpioBusCurrent(org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit arg0) { throw new NotInSimulatorException("LynxModule.getGpioBusCurrent()"); }
    public double getI2cBusCurrent(org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit arg0) { throw new NotInSimulatorException("LynxModule.getI2cBusCurrent()"); }
    public void setDebug(com.qualcomm.hardware.lynx.LynxModule.DebugGroup arg0, com.qualcomm.hardware.lynx.LynxModule.DebugVerbosity arg1) throws java.lang.InterruptedException { throw new NotInSimulatorException("LynxModule.setDebug()"); }
    public void pretendFinishExtantCommands() throws java.lang.InterruptedException { throw new NotInSimulatorException("LynxModule.pretendFinishExtantCommands()"); }
    public void abandonUnfinishedCommands() { throw new NotInSimulatorException("LynxModule.abandonUnfinishedCommands()"); }
    protected void nackUnfinishedCommands() { throw new NotInSimulatorException("LynxModule.nackUnfinishedCommands()"); }
    public enum BulkCachingMode {
        OFF, MANUAL, AUTO;
    }
    public interface BlinkerPolicy {
        java.util.List<com.qualcomm.robotcore.hardware.Blinker.Step> getIdlePattern(com.qualcomm.hardware.lynx.LynxModule arg0);
        java.util.List<com.qualcomm.robotcore.hardware.Blinker.Step> getVisuallyIdentifyPattern(com.qualcomm.hardware.lynx.LynxModule arg0);
    }
    public enum DebugGroup {
        NONE, MAIN, TOHOST, FROMHOST, ADC, PWMSERVO, MODULELED, DIGITALIO, I2C, MOTOR0, MOTOR1, MOTOR2, MOTOR3;
        public static com.qualcomm.hardware.lynx.LynxModule.DebugGroup fromInt(int arg0) { throw new NotInSimulatorException("LynxModule.DebugGroup.fromInt()"); }
    }
    public enum DebugVerbosity {
        OFF, LOW, MEDIUM, HIGH;
        public static com.qualcomm.hardware.lynx.LynxModule.DebugVerbosity fromInt(int arg0) { throw new NotInSimulatorException("LynxModule.DebugVerbosity.fromInt()"); }
    }
    public static class BulkData {
        protected BulkData(Placeholder none) { }
        public boolean getDigitalChannelState(int arg0) { throw new NotInSimulatorException("LynxModule.BulkData.getDigitalChannelState()"); }
        public int getMotorCurrentPosition(int arg0) { throw new NotInSimulatorException("LynxModule.BulkData.getMotorCurrentPosition()"); }
        public int getMotorVelocity(int arg0) { throw new NotInSimulatorException("LynxModule.BulkData.getMotorVelocity()"); }
        public boolean isMotorBusy(int arg0) { throw new NotInSimulatorException("LynxModule.BulkData.isMotorBusy()"); }
        public boolean isMotorOverCurrent(int arg0) { throw new NotInSimulatorException("LynxModule.BulkData.isMotorOverCurrent()"); }
        public double getAnalogInputVoltage(int arg0) { throw new NotInSimulatorException("LynxModule.BulkData.getAnalogInputVoltage()"); }
        public boolean isFake() { throw new NotInSimulatorException("LynxModule.BulkData.isFake()"); }
    }
    public static class CountModuleAddressBlinkerPolicy extends com.qualcomm.hardware.lynx.LynxModule.BreathingBlinkerPolicy {
        protected CountModuleAddressBlinkerPolicy(Placeholder none) { super((Placeholder) null); }
        public CountModuleAddressBlinkerPolicy() { super((Placeholder) null); throw new NotInSimulatorException("LynxModule.CountModuleAddressBlinkerPolicy"); }
        public java.util.List<com.qualcomm.robotcore.hardware.Blinker.Step> getIdlePattern(com.qualcomm.hardware.lynx.LynxModule arg0) { throw new NotInSimulatorException("LynxModule.CountModuleAddressBlinkerPolicy.getIdlePattern()"); }
    }
    public static class BreathingBlinkerPolicy implements com.qualcomm.hardware.lynx.LynxModule.BlinkerPolicy {
        protected BreathingBlinkerPolicy(Placeholder none) { }
        public BreathingBlinkerPolicy() { throw new NotInSimulatorException("LynxModule.BreathingBlinkerPolicy"); }
        public java.util.List<com.qualcomm.robotcore.hardware.Blinker.Step> getIdlePattern(com.qualcomm.hardware.lynx.LynxModule arg0) { throw new NotInSimulatorException("LynxModule.BreathingBlinkerPolicy.getIdlePattern()"); }
        public java.util.List<com.qualcomm.robotcore.hardware.Blinker.Step> getVisuallyIdentifyPattern(com.qualcomm.hardware.lynx.LynxModule arg0) { throw new NotInSimulatorException("LynxModule.BreathingBlinkerPolicy.getVisuallyIdentifyPattern()"); }
    }
}
