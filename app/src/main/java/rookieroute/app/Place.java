package rookieroute.app;

import java.util.Arrays;
import java.util.Locale;
import rookieroute.game.Alliance;
import rookieroute.game.Staging;
import rookieroute.sim.Field;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotState;
import rookieroute.sim.Setting;

/** What was chosen for the field: which one, whose side, where the robot starts, and a MATCH with rules or practice. At is null unless the robot was put somewhere by hand. */
record Place(Field field, Alliance alliance, Staging.Start start, boolean match, RobotState at) {
    static Place of(RobotSetup.Kind kind) { return new Place(Field.first(kind), Alliance.BLUE, Staging.Start.BY_THE_HIVE, true, null); }

    Setting setting() {
        Setting usual = field == Field.BIOBUZZ ? Setting.biobuzz(alliance, start, match) : Setting.of(field == Field.BALLS ? RobotSetup.Kind.LAUNCHER : RobotSetup.Kind.ARM, field);
        return at == null ? usual : usual.at(at);
    }
    Place on(Field next) { return new Place(next, alliance, start, match, null); }
    Place side(Alliance next) { return new Place(field, next, start, match, null); }
    Place from(Staging.Start next) { return new Place(field, alliance, next, match, null); }
    Place match(boolean on) { return new Place(field, alliance, start, on, on ? null : at); }
    Place at(RobotState next) { return new Place(field, alliance, start, match, next); }

    String saved() { return field + " " + alliance + " " + start + " " + (match ? "MATCH" : "PRACTICE") + (at == null ? "" : String.format(Locale.ROOT, " %.4f %.4f %.4f", at.x(), at.y(), at.heading())); }
    /** Anything that can't be read is as usual. Projects from before there was a choice have none of it. */
    static Place read(String text, RobotSetup.Kind kind) {
        Place usual = of(kind);
        String[] words = text.strip().split(" ");
        if (words.length < 4) return usual;
        try {
            RobotState at = null;
            Field field = Field.valueOf(words[0]);
            if (words.length == 7) {
                double[] n = Arrays.stream(words, 4, 7).mapToDouble(Double::parseDouble).toArray();
                if (n[0] > 0 && n[1] > 0 && n[0] < field.size && n[1] < field.size && Double.isFinite(n[2])) at = RobotState.at(n[0], n[1], n[2]);
            }
            return new Place(field, Alliance.valueOf(words[1]), Staging.Start.valueOf(words[2]), words[3].equals("MATCH"), at);
        } catch (IllegalArgumentException damaged) { return usual; }
    }
}
