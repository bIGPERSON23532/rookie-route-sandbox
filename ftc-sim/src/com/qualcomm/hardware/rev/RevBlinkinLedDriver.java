package com.qualcomm.hardware.rev;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class RevBlinkinLedDriver implements com.qualcomm.robotcore.hardware.HardwareDevice {
    protected static final java.lang.String TAG = "RevBlinkinLedDriver";
    protected static final double PULSE_WIDTH_INCREMENTOR = 5.0E-4;
    protected static final double BASE_SERVO_POSITION = 0.2525;
    protected static final int PATTERN_OFFSET = 10;
    protected RevBlinkinLedDriver(Placeholder none) { }
    public void setPattern(com.qualcomm.hardware.rev.RevBlinkinLedDriver.BlinkinPattern arg0) { throw new NotInSimulatorException("RevBlinkinLedDriver.setPattern()"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("RevBlinkinLedDriver.getManufacturer()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("RevBlinkinLedDriver.getDeviceName()"); }
    public java.lang.String getConnectionInfo() { throw new NotInSimulatorException("RevBlinkinLedDriver.getConnectionInfo()"); }
    public int getVersion() { throw new NotInSimulatorException("RevBlinkinLedDriver.getVersion()"); }
    public void resetDeviceConfigurationForOpMode() { throw new NotInSimulatorException("RevBlinkinLedDriver.resetDeviceConfigurationForOpMode()"); }
    public void close() { throw new NotInSimulatorException("RevBlinkinLedDriver.close()"); }
    public enum BlinkinPattern {
        RAINBOW_RAINBOW_PALETTE, RAINBOW_PARTY_PALETTE, RAINBOW_OCEAN_PALETTE, RAINBOW_LAVA_PALETTE, RAINBOW_FOREST_PALETTE, RAINBOW_WITH_GLITTER, CONFETTI, SHOT_RED, SHOT_BLUE, SHOT_WHITE, SINELON_RAINBOW_PALETTE, SINELON_PARTY_PALETTE, SINELON_OCEAN_PALETTE, SINELON_LAVA_PALETTE, SINELON_FOREST_PALETTE, BEATS_PER_MINUTE_RAINBOW_PALETTE, BEATS_PER_MINUTE_PARTY_PALETTE, BEATS_PER_MINUTE_OCEAN_PALETTE, BEATS_PER_MINUTE_LAVA_PALETTE, BEATS_PER_MINUTE_FOREST_PALETTE, FIRE_MEDIUM, FIRE_LARGE, TWINKLES_RAINBOW_PALETTE, TWINKLES_PARTY_PALETTE, TWINKLES_OCEAN_PALETTE, TWINKLES_LAVA_PALETTE, TWINKLES_FOREST_PALETTE, COLOR_WAVES_RAINBOW_PALETTE, COLOR_WAVES_PARTY_PALETTE, COLOR_WAVES_OCEAN_PALETTE, COLOR_WAVES_LAVA_PALETTE, COLOR_WAVES_FOREST_PALETTE, LARSON_SCANNER_RED, LARSON_SCANNER_GRAY, LIGHT_CHASE_RED, LIGHT_CHASE_BLUE, LIGHT_CHASE_GRAY, HEARTBEAT_RED, HEARTBEAT_BLUE, HEARTBEAT_WHITE, HEARTBEAT_GRAY, BREATH_RED, BREATH_BLUE, BREATH_GRAY, STROBE_RED, STROBE_BLUE, STROBE_GOLD, STROBE_WHITE, CP1_END_TO_END_BLEND_TO_BLACK, CP1_LARSON_SCANNER, CP1_LIGHT_CHASE, CP1_HEARTBEAT_SLOW, CP1_HEARTBEAT_MEDIUM, CP1_HEARTBEAT_FAST, CP1_BREATH_SLOW, CP1_BREATH_FAST, CP1_SHOT, CP1_STROBE, CP2_END_TO_END_BLEND_TO_BLACK, CP2_LARSON_SCANNER, CP2_LIGHT_CHASE, CP2_HEARTBEAT_SLOW, CP2_HEARTBEAT_MEDIUM, CP2_HEARTBEAT_FAST, CP2_BREATH_SLOW, CP2_BREATH_FAST, CP2_SHOT, CP2_STROBE, CP1_2_SPARKLE_1_ON_2, CP1_2_SPARKLE_2_ON_1, CP1_2_COLOR_GRADIENT, CP1_2_BEATS_PER_MINUTE, CP1_2_END_TO_END_BLEND_1_TO_2, CP1_2_END_TO_END_BLEND, CP1_2_NO_BLENDING, CP1_2_TWINKLES, CP1_2_COLOR_WAVES, CP1_2_SINELON, HOT_PINK, DARK_RED, RED, RED_ORANGE, ORANGE, GOLD, YELLOW, LAWN_GREEN, LIME, DARK_GREEN, GREEN, BLUE_GREEN, AQUA, SKY_BLUE, DARK_BLUE, BLUE, BLUE_VIOLET, VIOLET, WHITE, GRAY, DARK_GRAY, BLACK;
        public static com.qualcomm.hardware.rev.RevBlinkinLedDriver.BlinkinPattern fromNumber(int arg0) { throw new NotInSimulatorException("RevBlinkinLedDriver.BlinkinPattern.fromNumber()"); }
        public com.qualcomm.hardware.rev.RevBlinkinLedDriver.BlinkinPattern next() { throw new NotInSimulatorException("RevBlinkinLedDriver.BlinkinPattern.next()"); }
        public com.qualcomm.hardware.rev.RevBlinkinLedDriver.BlinkinPattern previous() { throw new NotInSimulatorException("RevBlinkinLedDriver.BlinkinPattern.previous()"); }
    }
}
