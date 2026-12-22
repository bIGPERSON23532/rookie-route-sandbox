package ftcsim;

public class NotInSimulatorException extends UnsupportedOperationException {
    public NotInSimulatorException(String what) {
        super(what + " is not in the simulator yet");
    }
}
