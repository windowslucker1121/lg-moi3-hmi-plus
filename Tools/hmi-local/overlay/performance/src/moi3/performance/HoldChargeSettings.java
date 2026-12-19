package moi3.performance;

import de.vw.mib.asl.framework.api.dsiproxy.DSIProxy;
import de.vw.mib.asl.framework.api.dsiproxy.DSIProxyFactory;

/** Process lifecycle for the held key, independent of the settings page. */
final class HoldChargeSettings {
    private static HoldCharge charge;
    private static long lastConnect;
    private static boolean failed;

    private HoldChargeSettings() {}

    /** Null when the feature has stopped after an unexpected error. */
    static HoldCharge state() {return failed ? null : charge;}

    static void tick(long now) {
        if (failed) return;
        try {
            if (charge == null) charge = new HoldCharge(new HoldChargePreference(HoldChargePreference.file()));
            // Vehicle data and keys are first observed when the option is switched on.
            if (!charge.attached() && charge.options().enabled && (lastConnect == 0 || now - lastConnect >= 1000000000L)) {
                lastConnect = now;
                try {
                    DSIProxy proxy = DSIProxyFactory.getDSIProxyAPI().getDSIProxy();
                    charge.attach(new HoldChargeBackend(proxy, charge));
                } catch (RuntimeException unavailable) {}
            }
            charge.tick();
        } catch (RuntimeException | LinkageError failure) {
            failed = true;
            System.err.println("[HOLD CHARGE] Stopped: " + failure);
        }
    }
}
