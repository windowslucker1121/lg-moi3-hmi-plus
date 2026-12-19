package moi3.performance;

/** Connects the held key, the saved choices and the vehicle. Nothing is evaluated or sent while switched off. */
final class HoldCharge {
    interface Preference {
        boolean loaded();
        HoldChargeOptions options();
        String failure();
        void save(HoldChargeOptions options);
    }

    interface Vehicle {
        /** Milliseconds on the clock that also stamps the readbacks. */
        long now();
        void connect();
        boolean ready();
        HoldChargeState read();
        void send(HoldChargeTap tap);
        boolean muted();
        void mute(boolean muted);
    }

    private final Preference preference;
    private final HoldChargeKey key = new HoldChargeKey();
    private final HoldChargeMute mute = new HoldChargeMute();
    private HoldChargeOptions options = HoldChargeOptions.DEFAULT;
    private boolean held;
    private volatile Vehicle vehicle;
    private HoldChargeControl control;

    HoldCharge(Preference preference) {this.preference = preference;}

    void attach(Vehicle vehicle) {
        control = new HoldChargeControl(vehicle);
        this.vehicle = vehicle;
    }

    boolean attached() {return vehicle != null;}
    boolean available() {return preference.loaded();}
    HoldChargeOptions options() {return preference.options();}

    void change(HoldChargeOptions next) {
        preference.save(next);
        apply();
    }

    /** Runs on a DSI thread: only records the hold, the HMI thread decides. */
    void key(int id, int state, long now) {
        synchronized (this) {
            if (!options.enabled || id != options.key || vehicle == null) return;
            if (key.event(state, options.seconds * 1000L, now)) held = true;
            if (!options.restoresMute()) return;
            if (state == HoldChargeKey.PRESSED || state == HoldChargeKey.DOUBLE_PRESSED) mute.pressed(vehicle.muted());
            else if (state == HoldChargeKey.RELEASED) mute.released(key.fired(), now);
        }
    }

    void tick() {
        apply();
        if (vehicle == null || !options.enabled) return;
        vehicle.connect();
        boolean start;
        Boolean restore;
        synchronized (this) {
            start = held;
            held = false;
            restore = mute.armed() ? mute.restore(vehicle.muted(), vehicle.now()) : null;
        }
        if (restore != null) vehicle.mute(restore);
        if (!vehicle.ready()) {
            control.cancel();
            return;
        }
        if (start) control.hold(options.full);
        control.tick(options.full);
    }

    /** Any changed choice drops the press in progress and the pending sequence. */
    private void apply() {
        HoldChargeOptions next = preference.options();
        synchronized (this) {
            if (next == options) return;
            options = next;
            key.cancel();
            mute.cancel();
            held = false;
        }
        if (control != null) control.cancel();
    }

    String status() {
        if (!preference.loaded()) return "Loading preference…";
        if (preference.failure() != null) return preference.failure();
        if (!options.enabled) return "Off";
        return vehicle == null || !vehicle.ready() ? "Vehicle data unavailable" : control.status();
    }
}
