# VYBE performance audit

11 December 2026 | Windows checkout at Git revision `1bff5a11f02a11e2f1a72053f6bbb197375455a0` plus ten pre-existing HTML edits.

## Release decision

Keep the changes in development until Android and Wear OS integration and device checks pass. There was no publication, production database access, schema migration, service purchase or UI redesign. The findings cover the Android phone app, Wear OS, shared models, baseline profiles, the Swift client and the static website with edge functions. Review combined repository searches with targeted inspection of hot paths. This is not a line-by-line certification of all 810 Kotlin files.

## Measurements

Each row describes its own workload. A decrease here cannot be extrapolated to whole-app startup, FPS, battery life or production latency.

| Workload | Before | After | Method |
| --- | ---: | ---: | --- |
| Three homepage screenshot files | 2,214,584 B | 1,413,970 B | Exact file sizes, 36.2% smaller |
| All four unique screenshots | 2,323,445 B | 1,451,632 B | Exact file sizes, 37.5% smaller |
| Homepage screenshot transfer | 18.298 s | 11.801 s | One sequential loopback run per set, 1 Mbps and 150 ms per request |
| Common JS per non-home page | 12,260 B | 11,241 B | Raw JS file sizes |
| Homepage JS including preview | 12,260 B | 13,170 B | Extra 910 B and one deferred script request on a cold visit |
| Common JS, Brotli | 3,142 B | 2,934 B | Local Node compression only, homepage adds 580 B |
| Install POST | 4 calls, 621 ms | 1 call, 156 ms | Edge handler with simulated KV latency |
| Install DELETE | 3 calls, 464 ms | 1 call, 155 ms | Same mock |
| Stats GET | 2 calls, 310 ms | 1 call, 154 ms | Same mock |
| 1,000 watch favorite states | 1,900 SQL statements, 3.483 ms | 4 statements, 0.773 ms | In-memory SQLite model, equal final rows |
| Five entries including repeated IDs and a missing ID | 7 statements, 0.036 ms | 5 statements, 0.043 ms | Ordered fallback, no measured speed gain |
| 1,000 recording identity keys | 6.194 ms | 3.604 ms | Desktop JVM, equal output for every item |

The HTTP transfer test used actual file contents and checked the returned bytes. It omits browser scheduling, image decode, layout, real GitHub and CDN conditions. Original bytes are from the local repository, which may differ from the previously linked remote branch. Edge medians used five runs per operation with 150 ms added to every mock storage fetch. No live counters were touched. The SQLite model used only the three relevant columns, a primary key, alternating favorites and 20% pending edits. It measured ten iterations after two warm-ups without Room, flash writes or Android scheduling. The Kotlin benchmark alternated both implementations for 30 paired iterations and discarded ten warm-ups, using JetBrains JDK 21 and Kotlin 2.4.21. These tests are separate from full builds.

## Changes and tradeoffs

| Files relative to project root | Finding and change |
| --- | --- |
| `app/src/main/java/com/theveloper/pixelplay/presentation/viewmodel/OnlineSearchViewModel.kt` | Reused compiled Unicode regexes. Reused ranked primary songs and albums instead of ranking twice. Warmed the selected result list once. Suppressed duplicate in-flight typing events, kept explicit submit and retry, cancelled stale suggestions and cancelled timed-out provider jobs. Primary and fallback still launch in parallel. Artist ranking still uses the richer final input. |
| `app/src/main/java/com/theveloper/pixelplay/presentation/screens/OnlineSearchScreen.kt` | Dropped an unused account-label collection and collected favorites only while the song menu is present. No layout or animation changes. Recomposition savings require tracing. |
| `wear/src/main/java/com/theveloper/pixelplay/data/WearFavoriteSyncRepository.kt` and `local/LocalSongDao.kt` beneath that data directory | Removed per-song reads. Group up to 500 IDs by target value. Conditional updates use the existing primary key, skip missing and unchanged rows, preserve conflicting pending choices and clear acknowledged choices. Duplicate IDs within a batch run in sequence. Each SQL statement is atomic, the whole response is not one transaction. |
| `Website/api/_kv.js`, `install.js`, `stats.js` in the same directory | One ordered REST pipeline per operation, five-second timeout through body parsing, response length and per-command error checks. Kept the single-command badge interface. Pipelines save HTTP trips, not Redis commands. Partial writes remain possible on provider failure. No automatic write retries. |
| `Website/index.html`, `Website/features.html`, `Website/vybe-home-e5787e90c1.webp`, `vybe-search-69a2c3d6ac.webp`, `vybe-player-a5fe2a7a35.webp`, `vybe-welcome-02fa8ec6f7.webp` | Replaced remote screenshot links with same-origin lossless WebP. Preserved the eager high-priority center preview and existing lazy loading elsewhere. Compared decoded RGBA hashes for all four pairs. Original files remain in docs/screenshots. Use new content hashes when replacing images. |
| `Website/script.js`, `Website/preview.js` | Loaded preview logic only on the homepage. Debounced FAQ input by 120 ms. Cached successful release metadata for 60 seconds within one tab and kept direct links on failure. The timeout now includes JSON decoding. The newest release can take up to one minute to appear. |
| `Website/vercel.json` | One-year immutable cache rule for hashed screenshots. Shared styles and scripts revalidate. Hosting must verify rule matching and compression. No hardcoded Content-Encoding on uncompressed files. |

## Existing optimizations and deferred work

- **Loading and lists.** LibraryScreen already uses ShimmerBox. Online search deliberately uses a centered loading indicator and keeps cached discovery visible. Adding new skeletons there would change the approved loading design. MediaStore paging uses 50-item pages, MusicDao supports paginated full-text search, and Compose lazy lists and grids are widespread. Swift uses lazy stacks and AsyncImage. No new paging boundary was imposed on ranked provider results or playback queues.
- **Search and networking.** Existing online debounce is 250 ms, suggestions wait 120 ms and local search uses Flow debounce. Swift waits 350 ms and parallelizes discovery with async let. Android uses Coil, shared network clients, timed requests and WorkManager. Sequential stream warming is deliberate to protect playback. Cancellation is cooperative and underlying blocking work may outlive its caller. The structured search cache has no explicit size limit. Profile long sessions and validate account and region invalidation before introducing eviction.
- **Storage.** Room already indexes song identifiers and common filters including artist, album, path and source. No production query traces justified new indexes or migrations. Room manages SQLite connections. The existing hosted KV uses HTTP. There is no standalone SQL server pool to tune. Check actual query plans with a large library before adding write overhead.
- **Delivery.** Static HTML provides page separation. Existing CSS relies on local or system fonts. Scripts are deferred. The host controls Brotli and gzip negotiation. No deployed response headers were verified. A second CDN, new Redis service, SSR framework, load balancer or external queue would add operational cost with no measured justification. Keep installation writes synchronous so errors reach callers.
- **Dependencies.** Release shrinking and minification are already enabled on the phone. No dependency was proven removable across variants, generated code, service registration and optional providers. No packages were added or removed. Review Gradle configuration-time resolution of debug compile and runtime classpaths separately. The build emitted warnings for localized strings without defaults.

## Verification and reproduction

From the project root, the following checks are repeatable without production credentials. The comparison scripts contain fixtures or snapshots of the measured logic. Refresh them if the corresponding production method changes.

- `node docs/performance/website-test.mjs` passed on Node 26.13.1. It covers the edge handlers with a mock transport, command order, invalid input, badge, partial errors, timeouts, session reuse and expiry, offline recovery, FAQ debounce and preview selection with simulated DOM elements. It does not launch a browser.
- `node docs/performance/slow-transfer.mjs` serves the original and converted image bytes temporarily on loopback. A repeat will vary with scheduling.
- `python docs/performance/watch-test.py` extracts the updated SQL and compares rows to the original algorithm for 1,000 songs, duplicate and missing IDs, conflicts and an empty response. The grouping logic is modeled in Python.
- `kotlinc docs/performance/TrackBenchmark.kt -include-runtime -d track-benchmark.jar` followed by `java -jar track-benchmark.jar` runs the isolated identity-key benchmark. The two times are original and optimized medians in milliseconds. The recorded run used the cached Kotlin compiler directly.
- The four final Kotlin sources compiled together with Kotlin 2.4.21 and the Compose plugin against cached project classes and libraries. The compiler emitted existing deprecation warnings. This check does not regenerate the Room or Hilt implementations. JavaScript syntax, JSON parsing, asset hashes, preservation of the original HTML outside intended edits, Git whitespace checks and the rollback dry run passed.

### Android test coverage and blockers

The Gradle 9.6.0 offline run used an isolated copy of the tracked sources and the installed JetBrains JDK. Phone debug Kotlin, Java, Hilt and test classes compiled. Shared compiled with no unit-test sources. That copy preceded the final collector scoping, discovery cancellation and watch batching edits. The direct compilation described above covered the final files.

The full phone test task logged a JVM attachment pipe error and produced no completed result after several minutes. I stopped the stalled run. With the cached runtime dependencies and the compiled test classes, JUnit 4.13.2 ran **65 tests with zero failures** across LyricsImportSecurityTest, LyricsUtilsTest, QueueUtilsTest, AlbumGroupingUtilsTest, ExpressiveScrollBarMetricsTest, LyricsSheetLogicTest and PlayerBottomAnchoringTest. These cover related features, not end-to-end online search, watch integration or playback.

A separate Wear dependency check confirmed missing offline artifacts including Wear Compose 1.6.2, Horologist 0.7.15, OkHttp 4.12.0 and Okio 3.9.0. The watch resource and manifest tasks could not complete. Restore those dependencies in a network-enabled build environment and rerun the suite. No version substitutions were made in the project.

## Remaining release checks

1. Run the final phone and watch debug and release builds in the normal Android environment. Include Room code generation and the unit suite. On a paired watch, confirm offline favorite changes, reconnect, repeated responses and conflicting phone state.
2. ADB failed to start its local daemon on two attempts. The SDK emulator directory had no emulator executable. No low-end Android device, emulator or iOS run was completed. Use a 2 to 4 GB Android phone, identical libraries and matched release builds. Compare cold start, p95 frame time, peak memory and time to first playable result over repeated runs. Exercise rapid typing and clear, submit, search fallback and timeout, discovery chips, long scrolling, playback, seek, synced lyrics, downloads, playlists, casting and account changes under slow and offline conditions.
3. In a hosting preview, inspect Cache-Control, Content-Encoding and conditional requests. Verify the release link, changelog, transitions, FAQ, theme, mobile navigation, app links and Spotify callback. Compare actual LCP and INP across cold and repeat visits. No production availability, real-device gain or complete feature pass is claimed.
4. If telemetry shows cold homepage script latency dominates, revisit the extra preview request. Profile heavy ranking on Android before moving additional CPU work to a separate dispatcher.

## Rollback

The plan and snapshots preceded source changes. The reverse patch was generated against the working files including pre-existing website edits. Use it only on the matching version. Run `git apply --check docs/performance/revert.patch` first. If clean, `git apply docs/performance/revert.patch` restores the eleven modified files. If it fails, merge later edits manually. Do not reset the working tree.

After restoring references, the five new website assets listed above can remain unused or be removed after confirming no subsequent work depends on them. Retain cached assets for old clients during a hosted rollback. The audit, scripts and patch are isolated in `docs/performance/`. Revert a published site to its previous deployment and rebuild the old mobile sources with the appropriate distribution version if needed. No database downgrade is required.
