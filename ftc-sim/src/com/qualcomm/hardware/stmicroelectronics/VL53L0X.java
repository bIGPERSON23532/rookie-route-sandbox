package com.qualcomm.hardware.stmicroelectronics;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class VL53L0X extends com.qualcomm.robotcore.hardware.I2cDeviceSynchDevice<com.qualcomm.robotcore.hardware.I2cDeviceSynch> implements com.qualcomm.robotcore.hardware.DistanceSensor {
    public static final com.qualcomm.robotcore.hardware.I2cAddr ADDRESS_I2C_DEFAULT = null;
    protected static final int FAKE_DISTANCE_MM = 65535;
    protected java.lang.String MYTAG;
    protected int io_timeout;
    protected com.qualcomm.robotcore.util.ElapsedTime ioElapsedTime;
    protected VL53L0X(Placeholder none) { super((Placeholder) null); }
    public VL53L0X(com.qualcomm.robotcore.hardware.I2cDeviceSynch arg0, boolean arg1) { super((Placeholder) null); throw new NotInSimulatorException("VL53L0X"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("VL53L0X.getManufacturer()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("VL53L0X.getDeviceName()"); }
    public byte getModelID() { throw new NotInSimulatorException("VL53L0X.getModelID()"); }
    public double getDistance(org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit arg0) { throw new NotInSimulatorException("VL53L0X.getDistance()"); }
    public boolean didTimeoutOccur() { throw new NotInSimulatorException("VL53L0X.didTimeoutOccur()"); }
    protected boolean doInitialize() { throw new NotInSimulatorException("VL53L0X.doInitialize()"); }
    protected int decodeVcselPeriod(int arg0) { throw new NotInSimulatorException("VL53L0X.decodeVcselPeriod()"); }
    protected long timeoutMclksToMicroseconds(int arg0, int arg1) { throw new NotInSimulatorException("VL53L0X.timeoutMclksToMicroseconds()"); }
    protected long calcMacroPeriod(int arg0) { throw new NotInSimulatorException("VL53L0X.calcMacroPeriod()"); }
    protected boolean setMeasurementTimingBudget(long arg0) { throw new NotInSimulatorException("VL53L0X.setMeasurementTimingBudget()"); }
    protected long timeoutMicrosecondsToMclks(long arg0, int arg1) { throw new NotInSimulatorException("VL53L0X.timeoutMicrosecondsToMclks()"); }
    protected long encodeTimeout(int arg0) { throw new NotInSimulatorException("VL53L0X.encodeTimeout()"); }
    protected boolean performSingleRefCalibration(int arg0) { throw new NotInSimulatorException("VL53L0X.performSingleRefCalibration()"); }
    protected void startContinuous() { throw new NotInSimulatorException("VL53L0X.startContinuous()"); }
    protected void startContinuous(int arg0) { throw new NotInSimulatorException("VL53L0X.startContinuous()"); }
    protected void stopContinuous() { throw new NotInSimulatorException("VL53L0X.stopContinuous()"); }
    protected void setTimeout(int arg0) { throw new NotInSimulatorException("VL53L0X.setTimeout()"); }
    protected int getTimeout() { throw new NotInSimulatorException("VL53L0X.getTimeout()"); }
    protected int readRangeContinuousMillimeters() { throw new NotInSimulatorException("VL53L0X.readRangeContinuousMillimeters()"); }
    protected byte readReg(com.qualcomm.hardware.stmicroelectronics.VL53L0X.Register arg0) { throw new NotInSimulatorException("VL53L0X.readReg()"); }
    protected byte readReg(byte arg0) { throw new NotInSimulatorException("VL53L0X.readReg()"); }
    protected byte readReg(int arg0) { throw new NotInSimulatorException("VL53L0X.readReg()"); }
    protected void writeReg(com.qualcomm.hardware.stmicroelectronics.VL53L0X.Register arg0, byte arg1) { throw new NotInSimulatorException("VL53L0X.writeReg()"); }
    protected void writeReg(byte arg0, byte arg1) { throw new NotInSimulatorException("VL53L0X.writeReg()"); }
    protected void writeReg(int arg0, int arg1) { throw new NotInSimulatorException("VL53L0X.writeReg()"); }
    protected int readUnsignedByte(com.qualcomm.hardware.stmicroelectronics.VL53L0X.Register arg0) { throw new NotInSimulatorException("VL53L0X.readUnsignedByte()"); }
    protected void writeShort(com.qualcomm.hardware.stmicroelectronics.VL53L0X.Register arg0, short arg1) { throw new NotInSimulatorException("VL53L0X.writeShort()"); }
    protected short readShort(com.qualcomm.hardware.stmicroelectronics.VL53L0X.Register arg0) { throw new NotInSimulatorException("VL53L0X.readShort()"); }
    public enum Register {
        SYSRANGE_START, SYSTEM_THRESH_HIGH, SYSTEM_THRESH_LOW, SYSTEM_SEQUENCE_CONFIG, SYSTEM_RANGE_CONFIG, SYSTEM_INTERMEASUREMENT_PERIOD, SYSTEM_INTERRUPT_CONFIG_GPIO, GPIO_HV_MUX_ACTIVE_HIGH, SYSTEM_INTERRUPT_CLEAR, RESULT_INTERRUPT_STATUS, RESULT_RANGE_STATUS, RESULT_CORE_AMBIENT_WINDOW_EVENTS_RTN, RESULT_CORE_RANGING_TOTAL_EVENTS_RTN, RESULT_CORE_AMBIENT_WINDOW_EVENTS_REF, RESULT_CORE_RANGING_TOTAL_EVENTS_REF, RESULT_PEAK_SIGNAL_RATE_REF, ALGO_PART_TO_PART_RANGE_OFFSET_MM, I2C_SLAVE_DEVICE_ADDRESS, MSRC_CONFIG_CONTROL, PRE_RANGE_CONFIG_MIN_SNR, PRE_RANGE_CONFIG_VALID_PHASE_LOW, PRE_RANGE_CONFIG_VALID_PHASE_HIGH, PRE_RANGE_MIN_COUNT_RATE_RTN_LIMIT, FINAL_RANGE_CONFIG_MIN_SNR, FINAL_RANGE_CONFIG_VALID_PHASE_LOW, FINAL_RANGE_CONFIG_VALID_PHASE_HIGH, FINAL_RANGE_CONFIG_MIN_COUNT_RATE_RTN_LIMIT, PRE_RANGE_CONFIG_SIGMA_THRESH_HI, PRE_RANGE_CONFIG_SIGMA_THRESH_LO, PRE_RANGE_CONFIG_VCSEL_PERIOD, PRE_RANGE_CONFIG_TIMEOUT_MACROP_HI, PRE_RANGE_CONFIG_TIMEOUT_MACROP_LO, SYSTEM_HISTOGRAM_BIN, HISTOGRAM_CONFIG_INITIAL_PHASE_SELECT, HISTOGRAM_CONFIG_READOUT_CTRL, FINAL_RANGE_CONFIG_VCSEL_PERIOD, FINAL_RANGE_CONFIG_TIMEOUT_MACROP_HI, FINAL_RANGE_CONFIG_TIMEOUT_MACROP_LO, CROSSTALK_COMPENSATION_PEAK_RATE_MCPS, MSRC_CONFIG_TIMEOUT_MACROP, SOFT_RESET_GO2_SOFT_RESET_N, IDENTIFICATION_MODEL_ID, IDENTIFICATION_REVISION_ID, OSC_CALIBRATE_VAL, GLOBAL_CONFIG_VCSEL_WIDTH, GLOBAL_CONFIG_SPAD_ENABLES_REF_0, GLOBAL_CONFIG_SPAD_ENABLES_REF_1, GLOBAL_CONFIG_SPAD_ENABLES_REF_2, GLOBAL_CONFIG_SPAD_ENABLES_REF_3, GLOBAL_CONFIG_SPAD_ENABLES_REF_4, GLOBAL_CONFIG_SPAD_ENABLES_REF_5, GLOBAL_CONFIG_REF_EN_START_SELECT, DYNAMIC_SPAD_NUM_REQUESTED_REF_SPAD, DYNAMIC_SPAD_REF_EN_START_OFFSET, POWER_MANAGEMENT_GO1_POWER_FORCE, VHV_CONFIG_PAD_SCL_SDA__EXTSUP_HV, ALGO_PHASECAL_LIM, ALGO_PHASECAL_CONFIG_TIMEOUT;
    }
}
