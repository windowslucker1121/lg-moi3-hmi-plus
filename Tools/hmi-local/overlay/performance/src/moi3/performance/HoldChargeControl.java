package moi3.performance;

/**
 * Raises the battery charge target with the taps of the factory hybrid screen: Hybrid, Individual, then "+".
 * Each tap follows only after the vehicle confirmed the previous one. A missing confirmation ends the sequence;
 * no tap is repeated because it went unanswered.
 */
final class HoldChargeControl {
    static final long CONFIRM_MS = 5000;
    static final int MAX_PLUS = 5;
    static final String CHARGE_TARGET = "Charge target ";
    private static final long RESULT_MS = 4000;
    /** The vehicle's target steps are 15, 35, 55, 75 and 100 %. */
    private static final int LOWEST_LEVEL = 15, FULL_LEVEL = 100;

    private final HoldCharge.Vehicle vehicle;
    private HoldChargeTap pending;
    private long modeBefore, trendBefore, deadline, resultUntil;
    private int levelBefore, plus;
    private String result;

    HoldChargeControl(HoldCharge.Vehicle vehicle) {this.vehicle = vehicle;}

    /** Starts the sequence for one completed hold. */
    void hold(boolean full) {
        if (pending != null) return;
        HoldChargeState state = vehicle.read();
        plus = 0;
        if (!state.canRaise()) {
            finish("Temporarily unavailable");
            return;
        }
        switch (state.mode) {
            case ELECTRIC:
                if (state.canSelectHybrid()) send(HoldChargeTap.HYBRID, state);
                else finish("Temporarily unavailable");
                break;
            case HYBRID:
                send(HoldChargeTap.INDIVIDUAL, state);
                break;
            case HELD:
            case LOWERED:
                raise(state);
                break;
            case RAISED:
                if (state.level < LOWEST_LEVEL) finish("Temporarily unavailable");
                else if (full) raise(state);
                else finish(target(state));
                break;
            default:
                finish("Temporarily unavailable");
        }
    }

    void tick(boolean full) {
        if (pending == null) return;
        // Read the clock first: every readback that arrived before it is part of the snapshot.
        long now = vehicle.now();
        HoldChargeState state = vehicle.read();
        if (!state.ignition) {
            cancel();
            return;
        }
        boolean modeAnswered = state.modeSequence > modeBefore && state.modeAt < deadline;
        boolean trendAnswered = state.trendSequence > trendBefore && state.trendAt < deadline;
        switch (pending) {
            case HYBRID:
                if (modeAnswered && state.mode == HoldChargeState.Mode.HYBRID) {
                    if (state.canRaise()) send(HoldChargeTap.INDIVIDUAL, state);
                    else finish("Temporarily unavailable");
                    return;
                }
                break;
            case INDIVIDUAL:
                if ((modeAnswered || trendAnswered) && state.mode == HoldChargeState.Mode.HELD) {
                    raise(state);
                    return;
                }
                break;
            default:
                // The vehicle confirms "+" with the trend alone; it never reports the charging mode.
                if (trendAnswered && state.mode == HoldChargeState.Mode.RAISED && state.level > levelBefore) {
                    if (full && state.level >= LOWEST_LEVEL && plus < MAX_PLUS) raise(state);
                    else finish(target(state));
                    return;
                }
                if (trendAnswered && plus > 1 && state.mode != HoldChargeState.Mode.RAISED) {
                    finish(target(state));
                    return;
                }
        }
        if (now >= deadline) finish("Change not confirmed");
    }

    /** Forgets the sequence; nothing is sent or undone. */
    void cancel() {
        pending = null;
        result = null;
    }

    String status() {
        if (pending != null) return "Changing…";
        if (result != null && vehicle.now() < resultUntil) return result;
        HoldChargeState state = vehicle.read();
        if (state.unsupported()) return "Not supported by this vehicle";
        return state.canRaise() ? "On" : "Temporarily unavailable";
    }

    private void raise(HoldChargeState state) {
        if (state.level >= FULL_LEVEL) finish(target(state));
        else if (!state.canRaise()) finish("Temporarily unavailable");
        else {
            plus++;
            send(HoldChargeTap.PLUS, state);
        }
    }

    private void send(HoldChargeTap tap, HoldChargeState state) {
        modeBefore = state.modeSequence;
        trendBefore = state.trendSequence;
        levelBefore = state.level;
        System.err.println("[HOLD CHARGE] " + tap + " requested; mode " + state.mode + ", target " + state.level + " %");
        try {
            vehicle.send(tap);
        } catch (RuntimeException failure) {
            System.err.println("[HOLD CHARGE] " + failure);
            finish("Change rejected");
            return;
        }
        pending = tap;
        deadline = vehicle.now() + CONFIRM_MS;
    }

    private void finish(String outcome) {
        System.err.println("[HOLD CHARGE] " + outcome);
        pending = null;
        result = outcome;
        resultUntil = vehicle.now() + RESULT_MS;
    }

    private static String target(HoldChargeState state) {return CHARGE_TARGET + state.level + " %";}
}
