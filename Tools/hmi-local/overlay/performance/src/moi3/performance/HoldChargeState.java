package moi3.performance;

import org.dsi.ifc.cardrivingcharacteristics.CharismaViewOptions;
import org.dsi.ifc.cardrivingcharacteristics.DSICarDrivingCharacteristics;
import org.dsi.ifc.carhybrid.DSICarHybrid;
import org.dsi.ifc.carhybrid.HybridChargeTrend;
import org.dsi.ifc.global.CarViewOption;

/** One snapshot of the hybrid state reported by the vehicle. Invalid values are null. */
final class HoldChargeState {
    enum Mode {UNKNOWN, ELECTRIC, HYBRID, HELD, RAISED, LOWERED}

    final boolean ignition;
    final Mode mode;
    final int level;
    /** Count and arrival time of the readbacks, to tell the answer to a request from an older value. */
    final long modeSequence, modeAt, trendSequence, trendAt;
    private final CharismaViewOptions options;

    HoldChargeState(boolean ignition, CharismaViewOptions options, Integer operationMode, long modeSequence, long modeAt,
            HybridChargeTrend trend, long trendSequence, long trendAt) {
        this.ignition = ignition;
        this.options = options;
        this.mode = mode(operationMode, trend);
        this.level = trend == null ? 0 : trend.chargeLevelRequest;
        this.modeSequence = modeSequence;
        this.modeAt = modeAt;
        this.trendSequence = trendSequence;
        this.trendAt = trendAt;
    }

    /** With manual battery control the operation mode stays at SOC control; only the trend tells held, raised and lowered apart. */
    private static Mode mode(Integer operationMode, HybridChargeTrend trend) {
        if (operationMode == null) return Mode.UNKNOWN;
        switch (operationMode) {
            case DSICarDrivingCharacteristics.CHARISMAOPERATIONMODE_EVMODE: return Mode.ELECTRIC;
            case DSICarDrivingCharacteristics.CHARISMAOPERATIONMODE_HYBRIDMODE: return Mode.HYBRID;
            case DSICarDrivingCharacteristics.CHARISMAOPERATIONMODE_SUSTAININGMODE:
            case DSICarDrivingCharacteristics.CHARISMAOPERATIONMODE_CHARGINGMODE:
            case DSICarDrivingCharacteristics.CHARISMAOPERATIONMODE_SOCCONTROLMODE: break;
            default: return Mode.UNKNOWN;
        }
        switch (trend == null ? DSICarHybrid.HYBRIDTRENDSELECTION_NONE : trend.trendSelection) {
            case DSICarHybrid.HYBRIDTRENDSELECTION_HOLD: return Mode.HELD;
            case DSICarHybrid.HYBRIDTRENDSELECTION_INCREASE: return Mode.RAISED;
            case DSICarHybrid.HYBRIDTRENDSELECTION_DECREASE: return Mode.LOWERED;
            default: return Mode.UNKNOWN;
        }
    }

    /** The factory screen gates Individual and "+" on SOC control alone. */
    boolean canRaise() {return ignition && options != null && available(options.socControlMode);}

    boolean canSelectHybrid() {return ignition && options != null && available(options.evMode) && available(options.hybridMode);}

    boolean unsupported() {return options != null && (options.socControlMode == null || options.socControlMode.state == 0);}

    private static boolean available(CarViewOption option) {return option != null && option.state == 2 && option.reason == 0;}
}
