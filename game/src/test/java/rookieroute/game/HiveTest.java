package rookieroute.game;

import static org.junit.jupiter.api.Assertions.*;
import static rookieroute.game.Sizes.*;

import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.ode4j.math.DVector3;
import org.ode4j.ode.*;

/** The HIVE has to pass the four tests of the Field Acceptance Checklist, with balls that land anywhere in it. */
class HiveTest {
    private static final int TRIES = 6;
    @BeforeAll static void init() { OdeHelper.initODE2(0); }

    /** Checklist 2.3 to 2.6. */
    @ParameterizedTest(name = "{0} NECTAR and {1} POLLEN tip it: {2}")
    @CsvSource({"0, 7, false", "0, 8, true", "3, 2, false", "3, 3, true"})
    void itTipsWithTheOfficialLoads(int nectar, int pollen, boolean tips) {
        for (int i = 1; i <= TRIES; i++) {
            Alliance alliance = i % 2 == 0 ? Alliance.BLUE : Alliance.RED;
            Hive hive = load(nectar, pollen, i, alliance, i > TRIES / 2);
            assertEquals(tips ? 1 : 0, hive.tips(), "try " + i);
            assertTrue(hive.isResting(), "try " + i + " ends against a stop");
            assertEquals((alliance == Alliance.BLUE ? 1 : -1) * (tips ? -1 : 1), hive.raised());
        }
    }

    /** Puts the balls in one at a time, gently or falling from the opening. */
    private static Hive load(int nectar, int pollen, long seed, Alliance alliance, boolean thrown) {
        OdeMath.dRandSetSeed(seed);
        Estimates e = Estimates.DEFAULT;
        DWorld world = OdeHelper.createWorld();
        world.setGravity(0, 0, -9.81); world.setERP(0.4); world.setCFM(1e-5); world.setContactMaxCorrectingVel(0.6); world.setContactSurfaceLayer(0.0003);
        DSpace space = OdeHelper.createSimpleSpace();
        DJointGroup touches = OdeHelper.createJointGroup();
        OdeHelper.createPlane(space, 0, 0, 1, 0);
        Hive hive = new Hive(world, space, alliance, e, 32);
        Random r = new Random(seed);
        int all = nectar + pollen;
        for (int step = 0; step < 200 * (all + 6); step++) {
            if (step % 200 == 0 && step / 200 < all) {
                DVector3 at = hive.inRaised(r.nextDouble() * 14 - 7, thrown ? 9 + 2 * r.nextDouble() : 3 + 3 * r.nextDouble(), thrown ? 4 : 2 + r.nextDouble());
                Balls.add(world, space, step / 200 < nectar ? Piece.nectar(alliance) : Piece.POLLEN, e, 16, at.get0(), at.get1(), at.get2());
            }
            hive.push();
            space.collide(null, (data, a, b) -> {
                DBody first = a.getBody(), second = b.getBody();
                if (first == second) return;
                DContactBuffer contacts = new DContactBuffer(4);
                int count = OdeHelper.collide(a, b, 4, contacts.getGeomBuffer());
                for (int i = 0; i < count; i++) {
                    DContact contact = contacts.get(i);
                    contact.surface.mode = OdeConstants.dContactApprox1 | OdeConstants.dContactBounce;
                    contact.surface.mu = e.ballGrip(); contact.surface.bounce = e.cellBounce(); contact.surface.bounce_vel = 0.4;
                    OdeHelper.createContactJoint(world, touches, contact).attach(first, second);
                }
            });
            world.quickStep(0.005);
            touches.empty();
            hive.read();
        }
        return hive;
    }
}
