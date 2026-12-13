# SysFlow

Small Android library that exposes system state as Kotlin `StateFlow`s.
No polling and no lifecycle plumbing: collect from a ViewModel or Compose, get the current
value immediately and updates as they happen.

## Requirements

- Android `minSdk 26`
- Kotlin and `kotlinx.coroutines`

## Installation

```kotlin
dependencies {
    implementation("com.sysflow:sysflow:0.1.0")
}
```

## Usage

```kotlin

context.sysFlow.battery.collect { state ->
    state.percent.value
    state.isCharging
    state.isPowerSaveMode
}

context.sysFlow.network.collect { state ->
    state.isConnected
    state.hasInternet
    state.isOnline
}
```

`SysFlow` is an application-scoped singleton: every access to `context.sysFlow` returns the
same instance, and `battery` / `network` are hot `StateFlow`s shared between all collectors.

In Compose:

```kotlin
val battery by context.sysFlow.battery.collectAsStateWithLifecycle()
val network by context.sysFlow.network.collectAsStateWithLifecycle()
```

## Development

```bash
./gradlew testDebugUnitTest detekt
```

Releases are published manually via the `Publish` GitHub Actions workflow (see
[CHANGELOG.md](CHANGELOG.md) for release history).

## License

Apache License 2.0. See [LICENSE](LICENSE).
