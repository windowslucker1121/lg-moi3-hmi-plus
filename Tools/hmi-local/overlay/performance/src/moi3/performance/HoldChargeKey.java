package moi3.performance;

/**
 * Recognises one long hold of the trigger key. Only a key event can complete a hold, never elapsed time,
 * so a lost release cannot start anything.
 */
final class HoldChargeKey {
    static final int RELEASED = 0, PRESSED = 1, DOUBLE_PRESSED = 2, LONG_PRESSED = 3, LONG_PRESSED_2 = 4, LONG_PRESSED_3 = 5;
    /** Time after the press at which the key panel reports each state. */
    private static final long[] REACHED_MS = {0, 0, 0, 810, 2010, 3000};
    private static final long REPEAT_MS = 50, STALE_MS = 30000;

    private int lastState = -1, longest;
    private long lastStateAt, start, lastEvent;
    private boolean holding, fired, ignoreRest;

    /** Returns true once per hold, for the event that proves the key was held for holdMs. */
    boolean event(int state, long holdMs, long now) {
        if (state < RELEASED || state > LONG_PRESSED_3 || repeated(state, now)) return false;
        if (state == PRESSED || state == DOUBLE_PRESSED) {
            ignoreRest = false;
            begin(now);
            return false;
        }
        if (state == RELEASED) {
            ignoreRest = false;
            // The panel sends nothing after its third long state; a longer hold completes on release.
            boolean complete = holding && !fired && longest >= LONG_PRESSED_2 && now - start >= holdMs && !stale(now);
            holding = false;
            fired |= complete;
            return complete;
        }
        if (ignoreRest) return false;
        if (!holding || stale(now)) begin(now - REACHED_MS[state]);
        lastEvent = now;
        longest = Math.max(longest, state);
        if (fired || holdMs > REACHED_MS[state]) return false;
        fired = true;
        return true;
    }

    /** Whether the current hold, or the one just released, was recognised. */
    boolean fired() {return fired;}

    /** Drops the press in progress; its remaining events are ignored. */
    void cancel() {
        holding = false;
        fired = false;
        ignoreRest = true;
    }

    private void begin(long at) {
        holding = true;
        fired = false;
        longest = PRESSED;
        start = at;
        lastEvent = at;
    }

    private boolean stale(long now) {return now < lastEvent || now - lastEvent > STALE_MS;}

    /** Several key-panel instances can deliver the same update; a real key never repeats a state this fast. */
    private boolean repeated(int state, long now) {
        if (state == lastState && now >= lastStateAt && now - lastStateAt < REPEAT_MS) return true;
        lastState = state;
        lastStateAt = now;
        return false;
    }
}
