# Changelog

## 0.1.0

Initial release.

### Added

- `Context.sysFlow` — application-scoped `SysFlow` instance shared by all collectors.
- `SysFlow.battery: StateFlow<BatteryState>` with:
  - `BatteryPercent` — value clamped to `1..100`;
  - `isCharging`;
  - `isPowerSaveMode`.
- `SysFlow.network: StateFlow<NetworkState>` with:
  - `isConnected` — an active network exists;
  - `hasInternet` — the system validated that the network actually reaches the internet;
  - `isOnline` — `isConnected && hasInternet`.