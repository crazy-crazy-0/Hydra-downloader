# Specification traceability

Which file implements which section of the SDD. Sections with no code yet are listed at the bottom.

| § | Requirement | Implementation |
| --- | --- | --- |
| 17.1 | Process model, entry points | `app/.../MainActivity.kt`, `ShareReceiverActivity.kt`, `service/download/.../DownloadService.kt` |
| 17.2 | Manifest essentials | `app/src/main/AndroidManifest.xml`, `res/xml/network_security_config.xml` |
| 17.3 | Service lifecycle, `onTimeout` | `DownloadService` |
| 18–19 | Modules and packages | `settings.gradle.kts`, `*/build.gradle.kts` |
| 21 | Navigation | `app/.../navigation/HydraNavHost.kt`, `feature/*/navigation/*Routes.kt` |
| 22 | Design system components | `core/designsystem/.../component/*.kt` |
| 24.1–24.6 | Screens | `feature/home`, `preview`, `queue`, `history`, `settings`, `updates`, `diagnostics` |
| 27–29 | Typography, colour, theme engine | `core/designsystem/theme/*.kt` |
| 32–33 | MVI, ViewModels | `core/ui/.../base/MviViewModel.kt`, `feature/*/*ViewModel.kt` |
| 34–35 | Repositories, DI | `core/domain/repository/*.kt`, `core/data/repository/*.kt`, `core/data/di/*.kt` |
| 37–38 | Python runtime and bridge | `engine/python` (`PythonHost`, `PythonBridgeImpl`, `src/main/python/hydra_bridge`) |
| 39 | yt-dlp integration | `engine/ytdlp/YtDlpJobBuilder.kt`, `YtDlpMediaRepository.kt` |
| 40 | FFmpeg | `engine/ffmpeg/*` |
| 41 | aria2 | `engine/aria2/*` |
| 42–44 | Dependency and update system | `engine/updater/*` |
| 45–46 | Download engine and queue | `service/download/DownloadEngine.kt`, `QueueManager.kt` |
| 48–49 | Background services, notifications | `DownloadService`, `Notifier`, workers |
| 50–51 | Storage and naming | `core/data/repository/StorageRepositoryImpl.kt`, `core/common/FileNameSanitizer.kt` |
| 53–55 | Database | `core/database/*` |
| 56 | Preferences | `core/data/repository/SettingsRepositoryImpl.kt` |
| 61–64 | Logging, errors, recovery | `ErrorClassifier`, `HydraApp` crash recorder, `ResumeDownloadsWorker` |
| 69–71 | Security and privacy | `CookieVault`, manifest permissions, backup rules |

## Not implemented yet

- §24.2 trim range slider (values persist; the control lands with the FFmpeg milestone).
- §24.5 Accounts: SAF cookie-file picker and WebView login capture.
- §26 dialogs D-01…D-12 beyond `ConfirmDialog`.
- §43 manifest signature verification is implemented but has no pinned key yet.
- §47 scheduler, §52 media scanner metadata extraction, §60 Update Center progress UI.
- §72–79 testing pyramid beyond unit tests, CI release jobs, F-Droid metadata.
