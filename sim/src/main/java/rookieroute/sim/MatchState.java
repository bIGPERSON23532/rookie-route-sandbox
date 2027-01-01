package rookieroute.sim;

import java.util.List;
import rookieroute.game.Alliance;
import rookieroute.game.Match;
import rookieroute.game.Score;

/** The BIOBUZZ parts of a moment: how far each HIVE is tilted in radians, the clock and the score. */
public record MatchState(double redTilt, double blueTilt, int redTips, int blueTips, Alliance alliance, Match.Phase phase, double clock, double time, boolean lastMinute, Score red, Score blue, int redWaiting, int blueWaiting, boolean mayEnter, List<Match.Event> events, boolean settled) {
    public Score own() { return score(alliance); }
    public Score score(Alliance a) { return a == Alliance.RED ? red : blue; }
    MatchState toward(MatchState next, double part) {
        if (next.redTilt == redTilt && next.blueTilt == blueTilt) return next;
        return new MatchState(RobotState.mix(redTilt, next.redTilt, part), RobotState.mix(blueTilt, next.blueTilt, part), next.redTips, next.blueTips, next.alliance, next.phase, next.clock, next.time, next.lastMinute, next.red, next.blue, next.redWaiting, next.blueWaiting, next.mayEnter, next.events, next.settled);
    }
}
