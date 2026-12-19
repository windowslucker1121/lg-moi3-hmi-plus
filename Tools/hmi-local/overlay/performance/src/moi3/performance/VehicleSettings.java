package moi3.performance;

import moi3.i18n.HmiLanguage;

/** Presentation bridge to the existing preference owners; opening a page sends no requests. */
final class VehicleSettings {
    static final int STOP_START=600,PROFILE=601,STOP_STATUS=602,PROFILE_STATUS=603,WELCOME=604,GOODBYE=605;
    static final int ALL_PROFILES=606,ALL_PROFILES_STATUS=607,LANE_ASSIST=608,LANE_STATUS=609;
    static final int HOLD_CHARGE=610,HOLD_STATUS=611,HOLD_KEY=612,HOLD_TIME=613,HOLD_FULL=614,HOLD_MUTE=615;
    private VehicleSettings(){}
    static boolean owns(int kind){return kind>=STOP_START&&kind<=HOLD_MUTE;}
    static boolean information(int kind){return kind==STOP_STATUS||kind==PROFILE_STATUS||kind==ALL_PROFILES_STATUS||kind==LANE_STATUS||kind==HOLD_STATUS;}
    static boolean choice(int kind){return kind==HOLD_KEY||kind==HOLD_TIME;}
    static int[] kinds(){
        try{Class.forName("moi3.sound.SoundModule");return new int[]{STOP_START,STOP_STATUS,PROFILE,PROFILE_STATUS,LANE_ASSIST,LANE_STATUS,ALL_PROFILES,ALL_PROFILES_STATUS,HOLD_CHARGE,HOLD_STATUS,HOLD_KEY,HOLD_TIME,HOLD_FULL,HOLD_MUTE,WELCOME,GOODBYE};}
        catch(ClassNotFoundException absent){return new int[]{STOP_START,STOP_STATUS,PROFILE,PROFILE_STATUS,LANE_ASSIST,LANE_STATUS,ALL_PROFILES,ALL_PROFILES_STATUS,HOLD_CHARGE,HOLD_STATUS,HOLD_KEY,HOLD_TIME,HOLD_FULL,HOLD_MUTE};}
    }
    static String label(int kind){
        if(kind==STOP_START)return TileText.text("vehicle.stopStart");
        if(kind==LANE_ASSIST)return TileText.text("vehicle.rememberLaneAssist");
        if(kind==PROFILE)return TileText.text("vehicle.rememberProfile");
        if(kind==ALL_PROFILES)return TileText.text("vehicle.allProfiles");
        if(kind==HOLD_CHARGE)return TileText.text("vehicle.holdCharge");
        if(kind==HOLD_KEY)return TileText.text("vehicle.holdCharge.key");
        if(kind==HOLD_TIME)return TileText.text("vehicle.holdCharge.time");
        if(kind==HOLD_FULL)return TileText.text("vehicle.holdCharge.full");
        if(kind==HOLD_MUTE)return TileText.text("vehicle.holdCharge.restoreMute");
        if(kind==WELCOME||kind==GOODBYE){
            String key=kind==WELCOME?"welcome":"goodbye";
            return HmiLanguage.text("lifecycle-sound",key,kind==WELCOME?"Welcome sound":"Goodbye sound");
        }
        return localizedStatus(status(kind));
    }
    private static String status(int kind){
        if(kind==ALL_PROFILES_STATUS)return AllDrivingProfiles.status();
        if(kind==LANE_STATUS){LaneAssistMemory state=LaneAssistSettings.state();return state==null?"Vehicle data unavailable":state.status();}
        if(kind==HOLD_STATUS){HoldCharge state=HoldChargeSettings.state();return state==null?"Vehicle data unavailable":state.status();}
        if(kind==STOP_STATUS){StartStopMemory state=StartStopSettings.state();return state==null?"Vehicle data unavailable":state.status();}
        DrivingProfileMemory profile=DrivingProfileSettings.state();return profile==null?"Waiting for driving profile data":profile.status();
    }
    static boolean showInformation(int kind){String state=status(kind);return !"On".equals(state)&&!"Off".equals(state);}
    private static String localizedStatus(String state){
        switch(state){
            case "On":return TileText.text("common.on");
            case "Off":return TileText.text("common.off");
            case "Vehicle data unavailable":return TileText.text("vehicle.status.dataUnavailable");
            case "Not supported by this vehicle":return TileText.text("vehicle.status.unsupported");
            case "Temporarily unavailable":return TileText.text("vehicle.status.temporary");
            case "Changing…":return TileText.text("vehicle.status.changing");
            case "Change not confirmed":return TileText.text("vehicle.status.unconfirmed");
            case "Change rejected":return TileText.text("vehicle.status.rejected");
            case "Loading preference…":return TileText.text("vehicle.status.loading");
            case "Saving preference…":return TileText.text("vehicle.status.saving");
            case "Waiting for driving profile data":return TileText.text("vehicle.profile.waitingData");
            case "Loading driving profile memory…":return TileText.text("vehicle.profile.loadingMemory");
            case "Saving driving profile memory…":return TileText.text("vehicle.profile.savingMemory");
            case "Driving profiles unavailable":return TileText.text("vehicle.profile.unavailable");
            case "Restoring driving profile…":return TileText.text("vehicle.profile.restoring");
            case "Waiting for valid driving profile data":return TileText.text("vehicle.profile.waitingValid");
            case "Driving profile saved for next start":return TileText.text("vehicle.profile.saved");
            case "Waiting for vehicle standstill data":return TileText.text("vehicle.profile.waitingStandstill");
            case "Saved driving profile unavailable":return TileText.text("vehicle.profile.savedUnavailable");
            case "Waiting to restore driving profile":return TileText.text("vehicle.profile.waitingRestore");
            case "Driving profile request rejected":return TileText.text("vehicle.profile.requestRejected");
            case "Driving profile restore not confirmed":return TileText.text("vehicle.profile.restoreUnconfirmed");
            case "Driving profile restore skipped while driving":return TileText.text("vehicle.profile.skipped");
            case "Loading driving profiles…":return TileText.text("vehicle.profile.loadingAll");
            case "Saving driving profiles…":return TileText.text("vehicle.profile.savingAll");
            case "Waiting for available vehicle profile service":return TileText.text("vehicle.profile.waitingService");
            default:
                String waiting="Waiting for vehicle to confirm profile ";
                String rejected="Vehicle did not confirm profile ";
                if(state.startsWith(waiting)&&state.endsWith("…"))
                    return TileText.format("vehicle.profile.awaitingConfirmation",state.substring(waiting.length(),state.length()-1));
                if(state.startsWith(rejected))
                    return TileText.format("vehicle.profile.notConfirmed",state.substring(rejected.length()));
                if(state.startsWith(HoldChargeControl.CHARGE_TARGET)&&state.endsWith(" %"))
                    return TileText.format("vehicle.holdCharge.target",state.substring(HoldChargeControl.CHARGE_TARGET.length(),state.length()-2));
                return state;
        }
    }
    static boolean available(int kind){
        if(information(kind))return false;
        if(kind==ALL_PROFILES)return AllDrivingProfiles.available();
        if(holdCharge(kind)){
            HoldCharge state=HoldChargeSettings.state();
            if(state==null||!state.available())return false;
            HoldChargeOptions options=state.options();
            return kind==HOLD_CHARGE||options.enabled&&(kind!=HOLD_MUTE||options.key==HoldChargeOptions.KEY_MUTE);
        }
        if(kind==STOP_START){StartStopMemory state=StartStopSettings.state();return state!=null&&state.available();}
        if(kind==LANE_ASSIST){LaneAssistMemory state=LaneAssistSettings.state();return state!=null&&state.available();}
        if(kind==PROFILE){DrivingProfileMemory state=DrivingProfileSettings.state();return state!=null&&state.available();}
        try{return (Boolean)Class.forName("moi3.sound.SoundModule").getMethod("available").invoke(null);}
        catch(ReflectiveOperationException absent){return false;}
    }
    static boolean checked(int kind){
        if(kind==ALL_PROFILES)return AllDrivingProfiles.enabled();
        if(holdCharge(kind)){
            HoldChargeOptions options=holdOptions();
            return kind==HOLD_CHARGE?options.enabled:kind==HOLD_FULL?options.full:kind==HOLD_MUTE&&options.restoreMute;
        }
        if(kind==STOP_START){StartStopMemory state=StartStopSettings.state();return state!=null&&state.disabled();}
        if(kind==LANE_ASSIST){LaneAssistMemory state=LaneAssistSettings.state();return state!=null&&state.enabled();}
        if(kind==PROFILE){DrivingProfileMemory state=DrivingProfileSettings.state();return state!=null&&state.enabled();}
        try{return (Boolean)Class.forName("moi3.sound.SoundModule").getMethod("enabled",boolean.class).invoke(null,kind==WELCOME);}
        catch(ReflectiveOperationException absent){return false;}
    }
    static void toggle(int kind){
        if(!available(kind)||choice(kind))return;
        if(kind==STOP_START)StartStopSettings.state().toggle(System.nanoTime());
        else if(kind==LANE_ASSIST)LaneAssistSettings.state().toggle();
        else if(kind==PROFILE)DrivingProfileSettings.state().toggle();
        else if(kind==ALL_PROFILES)AllDrivingProfiles.toggle();
        else if(holdCharge(kind)){
            HoldChargeOptions options=holdOptions();
            HoldChargeSettings.state().change(kind==HOLD_CHARGE?options.enabled(!options.enabled):
                kind==HOLD_FULL?options.full(!options.full):options.restoreMute(!options.restoreMute));
        }
        else try{Class.forName("moi3.sound.SoundModule").getMethod("setEnabled",boolean.class,boolean.class).invoke(null,kind==WELCOME,!checked(kind));}
        catch(ReflectiveOperationException failure){System.err.println("[HMI+ SOUND] "+failure);}
    }
    private static boolean holdCharge(int kind){return kind>=HOLD_CHARGE&&kind<=HOLD_MUTE;}
    private static HoldChargeOptions holdOptions(){HoldCharge state=HoldChargeSettings.state();return state==null?HoldChargeOptions.DEFAULT:state.options();}
    private static int[] values(int kind){return kind==HOLD_KEY?HoldChargeOptions.KEYS:HoldChargeOptions.SECONDS;}
    static int count(int kind){return values(kind).length;}
    static String option(int kind,int index){
        int value=values(kind)[index];
        return kind==HOLD_KEY?TileText.text("vehicle.holdCharge.key."+value):TileText.format("scope.duration",value);
    }
    static int selected(int kind){
        int value=kind==HOLD_KEY?holdOptions().key:holdOptions().seconds;int[] values=values(kind);
        for(int i=0;i<values.length;i++)if(values[i]==value)return i;
        return 0;
    }
    static void select(int kind,int index){
        if(!available(kind)||index<0||index>=count(kind))return;
        HoldChargeOptions options=holdOptions();int value=values(kind)[index];
        HoldChargeSettings.state().change(kind==HOLD_KEY?options.key(value):options.seconds(value));
    }
}
