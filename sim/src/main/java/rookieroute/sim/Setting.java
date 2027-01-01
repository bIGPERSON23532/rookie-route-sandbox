package rookieroute.sim;

import rookieroute.game.Alliance;
import rookieroute.game.Staging;

/** Which field, whose side, where the robot starts on it, and whether the match rules and clock are on. */
public record Setting(Field field, Alliance alliance, RobotState start, boolean match) {
    /** What a robot gets when nothing else was chosen. */
    public static Setting of(RobotSetup.Kind kind) { return of(kind, Field.first(kind)); }
    public static Setting of(RobotSetup.Kind kind, Field field) {
        return field == Field.BIOBUZZ ? biobuzz(Alliance.BLUE, Staging.Start.BY_THE_HIVE, true) : new Setting(field, Alliance.BLUE, field == Field.BALLS ? World.LAUNCH_START : World.START, false);
    }
    public static Setting biobuzz(Alliance alliance, Staging.Start start, boolean match) {
        double[] at = {start.x(alliance), start.y(alliance)};
        // Right against the wall: the robot is a little smaller than the 18 inches it may be.
        double nearest = (Field.BIOBUZZ.size - World.ROBOT_SIZE) / 2 - 0.001;
        for (int i = 0; i < 2; i++) { double metres = at[i] * rookieroute.game.Sizes.INCH; at[i] = Math.abs(metres) > nearest - 0.02 ? Math.signum(metres) * nearest : metres; }
        return new Setting(Field.BIOBUZZ, alliance, RobotState.at(at[0] + Field.BIOBUZZ.size / 2, at[1] + Field.BIOBUZZ.size / 2, Math.toRadians(start.degrees(alliance))), match);
    }
    public Setting at(RobotState next) { return new Setting(field, alliance, next, match); }
    public Setting match(boolean on) { return new Setting(field, alliance, start, on); }
}
