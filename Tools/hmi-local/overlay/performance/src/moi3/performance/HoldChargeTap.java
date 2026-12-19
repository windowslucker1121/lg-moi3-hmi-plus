package moi3.performance;

import org.dsi.ifc.cardrivingcharacteristics.DSICarDrivingCharacteristics;
import org.dsi.ifc.carhybrid.DSICarHybrid;

/** The three taps of the factory hybrid screen that may be sent, each with the factory's own requests and order. */
enum HoldChargeTap {
    HYBRID {
        void send(DSICarDrivingCharacteristics driving, DSICarHybrid hybrid) {
            driving.setCharismaActiveOperationMode(DSICarDrivingCharacteristics.CHARISMAOPERATIONMODE_HYBRIDMODE);
        }
    },
    INDIVIDUAL {
        void send(DSICarDrivingCharacteristics driving, DSICarHybrid hybrid) {
            driving.setCharismaActiveOperationMode(DSICarDrivingCharacteristics.CHARISMAOPERATIONMODE_SOCCONTROLMODE);
            hybrid.setHybridChargeTrend(FACTORY_LEVEL, DSICarHybrid.HYBRIDTRENDSELECTION_HOLD);
        }
    },
    PLUS {
        void send(DSICarDrivingCharacteristics driving, DSICarHybrid hybrid) {
            hybrid.setHybridChargeTrend(FACTORY_LEVEL, DSICarHybrid.HYBRIDTRENDSELECTION_INCREASE);
            driving.setCharismaActiveOperationMode(DSICarDrivingCharacteristics.CHARISMAOPERATIONMODE_CHARGINGMODE);
        }
    };

    /** The factory never requests a level; the vehicle moves its own target one step per tap. */
    private static final int FACTORY_LEVEL = 255;

    abstract void send(DSICarDrivingCharacteristics driving, DSICarHybrid hybrid);
}
