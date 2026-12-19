package moi3.performance;

import de.vw.mib.asl.framework.api.dsiproxy.DSIProxy;
import de.vw.mib.asl.framework.api.dsiproxy.DSIProxyInterceptor;
import de.vw.mib.asl.framework.api.dsiproxy.DSIServiceStateListener;
import de.vw.mib.asl.framework.internal.framework.dsi.util.RuntimeGeneratedConstants;
import de.vw.mib.asl.framework.internal.framework.dsi.util.Utils;
import de.vw.mib.asl.internal.sound.ASLSoundData;
import de.vw.mib.asl.internal.sound.component.SoundComponent;
import org.dsi.ifc.base.DSIListener;
import org.dsi.ifc.cardrivingcharacteristics.CharismaViewOptions;
import org.dsi.ifc.cardrivingcharacteristics.DSICarDrivingCharacteristics;
import org.dsi.ifc.cardrivingcharacteristics.DSICarDrivingCharacteristicsListener;
import org.dsi.ifc.carhybrid.DSICarHybrid;
import org.dsi.ifc.carhybrid.DSICarHybridListener;
import org.dsi.ifc.carhybrid.HybridChargeTrend;
import org.dsi.ifc.keypanel.DSIKeyPanelListener;
import org.dsi.ifc.powermanagement.ClampSignal;
import org.dsi.ifc.powermanagement.DSIPowerManagement;
import org.dsi.ifc.powermanagement.DSIPowerManagementListener;

/** Observes the steering-wheel keys and the hybrid state, and sends the factory taps. */
final class HoldChargeBackend implements HoldCharge.Vehicle {
    private static final int STEERING_WHEEL = 4;
    private static final long RETRY_MS = 5000;

    /**
     * The proxy drops a subscription to a service that is not registered yet, and the vehicle services register
     * after HMI+ starts. Subscribe only once the proxy reports the service, and again after each registration.
     */
    private abstract class Service implements DSIServiceStateListener {
        private final Class<?> type;
        private boolean watched, registered;
        private int registrations, subscription;
        private long retryAt = Long.MIN_VALUE;

        Service(Class<?> type) {this.type = type;}

        abstract void subscribe();
        abstract void invalidate();

        void connect() {
            if (now() < retryAt) return;
            try {
                if (!watched) {
                    proxy.addServiceStateListener(type, 0, this);
                    watched = true;
                }
                int current;
                synchronized (HoldChargeBackend.this) {
                    if (!registered || ready()) return;
                    current = registrations;
                }
                subscribe();
                synchronized (HoldChargeBackend.this) {subscription = current;}
            } catch (RuntimeException failure) {
                retryAt = now() + RETRY_MS;
                System.err.println("[HOLD CHARGE] " + type.getSimpleName() + " subscription failed: " + failure);
            }
        }

        boolean ready() {return registered && subscription == registrations;}

        public void registered(String name, int instance) {
            if (instance != 0) return;
            synchronized (HoldChargeBackend.this) {
                registered = true;
                registrations++;
            }
        }

        public void unregistered(String name, int instance) {
            if (instance != 0) return;
            synchronized (HoldChargeBackend.this) {
                registered = false;
                invalidate();
            }
        }
    }

    private final DSIProxy proxy;
    private final HoldCharge owner;
    private final DSICarDrivingCharacteristics driving;
    private final DSICarHybrid hybrid;
    private final DSIPowerManagement power;
    private boolean ignition, keysObserved;
    private CharismaViewOptions options;
    private Integer operationMode;
    private HybridChargeTrend trend;
    private long modeSequence, modeAt, trendSequence, trendAt;

    private final DSICarDrivingCharacteristicsListener drivingListener = new DSICarDrivingCharacteristicsListener() {
        public void updateCharismaActiveOperationMode(int value, int valid) {
            synchronized (HoldChargeBackend.this) {
                operationMode = valid == DSIListener.ATTRVALIDFLAG_VALID ? Integer.valueOf(value) : null;
                modeSequence++;
                modeAt = now();
            }
        }
        public void updateCharismaViewOptions(CharismaViewOptions value, int valid) {
            synchronized (HoldChargeBackend.this) {options = valid == DSIListener.ATTRVALIDFLAG_VALID ? value : null;}
        }
        public void asyncException(int code, String message, int request) {
            synchronized (HoldChargeBackend.this) {operationMode = null;}
        }
    };
    private final DSICarHybridListener hybridListener = new DSICarHybridListener() {
        public void updateHybridChargeTrend(HybridChargeTrend value, int valid) {
            synchronized (HoldChargeBackend.this) {
                trend = valid == DSIListener.ATTRVALIDFLAG_VALID ? value : null;
                trendSequence++;
                trendAt = now();
            }
        }
        public void asyncException(int code, String message, int request) {
            synchronized (HoldChargeBackend.this) {trend = null;}
        }
    };
    private final DSIPowerManagementListener powerListener = new DSIPowerManagementListener() {
        public void updateClampSignal(ClampSignal value, int valid) {
            synchronized (HoldChargeBackend.this) {ignition = valid == DSIListener.ATTRVALIDFLAG_VALID && value != null && value.clamp15;}
        }
        public void asyncException(int code, String message, int request) {
            synchronized (HoldChargeBackend.this) {ignition = false;}
        }
    };

    private final Service drivingService = new Service(DSICarDrivingCharacteristics.class) {
        void subscribe() {
            driving.setNotification(new int[]{DSICarDrivingCharacteristics.ATTR_CHARISMAACTIVEOPERATIONMODE,
                    DSICarDrivingCharacteristics.ATTR_CHARISMAVIEWOPTIONS}, drivingListener);
        }
        void invalidate() {
            operationMode = null;
            options = null;
        }
    };
    private final Service hybridService = new Service(DSICarHybrid.class) {
        void subscribe() {hybrid.setNotification(DSICarHybrid.ATTR_HYBRIDCHARGETREND, hybridListener);}
        void invalidate() {trend = null;}
    };
    private final Service powerService = new Service(DSIPowerManagement.class) {
        void subscribe() {power.setNotification(DSIPowerManagement.ATTR_CLAMPSIGNAL, powerListener);}
        void invalidate() {ignition = false;}
    };

    HoldChargeBackend(DSIProxy proxy, HoldCharge owner) {
        this.proxy = proxy;
        this.owner = owner;
        driving = (DSICarDrivingCharacteristics) proxy.getService(null, DSICarDrivingCharacteristics.class);
        hybrid = (DSICarHybrid) proxy.getService(null, DSICarHybrid.class);
        power = (DSIPowerManagement) proxy.getService(null, DSIPowerManagement.class);
        if (driving == null || hybrid == null || power == null) throw new IllegalStateException("Hybrid services are not available");
    }

    public long now() {return System.nanoTime() / 1000000L;}

    public void connect() {
        powerService.connect();
        hybridService.connect();
        drivingService.connect();
        if (!keysObserved) keysObserved = observeKeys();
    }

    /** Keys are only observed: mute, volume and every other factory key function stay as they are. */
    private boolean observeKeys() {
        final int listener = Utils.getTypeIndex(DSIKeyPanelListener.class.getName());
        DSIProxyInterceptor observer = new DSIProxyInterceptor() {
            public boolean before(String name, int instance, int method, Object[] args) {
                try {
                    if (args != null && args.length > 2 && Integer.valueOf(STEERING_WHEEL).equals(args[0])
                            && args[1] instanceof Integer && args[2] instanceof Integer
                            && "updateKey2".equals(Utils.getRuntimeListenerMethodName(listener, method))) {
                        owner.key((Integer) args[1], (Integer) args[2], now());
                    }
                } catch (RuntimeException | LinkageError unavailable) {
                    // Observing must never interrupt the factory key handling.
                }
                return true;
            }
            public void after(String name, int instance, int method, Object[] args) {}
        };
        boolean observed = false;
        for (int instance = 0; instance < RuntimeGeneratedConstants.INST_NMBS[listener]; instance++) {
            try {
                proxy.addListenerInterceptor(DSIKeyPanelListener.class, instance, observer);
                observed = true;
            } catch (RuntimeException absent) {
                // Not every key-panel instance exists on every unit.
            }
        }
        return observed;
    }

    public synchronized boolean ready() {
        return keysObserved && powerService.ready() && hybridService.ready() && drivingService.ready();
    }

    public synchronized HoldChargeState read() {
        return new HoldChargeState(ignition, options, operationMode, modeSequence, modeAt, trend, trendSequence, trendAt);
    }

    public void send(HoldChargeTap tap) {
        if (!ready()) throw new IllegalStateException("Hybrid services are not ready");
        tap.send(driving, hybrid);
    }

    public boolean muted() {return ASLSoundData.isUserMuteStarted;}

    public void mute(boolean muted) {
        try {
            SoundComponent.getSoundController().getAudiomanagementController().setMuteEntertainment(muted);
        } catch (RuntimeException failure) {
            System.err.println("[HOLD CHARGE] Mute not restored: " + failure);
        }
    }
}
