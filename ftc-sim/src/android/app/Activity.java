package android.app;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class Activity extends android.content.Context {
    protected Activity(Placeholder none) { super((Placeholder) null); }
    public <T extends android.view.View> T findViewById(int arg0) { throw new NotInSimulatorException("Activity.findViewById()"); }
}
