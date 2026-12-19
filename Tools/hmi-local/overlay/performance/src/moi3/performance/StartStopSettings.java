package moi3.performance;

import com.lge.mib3oi.dsi.base.ServiceManager;
import de.vw.mib.asl.clientapi.ASLClientAPIRegistry;
import de.vw.mib.asl.clientapi.car.devicecoding.eco.CarEcoDeviceCodingAPI;
import de.vw.mib.asl.clientapi.car.shortcutmenu.CarShortcutMenuAPI;
import de.vw.mib.asl.clientapi.car.viewoptions.eco.CarEcoViewOptionsAPI;
import org.osgi.framework.ServiceReference;

/** Process lifecycle for stop/start memory, independent of the settings page. */
final class StartStopSettings {
    private static StartStopMemory memory;
    private static long lastConnect;
    private StartStopSettings(){}
    static StartStopMemory state(){return memory;}
    static void tick(){
        long now=System.nanoTime();
        AllDrivingProfiles.tick();
        DrivingProfileSettings.tick();
        if(memory==null)memory=new StartStopMemory(new StartStopPreference(StartStopPreference.file(),true));
        if(memory.control==null&&(lastConnect==0||now-lastConnect>=1000000000L)){
            lastConnect=now;
            try{memory.control=connect();}catch(RuntimeException absent){}
        }
        boolean protectedWindow=DrivingProfileSettings.protectedPreferences(now);
        boolean profileBusy=DrivingProfileSettings.restoring();
        memory.tick(now,profileBusy,protectedWindow);
        LaneAssistSettings.tick(now,DrivingProfileSettings.feedback(),protectedWindow,profileBusy);
        HoldChargeSettings.tick(now);
    }
    private static StartStopControl connect(){
        if(ServiceManager.bundleContext==null)return null;
        ServiceReference ref=ServiceManager.bundleContext.getServiceReference(ASLClientAPIRegistry.class.getName());
        if(ref==null)return null;
        try{
            ASLClientAPIRegistry registry=(ASLClientAPIRegistry)ServiceManager.bundleContext.getService(ref);
            if(registry==null)return null;
            return new StartStopControl(registry.getAPI(CarShortcutMenuAPI.class,0),registry.getAPI(CarEcoViewOptionsAPI.class,0),registry.getAPI(CarEcoDeviceCodingAPI.class,0));
        }finally{ServiceManager.bundleContext.ungetService(ref);}
    }
}
