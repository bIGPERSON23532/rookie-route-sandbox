package rookieroute.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything on the field at one moment. The pieces are blocks or balls, the goal is null on a field without one, carried
 * is how many balls are in the robot, and the match is null on a field other than BIOBUZZ.
 */
public record FieldState(RobotState robot, List<BlockState> blocks, GoalState goal, int carried, MatchState match) {
    public FieldState(RobotState robot, List<BlockState> blocks, GoalState goal, int carried) { this(robot, blocks, goal, carried, null); }
    public FieldState(RobotState robot, List<BlockState> blocks, GoalState goal) { this(robot, blocks, goal, 0, null); }
    public FieldState(RobotState robot, List<BlockState> blocks) { this(robot, blocks, null, 0, null); }

    FieldState toward(FieldState next, double part) {
        List<BlockState> between = new ArrayList<>(blocks.size());
        for (int i = 0; i < blocks.size(); i++) between.add(blocks.get(i) == next.blocks.get(i) ? next.blocks.get(i) : blocks.get(i).toward(next.blocks.get(i), part));
        return new FieldState(robot.toward(next.robot, part), between, goal == null ? null : goal.toward(next.goal, part), next.carried, match == null ? null : match.toward(next.match, part));
    }
}
