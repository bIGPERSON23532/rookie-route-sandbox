package com.qualcomm.robotcore.util;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class MovingStatistics {
    protected MovingStatistics(Placeholder none) { }
    public MovingStatistics(int arg0) { throw new NotInSimulatorException("MovingStatistics"); }
    public int getCount() { throw new NotInSimulatorException("MovingStatistics.getCount()"); }
    public double getMean() { throw new NotInSimulatorException("MovingStatistics.getMean()"); }
    public double getVariance() { throw new NotInSimulatorException("MovingStatistics.getVariance()"); }
    public double getStandardDeviation() { throw new NotInSimulatorException("MovingStatistics.getStandardDeviation()"); }
    public void clear() { throw new NotInSimulatorException("MovingStatistics.clear()"); }
    public void add(double arg0) { throw new NotInSimulatorException("MovingStatistics.add()"); }
}
