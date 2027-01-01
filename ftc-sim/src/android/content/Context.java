package android.content;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public abstract class Context {
    protected Context(Placeholder none) { }
    public android.content.res.Resources getResources() { throw new NotInSimulatorException("Context.getResources()"); }
    public java.lang.String getPackageName() { throw new NotInSimulatorException("Context.getPackageName()"); }
}
