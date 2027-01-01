package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface Blinker {
    void setPattern(java.util.Collection<com.qualcomm.robotcore.hardware.Blinker.Step> arg0);
    java.util.Collection<com.qualcomm.robotcore.hardware.Blinker.Step> getPattern();
    void pushPattern(java.util.Collection<com.qualcomm.robotcore.hardware.Blinker.Step> arg0);
    boolean patternStackNotEmpty();
    boolean popPattern();
    void setConstant(int arg0);
    void stopBlinking();
    int getBlinkerPatternMaxLength();
    public static class Step {
        protected int color;
        protected int msDuration;
        protected Step(Placeholder none) { }
        public Step() { throw new NotInSimulatorException("Blinker.Step"); }
        public Step(int arg0, long arg1, java.util.concurrent.TimeUnit arg2) { throw new NotInSimulatorException("Blinker.Step"); }
        public static com.qualcomm.robotcore.hardware.Blinker.Step nullStep() { throw new NotInSimulatorException("Blinker.Step.nullStep()"); }
        public boolean isLit() { throw new NotInSimulatorException("Blinker.Step.isLit()"); }
        public void setLit(boolean arg0) { throw new NotInSimulatorException("Blinker.Step.setLit()"); }
        public int getColor() { throw new NotInSimulatorException("Blinker.Step.getColor()"); }
        public void setColor(int arg0) { throw new NotInSimulatorException("Blinker.Step.setColor()"); }
        public int getDurationMs() { throw new NotInSimulatorException("Blinker.Step.getDurationMs()"); }
        public void setDuration(long arg0, java.util.concurrent.TimeUnit arg1) { throw new NotInSimulatorException("Blinker.Step.setDuration()"); }
    }
}
