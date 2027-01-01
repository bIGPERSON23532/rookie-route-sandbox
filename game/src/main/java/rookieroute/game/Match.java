package rookieroute.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The clock of a MATCH, its score, and the rules that can be measured. It looks at the field after every step and
 * moves nothing itself.
 */
public final class Match {
    public enum Phase {
        READY("Before the MATCH"), AUTO("AUTO"), TRANSITION("Transition"), TELEOP("TELEOP"), OVER("MATCH over"), PRACTICE("Practice");
        public final String label;
        Phase(String label) { this.label = label; }
    }
    public static final double AUTO_SECONDS = 30, TRANSITION_SECONDS = 8, TELEOP_SECONDS = 120, LAST_SECONDS = 60;
    /** Balls and HIVES have this long to come to rest after the end. */
    private static final double SETTLE_SECONDS = 5;
    /** How long a rule has to be broken before it counts, so that a touch in passing doesn't. */
    private static final double HELD_SECONDS = 0.5;

    /** What a rule is about. The same one is reported again only after it was fine for a while. */
    public enum Rule {
        MOVING("G403", "The robot moved between AUTO and TELEOP"), MOVING_AFTER("G404", "The robot moved under power after the MATCH"), TOO_MANY("G407", "More than 4 pieces at a time"),
        OTHER_NECTAR("G408", "Held the other alliance's NECTAR"), CAUGHT("G409", "Caught a piece that fell from a HIVE"), EARLY_NECTAR("G410", "NECTAR in a FLOWER before the last minute"),
        HIVE("G417", "Touched a HIVE"), TOO_BIG("R105", "Bigger than 18 by 24 by 29 inches"), EARLY_ENTRY("G426", "NECTAR entered too early");
        public final String number, text;
        Rule(String number, String text) { this.number = number; this.text = text; }
    }
    /** Something worth telling: seconds since the MATCH started, and what. Points are 0 for a warning. */
    public record Event(double seconds, String text, int points, Alliance alliance, Rule rule) {}

    /** What the robot is doing: is it powered and moving, what it holds, and what it touches. */
    public record Robot(boolean powered, List<Integer> held, boolean touchesHive, boolean caught, boolean tooBig) {}

    public final Alliance alliance;
    private final boolean practice;
    private Phase phase;
    private double time, settled;
    private final Score[] scores = {Score.NONE, Score.NONE};
    private final Score[] auto = {Score.NONE, Score.NONE};
    private final int[] tips = new int[2], autoTips = new int[2], entered = new int[2];
    private final List<Event> events = new ArrayList<>();
    private final double[] broken = new double[Rule.values().length];
    private final Set<Rule> reported = EnumSet.noneOf(Rule.class);
    private final Set<Integer> earlyNectar = new java.util.HashSet<>();
    private final Deque<Integer> toEnter = new ArrayDeque<>();

    public Match(Alliance alliance, boolean practice) { this.alliance = alliance; this.practice = practice; phase = practice ? Phase.PRACTICE : Phase.READY; }

    public Phase phase() { return phase; }
    public boolean isPractice() { return practice; }
    public double time() { return time; }
    /** Seconds left in this period, as on the field's timer. In practice it counts up. */
    public double clock() {
        return switch (phase) {
            case READY -> AUTO_SECONDS;
            case AUTO -> AUTO_SECONDS - time;
            case TRANSITION -> AUTO_SECONDS + TRANSITION_SECONDS - time;
            case TELEOP -> AUTO_SECONDS + TRANSITION_SECONDS + TELEOP_SECONDS - time;
            case OVER -> 0;
            case PRACTICE -> time;
        };
    }
    public boolean isLastMinute() { return phase == Phase.TELEOP && clock() <= LAST_SECONDS || phase == Phase.OVER; }
    public Score score(Alliance a) { return scores[a.ordinal()]; }
    public List<Event> events() { return Collections.unmodifiableList(events); }
    /** True once the last ball has come to rest after the end. */
    public boolean isSettled() { return phase == Phase.OVER && settled >= SETTLE_SECONDS; }

    public void start() { if (phase == Phase.READY) { phase = Phase.AUTO; say("AUTO", 0, null, null); } }
    /** For driving without an autonomous program first: starts with the two minutes of TELEOP. */
    public void startWithTeleop() { if (phase == Phase.READY) { phase = Phase.TELEOP; time = AUTO_SECONDS + TRANSITION_SECONDS; say("TELEOP", 0, null, null); } }

    /** Whether this alliance may enter a NECTAR now (G426): one for each TIP, and all of them in the last minute. */
    public boolean mayEnter(Alliance a) { return entered[a.ordinal()] < 5 && (practice || isLastMinute() && phase != Phase.OVER || phase != Phase.READY && phase != Phase.OVER && entered[a.ordinal()] < tips[a.ordinal()]); }
    public int waiting(Alliance a) { return 5 - entered[a.ordinal()]; }
    /** Takes the next NECTAR out of the ALLIANCE AREA. Returns which ball it is, or -1. */
    public int enter(Alliance a) {
        if (!mayEnter(a)) return -1;
        say("NECTAR entered", 0, a, null);
        return Sizes.ALL_POLLEN + a.ordinal() * Sizes.NECTAR_EACH + 3 + entered[a.ordinal()]++;
    }

    /** Call after each physics step. */
    public void step(double seconds, Snapshot now, int redTips, int blueTips, Robot robot) {
        if (phase == Phase.READY) return;
        if (phase == Phase.OVER) settled += seconds; else time += seconds;
        if (!isSettled()) {
            for (Alliance a : Alliance.values()) {
                int i = a.ordinal(), count = a == Alliance.RED ? redTips : blueTips;
                if (count > tips[i]) say("HIVE TIP", Score.TIP * (count - tips[i]), a, null);
                tips[i] = count;
                if (phase == Phase.AUTO || phase == Phase.TRANSITION) autoTips[i] = count; // one that ends before TELEOP counts as AUTO
                auto[i] = new Score(auto[i].left(), auto[i].autoPark(), false, autoTips[i], 0, 0, 0, 0, 0);
                if (phase == Phase.AUTO && a == alliance) auto[i] = new Score(!now.touchesWall(), now.isParked(a), false, autoTips[i], 0, 0, 0, 0, 0);
                tell(a, scores[i], scores[i] = Score.of(a, now, auto[i], tips[i], a == alliance && phase != Phase.AUTO && phase != Phase.TRANSITION));
            }
            if (!practice) check(seconds, now, robot);
        }
        if (practice || phase == Phase.OVER) return;
        Phase next = time < AUTO_SECONDS - 1e-9 ? Phase.AUTO : time < AUTO_SECONDS + TRANSITION_SECONDS - 1e-9 ? Phase.TRANSITION : time < AUTO_SECONDS + TRANSITION_SECONDS + TELEOP_SECONDS - 1e-9 ? Phase.TELEOP : Phase.OVER;
        if (next == phase) return;
        phase = next;
        if (next == Phase.TRANSITION) {
            Score own = auto[alliance.ordinal()];
            if (own.left()) say("LEAVE", Score.LEAVE, alliance, null);
            if (own.autoPark()) say("PARK in AUTO", Score.PARK, alliance, null);
        } else say(next.label, 0, null, null);
    }

    /** Says what just scored in a FLOWER. Other points change too often to list. */
    private void tell(Alliance a, Score before, Score now) {
        if (now.inFlowers() > before.inFlowers()) say("In your FLOWERS: " + now.inFlowers(), (now.inFlowers() - before.inFlowers()) * Score.IN_FLOWER, a, null);
        if (now.bottomNectar() > before.bottomNectar()) say("Bottom NECTAR", Score.BOTTOM_NECTAR, a, null);
    }

    private void check(double seconds, Snapshot now, Robot robot) {
        look(Rule.MOVING, phase == Phase.TRANSITION && robot.powered(), seconds);
        look(Rule.MOVING_AFTER, phase == Phase.OVER && robot.powered(), seconds);
        look(Rule.TOO_MANY, robot.held().size() > 4, seconds);
        look(Rule.OTHER_NECTAR, robot.held().stream().anyMatch(i -> Staging.piece(i).owner == alliance.other()), seconds);
        look(Rule.HIVE, robot.touchesHive(), seconds + HELD_SECONDS);
        look(Rule.CAUGHT, robot.caught(), seconds + HELD_SECONDS);
        look(Rule.TOO_BIG, robot.tooBig(), seconds);
        if (isLastMinute()) return;
        for (int i = Sizes.ALL_POLLEN; i < now.pieces().length; i++) {
            if (now.waiting()[i] || now.cells()[i] != 0 || Snapshot.flower(now.pieces()[i], Sizes.NECTAR / 2) < 0) { earlyNectar.remove(i); continue; }
            if (earlyNectar.add(i)) say(Rule.EARLY_NECTAR.text, 0, alliance, Rule.EARLY_NECTAR);
        }
    }

    private void look(Rule rule, boolean wrong, double seconds) {
        int i = rule.ordinal();
        broken[i] = wrong ? broken[i] + seconds : Math.max(0, Math.min(1, broken[i]) - seconds / 2);
        if (broken[i] >= HELD_SECONDS && reported.add(rule)) say(rule.text, 0, alliance, rule);
        if (broken[i] == 0) reported.remove(rule);
    }

    private void say(String text, int points, Alliance a, Rule rule) { events.add(new Event(time, text, points, a, rule)); }
}
