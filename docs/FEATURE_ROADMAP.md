# DriveBridge — Feature Roadmap

This is a forward-looking plan for DriveBridge. These items are ideas to evaluate, not claims that the first source build already implements them.

The separate Saga cockpit project in the account's existing `Sagadrive` repository was reviewed for product ideas. DriveBridge remains a new, independent Android project and does not copy or depend on that repository's web application.

## Candidate features to evaluate

### 1. Driving session and trip history
- Record trip start/end time, distance, moving time, average speed and top speed.
- Show a post-trip summary and maintain local trip history.
- Export selected trip records to CSV, with safe handling of spreadsheet formula injection.
- Keep any computed fuel-consumption figure clearly marked as an estimate unless a reliable fuel/OBD source is connected.

### 2. Vehicle telemetry adapter
- Add an optional ELM327/OBD-II adapter behind a separate interface.
- Show only verified values such as RPM, coolant temperature and vehicle speed when the connected adapter actually supplies them.
- Keep demo/mock telemetry visibly labelled and disabled by default; never present mock readings as live vehicle data.

### 3. Navigation companion
- Evaluate map rendering, route guidance and an optional road-speed-limit overlay.
- Keep speed-limit data sourced and timestamped; do not treat crowdsourced or cached limits as guaranteed legal limits.
- Respect location permissions and provide a no-location mode.

### 4. Cockpit and media shortcuts
- Consider a landscape cockpit view with speed, trip metrics and quick-access media controls.
- Keep the dashboard useful when Android Auto projection is unavailable.

### 5. Voice and call-related controls
- Consider optional voice shortcuts and call/notification integration only after clear permission explanations and Android-version checks.
- Do not capture or store phone audio or notification content by default.

## Development order

1. Stabilize the current project and get a repeatable debug APK build.
2. Add automated tests for trip calculations, CSV serialization and telemetry parsing.
3. Implement trip history and the OBD-II adapter as independent modules.
4. Evaluate navigation and voice features after permissions, data sources and privacy behavior are defined.
5. Test every hardware-dependent feature on the actual phone and vehicle screen before describing it as supported.
