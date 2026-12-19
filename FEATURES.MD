# HMI+ feature gallery

Here's a visual overview of the custom HMI work, which is currently mostly Seat/Cupra specific.
The screenshots show the HMI interface with example readings.

## Contents

- [HMI+ settings](#hmi-settings)
- [Custom desktop tiles](#custom-desktop-tiles)
- [Tile appearance and personalization](#tile-appearance-and-personalization)
- [Full-screen vehicle instruments](#full-screen-vehicle-instruments)
- [Android Auto and navigation](#android-auto-and-navigation)
- [Ambient lighting](#ambient-lighting)
- [Disable start-stop](#disable-start-stop)
- [Remember driving profile](#remember-driving-profile)
- [Remember Lane Assist](#remember-lane-assist)
- [Raise the charge target with a held key](#raise-the-charge-target-with-a-held-key)
- [Welcome and goodbye sounds](#welcome-and-goodbye-sounds)
- [Automatic OEM startup recovery](#automatic-oem-startup-recovery)
- [Language](#language)
- [Work in progress](#work-in-progress)

## HMI+ settings

Open **HMI+** at the bottom of **System settings** to access the custom settings.

![System settings with one HMI+ entry](images/system-settings.png)

![HMI+ settings categories](images/hmi-home.png)

| Category | Settings |
| --- | --- |
| Display & tiles | Tile backgrounds, dial faces, pointers, scale options, title visibility, Shift light RPM thresholds, page visibility and tile reset. |
| Navigation & maps | Cluster map source and Navigation tile source together at the top, followed by cluster-map controls. |
| Vehicle preferences | Disable start-stop, Remember driving profile, Remember lane assist, Show all driving profiles (display only), Hold a key to raise the charge target, Welcome sound and Goodbye sound. |
| Updates & information | Installed/USB release and installation status, Check USB update, Install / update from USB, Export diagnostics to USB, Roll back HMI+, Uninstall HMI+ and Restart head unit. |

The factory ambient-light editor and native factory controls retain their existing locations.

Within a category, **Back** returns to HMI+; Back from HMI+ returns to System settings. Factory Screen settings remain separate.

Updates show immediate feedback and percentage progress. After a successful update, a short notice appears before the head unit restarts automatically. **Restart head unit** is available when an operation requires a reboot.

![Update progress overlay](images/updates-progress.png)

![Restart head unit after an update requires a reboot](images/updates-restart.png)

## Custom desktop tiles

Home tiles match the active factory skin. You can switch between all four skins without losing your tile layout or the page selected in each tile.

To start over, open **System settings → HMI+ → Display & tiles → Clear custom tile settings**. Confirming replaces HMI+ tiles with factory **Car** tiles and resets your tile preferences.

![The six original custom tile picker groups before Time was added](images/tile-groups.png)

The picker shows **Electrical** with its battery badge and **Car** with its car badge. Electrical includes Battery voltage, HV battery and Electric energy.

Eight custom tile groups offer instruments, vehicle information and audio visualization. The comparison images illustrate selected pages; the tables list the full catalogue. On a fresh installation, **Torque**, **Power**, **Relative boost** and **Absolute boost** are hidden by default. Existing saved page-visibility choices take precedence; use **Display & tiles** to select these pages. Swipe vertically within a tile to change its page, and horizontally to move between Home pages. The expanded desktop supports **nine slots** across three banks. Custom tiles use the factory tile picker, hold-to-replace interaction, page indicators, entrance animations and saved tile selections.

### Temperatures

**Temperature overview** combines gearbox oil, engine oil and coolant readings with segmented bars on one page, alongside the individual temperature gauges.

![Temperature tile pages: Gearbox oil temperature, Coolant temperature and Oil temperature](images/temperatures.png)

| Page | What it adds |
| --- | --- |
| Gearbox oil temperature | A gearbox oil temperature gauge. |
| Coolant temperature | A coolant temperature gauge. |
| Oil temperature | An engine oil temperature gauge. |

### Performance

![Performance tile pages: Boost pressure, G-meter, Power, Brake pressure, Accelerator position and Tachometer](images/performance.png)

| Page | What it adds |
| --- | --- |
| Boost pressure | A pressure gauge in the selected factory pressure unit. **Not available on all cars.** |
| G-meter | Lateral and longitudinal acceleration on a two-axis display. |
| Power | A power gauge and numerical readout in kW. **Not available on all cars.** |
| Brake pressure | The reported brake pressure in the selected factory pressure unit. |
| Accelerator position | Pedal position as a percentage. |
| Relative boost | The engine service’s relative charging-air-pressure indication, in percent. **Not available on all cars.** |
| Engine power | The engine service’s output-power indication, in kW. **Not available on all cars.** |
| Absolute boost | Absolute charging-air pressure reported by the engine service, in the selected factory pressure unit. **Not available on all cars.** |
| Tachometer | An engine-speed gauge with a numerical RPM reading and a 6,500 RPM redline. |
| Shift light | A progressive RPM bar with adjustable yellow warning and blinking red shift cue. |

#### Shift light

The **Shift light** Performance page combines a progressive RPM bar with a numerical engine-speed reading. At the configured yellow threshold, the tile changes to a yellow warning; at the red threshold, it shows a blinking red **SHIFT** cue.

Set **Yellow warning RPM** and **Red shift cue RPM** under **System settings → HMI+ → Display & tiles → Shift light**. Thresholds can be switched **Off** independently; the yellow threshold stays below the red threshold. Changes take effect immediately and are remembered across restarts. No vehicle-specific RPM thresholds are supplied by default, so choose values appropriate to your engine.

### Offroad

![Offroad tile pages: Altitude, Steering angle, Compass, Yaw rate and Wheel angle](images/offroad.png)

| Page | What it adds |
| --- | --- |
| Altitude | Elevation in metres or feet, following the factory distance setting, with a circular instrument presentation. |
| Steering angle | Steering-wheel angle in degrees. |
| Compass | Heading with cardinal directions and a coloured north marker. |
| Yaw rate | The vehicle's reported rotation rate. |
| Wheel angle | Front road-wheel angle, separate from steering-wheel angle. |

### Tyres

![Measured pressures, grey targets and wheel temperatures beside the centered factory car](images/tyres.png)

| Page | What it shows |
| --- | --- |
| Tyre pressures | Measured pressures and grey target pressures beside each wheel, with temperatures when available. Amber highlights factory tyre-pressure warnings. Units follow the vehicle settings. |

Unavailable readings show `--`. The car graphic follows the configured vehicle.

### Electrical

The teal Electrical group combines **Battery voltage**, **HV battery** and **Electric energy**, in that order.

![Battery voltage tile](images/electrical.png)

**Battery voltage** displays the 12 V electrical-system reading as a gauge and numerical value.

![Electrical tile pages: HV battery and Electric energy](images/energy.png)

| Page | What it adds |
| --- | --- |
| HV battery | High-voltage battery state of charge as a percentage. |
| Electric energy | The reported electrical power or consumption, retaining its actual unit: kW or kWh/100 km. |

### Car

The **Car** group uses a navy badge and provides the vehicle information pages below.

The consumption dials show the vehicle-reported primary and secondary consumption for short-term and long-term trip periods, retaining the supplied units.

| Page | What it adds |
| --- | --- |
| Fuel level | Fuel and available battery levels shown as segmented bars with numerical readings. |
| Real vehicle speed | Vehicle-reported speed in km/h or mph, following the factory speed setting. |
| Torque | Drivetrain torque, where available. Hidden by default on fresh installations. |
| Short-term primary | Primary consumption for the short-term trip period. |
| Short-term secondary | Secondary consumption for the short-term trip period, when reported. |
| Long-term primary | Primary consumption for the long-term trip period. |
| Long-term secondary | Secondary consumption for the long-term trip period, when reported. |

### Time

The **Analog clock** displays the infotainment system’s local time with hour, minute and seconds hands. Its title can be hidden using **Hide tile titles**.

![Clock faces: Cupra and Blank with titles hidden](images/clock.png)

### Visualizer

![Visualizer stereo VU tile with example audio levels](images/visualizer.png)

![Visualizer spectrum tile with example audio levels and peak hold](images/visualizer-spectrum.png)

*Simulator example audio levels.*

Choose **Visualizer** in the HMI+ tile picker. Play music as usual through CarPlay, Bluetooth or USB. Visualizer automatically follows the active source when the head unit provides audio.

The tile combines live **stereo VU meters** with a **segmented spectrum and peak hold**, using the selected HMI+ accent colour. On first view, the meters sweep and the spectrum animates in a wave from left to right.

When playback data is unavailable, the VU meters rest at **−40 dBFS** and the spectrum stays at its baseline.

### Shared tile behavior

| Feature | Description |
| --- | --- |
| Selectable pages | Individual checkboxes in Display & tiles settings include or exclude pages from the vertical swipe sequence. A group with every page hidden disappears from the picker. |
| Remembered selection | Remembers your tile placement and selected pages. |
| Native gestures | Vertical page swipes coexist with horizontal Home navigation and long-press replacement. |
| Gauge entrance animation | Instruments sweep on entry and reveal their readings after the entrance completes. |
| Retained readings | Keeps the last available value during temporary gaps for supported measurements. |
| Observed min/max | Optional rim markers show the observed session minimum and maximum on supported scalar gauges. |

## Tile appearance and personalization

Custom tile appearance lives in **System settings → HMI+ → Display & tiles**. Appearance changes apply to the custom tiles without replacing their selected measurement or desktop position.

![Display & tiles settings](images/desktop-settings.png)

Individual page checkboxes appear below the appearance and Shift light controls. Enable **Shift light** here to include it in the Performance swipe sequence.

### Tile titles

**Hide tile titles** under **Display & tiles → Custom tile appearance** removes the tile heading while keeping the instrument and its readings visible. The preference is saved across restarts.

### Backgrounds

![All backgrounds: Near black, Steel blue, Black, Dark purple, Blue waves, Green, Copper, Dark blue, Charcoal, Slate blue, Carbon fibre and Cupra](images/backgrounds.png)

All backgrounds are currently using factory standard backgrounds, except for Full Black, Carbon fibre and Cupra which are custom made.

### Pointer type

**System settings → HMI+ → Display & tiles → Custom tile appearance → Pointer type** offers **Pointer** (the default) and **Fill arc**. Fill arc fills the dial up to the current reading using the selected pointer colour. Steering-style gauges fill outward from zero; compass and G-meter indicators retain their existing presentation. The selection is saved across restarts.

![Pointer and Fill arc at the same illustrative battery-voltage reading](images/pointer-types.png)

### Selectable dial faces

**System settings → HMI+ → Display & tiles → Custom tile appearance → Dial face** changes the artwork behind the gauge, independently of the surrounding tile background. The choice is saved across restarts; **Blank** is the default.

The current selector contains **19 choices**: **Audi**, **Audi chrome**, **Audi dual ring**, **Black tint**, **Blank**, **Classic**, **Cupra**, **Dark glossy**, **Graphite**, **Minimal**, **Minimal dual ring**, **Monitor gray**, **Seat**, **Skoda**, **Skoda matte**, **Smoked glass**, **VW**, **VW dual ring** and **VW steel**.

**Black tint** adds a translucent dark fill, allowing the tile background to show through. **Monitor gray** uses a solid dark-gray fill. **Blank** leaves the dial without additional face artwork. The other choices offer metallic rims, gloss, texture or dual-ring designs.

The comparison below shows all 19 choices with the **regular pointer**, identical readings and the same tile background so the faces remain visible.

![All 19 dial-face options with regular pointers, labeled with their selector names](images/dial-faces.png)

Scroll the selector to reach all options.

### Pointer colours

**System settings → HMI+ → Display & tiles → Custom tile appearance → Pointer colour** offers **Orange, Red, White, Blue, Cupra, Ambient and Drive profile**. Red is the default. The accent also applies to the compass marker and north indication.

**Ambient** follows the factory lighting colour, including named themes and custom colours. **Drive profile** follows the selected driving profile: Sport is orange, CUPRA/Race red, Individual purple, Comfort/Normal white, and Offroad/Allroad yellow.

![Fixed pointer colours and Ambient examples for a factory preset, custom RGB and Fill arc](images/pointer-colours.png)

The Ambient examples use a simulated 1.5 bar boost reading.

### Tick density

Choose **Standard**, **Fine** for a denser scale, or **Minimal** for major ticks only.

![Standard, Fine and Minimal gauge tick options](images/tick-density.png)

### Gauge values and min/max indicators

**Show gauge values** controls the scale numbers around the dial; the central measurement remains visible. **Show min/max indicators** shows or hides markers for the lowest and highest recorded readings.

![Gauge scale values switched on and off](images/gauge-values.png)

## Full-screen vehicle instruments

### Performance Monitor

A native full-screen instrument view, accessible from the Car menu, with boost, power and oil-temperature gauges. Each of its three columns can independently switch between boost, G-meter, coolant temperature, power and oil temperature, using the arrows or a vertical swipe.

![Full-screen Performance Monitor](images/performance-monitor.png)

### Offroad Information

A companion native screen showing compass, altitude and steering angle, also accessible from the Car menu. Each column independently selects compass, altitude, coolant temperature, oil temperature or steering angle.

![Full-screen Offroad Information](images/offroad-information.png)

## Android Auto and navigation

Open **System settings → HMI+ → Navigation & maps**. **Cluster map source** and **Navigation tile source** are adjacent at the top; cluster-map controls follow below.

![Navigation & maps with adjacent Cluster map source and Navigation tile source selectors](images/cluster-settings.png)

| Feature | Description |
| --- | --- |
| Android Auto map in the cluster | Displays the phone's secondary map stream in the digital cockpit while primary Android Auto stays on the main HMI. |
| Android Auto Navigation tile | Presents the secondary map in the existing Navigation tile, with a proportional crop that fills the tile. |
| Independent map sources | Separate selectors choose **Native Navigation** or **Android Auto** for the cluster and Navigation tile. |
| Native fallback | Returns to the native map when the Android Auto source is unavailable. |
| Cluster map placement | Pixel-based horizontal/vertical position and edge margins adjust where the map sits. |
| Map-only presentation | Hide the turn card, configure the safe area and top/bottom content insets. Options needing a fresh AA session are marked in the HMI. |
| Map controls | Restart the cluster map, restore defaults and configure automatic recovery. |
| Turn guidance | Shows phone navigation instructions in the factory cluster display. Availability depends on the navigation app. |
| Arrival time and remaining distance | Shows ETA and remaining distance in the factory cluster fields with compatible navigation apps. |

## Ambient lighting

### Individual - Custom colour

Adds **Custom** as the first swatch in the factory Individual colour palette. Selecting it reveals one white-to-rainbow slider while keeping the vehicle graphic visible. Colour changes are sent when the slider is released; choosing a standard swatch closes the editor. Ambient and contour channels retain their separate editors.

The palette supports Custom plus up to 30 colours advertised by the vehicle. The vehicle graphic previews base and contour colours independently in the Colour and Brightness editors.

![Custom ambient colour swatch and spectrum slider](images/ambient-custom.png)

## Disable start-stop

Open **System settings → HMI+ → Vehicle preferences → Disable start-stop**. With the switch **On**, HMI+ remembers that automatic start-stop should stay disabled and reapplies that preference after ignition cycles, HMI restarts or vehicle resets, once the vehicle allows the request.

![Disable start-stop switched on](images/start-stop-on.png)

Switch it **Off** to allow automatic start-stop again.

![Disable start-stop switched off](images/start-stop-off.png)

## Remember Lane Assist

Open **System settings → HMI+ → Vehicle preferences → Remember lane assist**. Set Lane Assist to your preferred on/off state using the factory controls, then enable this option to remember it for the next start.

Later changes to Lane Assist are remembered automatically. Turn the option off to stop restoring the saved preference. Availability depends on the vehicle.

![Vehicle preferences with Remember lane assist](images/lane-assist-memory.png)

## Remember driving profile

**System settings → HMI+ → Vehicle preferences → Remember driving profile** remembers the main driving profile alongside the separate Disable start-stop preference. It defaults to **Off**.

Activate the desired profile—such as **Comfort**, **Sport**, **CUPRA** or **Individual**—then enable **Remember driving profile**. Later profile changes are remembered automatically. Turn the option Off to stop restoring the saved profile.

![Vehicle preferences with Remember driving profile and Disable start-stop](images/remember-driving-profile.png)

HMI+ restores the saved profile at the next start, where supported by the vehicle. Restoration is skipped if the car is already moving. You can change profiles normally afterward.

This remembers the **main profile**, not the individual component settings or Electric, Hybrid and Battery hold modes.

### Show all driving profiles (display only)

**System settings → HMI+ → Vehicle preferences → Show all driving profiles (display only)** exposes additional profile choices in the HMI. It does not enable new drivetrain or chassis capabilities. Vehicle support determines whether a selected profile can be applied. This setting is saved separately from Remember driving profile.

![Vehicle preferences with the display-only driving-profile setting](images/vehicle-preferences.png)

## Raise the charge target with a held key

For plug-in hybrids. **System settings → HMI+ → Vehicle preferences → Hold a key to raise the charge target** lets you hold a steering-wheel key to raise the battery charge target to 100 %, without opening the hybrid screen. It defaults to **Off**.

| Setting | Choices | Default |
| --- | --- | --- |
| Trigger key | Mute (press left roller), Press right roller, VIEW button, Voice button | Mute |
| Hold time | 2, 3, 4 or 5 s | 3 s |
| Raise all the way to 100 % | On, or Off for a single step | On |
| Undo the mute caused by holding Mute | On, Off | Off |

The key keeps its factory function. Releasing Mute after a hold therefore still toggles mute, unless you enable the last option. With 4 or 5 s, the hold is recognised when you release the key.

HMI+ sends the same requests as the taps on the factory hybrid screen, starting from the active mode:

| Step | When | Requests, in order | Confirmed by |
| --- | --- | --- | --- |
| Hybrid | In E-Mode | `setCharismaActiveOperationMode(2)` | Operation mode 2 |
| Individual | In automatic Hybrid | `setCharismaActiveOperationMode(5)`, `setHybridChargeTrend(255, 2)` | Operation mode 5 with trend selection 2 |
| **+** | Until the target is 100 % | `setHybridChargeTrend(255, 3)`, `setCharismaActiveOperationMode(4)` | Trend selection 3 with a higher target |

- Nothing is sent unless the ignition is on and the vehicle reports SOC control as available (`socControlMode` state 2, reason 0). Leaving E-Mode also requires `evMode` and `hybridMode`.
- Each step waits up to 5 seconds for its confirmation. Without one the sequence ends, and no request is retried. The vehicle stays in the last confirmed mode.
- One hold sends at most one Hybrid, one Individual and five **+** taps. Nothing is sent when the target is already 100 % or the current mode is unknown.
- Switching the ignition off or changing any of these settings cancels a sequence in progress.

> **Warning:** Leaving E-Mode and raising the charge target can start the combustion engine, including while the car is parked. Only use it outdoors, never in a closed garage.

The vehicle controls how it charges towards the target. HMI+ does not switch back to the previous mode afterwards.

## Welcome and goodbye sounds

![Lower Vehicle preferences rows with Welcome sound and Goodbye sound](images/vehicle-preferences-lower.png)

Two independent checkboxes in **System settings → HMI+ → Vehicle preferences** control **Welcome sound** and **Goodbye sound**. They use OEM profile preferences and factory tones. The tones play when switching the ignition on or off.

## Automatic OEM startup recovery

After three unsuccessful HMI+ starts, automatic recovery starts the factory interface on the next attempt. Your settings and installed releases are kept.

## Language

HMI+ follows the factory interface language. English, Dutch, German, Spanish, Italian, Polish and Portuguese translations are included. Unsupported languages and missing translations fall back to English; no separate HMI+ language selector is needed.

## Work in progress

- Torque readings are not available on every vehicle. Hide measurements your vehicle does not supply in **Display & tiles**.
- Steering-wheel control of cluster-map zoom and custom welcome/goodbye audio remain planned.

## Vehicle support and compatibility

- **Vehicle data varies by car.** Engine type, equipment, coding and other vehicle modules affect which readings reach the infotainment system. Missing data can show `--`; hide unavailable pages in **Display & tiles**.
- **Measured tyre pressures require Direct TPMS.** Indirect tyre monitoring does not provide per-wheel pressure readings. A compatible Direct TPMS retrofit is needed where it was not factory fitted.
- **The second navigation map depends on the navigation app.** HMI+ cannot show a cluster map that the app does not supply.
- **Firmware support:** 1988 and 1989 are confirmed compatible.
- **Use the USB release as shipped.** Modified packages, including files changed by AI tools, are unsupported. Reproduce problems with a fresh extraction of the official ZIP before reporting them.
