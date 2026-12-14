# Challenger QLED 50KG190 BT T2 fork

Personal fork of [cleanyourtv](https://github.com/Gathin23/cleanyourtv) for the **Challenger QLED 50KG190 BT T2** (KTC ODM, MediaTek MT5896 `elliniko`, product `KTC_CHALLENGER_4K_COL_24GV1`, Google TV on Android 14, build `UKN6.260116.009`).

![Quick settings panel with Display, Sound and Sleep timer](docs/fork/challenger-panel.jpg)

## What this changes

- **Sound row in the Quick Settings panel** (`SystemSettings.soundIntent`): opens `android.settings.oem.SOUND_SETTINGS` (MediaTek's `SoundActivity`: Sound Style, Basic settings, Speakers, eARC, Downmix, Dialog Enhancer), falling back to `Settings.ACTION_SOUND_SETTINGS` on sets without it.
- **Native Sleep timer in the Quick Settings panel** (`QuickSettingsActivity`): shows the current countdown and opens a chooser for the firmware's sleep-timer steps (`0, 10, 20, 30, 40, 50, 60, 90, 120` min), writing `tv_timer_sleep_timer_entry_values` and `power_sleep_timer` in `Settings.Global` so `PowerService` ticks it down and puts the TV to sleep.
- **Reordered Quick Settings panel**: places **Display**, **Sound** and **Sleep timer** at the top, followed by **TV system settings**, **Network**, **Apps** and **Launcher settings**.
- **`config.xml` defaults for this TV**: maps the remote's Settings button (`settings_key_scancodes`: `240`), opens the quick panel from both the remote button and the on-screen Settings pill (`settings_key_panel`, `settings_button_panel`), enables `volume_pauses_filter`, sets 5 columns, pure black (`ambient_glow`: `false`), a 10-minute idle clock (`home_idle_clock_minutes`: `10`), and personal dock/app-button mappings (`dock_apps`, `app_keys`). Edit `launcher/app/src/main/res/values/config.xml` before building if you want different apps or columns.

## Permissions and network

- **No `INTERNET` permission**, no network access, no telemetry and no background services added.
- **No new manifest permissions**: Sleep timer uses `WRITE_SECURE_SETTINGS`, which is already declared in the launcher's manifest and granted by the install script when `-RestoreKeyServices` is passed.

## Build and install

Enable Wireless debugging on the TV, connect with Android's native `adb` (`tools/native-adb.md`), and install with `HomeKeyService` and `-RestoreKeyServices` so `WRITE_SECURE_SETTINGS` stays granted:

```sh
HOME_KEY_SERVICE=1 RESTORE_KEY_SERVICES=1 TV_HOST=<tv ip>:<port> launcher/build-and-install.sh
```

On Windows (PowerShell):

```powershell
$env:TV_HOST = "<tv ip>:<port>"
.\launcher\build-and-install.ps1 -HomeKeyService -RestoreKeyServices
```

To get a pure black background without wallpaper, push a minimal black theme (`background_color: "#000000"`, `wallpaper: false`), or keep `themes/default`.

## Tested on

- **TV:** Challenger QLED 50KG190 BT T2 (KTC `elliniko`, MediaTek MT5896)
- **OS / Build:** Google TV on Android 14 (API 34), `UKN6.260116.009`
- **Verified:** Sound row opens `SoundActivity` from the panel; Sleep timer counts down via `PowerService` (`power_sleep_timer`) and cancels cleanly at Off (`0`); real remote keys and D-pad checked; Wireless debugging turned back off and verified closed with `tools/adb-closed.py`.
