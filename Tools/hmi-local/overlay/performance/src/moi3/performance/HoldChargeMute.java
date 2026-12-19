package moi3.performance;

/** Decides whether the factory mute toggled by releasing a held Mute key has to be undone, at most once per hold. */
final class HoldChargeMute {
    private static final long WINDOW_MS = 2000;
    private Boolean before;
    private boolean armed;
    private long deadline;

    /** muted is null when the state is unknown; then nothing is restored. */
    void pressed(Boolean muted) {
        before = muted;
        armed = false;
    }

    void released(boolean held, long now) {
        armed = held && before != null;
        deadline = now + WINDOW_MS;
    }

    void cancel() {
        before = null;
        armed = false;
    }

    boolean armed() {return armed;}

    /** Returns the mute state to set again, or null. */
    Boolean restore(boolean muted, long now) {
        if (!armed) return null;
        if (now > deadline) {
            armed = false;
            return null;
        }
        if (before.booleanValue() == muted) return null;
        armed = false;
        return before;
    }
}
