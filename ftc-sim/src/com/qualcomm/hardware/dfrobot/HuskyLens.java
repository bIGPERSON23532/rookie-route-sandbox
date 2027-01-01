package com.qualcomm.hardware.dfrobot;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class HuskyLens extends com.qualcomm.robotcore.hardware.I2cDeviceSynchDevice<com.qualcomm.robotcore.hardware.I2cDeviceSynch> {
    protected final int DEFAULT_I2C_ADDR;
    protected HuskyLens(Placeholder none) { super((Placeholder) null); DEFAULT_I2C_ADDR = 0; }
    public HuskyLens(com.qualcomm.robotcore.hardware.I2cDeviceSynch arg0) { super((Placeholder) null); throw new NotInSimulatorException("HuskyLens"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("HuskyLens.getManufacturer()"); }
    protected boolean doInitialize() { throw new NotInSimulatorException("HuskyLens.doInitialize()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("HuskyLens.getDeviceName()"); }
    public boolean knock() { throw new NotInSimulatorException("HuskyLens.knock()"); }
    public void selectAlgorithm(com.qualcomm.hardware.dfrobot.HuskyLens.Algorithm arg0) { throw new NotInSimulatorException("HuskyLens.selectAlgorithm()"); }
    public com.qualcomm.hardware.dfrobot.HuskyLens.Block[] blocks() { throw new NotInSimulatorException("HuskyLens.blocks()"); }
    public com.qualcomm.hardware.dfrobot.HuskyLens.Block[] blocks(int arg0) { throw new NotInSimulatorException("HuskyLens.blocks()"); }
    public com.qualcomm.hardware.dfrobot.HuskyLens.Arrow[] arrows() { throw new NotInSimulatorException("HuskyLens.arrows()"); }
    public com.qualcomm.hardware.dfrobot.HuskyLens.Arrow[] arrows(int arg0) { throw new NotInSimulatorException("HuskyLens.arrows()"); }
    protected byte[] readInfo() { throw new NotInSimulatorException("HuskyLens.readInfo()"); }
    protected com.qualcomm.hardware.dfrobot.HuskyLens.Block[] readBlocksResponse() { throw new NotInSimulatorException("HuskyLens.readBlocksResponse()"); }
    protected com.qualcomm.hardware.dfrobot.HuskyLens.Arrow[] readArrowsResponse() { throw new NotInSimulatorException("HuskyLens.readArrowsResponse()"); }
    protected void sendCommand(byte arg0) { throw new NotInSimulatorException("HuskyLens.sendCommand()"); }
    protected void sendCommandWithData(byte arg0, byte arg1, byte arg2) { throw new NotInSimulatorException("HuskyLens.sendCommandWithData()"); }
    public enum Algorithm {
        FACE_RECOGNITION, OBJECT_TRACKING, OBJECT_RECOGNITION, LINE_TRACKING, COLOR_RECOGNITION, TAG_RECOGNITION, OBJECT_CLASSIFICATION, NONE;
    }
    public class Block {
        public final int x;
        public final int y;
        public final int width;
        public final int height;
        public final int top;
        public final int left;
        public final int id;
        protected Block(Placeholder none) { x = 0; y = 0; width = 0; height = 0; top = 0; left = 0; id = 0; }
        public Block(byte[] arg0) { throw new NotInSimulatorException("HuskyLens.Block"); }
    }
    public class Arrow {
        public final int x_origin;
        public final int y_origin;
        public final int x_target;
        public final int y_target;
        public final int id;
        protected Arrow(Placeholder none) { x_origin = 0; y_origin = 0; x_target = 0; y_target = 0; id = 0; }
        public Arrow(byte[] arg0) { throw new NotInSimulatorException("HuskyLens.Arrow"); }
    }
}
