package rookieroute.sim;

import java.util.ArrayList;
import java.util.List;

/** Everything on the field at one moment. The pieces are blocks or balls, the goal is null on a field without one, and carried is how many balls are in the robot. */
public record FieldState(RobotState robot, List<BlockState> blocks, GoalState goal, int carried) {
    public FieldState(RobotState robot, List<BlockState> blocks, GoalState goal) { this(robot, blocks, goal, 0); }
    public FieldState(RobotState robot, List<BlockState> blocks) { this(robot, blocks, null); }

    FieldState toward(FieldState next, double part) {
        List<BlockState> between = new ArrayList<>(blocks.size());
        for (int i = 0; i < blocks.size(); i++) between.add(blocks.get(i) == next.blocks.get(i) ? next.blocks.get(i) : blocks.get(i).toward(next.blocks.get(i), part));
        return new FieldState(robot.toward(next.robot, part), between, goal == null ? null : goal.toward(next.goal, part), next.carried);
    }
}
