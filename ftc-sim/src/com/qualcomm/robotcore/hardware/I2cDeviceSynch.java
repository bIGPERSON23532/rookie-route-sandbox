package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface I2cDeviceSynch extends com.qualcomm.robotcore.hardware.I2cDeviceSynchSimple, com.qualcomm.robotcore.hardware.Engagable {
    void setReadWindow(com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow arg0);
    com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow getReadWindow();
    void ensureReadWindow(com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow arg0, com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow arg1);
    void setHeartbeatInterval(int arg0);
    int getHeartbeatInterval();
    void setHeartbeatAction(com.qualcomm.robotcore.hardware.I2cDeviceSynch.HeartbeatAction arg0);
    com.qualcomm.robotcore.hardware.I2cDeviceSynch.HeartbeatAction getHeartbeatAction();
    public static class ReadWindow {
        public static final int READ_REGISTER_COUNT_MAX = 26;
        public static final int WRITE_REGISTER_COUNT_MAX = 26;
        protected ReadWindow(Placeholder none) { }
        public ReadWindow(int arg0, int arg1, com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadMode arg2) { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow"); }
        public int getRegisterFirst() { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.getRegisterFirst()"); }
        public int getRegisterMax() { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.getRegisterMax()"); }
        public int getRegisterCount() { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.getRegisterCount()"); }
        public com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadMode getReadMode() { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.getReadMode()"); }
        public boolean hasWindowBeenUsedForRead() { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.hasWindowBeenUsedForRead()"); }
        public void noteWindowUsedForRead() { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.noteWindowUsedForRead()"); }
        public boolean canBeUsedToRead() { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.canBeUsedToRead()"); }
        public boolean mayInitiateSwitchToReadMode() { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.mayInitiateSwitchToReadMode()"); }
        public com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow readableCopy() { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.readableCopy()"); }
        public boolean sameAsIncludingMode(com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow arg0) { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.sameAsIncludingMode()"); }
        public boolean contains(com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow arg0) { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.contains()"); }
        public boolean containsWithSameMode(com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow arg0) { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.containsWithSameMode()"); }
        public boolean contains(int arg0, int arg1) { throw new NotInSimulatorException("I2cDeviceSynch.ReadWindow.contains()"); }
    }
    public enum ReadMode {
        REPEAT, BALANCED, ONLY_ONCE;
    }
    public static class HeartbeatAction {
        public final boolean rereadLastRead;
        public final boolean rewriteLastWritten;
        public final com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow heartbeatReadWindow;
        protected HeartbeatAction(Placeholder none) { rereadLastRead = false; rewriteLastWritten = false; heartbeatReadWindow = null; }
        public HeartbeatAction(boolean arg0, boolean arg1, com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow arg2) { throw new NotInSimulatorException("I2cDeviceSynch.HeartbeatAction"); }
    }
}
