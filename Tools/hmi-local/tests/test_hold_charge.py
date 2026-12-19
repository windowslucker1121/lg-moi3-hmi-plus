"""Exercise the held-key charge target with the supplier hybrid and key-panel interfaces."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

PROOF = r'''
package moi3.performance;

import de.vw.mib.asl.framework.api.dsiproxy.DSIProxy;
import de.vw.mib.asl.framework.api.dsiproxy.DSIProxyInterceptor;
import de.vw.mib.asl.framework.api.dsiproxy.DSIServiceStateListener;
import de.vw.mib.asl.framework.internal.framework.dsi.util.RuntimeGeneratedConstants;
import de.vw.mib.asl.framework.internal.framework.dsi.util.Utils;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import org.dsi.ifc.base.DSIListener;
import org.dsi.ifc.cardrivingcharacteristics.CharismaViewOptions;
import org.dsi.ifc.cardrivingcharacteristics.DSICarDrivingCharacteristics;
import org.dsi.ifc.cardrivingcharacteristics.DSICarDrivingCharacteristicsListener;
import org.dsi.ifc.carhybrid.DSICarHybrid;
import org.dsi.ifc.carhybrid.DSICarHybridListener;
import org.dsi.ifc.carhybrid.HybridChargeTrend;
import org.dsi.ifc.global.CarViewOption;
import org.dsi.ifc.keypanel.DSIKeyPanelListener;
import org.dsi.ifc.powermanagement.ClampSignal;
import org.dsi.ifc.powermanagement.DSIPowerManagement;
import org.dsi.ifc.powermanagement.DSIPowerManagementListener;

public class HoldChargeProof {
    private static final List<String> HYBRID = Arrays.asList("setCharismaActiveOperationMode(2)");
    private static final List<String> INDIVIDUAL = Arrays.asList("setCharismaActiveOperationMode(5)", "setHybridChargeTrend(255,2)");
    private static final List<String> PLUS = Arrays.asList("setHybridChargeTrend(255,3)", "setCharismaActiveOperationMode(4)");
    private static final HoldChargeOptions ON = HoldChargeOptions.DEFAULT.enabled(true);

    static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    @SafeVarargs
    static List<String> sequence(List<String>... taps) {
        List<String> all = new ArrayList<>();
        for (List<String> tap : taps) all.addAll(tap);
        return all;
    }

    static CharismaViewOptions options(CarViewOption ev, CarViewOption hybrid, CarViewOption socControl) {
        CharismaViewOptions options = new CharismaViewOptions();
        options.evMode = ev;
        options.hybridMode = hybrid;
        options.socControlMode = socControl;
        return options;
    }

    static CarViewOption option(int state, int reason) {return new CarViewOption(state, reason);}

    static final class Choices implements HoldCharge.Preference {
        HoldChargeOptions options;
        Choices(HoldChargeOptions options) {this.options = options;}
        public boolean loaded() {return true;}
        public HoldChargeOptions options() {return options;}
        public String failure() {return null;}
        public void save(HoldChargeOptions next) {options = next;}
    }

    /** Reports changes only, like the vehicle. Default: Individual with the target held at 75 %. */
    static final class Car implements HoldCharge.Vehicle {
        final List<String> sent = new ArrayList<>();
        final List<Boolean> mutes = new ArrayList<>();
        long now, modeSequence = 1, trendSequence = 1, modeAt, trendAt, latency = 100, sendTime;
        boolean ignition = true, ready = true, muted, answerHybrid = true, answerIndividual = true, failing;
        CharismaViewOptions options = options(option(2, 0), option(2, 0), option(2, 0));
        Integer mode = 5;
        HybridChargeTrend trend = new HybridChargeTrend(75, 2, 2);
        /** Targets reported for the next "+" taps; -1 is no answer. */
        int[] targets = {100};
        int taps;
        private int requestedTrend;

        final DSICarDrivingCharacteristics driving = stub(DSICarDrivingCharacteristics.class, (object, method, values) -> {
            sent.add(method.getName() + "(" + values[0] + ")");
            int value = (Integer) values[0];
            if (value == 2 && answerHybrid || value == 5 && answerIndividual) mode(value);
            if (value == 4 && taps < targets.length) {
                int target = targets[taps++];
                if (target >= 0) trend(target, requestedTrend);
            }
            return null;
        });
        final DSICarHybrid hybrid = stub(DSICarHybrid.class, (object, method, values) -> {
            sent.add(method.getName() + "(" + values[0] + "," + values[1] + ")");
            requestedTrend = (Integer) values[1];
            if (requestedTrend == 2 && answerIndividual) trend(75, 2);
            return null;
        });

        final Map<Long, List<Runnable>> answers = new TreeMap<>();

        /** The readback becomes visible after the latency. */
        void answer(Runnable update) {answers.computeIfAbsent(now + latency, at -> new ArrayList<>()).add(update);}
        void mode(Integer value) {
            long at = now + latency;
            answer(() -> {mode = value;modeSequence++;modeAt = at;});
        }
        void trend(int level, int selection) {
            long at = now + latency;
            answer(() -> {trend = new HybridChargeTrend(level, 2, selection);trendSequence++;trendAt = at;});
        }
        void electric() {mode = 1;trend = new HybridChargeTrend(0, 2, 0);}
        void hybrid() {mode = 2;trend = new HybridChargeTrend(0, 2, 0);}

        public long now() {return now;}
        public void connect() {}
        public boolean ready() {return ready;}
        public HoldChargeState read() {
            for (Iterator<Map.Entry<Long, List<Runnable>>> next = answers.entrySet().iterator(); next.hasNext();) {
                Map.Entry<Long, List<Runnable>> answer = next.next();
                if (answer.getKey() > now) break;
                answer.getValue().forEach(Runnable::run);
                next.remove();
            }
            return new HoldChargeState(ignition, options, mode, modeSequence, modeAt, trend, trendSequence, trendAt);
        }
        public void send(HoldChargeTap tap) {
            if (failing) throw new IllegalStateException("DSI unavailable");
            tap.send(driving, hybrid);
            now += sendTime;
        }
        public boolean muted() {return muted;}
        public void mute(boolean value) {mutes.add(value);muted = value;}
    }

    static final class Drive {
        final Car car = new Car();
        final Choices choices;
        final HoldCharge charge;

        Drive(HoldChargeOptions options) {
            choices = new Choices(options);
            charge = new HoldCharge(choices);
            charge.attach(car);
            charge.tick();
        }
        void run(long duration) {
            for (long end = car.now + duration; car.now < end;) {car.now += 100;charge.tick();}
        }
        void press(int key, long duration) {
            long start = car.now;
            charge.key(key, HoldChargeKey.PRESSED, start);
            long[] reached = {810, 2010, 3000};
            for (int i = 0; i < reached.length && reached[i] <= duration; i++) {
                car.now = start + reached[i];
                charge.key(key, HoldChargeKey.LONG_PRESSED + i, car.now);
                charge.tick();
            }
            car.now = Math.max(car.now, start + duration);
            charge.key(key, HoldChargeKey.RELEASED, car.now);
            charge.tick();
        }
        void hold() {press(HoldChargeOptions.KEY_MUTE, 3000);}
        void expect(String detail, List<String> requests) {check(car.sent.equals(requests), detail + ": " + car.sent);}
    }

    static boolean event(HoldChargeKey key, int state, long at) {return key.event(state, 3000, at);}

    static boolean press(HoldChargeKey key, long holdMs, long start, int longest) {
        boolean fired = key.event(HoldChargeKey.PRESSED, holdMs, start);
        long[] reached = {810, 2010, 3000};
        for (int state = HoldChargeKey.LONG_PRESSED; state <= longest; state++) fired |= key.event(state, holdMs, start + reached[state - 3]);
        return fired;
    }

    static void trigger() {
        HoldChargeKey key = new HoldChargeKey();
        check(!press(key, 3000, 1000, 4) && event(key, 5, 4000), "the native three-second state completes a hold");
        check(!event(key, 5, 4060) && !event(key, 0, 4400) && key.fired(), "one hold completes once");
        check(!press(key, 3000, 10000, 4) && !event(key, 0, 12999) && !key.fired(), "a release just before three seconds");
        check(!press(key, 3000, 20000, 4) && event(key, 0, 23400), "a release after three seconds without the third long state");
        check(!press(key, 3000, 30000, 3) && !event(key, 0, 33400), "a release without the two-second state proves nothing");
        check(!event(key, 1, 40000) && !event(key, 1, 41000) && !event(key, 0, 44500), "a lost release does not turn the next press into a hold");
        check(!event(key, 3, 50810) && !event(key, 4, 52010) && event(key, 5, 53000), "a lost press is recovered from the long states");
        event(key, 0, 53100);
        event(key, 1, 60000);event(key, 0, 60100);event(key, 2, 60300);
        check(!event(key, 3, 61110) && !event(key, 4, 62310) && event(key, 5, 63300), "a double press can be held");
        check(!press(key, 2000, 70000, 3) && key.event(4, 2000, 72010), "two seconds");
        key.event(0, 2000, 72100);
        check(!press(key, 4000, 80000, 5) && key.event(0, 4000, 84400), "four seconds complete on release");
        check(!press(key, 4000, 90000, 5) && !key.event(0, 4000, 93999), "a release just before four seconds");
        check(!press(key, 5000, 100000, 5) && key.event(0, 5000, 106000), "five seconds complete on release");
        check(!press(key, 4000, 110000, 5) && !key.event(0, 4000, 143001), "a release long after the last key event is ignored");
        press(key, 3000, 200000, 4);
        key.cancel();
        check(!event(key, 5, 203000) && !event(key, 0, 203400), "the rest of a cancelled press is ignored");
        check(press(key, 3000, 210000, 5), "the press after a cancelled one");
    }

    static void repeats() {
        HoldChargeKey key = new HoldChargeKey();
        long[] at = {0, 810, 2010, 3000, 3400, 5000, 5810, 7010, 8000, 8400};
        int[] states = {1, 3, 4, 5, 0, 1, 3, 4, 5, 0};
        int completed = 0;
        for (int i = 0; i < at.length; i++) {
            if (event(key, states[i], at[i])) completed++;
            check(!event(key, states[i], at[i] + 5), "a repeated delivery has no effect");
        }
        check(completed == 2, "both holds complete: " + completed);
    }

    static void mute() {
        for (boolean before : new boolean[]{false, true}) {
            Drive drive = new Drive(ON.restoreMute(true));
            drive.car.muted = before;
            drive.hold();
            check(drive.car.mutes.isEmpty(), "nothing to restore yet");
            drive.car.muted = !before;
            drive.run(5000);
            check(drive.car.mutes.equals(Arrays.asList(before)), "the state before the hold is restored once");
        }
        Drive brief = new Drive(ON.restoreMute(true));
        brief.press(57, 400);
        brief.car.muted = true;
        brief.run(3000);
        check(brief.car.mutes.isEmpty(), "a short press still mutes");
        Drive late = new Drive(ON.restoreMute(true));
        late.hold();
        late.run(2100);
        late.car.muted = true;
        late.run(1000);
        check(late.car.mutes.isEmpty(), "a later mute belongs to the driver");
        Drive roller = new Drive(ON.restoreMute(true).key(40));
        roller.press(40, 3400);
        roller.car.muted = true;
        roller.run(1000);
        check(roller.car.mutes.isEmpty(), "only the Mute key toggles mute");
        Drive standard = new Drive(ON);
        standard.hold();
        standard.car.muted = true;
        standard.run(1000);
        check(standard.car.mutes.isEmpty(), "off by default");
    }

    static void sequences() {
        Drive held = new Drive(ON);
        held.hold();
        held.run(1000);
        held.expect("Individual: only \"+\"", PLUS);

        Drive lowered = new Drive(ON);
        lowered.car.trend = new HybridChargeTrend(35, 2, 1);
        lowered.car.targets = new int[]{55, 75, 100};
        lowered.hold();
        lowered.run(2000);
        lowered.expect("one \"+\" per confirmed step, confirmed by the trend alone", sequence(PLUS, PLUS, PLUS));

        Drive hybrid = new Drive(ON);
        hybrid.car.hybrid();
        hybrid.hold();
        hybrid.expect("Hybrid: Individual first", INDIVIDUAL);
        hybrid.run(1000);
        hybrid.expect("Hybrid: then \"+\"", sequence(INDIVIDUAL, PLUS));

        Drive electric = new Drive(ON);
        electric.car.electric();
        electric.hold();
        electric.expect("E-Mode: Hybrid first", HYBRID);
        electric.run(100);
        electric.expect("E-Mode: Individual after the Hybrid readback", sequence(HYBRID, INDIVIDUAL));
        electric.run(100);
        electric.expect("E-Mode: \"+\" after the Individual readback", sequence(HYBRID, INDIVIDUAL, PLUS));
        electric.run(100);
        check(electric.charge.status().equals("Charge target 100 %"), electric.charge.status());
        electric.run(30000);
        electric.expect("nothing follows the full target", sequence(HYBRID, INDIVIDUAL, PLUS));
        check(electric.charge.status().equals("On"), electric.charge.status());
    }

    static void limits() {
        for (int selection = 1; selection <= 3; selection++) {
            Drive full = new Drive(ON);
            full.car.trend = new HybridChargeTrend(100, 2, selection);
            full.hold();
            full.run(1000);
            full.expect("target already 100 %, selection " + selection, sequence());
        }
        Drive capped = new Drive(ON);
        capped.car.trend = new HybridChargeTrend(15, 2, 1);
        capped.car.targets = new int[]{20, 25, 30, 35, 40, 45, 50};
        capped.hold();
        capped.run(30000);
        capped.expect("at most five \"+\" taps", sequence(PLUS, PLUS, PLUS, PLUS, PLUS));

        Drive single = new Drive(ON.full(false));
        single.car.trend = new HybridChargeTrend(35, 2, 1);
        single.car.targets = new int[]{55, 75, 100};
        single.hold();
        single.run(10000);
        single.expect("one step only when raising to 100 % is off", PLUS);
        single.hold();
        single.run(1000);
        single.expect("an already raised target stays", PLUS);

        Drive raised = new Drive(ON);
        raised.car.trend = new HybridChargeTrend(55, 2, 3);
        raised.car.targets = new int[]{75, 100};
        raised.hold();
        raised.run(1000);
        raised.expect("a raised target continues to 100 %", sequence(PLUS, PLUS));

        Drive busy = new Drive(ON);
        busy.car.targets = new int[]{-1};
        busy.hold();
        busy.press(57, 3400);
        busy.expect("a hold during the sequence is ignored", PLUS);

        Drive idle = new Drive(ON);
        idle.run(60000);
        idle.expect("nothing is sent without a hold", sequence());
    }

    static void confirmations() {
        Drive hybrid = new Drive(ON);
        hybrid.car.electric();
        hybrid.car.answerHybrid = false;
        hybrid.hold();
        hybrid.run(4900);
        check(hybrid.charge.status().equals("Changing…"), "still waiting after 4.9 s");
        hybrid.run(100);
        check(hybrid.charge.status().equals("Change not confirmed"), "stopped after 5 s");
        hybrid.run(30000);
        hybrid.expect("Hybrid is not repeated", HYBRID);

        Drive individual = new Drive(ON);
        individual.car.electric();
        individual.car.answerIndividual = false;
        individual.hold();
        individual.run(30000);
        individual.expect("Individual is not repeated", sequence(HYBRID, INDIVIDUAL));

        Drive plus = new Drive(ON);
        plus.car.trend = new HybridChargeTrend(35, 2, 1);
        plus.car.targets = new int[]{55, -1, 100};
        plus.hold();
        plus.run(30000);
        plus.expect("\"+\" is not repeated without an answer", sequence(PLUS, PLUS));

        Drive unchanged = new Drive(ON);
        unchanged.car.targets = new int[]{75, 100};
        unchanged.hold();
        unchanged.run(30000);
        unchanged.expect("\"+\" that does not raise the target is not confirmed", PLUS);

        Drive late = new Drive(ON);
        late.car.electric();
        late.car.latency = 5001;
        late.hold();
        late.car.now += 6000;
        late.run(20000);
        late.expect("an answer that arrived too late starts nothing", HYBRID);

        Drive slow = new Drive(ON);
        slow.car.electric();
        slow.hold();
        slow.car.now += 9000;
        slow.charge.tick();
        slow.expect("an answer in time counts even if the HMI tick is late", sequence(HYBRID, INDIVIDUAL));

        Drive sending = new Drive(ON);
        sending.car.sendTime = 4000;
        sending.car.latency = 8000;
        sending.car.hybrid();
        sending.hold();
        sending.run(4000);
        sending.expect("the five seconds start after the request was sent", sequence(INDIVIDUAL, PLUS));

        Drive driver = new Drive(ON);
        driver.car.trend = new HybridChargeTrend(35, 2, 1);
        driver.car.targets = new int[]{55, -1, 100};
        driver.hold();
        driver.run(100);
        driver.car.trend(35, 1);
        driver.run(200);
        check(!driver.charge.status().equals("Changing…"), "lowering the target by hand ends the sequence");
        driver.expect("no further \"+\" against the driver", sequence(PLUS, PLUS));

        Drive failing = new Drive(ON);
        failing.car.failing = true;
        failing.hold();
        check(failing.charge.status().equals("Change rejected"), failing.charge.status());
        failing.car.failing = false;
        failing.run(30000);
        failing.expect("a failed request is not repeated", sequence());
    }

    static void gates() {
        List<CharismaViewOptions> blocked = new ArrayList<>();
        blocked.add(null);
        blocked.add(options(option(2, 0), option(2, 0), null));
        for (int[] value : new int[][]{{0, 0}, {1, 0}, {2, 3}}) blocked.add(options(option(2, 0), option(2, 0), option(value[0], value[1])));
        for (CharismaViewOptions options : blocked) for (int mode : new int[]{1, 2, 5}) {
            Drive drive = new Drive(ON);
            drive.car.mode = mode;
            drive.car.options = options;
            drive.hold();
            drive.run(1000);
            drive.expect("SOC control not available, mode " + mode, sequence());
        }
        for (CharismaViewOptions options : Arrays.asList(options(option(1, 0), option(2, 0), option(2, 0)),
                options(option(2, 0), option(2, 4), option(2, 0)), options(null, option(2, 0), option(2, 0)))) {
            Drive drive = new Drive(ON);
            drive.car.electric();
            drive.car.options = options;
            drive.hold();
            drive.run(1000);
            drive.expect("Hybrid not available from E-Mode", sequence());
        }
        for (int mode : new int[]{1, 2, 5}) {
            Drive drive = new Drive(ON);
            drive.car.mode = mode;
            drive.car.ignition = false;
            drive.hold();
            drive.run(1000);
            drive.expect("ignition off, mode " + mode, sequence());
        }
        for (Integer mode : new Integer[]{null, 0, 6, 255}) {
            Drive drive = new Drive(ON);
            drive.car.mode = mode;
            drive.hold();
            drive.run(1000);
            drive.expect("unknown mode " + mode, sequence());
        }
        for (HybridChargeTrend trend : new HybridChargeTrend[]{null, new HybridChargeTrend(0, 2, 0), new HybridChargeTrend(0, 2, 3)}) {
            Drive drive = new Drive(ON);
            drive.car.trend = trend;
            drive.hold();
            drive.run(1000);
            drive.expect("unknown target " + trend, sequence());
        }
        Drive lost = new Drive(ON);
        lost.car.electric();
        lost.hold();
        lost.car.options = options(option(2, 0), option(2, 0), option(1, 0));
        lost.run(10000);
        lost.expect("SOC control lost after Hybrid", HYBRID);
        Drive ignition = new Drive(ON);
        ignition.car.electric();
        ignition.hold();
        ignition.car.ignition = false;
        ignition.run(100);
        ignition.car.ignition = true;
        ignition.run(10000);
        ignition.expect("the sequence does not survive an ignition change", HYBRID);
        Drive services = new Drive(ON);
        services.car.electric();
        services.hold();
        services.car.ready = false;
        services.run(100);
        services.car.ready = true;
        services.run(10000);
        services.expect("the sequence does not survive a service restart", HYBRID);
        Drive absent = new Drive(ON);
        absent.car.ready = false;
        absent.hold();
        absent.car.ready = true;
        absent.run(10000);
        absent.expect("a hold before the vehicle data is dropped", sequence());
    }

    static void changes() {
        for (HoldChargeOptions next : new HoldChargeOptions[]{ON.enabled(false), ON.key(40), ON.seconds(4), ON.full(false), ON.restoreMute(true)}) {
            Drive pending = new Drive(ON);
            pending.car.electric();
            pending.hold();
            pending.charge.change(next);
            pending.run(1000);
            pending.charge.change(ON);
            pending.run(10000);
            pending.expect("a changed choice ends the sequence: " + next.format(), HYBRID);
            Drive pressed = new Drive(ON);
            pressed.charge.key(57, 1, 0);
            pressed.charge.key(57, 4, 2010);
            pressed.charge.change(next);
            pressed.charge.change(ON);
            pressed.charge.key(57, 5, 3000);
            pressed.charge.key(57, 0, 3400);
            pressed.run(1000);
            pressed.expect("a changed choice drops the press: " + next.format(), sequence());
        }
        Drive on = new Drive(HoldChargeOptions.DEFAULT);
        on.charge.key(57, 1, 0);
        on.charge.change(ON);
        on.charge.key(57, 5, 3000);
        on.run(1000);
        on.expect("a press that began while off", sequence());
        on.press(40, 3400);
        on.expect("another key", sequence());
        on.hold();
        on.expect("the next hold", PLUS);
    }

    static void off() {
        Drive fixed = new Drive(HoldChargeOptions.DEFAULT);
        for (long duration : new long[]{500, 2100, 3400, 4400, 10000}) {fixed.press(57, duration);fixed.run(6000);}
        fixed.expect("off by default", sequence());
        Random random = new Random(1);
        for (int run = 0; run < 300; run++) {
            Drive drive = new Drive(HoldChargeOptions.DEFAULT);
            for (int i = 0; i < 400; i++) {
                drive.car.now += random.nextInt(1500);
                int kind = random.nextInt(8);
                if (kind < 4) drive.charge.key(HoldChargeOptions.KEYS[random.nextInt(4)], random.nextInt(6), drive.car.now);
                else if (kind == 4) drive.car.trend(new int[]{0, 15, 35, 55, 75, 100}[random.nextInt(6)], random.nextInt(4));
                else if (kind == 5) drive.car.mode(new Integer[]{null, 1, 2, 4, 5}[random.nextInt(5)]);
                else if (kind == 6) drive.car.ignition = random.nextInt(5) != 0;
                else drive.charge.change(new HoldChargeOptions(false, HoldChargeOptions.KEYS[random.nextInt(4)],
                        HoldChargeOptions.SECONDS[random.nextInt(4)], random.nextBoolean(), random.nextBoolean()));
                drive.charge.tick();
            }
            check(drive.car.sent.isEmpty() && drive.car.mutes.isEmpty(), "nothing is sent while off, run " + run);
        }
    }

    static void backend() {
        Map<Class<?>, DSIServiceStateListener> services = new HashMap<>();
        Map<Class<?>, DSIListener> listeners = new HashMap<>();
        List<String> subscriptions = new ArrayList<>(), sent = new ArrayList<>();
        List<DSIProxyInterceptor> observers = new ArrayList<>();
        boolean[] failing = {false};
        DSIProxy proxy = stub(DSIProxy.class, (object, method, values) -> {
            switch (method.getName()) {
                case "getService":
                    Class<?> type = (Class<?>) values[1];
                    return stub(type, (service, request, arguments) -> {
                        if (request.getName().equals("setNotification")) {
                            subscriptions.add(type.getSimpleName());
                            if (failing[0]) throw new IllegalStateException("proxy busy");
                            listeners.put(type, (DSIListener) arguments[1]);
                        } else sent.add(request.getName() + Arrays.toString(arguments));
                        return null;
                    });
                case "addServiceStateListener": services.put((Class<?>) values[0], (DSIServiceStateListener) values[2]);return null;
                case "addListenerInterceptor": observers.add((DSIProxyInterceptor) values[2]);return null;
                default: throw new AssertionError(method);
            }
        });
        HoldCharge charge = new HoldCharge(new Choices(ON));
        HoldChargeBackend backend = new HoldChargeBackend(proxy, charge);
        charge.attach(backend);
        charge.tick();
        check(services.size() == 3 && subscriptions.isEmpty() && !backend.ready(), "no subscription before a service is registered");
        check(charge.status().equals("Vehicle data unavailable"), charge.status());
        services.get(DSIPowerManagement.class).registered("", 0);
        charge.tick();
        charge.tick();
        check(subscriptions.equals(Arrays.asList("DSIPowerManagement")) && !backend.ready(), "each service is subscribed once: " + subscriptions);
        services.get(DSICarHybrid.class).registered("", 1);
        charge.tick();
        check(subscriptions.size() == 1, "another instance is ignored");
        failing[0] = true;
        services.get(DSICarHybrid.class).registered("", 0);
        charge.tick();
        charge.tick();
        check(subscriptions.size() == 2 && !backend.ready(), "a failed subscription waits before the retry");
        failing[0] = false;
        services.get(DSICarHybrid.class).unregistered("", 0);
        services.get(DSICarDrivingCharacteristics.class).registered("", 0);
        charge.tick();
        check(listeners.containsKey(DSICarDrivingCharacteristics.class) && !backend.ready(), "a missing service keeps the backend closed");

        subscriptions.clear();
        HoldCharge second = new HoldCharge(new Choices(ON));
        observers.clear();
        backend = new HoldChargeBackend(proxy, second);
        second.attach(backend);
        second.tick();
        for (DSIServiceStateListener service : services.values()) service.registered("", 0);
        second.tick();
        check(backend.ready() && subscriptions.size() == 3, "ready with all three services");
        DSICarDrivingCharacteristicsListener driving = (DSICarDrivingCharacteristicsListener) listeners.get(DSICarDrivingCharacteristics.class);
        DSICarHybridListener hybrid = (DSICarHybridListener) listeners.get(DSICarHybrid.class);
        ((DSIPowerManagementListener) listeners.get(DSIPowerManagement.class)).updateClampSignal(new ClampSignal(true, true, false, false), 1);
        driving.updateCharismaViewOptions(options(option(2, 0), option(2, 0), option(2, 0)), 1);
        driving.updateCharismaActiveOperationMode(5, 1);
        hybrid.updateHybridChargeTrend(new HybridChargeTrend(75, 2, 2), 1);
        check(second.status().equals("On"), second.status());

        int type = Utils.getTypeIndex(DSIKeyPanelListener.class.getName()), key = 1, encoder = 2;
        // The live proxy fills this table when it creates the listener.
        Utils.putRuntimeListenerMethodName(type, key, "updateKey2");
        Utils.putRuntimeListenerMethodName(type, encoder, "updateEncoder2");
        check(observers.size() > 1 && observers.size() == RuntimeGeneratedConstants.INST_NMBS[type], "every key-panel instance is observed");
        DSIProxyInterceptor observer = observers.get(0);
        check(observer.before("", 0, encoder, new Object[]{4, 57, 5, 0, 1}) && observer.before("", 0, key, new Object[]{1, 57, 5, 0, 1})
                && observer.before("", 0, key, new Object[]{4, 40, 5, 0, 1}) && observer.before("", 0, key, null), "nothing is consumed");
        second.tick();
        check(sent.isEmpty(), "encoder, other keyboards and other keys do nothing: " + sent);
        for (int state : new int[]{HoldChargeKey.PRESSED, HoldChargeKey.LONG_PRESSED_3}) for (DSIProxyInterceptor instance : observers)
            check(instance.before("", 0, key, new Object[]{4, 57, state, 0, 1}), "the held key is not consumed");
        second.tick();
        check(sent.equals(Arrays.asList("setHybridChargeTrend[255, 3]", "setCharismaActiveOperationMode[4]")), "\"+\" through the factory services: " + sent);
        hybrid.updateHybridChargeTrend(new HybridChargeTrend(100, 2, 3), 1);
        second.tick();
        check(second.status().equals("Charge target 100 %") && sent.size() == 2, second.status());

        services.get(DSICarHybrid.class).unregistered("", 0);
        check(!backend.ready() && backend.read().mode == HoldChargeState.Mode.UNKNOWN, "values are invalid without the service");
        services.get(DSICarHybrid.class).registered("", 0);
        second.tick();
        check(backend.ready() && subscriptions.size() == 4, "a service that returns is subscribed again");
        driving.updateCharismaActiveOperationMode(5, 0);
        check(backend.read().mode == HoldChargeState.Mode.UNKNOWN, "an invalid readback is unknown");
    }

    static void await(HoldChargePreference preference) throws Exception {
        for (int i = 0; i < 200 && !preference.loaded(); i++) Thread.sleep(10);
        check(preference.loaded(), "preference loads");
    }

    static void await(Path file, String content) throws Exception {
        for (int i = 0; i < 200; i++) {
            if (Files.exists(file) && new String(Files.readAllBytes(file), StandardCharsets.US_ASCII).equals(content)) return;
            Thread.sleep(10);
        }
        throw new AssertionError("not saved: " + content);
    }

    static void preference(Path root) throws Exception {
        HoldChargeOptions initial = HoldChargeOptions.DEFAULT;
        check(!initial.enabled && initial.key == 57 && initial.seconds == 3 && initial.full && !initial.restoreMute, "defaults");
        Path file = root.resolve("nested/hold-charge.properties");
        HoldChargePreference preference = new HoldChargePreference(file);
        await(preference);
        check(!preference.options().enabled && !Files.exists(file), "no file: off, nothing written");
        HoldChargeOptions changed = new HoldChargeOptions(true, 119, 5, false, true);
        preference.save(changed);
        check(preference.options() == changed, "a choice applies at once");
        await(file, changed.format());
        preference = new HoldChargePreference(file);
        await(preference);
        check(preference.options().format().equals(changed.format()), "choices survive a restart");
        for (String invalid : new String[]{"", "enabled=true\n", changed.format() + "extra=1\n", changed.format().replace("key=119", "key=44"),
                changed.format().replace("seconds=5", "seconds=1"), changed.format().replace("true", "yes")}) {
            Files.write(file, invalid.getBytes(StandardCharsets.US_ASCII));
            preference = new HoldChargePreference(file);
            await(preference);
            check(!preference.options().enabled && "Preference not loaded".equals(preference.failure()), "an invalid file is off: " + invalid);
        }
    }

    static void page(Path root) throws Exception {
        Path file = root.resolve("page.properties");
        System.setProperty("moi3.holdcharge.settings.file", file.toString());
        int[] rows = VehicleSettings.kinds();
        for (int row : new int[]{VehicleSettings.HOLD_CHARGE, VehicleSettings.HOLD_STATUS, VehicleSettings.HOLD_KEY, VehicleSettings.HOLD_TIME,
                VehicleSettings.HOLD_FULL, VehicleSettings.HOLD_MUTE}) {
            check(Arrays.stream(rows).filter(kind -> kind == row).count() == 1 && VehicleSettings.owns(row), "row " + row);
            check(!VehicleSettings.available(row) && !VehicleSettings.checked(row) || row == VehicleSettings.HOLD_FULL, "not available before loading");
        }
        for (int i = 0; i < 200 && !VehicleSettings.available(VehicleSettings.HOLD_CHARGE); i++) {
            HoldChargeSettings.tick(System.nanoTime());
            Thread.sleep(10);
        }
        check(!HoldChargeSettings.state().attached(), "no vehicle connection while off");
        check(!VehicleSettings.showInformation(VehicleSettings.HOLD_STATUS), "no status line while off");
        check(!VehicleSettings.available(VehicleSettings.HOLD_KEY), "details wait for the option");
        VehicleSettings.select(VehicleSettings.HOLD_KEY, 1);
        check(VehicleSettings.selected(VehicleSettings.HOLD_KEY) == 0, "a greyed choice does nothing");
        VehicleSettings.toggle(VehicleSettings.HOLD_CHARGE);
        check(VehicleSettings.checked(VehicleSettings.HOLD_CHARGE) && VehicleSettings.available(VehicleSettings.HOLD_KEY)
                && VehicleSettings.available(VehicleSettings.HOLD_MUTE), "switched on");
        check(VehicleSettings.label(VehicleSettings.HOLD_STATUS).equals("Vehicle data unavailable"), VehicleSettings.label(VehicleSettings.HOLD_STATUS));
        check(VehicleSettings.count(VehicleSettings.HOLD_KEY) == 4 && VehicleSettings.option(VehicleSettings.HOLD_KEY, 0).equals("Mute (press left roller)")
                && VehicleSettings.option(VehicleSettings.HOLD_KEY, 2).equals("VIEW button"), "key choices");
        check(VehicleSettings.count(VehicleSettings.HOLD_TIME) == 4 && VehicleSettings.selected(VehicleSettings.HOLD_TIME) == 1
                && VehicleSettings.option(VehicleSettings.HOLD_TIME, 1).equals("3 s"), "hold times");
        VehicleSettings.toggle(VehicleSettings.HOLD_KEY);
        VehicleSettings.select(VehicleSettings.HOLD_KEY, 1);
        VehicleSettings.select(VehicleSettings.HOLD_KEY, 4);
        VehicleSettings.select(VehicleSettings.HOLD_TIME, 3);
        VehicleSettings.toggle(VehicleSettings.HOLD_FULL);
        check(!VehicleSettings.available(VehicleSettings.HOLD_MUTE), "undoing mute needs the Mute key");
        VehicleSettings.toggle(VehicleSettings.HOLD_MUTE);
        await(file, "enabled=true\nkey=40\nseconds=5\nfull=false\nrestoreMute=false\n");
        check(TileText.format("vehicle.holdCharge.target", "75").equals("Charge target 75 %"), "status text");
    }

    public static void main(String[] args) throws Exception {
        switch (args[0]) {
            case "trigger": trigger();break;
            case "repeats": repeats();break;
            case "mute": mute();break;
            case "sequences": sequences();break;
            case "limits": limits();break;
            case "confirmations": confirmations();break;
            case "gates": gates();break;
            case "changes": changes();break;
            case "off": off();break;
            case "backend": backend();break;
            case "preference": preference(Paths.get(args[1]));break;
            case "page": page(Paths.get(args[1]));break;
            default: throw new AssertionError(args[0]);
        }
    }
}
'''


class HoldChargeTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        injection = Path(os.environ['MOI3_TEST_INJECTION'])
        dump = Path(os.environ['MOI3_DUMP'])
        jars = [injection, dump / 'vw/hmi/jar/MIBHMI-STD-H42.325.153-bin.jar',
                *sorted((dump / 'lge/hmi/jar').glob('*.jar')),
                *sorted((dump / 'vw/hmi/lib').glob('*.jar'))]
        classpath = os.pathsep.join(map(str, jars))
        cls.temporary = tempfile.TemporaryDirectory()
        cls.addClassCleanup(cls.temporary.cleanup)
        root = Path(cls.temporary.name)
        source = root / 'HoldChargeProof.java'
        source.write_text(PROOF, encoding='utf-8')
        subprocess.run(['javac', '--release', '8', '-encoding', 'UTF-8', '-cp', classpath, '-d', str(root), str(source)], check=True)
        cls.command = ['java', '-Xverify:all', '-cp', str(root) + os.pathsep + classpath, 'moi3.performance.HoldChargeProof']

    def prove(self, case):
        with tempfile.TemporaryDirectory() as directory:
            result = subprocess.run([*self.command, case, directory], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_only_key_events_complete_a_hold(self):
        self.prove('trigger')

    def test_repeated_key_deliveries_are_dropped(self):
        self.prove('repeats')

    def test_mute_is_restored_once_after_a_hold(self):
        self.prove('mute')

    def test_factory_sequences_from_every_mode(self):
        self.prove('sequences')

    def test_target_and_tap_limits(self):
        self.prove('limits')

    def test_every_step_needs_its_confirmation(self):
        self.prove('confirmations')

    def test_unavailable_or_unknown_state_sends_nothing(self):
        self.prove('gates')

    def test_changed_choices_cancel_everything_pending(self):
        self.prove('changes')

    def test_nothing_is_sent_while_off(self):
        self.prove('off')

    def test_services_are_subscribed_after_registration(self):
        self.prove('backend')

    def test_preference_is_strict_and_atomic(self):
        self.prove('preference')

    def test_vehicle_page_rows(self):
        self.prove('page')


if __name__ == '__main__':
    unittest.main()
