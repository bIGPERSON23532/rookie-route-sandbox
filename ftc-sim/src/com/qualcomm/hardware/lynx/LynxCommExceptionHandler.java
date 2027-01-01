package com.qualcomm.hardware.lynx;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class LynxCommExceptionHandler {
    protected java.lang.String tag;
    protected LynxCommExceptionHandler(Placeholder none) { }
    public LynxCommExceptionHandler() { throw new NotInSimulatorException("LynxCommExceptionHandler"); }
    public LynxCommExceptionHandler(java.lang.String arg0) { throw new NotInSimulatorException("LynxCommExceptionHandler"); }
    protected java.lang.String getTag() { throw new NotInSimulatorException("LynxCommExceptionHandler.getTag()"); }
    protected boolean handleException(java.lang.Exception arg0) { throw new NotInSimulatorException("LynxCommExceptionHandler.handleException()"); }
    protected void handleSpecificException(java.lang.InterruptedException arg0) { throw new NotInSimulatorException("LynxCommExceptionHandler.handleSpecificException()"); }
    protected void handleSpecificException(com.qualcomm.robotcore.exception.TargetPositionNotSetException arg0) { throw new NotInSimulatorException("LynxCommExceptionHandler.handleSpecificException()"); }
    protected void handleSpecificException(java.lang.RuntimeException arg0) { throw new NotInSimulatorException("LynxCommExceptionHandler.handleSpecificException()"); }
}
