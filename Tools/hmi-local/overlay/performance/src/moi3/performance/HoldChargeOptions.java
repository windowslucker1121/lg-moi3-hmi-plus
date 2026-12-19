package moi3.performance;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The saved choices for raising the charge target with a held key. */
final class HoldChargeOptions {
    static final int KEY_MUTE = 57;
    /** Steering-wheel keys offered as trigger: left roller, right roller, VIEW and voice. */
    static final int[] KEYS = {KEY_MUTE, 40, 119, 50};
    static final int[] SECONDS = {2, 3, 4, 5};
    static final HoldChargeOptions DEFAULT = new HoldChargeOptions(false, KEY_MUTE, 3, true, false);
    private static final Pattern SAVED = Pattern.compile(
            "enabled=(true|false)\nkey=(57|40|119|50)\nseconds=([2-5])\nfull=(true|false)\nrestoreMute=(true|false)\n");

    final boolean enabled;
    final int key;
    final int seconds;
    final boolean full;
    final boolean restoreMute;

    HoldChargeOptions(boolean enabled, int key, int seconds, boolean full, boolean restoreMute) {
        this.enabled = enabled;
        this.key = key;
        this.seconds = seconds;
        this.full = full;
        this.restoreMute = restoreMute;
    }

    /** Returns null unless the text is exactly what {@link #format()} writes. */
    static HoldChargeOptions parse(String text) {
        Matcher saved = SAVED.matcher(text);
        if (!saved.matches()) return null;
        return new HoldChargeOptions(Boolean.parseBoolean(saved.group(1)), Integer.parseInt(saved.group(2)),
                Integer.parseInt(saved.group(3)), Boolean.parseBoolean(saved.group(4)), Boolean.parseBoolean(saved.group(5)));
    }

    String format() {
        return "enabled=" + enabled + "\nkey=" + key + "\nseconds=" + seconds + "\nfull=" + full + "\nrestoreMute=" + restoreMute + "\n";
    }

    HoldChargeOptions enabled(boolean value) {return new HoldChargeOptions(value, key, seconds, full, restoreMute);}
    HoldChargeOptions key(int value) {return new HoldChargeOptions(enabled, value, seconds, full, restoreMute);}
    HoldChargeOptions seconds(int value) {return new HoldChargeOptions(enabled, key, value, full, restoreMute);}
    HoldChargeOptions full(boolean value) {return new HoldChargeOptions(enabled, key, seconds, value, restoreMute);}
    HoldChargeOptions restoreMute(boolean value) {return new HoldChargeOptions(enabled, key, seconds, full, value);}

    /** Only the left roller press toggles mute. */
    boolean restoresMute() {return restoreMute && key == KEY_MUTE;}
}
