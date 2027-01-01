package org.firstinspires.ftc.robotcore.internal.system;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class Deadline extends com.qualcomm.robotcore.util.ElapsedTime {
    protected Deadline(Placeholder none) { }
    public Deadline(long arg0, java.util.concurrent.TimeUnit arg1) { throw new NotInSimulatorException("Deadline"); }
    public void reset() { throw new NotInSimulatorException("Deadline.reset()"); }
    public void expire() { throw new NotInSimulatorException("Deadline.expire()"); }
    public boolean hasExpired() { throw new NotInSimulatorException("Deadline.hasExpired()"); }
}
