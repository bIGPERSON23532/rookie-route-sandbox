package rookieroute.sim;

/** How far the goal is tilted, in radians (above 0 the right basket faces up), how many balls are in it, and how often it has tipped. */
public record GoalState(double tilt, int inside, int tips) {
    GoalState toward(GoalState next, double part) { return next.tilt == tilt ? next : new GoalState(RobotState.mix(tilt, next.tilt, part), next.inside, next.tips); }
}
