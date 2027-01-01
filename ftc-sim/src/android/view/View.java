package android.view;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class View {
    protected View(Placeholder none) { }
    public boolean post(java.lang.Runnable arg0) { throw new NotInSimulatorException("View.post()"); }
    public void setBackgroundColor(int arg0) { throw new NotInSimulatorException("View.setBackgroundColor()"); }
}
