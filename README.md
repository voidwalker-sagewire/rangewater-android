# RangeWater

RangeWater is an offline-capable Android field tool for water placement,
pasture mapping, herd movement, and seasonal grazing records.

## Project truth

Read these files in order before proposing or implementing work:

1. `continuity/RANGEWATER-CONTINUITY-CONTRACT.cavecode`
   - Ratified Forgekeeper pilot governance contract.
   - Ratified by Michael on 2026-09-26.
2. `continuity/RANGEWATER-CURRENT-STATE.cavecode`
   - Active, mobile-readable pointer to the latest accepted project state.
3. `RANGEWATER.cavecode.txt`
   - Preserved master history, accepted decisions, evidence, and recovery context.
   - Its older 1.1.0 current-state sections are superseded by
     `continuity/supersessions/RW-FK-SUP-001-LEGACY-MASTER-CURRENT-STATE.cavecode`.
4. `workorders/`
   - Ratified transmission contracts and their acceptance records.

The repository and its recorded evidence—not chat memory—are the durable project
record. Michael is the Project Owner, Lead Architect, and Final Decision Authority.

## Current release checkpoint (December 28, 2026)

- Production is **1.3.2 / code24**, published December 28 at 6:40 AM Eastern, 100% rollout across all existing targeted countries. [Publication evidence](continuity/transitions/RW-FK-TR-019-RANGEWATER-1.3.2-PRODUCTION-PUBLISHED.cavecode). Storefront/device propagation may lag console publication.
- 1.3.2 / code24 has passed automated checks, existing internal Play upgrade and owner field acceptance. The existing signed bundle has been promoted and published; see the [current-state index](continuity/RANGEWATER-CURRENT-STATE.cavecode), [acceptance](continuity/transitions/RW-FK-TR-017-RANGEWATER-1.3.2-FIELD-ACCEPTED.cavecode) and [authorization](continuity/transitions/RW-FK-TR-018-RANGEWATER-1.3.2-PRODUCTION-AUTHORIZED.cavecode).
- Exact tested source: `cc296bd39c27226b648555471d14ff951a06aa77`. CI [verification](https://github.com/voidwalker-sagewire/rangewater-android/actions/runs/52094925964), [signed build](https://github.com/voidwalker-sagewire/rangewater-android/actions/runs/52201576110).
- Source integration and post-merge builds 52285205519 / 52285205538 passed; main gateway security pins are preserved. Do not deploy the gateway from an older feature branch.

## Forgekeeper boundary

RangeWater is the first CaveCode Forgekeeper pilot. Repository-side continuity
records belong here. The later Forgekeeper engine will be a separate project and
must treat this repository as authoritative for RangeWater.

The ratified state ladder is:

`Captured → Proposed → Ratified → Assigned → Implemented → Verified → Field Accepted → Superseded`

Automatic systems may capture candidate memories. Only Michael may ratify project truth.

## Mobile build and field guide

[Google Play](https://play.google.com/store/apps/details?id=com.sagewire.rangewater) · [Builds and checks](https://github.com/voidwalker-sagewire/rangewater-android/actions)

## What you can do

- **Map pastures:** draw and edit boundaries over aerial imagery, estimate acreage, and maintain shared fence corners.
- **Plan water placement:** add and move water points, assign them to the pastures they serve, and compare covered acreage and percentages.
- **Choose a coverage view:** show the full physical radius or clip coverage to explicitly assigned pastures.
- **Map gates:** place gates on fence segments and preserve their relationship to the surrounding boundary.
- **Manage herd movements:** record herds and their locations, plan movement through gates, and complete or cancel movements with history.
- **Control the map:** switch aerial/labeled imagery, adjust overlay visibility, and focus on a herd's pasture context.
- **Back up ranch records:** export portable, checksummed `.rangewater` archives and restore them through Android's document picker.

These describe existing planning functionality; see the continuity index for the latest release.

### Understanding the water zones

| Zone | Distance from water | Purpose |
| --- | --- | --- |
| Preferred access | 0–800 feet (0–243.84 m) | Baseline watering-distance planning area |
| Planning transition | 800–1,000 feet (243.84–304.80 m) | Additional area to consider when assessing placement |
| Beyond planned coverage | Beyond 1,000 feet | Remaining pasture acreage outside these zones |

The zones are planning geometry, not a guarantee of where cattle will graze. Accessible Coverage uses explicit pasture assignments; it is not terrain-aware animal routing. Terrain and slope constraints are future work in the baseline documented here. Boundary and acreage values are map estimates, not surveyed boundaries.

## Built in a mobile Appalachian forge

RangeWater is led by Michael, a cattle herd manager building software on his phone and tablet in the hours around ranch work. AI collaborators help translate field requirements into designs, code, and checks; Michael directs the product and evaluates it in use.

The development loop is practical: describe a field problem, define the intended behavior, implement it, run automated checks, test it on a device, and use the findings to guide the next revision. Phones and tablets are the working interface; repository hosting, cloud tools, and GitHub Actions provide supporting infrastructure and builds.

Project authority, decisions, implementation history, and verification evidence are recorded in the [Master Project Map / CaveCode](RANGEWATER.cavecode.txt).

## Data and imagery

Ranch records are stored locally with Room/SQLite. Moving records between devices uses an explicit backup and restore; this baseline does not provide live cloud synchronization. Make a separate archive before uninstalling or changing installation channels.

Local-first records do not mean all aerial imagery is available offline. Basemaps use USGS imagery and USDA NAIP detail through a Cloudflare Worker. Network access and upstream availability affect imagery loading. Bulk offline imagery packaging remains outside this baseline.

See the [imagery gateway guide](imagery-gateway/README.md) for its purpose and deployment procedure.

## Build and test

The following instructions match the integrated 1.3.2 source. Check the build configuration on a different branch before using it.

### Requirements

- JDK 17.
- Android SDK with platform API 36 and suitable Android build tools.
- Android SDK location configured through `local.properties` (`sdk.dir=...`) or the build environment.
- Network access for initial dependency downloads.
- An Android device or emulator for instrumentation tests.

The committed wrapper selects Gradle 8.14.9. Root build configuration uses Android Gradle Plugin 8.13.2, Kotlin 2.0.21, and KSP 2.0.21-1.0.28. The app targets API 36 and supports Android 7.0 / API 24 or newer.

From the repository root:

```sh
# Run JVM unit tests.
./gradlew testDebugUnitTest

# Build an ordinary debug APK.
./gradlew assembleDebug

# With a device or emulator connected, run Android/Room tests.
./gradlew connectedDebugAndroidTest
```

On Windows, use `gradlew.bat` in place of `./gradlew`.

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Ordinary local debug builds use the normal Android debug key. CI field builds use a separately configured stable field key. Google Play upload signing uses its own configuration; signing credentials are not part of the repository. A locally built debug APK should not be assumed to update an existing Play or field installation.

### GitHub Actions from a phone or tablet

1. Open [Actions](https://github.com/voidwalker-sagewire/rangewater-android/actions).
2. Select **Build RangeWater Field APK and Play Bundle**.
3. Open the run for the intended branch and commit, or use **Run workflow** where available.
4. Inspect the checks before downloading **RangeWater-Field-APK** or **RangeWater-Play-AAB**.
5. Match the artifact to its run, commit, and declared version before installing or submitting it.

The trusted push/manual build workflow runs gateway tests, JVM tests, Android instrumentation tests, APK/AAB builds, and certificate checks. Pull requests use the separate unsigned optimization verification workflow for Android checks. Its signed build path requires repository signing secrets. A successful build is separate from physical-device acceptance and Play publication.

Gateway tests can also run separately with Node.js 22 and npm:

```sh
cd imagery-gateway
npm ci
npm test
```

## Repository guide

| Location | Contents |
| --- | --- |
| [RANGEWATER.cavecode.txt](RANGEWATER.cavecode.txt) | Master Project Map, decisions, history, and recorded verification |
| [app/src/main/java/com/sagewire/rangewater/data](app/src/main/java/com/sagewire/rangewater/data) | Room entities, data access, migrations, and backup/restore |
| [app/src/main/java/com/sagewire/rangewater/spatial](app/src/main/java/com/sagewire/rangewater/spatial) | Geometry, coverage, acreage, snapping, and routing calculations |
| [app/src/main/java/com/sagewire/rangewater/ui](app/src/main/java/com/sagewire/rangewater/ui) | Compose UI and MapLibre map integration |
| [app/src/test](app/src/test) | JVM tests |
| [app/src/androidTest](app/src/androidTest) | Android instrumentation and database tests |
| [.github/workflows/build.yml](.github/workflows/build.yml) | CI tests, builds, signing verification, and artifact uploads |
| [imagery-gateway](imagery-gateway) | Cloudflare Worker and gateway tests |
| [play](play) | Store listing assets and policy drafts |

## Reporting a field finding

Include the installed version, device, steps taken, expected behavior, observed behavior, and a screenshot when useful. For a build problem, include the branch, commit, workflow run, and relevant error output. Avoid posting private ranch records or signing credentials.

Product and architectural changes follow Michael's approval and the project record. Database changes require data-preserving migrations and verification; automated checks supplement physical-device testing.
