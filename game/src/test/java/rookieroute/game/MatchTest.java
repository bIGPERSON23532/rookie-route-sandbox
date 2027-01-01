package rookieroute.game;

import static org.junit.jupiter.api.Assertions.*;
import static rookieroute.game.Sizes.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Plays scripted MATCHES: what each thing scores (manual table 10-2) and when each warning comes. */
class MatchTest {
    private static final Alliance BLUE = Alliance.BLUE, RED = Alliance.RED;
    private static final int POLLEN_1 = 10, RED_NECTAR = 40, BLUE_NECTAR = 48;
    private static final Match.Robot QUIET = new Match.Robot(false, List.of(), false, false, false);

    private final double[][] at = new double[56][];
    private final int[] cells = new int[56];
    private final boolean[] waiting = new boolean[56];
    private double robotX = 0.5 + 9, robotY = 30;
    private Match.Robot robot = QUIET;
    private int redTips, blueTips;
    private int[] raised = {-1, 1};
    private Match match = new Match(BLUE, false);

    { Arrays.setAll(at, i -> new double[] {5, 5, 1.4}); } // in nobody's way

    private void run(double seconds) {
        double h = 9;
        double[][] corners = {{robotX - h, robotY - h}, {robotX + h, robotY - h}, {robotX + h, robotY + h}, {robotX - h, robotY + h}};
        for (int i = 0; i < Math.round(seconds / 0.05); i++) match.step(0.05, new Snapshot(at, cells, waiting, corners, raised), redTips, blueTips, robot);
    }
    private int blue() { return match.score(BLUE).total(); }
    private long warnings(Match.Rule rule) { return match.events().stream().filter(e -> e.rule() == rule).count(); }
    private void byTheWall() { robotY = INSIDE / 2 - 9; }
    private void inLoadingZone() { robotX = INSIDE / 2 - 9; robotY = -35; }

    @Test void theClockHasItsThreeParts() {
        assertEquals(Match.Phase.READY, match.phase());
        run(3);
        assertEquals(Match.Phase.READY, match.phase(), "nothing counts before the start");
        match.start(); run(29.9); assertEquals(Match.Phase.AUTO, match.phase());
        run(0.2); assertEquals(Match.Phase.TRANSITION, match.phase());
        run(8); assertEquals(Match.Phase.TELEOP, match.phase()); assertFalse(match.isLastMinute());
        run(60); assertTrue(match.isLastMinute());
        run(60); assertEquals(Match.Phase.OVER, match.phase()); assertFalse(match.isSettled());
        run(5.1); assertTrue(match.isSettled());
    }

    @Test void leaveIs3() { byTheWall(); match.start(); run(20); assertEquals(0, blue()); robotY = 30; run(15); assertEquals(3, blue()); byTheWall(); run(20); assertEquals(3, blue(), "coming back later changes nothing"); }
    @Test void leavingInTeleopIsNothing() { byTheWall(); match.start(); run(39); robotY = 30; run(5); assertEquals(0, blue()); }
    @Test void parkIs5Twice() { byTheWall(); match.start(); run(10); inLoadingZone(); run(25); assertEquals(5, blue()); run(130); assertEquals(10, blue()); }
    @Test void parkOnlyCountsWhereItEnds() { match.startWithTeleop(); inLoadingZone(); run(60); robotX = 30; robotY = 0; run(70); assertEquals(0, blue()); }
    @Test void aTipIs20() { byTheWall(); match.start(); run(5); blueTips = 1; run(5); assertEquals(20, blue()); assertEquals(1, match.score(BLUE).autoTips()); run(30); blueTips = 3; run(1); assertEquals(60, blue()); assertEquals(1, match.score(BLUE).autoTips()); assertEquals(0, match.score(RED).total()); }
    @Test void aTipInTheTransitionCountsAsAuto() { match.start(); run(33); blueTips = 1; run(1); assertEquals(1, match.score(BLUE).autoTips()); }
    @Test void leftInTheRaisedCellIs2() {
        match.startWithTeleop();
        at[POLLEN_1] = new double[] {12, 14, 55}; cells[POLLEN_1] = 1;
        at[BLUE_NECTAR] = new double[] {12, 14, 55}; cells[BLUE_NECTAR] = 1;
        at[11] = new double[] {12, -14, 30}; cells[11] = -1; // the lower one doesn't count
        at[12] = new double[] {-12, -14, 55}; cells[12] = -1; // red's raised CELL
        run(1);
        assertEquals(4, blue());
        assertEquals(2, match.score(RED).total());
    }
    @Test void theGardenIs1() { match.startWithTeleop(); at[POLLEN_1] = new double[] {60, 69, 1.4}; at[11] = new double[] {60, 66.8, 1.4}; at[12] = new double[] {60, 66, 1.4}; run(1); assertEquals(2, blue(), "one in it, one partly, one beside it"); at[13] = new double[] {-60, -69, 1.4}; run(1); assertEquals(1, match.score(RED).total()); }

    private void fill(int flower, int... balls) { double[] f = FieldBuilder.flower(flower, false); for (int i = 0; i < balls.length; i++) at[balls[i]] = new double[] {f[0], f[1], 7 + 3.3 * i}; }
    @Test void aFlowerBelongsToTheTopNectar() {
        match.startWithTeleop(); run(70);
        fill(0, 1, 2); run(1); assertEquals(0, blue(), "POLLEN alone owns nothing");
        fill(0, 1, 2, BLUE_NECTAR); run(1); assertEquals(3 * 2 + 5, blue());
        fill(0, 1, 2, BLUE_NECTAR, RED_NECTAR); run(1);
        assertEquals(5, blue(), "blue keeps the bottom NECTAR");
        assertEquals(4 * 2, match.score(RED).total());
    }
    @Test void rankingPoints() {
        match.start(); run(39);
        blueTips = 3; run(1); assertEquals(0, match.score(BLUE).rankingPoints());
        blueTips = 4; run(1); assertEquals(1, match.score(BLUE).rankingPoints());
        blueTips = 7; run(1); assertEquals(2, match.score(BLUE).rankingPoints());
    }

    @Test void nectarEntersForEachTipAndInTheLastMinute() {
        assertFalse(match.mayEnter(BLUE));
        match.start(); run(10); assertEquals(-1, match.enter(BLUE));
        blueTips = 1; run(1); assertEquals(BLUE_NECTAR + 3, match.enter(BLUE)); assertEquals(-1, match.enter(BLUE));
        run(27); run(61); assertTrue(match.isLastMinute());
        for (int i = 4; i < 8; i++) assertEquals(BLUE_NECTAR + i, match.enter(BLUE));
        assertEquals(-1, match.enter(BLUE), "all five are on the field");
    }

    private void warns(Match.Rule rule, Match.Robot while_, double before) {
        run(before); robot = while_; run(1.5); assertEquals(1, warnings(rule)); run(1.5); assertEquals(1, warnings(rule), "once, not all the time"); robot = QUIET; run(3);
        robot = while_; run(1.5); assertEquals(2, warnings(rule), "again when it happens again");
    }
    @Test void movingInTheTransition() { match.start(); run(25); robot = new Match.Robot(true, List.of(), false, false, false); run(5); assertEquals(0, warnings(Match.Rule.MOVING)); run(2); assertEquals(1, warnings(Match.Rule.MOVING)); }
    @Test void movingAfterTheEnd() { match.startWithTeleop(); robot = new Match.Robot(true, List.of(), false, false, false); run(119); assertEquals(0, warnings(Match.Rule.MOVING_AFTER)); run(3); assertEquals(1, warnings(Match.Rule.MOVING_AFTER)); }
    @Test void moreThanFourPieces() { match.startWithTeleop(); warns(Match.Rule.TOO_MANY, new Match.Robot(false, List.of(1, 2, 3, 4, 5), false, false, false), 1); }
    @Test void fourPiecesAreFine() { match.startWithTeleop(); robot = new Match.Robot(false, List.of(1, 2, 3, BLUE_NECTAR), false, false, false); run(5); assertTrue(match.events().stream().allMatch(e -> e.rule() == null)); }
    @Test void theOthersNectar() { match.startWithTeleop(); warns(Match.Rule.OTHER_NECTAR, new Match.Robot(false, List.of(RED_NECTAR), false, false, false), 1); }
    @Test void touchingAHive() { match.startWithTeleop(); warns(Match.Rule.HIVE, new Match.Robot(false, List.of(), true, false, false), 1); }
    @Test void catchingFallingPieces() { match.startWithTeleop(); warns(Match.Rule.CAUGHT, new Match.Robot(false, List.of(), false, true, false), 1); }
    @Test void growingTooBig() { match.startWithTeleop(); warns(Match.Rule.TOO_BIG, new Match.Robot(false, List.of(), false, false, true), 1); }
    @Test void nectarInAFlowerTooEarly() { match.startWithTeleop(); run(5); fill(0, BLUE_NECTAR); run(1); assertEquals(1, warnings(Match.Rule.EARLY_NECTAR)); }
    @Test void nectarInAFlowerInTheLastMinute() { match.startWithTeleop(); run(61); fill(0, BLUE_NECTAR); run(1); assertEquals(0, warnings(Match.Rule.EARLY_NECTAR)); }
    @Test void practiceHasNoRules() { match = new Match(BLUE, true); robot = new Match.Robot(true, List.of(1, 2, 3, 4, RED_NECTAR), true, true, true); run(200); assertTrue(match.events().stream().allMatch(e -> e.rule() == null)); assertTrue(match.mayEnter(BLUE)); }
}
