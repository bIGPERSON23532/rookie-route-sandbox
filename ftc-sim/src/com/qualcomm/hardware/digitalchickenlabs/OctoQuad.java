package com.qualcomm.hardware.digitalchickenlabs;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface OctoQuad extends com.qualcomm.robotcore.hardware.HardwareDevice {
    byte OCTOQUAD_CHIP_ID = (byte)0x51;
    int SUPPORTED_FW_VERSION_MAJ = 3;
    int ENCODER_FIRST = 0;
    int ENCODER_LAST = 7;
    int NUM_ENCODERS = 8;
    int MIN_VELOCITY_MEASUREMENT_INTERVAL_MS = 1;
    int MAX_VELOCITY_MEASUREMENT_INTERVAL_MS = 255;
    int MIN_PULSE_WIDTH_US = 0;
    int MAX_PULSE_WIDTH_US = 65535;
    byte getChipId();
    com.qualcomm.hardware.digitalchickenlabs.OctoQuad.FirmwareVersion getFirmwareVersion();
    java.lang.String getFirmwareVersionString();
    void setSingleEncoderDirection(int arg0, com.qualcomm.hardware.digitalchickenlabs.OctoQuad.EncoderDirection arg1);
    com.qualcomm.hardware.digitalchickenlabs.OctoQuad.EncoderDirection getSingleEncoderDirection(int arg0);
    void setAllEncoderDirections(boolean[] arg0);
    void setChannelBankConfig(com.qualcomm.hardware.digitalchickenlabs.OctoQuad.ChannelBankConfig arg0);
    com.qualcomm.hardware.digitalchickenlabs.OctoQuad.ChannelBankConfig getChannelBankConfig();
    void readAllEncoderData(com.qualcomm.hardware.digitalchickenlabs.OctoQuad.EncoderDataBlock arg0);
    com.qualcomm.hardware.digitalchickenlabs.OctoQuad.EncoderDataBlock readAllEncoderData();
    void setCachingMode(com.qualcomm.hardware.digitalchickenlabs.OctoQuad.CachingMode arg0);
    void refreshCache();
    int readSinglePosition_Caching(int arg0);
    short readSingleVelocity_Caching(int arg0);
    short readSingleVelocity(int arg0);
    int readSinglePosition(int arg0);
    void resetSinglePosition(int arg0);
    void resetAllPositions();
    void resetMultiplePositions(boolean[] arg0);
    void resetMultiplePositions(int... arg0);
    void setSingleVelocitySampleInterval(int arg0, int arg1);
    int getSingleVelocitySampleInterval(int arg0);
    void setAllVelocitySampleIntervals(int arg0);
    void setSingleChannelPulseWidthParams(int arg0, int arg1, int arg2);
    void setSingleChannelPulseWidthParams(int arg0, com.qualcomm.hardware.digitalchickenlabs.OctoQuad.ChannelPulseWidthParams arg1);
    com.qualcomm.hardware.digitalchickenlabs.OctoQuad.ChannelPulseWidthParams getSingleChannelPulseWidthParams(int arg0);
    void setSingleChannelPulseWidthTracksWrap(int arg0, boolean arg1);
    boolean getSingleChannelPulseWidthTracksWrap(int arg0);
    void setAllChannelsPulseWidthTracksWrap(boolean[] arg0);
    void setLocalizerPortX(int arg0);
    void setLocalizerPortY(int arg0);
    void setLocalizerCountsPerMM_X(float arg0);
    void setLocalizerCountsPerMM_Y(float arg0);
    void setLocalizerTcpOffsetMM_X(float arg0);
    void setLocalizerTcpOffsetMM_Y(float arg0);
    void setLocalizerImuHeadingScalar(float arg0);
    void setLocalizerVelocityIntervalMS(int arg0);
    void setAllLocalizerParameters(int arg0, int arg1, float arg2, float arg3, float arg4, float arg5, float arg6, int arg7);
    void readLocalizerData(com.qualcomm.hardware.digitalchickenlabs.OctoQuad.LocalizerDataBlock arg0);
    com.qualcomm.hardware.digitalchickenlabs.OctoQuad.LocalizerDataBlock readLocalizerData();
    void readLocalizerDataAndAllEncoderData(com.qualcomm.hardware.digitalchickenlabs.OctoQuad.LocalizerDataBlock arg0, com.qualcomm.hardware.digitalchickenlabs.OctoQuad.EncoderDataBlock arg1);
    void setLocalizerPose(int arg0, int arg1, float arg2);
    void setLocalizerHeading(float arg0);
    com.qualcomm.hardware.digitalchickenlabs.OctoQuad.LocalizerStatus getLocalizerStatus();
    com.qualcomm.hardware.digitalchickenlabs.OctoQuad.LocalizerYawAxis getLocalizerHeadingAxisChoice();
    void resetLocalizerAndCalibrateIMU();
    void setI2cRecoveryMode(com.qualcomm.hardware.digitalchickenlabs.OctoQuad.I2cRecoveryMode arg0);
    com.qualcomm.hardware.digitalchickenlabs.OctoQuad.I2cRecoveryMode getI2cRecoveryMode();
    int getUptimeMs();
    int getIMUDiagParam();
    void saveParametersToFlash();
    void resetEverything();
    public enum I2cRecoveryMode {
        NONE, MODE_1_PERIPH_RST_ON_FRAME_ERR, MODE_2_M1_PLUS_SCL_IDLE_ONESHOT_TGL;
    }
    public enum LocalizerYawAxis {
        UNDECIDED, X, X_INV, Y, Y_INV, Z, Z_INV;
    }
    public enum LocalizerStatus {
        INVALID, NOT_INITIALIZED, WARMING_UP_IMU, CALIBRATING_IMU, RUNNING, FAULT_NO_IMU;
    }
    public static class LocalizerDataBlock {
        public com.qualcomm.hardware.digitalchickenlabs.OctoQuad.LocalizerStatus localizerStatus;
        public boolean crcOk;
        public float heading_rad;
        public short posX_mm;
        public short posY_mm;
        public short velX_mmS;
        public short velY_mmS;
        public float velHeading_radS;
        protected LocalizerDataBlock(Placeholder none) { }
        public LocalizerDataBlock() { throw new NotInSimulatorException("OctoQuad.LocalizerDataBlock"); }
        public boolean isDataValid() { throw new NotInSimulatorException("OctoQuad.LocalizerDataBlock.isDataValid()"); }
    }
    public static class ChannelPulseWidthParams {
        public int min_length_us;
        public int max_length_us;
        protected ChannelPulseWidthParams(Placeholder none) { }
        public ChannelPulseWidthParams() { throw new NotInSimulatorException("OctoQuad.ChannelPulseWidthParams"); }
        public ChannelPulseWidthParams(int arg0, int arg1) { throw new NotInSimulatorException("OctoQuad.ChannelPulseWidthParams"); }
    }
    public enum CachingMode {
        MANUAL, AUTO;
    }
    public static class EncoderDataBlock {
        public int[] positions;
        public short[] velocities;
        public boolean crcOk;
        protected EncoderDataBlock(Placeholder none) { }
        public EncoderDataBlock() { throw new NotInSimulatorException("OctoQuad.EncoderDataBlock"); }
        public boolean isDataValid() { throw new NotInSimulatorException("OctoQuad.EncoderDataBlock.isDataValid()"); }
        public void copyTo(com.qualcomm.hardware.digitalchickenlabs.OctoQuad.EncoderDataBlock arg0) { throw new NotInSimulatorException("OctoQuad.EncoderDataBlock.copyTo()"); }
    }
    public enum ChannelBankConfig {
        ALL_QUADRATURE, ALL_PULSE_WIDTH, BANK1_QUADRATURE_BANK2_PULSE_WIDTH;
    }
    public enum EncoderDirection {
        FORWARD, REVERSE;
    }
    public static class FirmwareVersion {
        public final int maj;
        public final int min;
        public final int eng;
        protected FirmwareVersion(Placeholder none) { maj = 0; min = 0; eng = 0; }
        public FirmwareVersion(int arg0, int arg1, int arg2) { throw new NotInSimulatorException("OctoQuad.FirmwareVersion"); }
    }
}
