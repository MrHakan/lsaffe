# DeckWatch

[![Downloads](https://img.shields.io/github/downloads/MrHakan/lsaffe/total?style=for-the-badge&logo=github&label=downloads&color=f97316)](https://github.com/MrHakan/lsaffe/releases)
[![Latest release](https://img.shields.io/github/v/release/MrHakan/lsaffe?style=for-the-badge&include_prereleases&label=release&color=1f2937)](https://github.com/MrHakan/lsaffe/releases/latest)

[![CI](https://github.com/mrhakan/lsaffe/actions/workflows/ci.yml/badge.svg)](https://github.com/mrhakan/lsaffe/actions/workflows/ci.yml)
![minSdk](https://img.shields.io/badge/minSdk-26-blue)
![licence](https://img.shields.io/badge/licence-MIT-green)

**Offline Android app for shipboard LSA / FFE inspection, tracking and
regulatory reference.** Built for the officer responsible for Life-Saving
Appliances and Fire-Fighting Equipment on a merchant vessel.

<p align="center">
  <img src="docs/screenshots/today.png" width="24%" alt="Today: five jobs are late, drawn where they are on a profile of the ship">
  <img src="docs/screenshots/vessel.png" width="24%" alt="Vessel: the decks stacked in 2.5D with every item marked">
  <img src="docs/screenshots/work.png" width="24%" alt="Work: overdue jobs with the days late and who may do them">
  <img src="docs/screenshots/today-bridge.png" width="24%" alt="Today in the red-on-black Bridge theme">
</p>

- **Today** — the app opens on what is wrong with the ship: how many jobs are
  late, where they are on a profile drawn from your own register, and the round
  you left half done.
- **Regulatory notebook** — SOLAS, LSA Code, FSS Code, key IMO circulars,
  flag-state notices (RMI / Liberia / Panama) and class practice, organised to
  answer *how often, by whom, and what evidence* in seconds.
- **Spatial equipment register** — build the vessel deck by deck as a 2.5D
  isometric stack, drop IMO-symbol markers, record condition and type-specific
  attributes, and see what is overdue or needs a shore service provider.
- **One-file HTML export** — a self-contained report that opens in any browser,
  travels over WhatsApp/e-mail, and re-imports on another phone.
- **100% offline**, encrypted local database, no telemetry, no Play Services.

> DeckWatch is a planning and record-keeping aid. It is not a certificate, not
> a substitute for the vessel's approved plans, the manufacturer's manuals,
> class rules or the flag Administration's instructions, and it does not
> discharge any statutory obligation. Regulatory content is a summary captured
> on a stated date and may be superseded. Always verify against the current
> instrument and the vessel's own documentation. The Master's and the Company's
> responsibilities under SOLAS and the ISM Code are unaffected.

## What is in the app

| Tab | What you get |
|---|---|
| **Today** | How many jobs are late and how many are close, the ship in profile with every late or defective item at its own place, the open round to pick up where you stopped, open deficiencies, and the theme switch |
| **Vessel** | 2.5D isometric deck stack (stack / single deck / list), fan spread, pan and zoom, deck spine with late counts, long-press to add equipment, drag to reposition, sweep mode that writes a round as you grade |
| **Work** | *Jobs*: overdue / this week / this month / before next survey / planned, with filters, complete or defer, and a survey-prep mode with a shore-service shopping list. *Rounds* and *Deficiencies* sit beside it |
| **Notes** | Equipment guide and "how often" as the two ways in; SOLAS / LSA / FFE / helicopter / ISGOTT / IAMSAR / FLAG / CLASS cards with what, how often, by whom and what evidence; your own notes. Every card carries its source and verification status |
| **More** | Vessel, deck, zone and category managers; HTML reports (six scopes) and import with merge preview; `.dwbackup` backup and restore; settings; demo vessel in one tap |

On a phone held sideways, or a tablet, the tabs move to a rail at the side.

Equipment records are built from a bundled catalogue of 124 types with dynamic
attribute schemas; the due engine derives every task from data
(`task_definitions.json`) and denormalises the soonest due date onto each item.
Survival craft and fixed systems open a schematic screen with hotspots, an
inventory checklist and a drill log.

Due dates start from the service dates you record on an item (last annual
service, last hydrostatic test, last thorough examination) as well as from jobs
completed in the app.

The design language and the usability rules for every screen are in
`docs/DESIGN_OVERHAUL.md`.

## Build

Requirements: JDK 17+, Android SDK (compileSdk 36).

```bash
./gradlew :app:assembleDebug
```

Static analysis and tests:

```bash
./gradlew ktlintCheck detekt test testDebugUnitTest
```

The unit tests include whole-app journeys: the real activity, view models,
repositories and seed data, with only the encrypted database swapped for an
in-memory one. The same set-up photographs every screen, in all three themes,
both languages, large text and landscape. The pictures on this page are four of
them, copied to `docs/screenshots`:

```bash
./gradlew :app:testDebugUnitTest --tests '*Capture' -Pdeckwatch.screenshots=build/screenshots
```

## Release

Every push to `main` publishes a versioned release (`0.2.<commit count>`), so the
[Releases page](https://github.com/mrhakan/lsaffe/releases) always carries an
installable build of the current main — `DeckWatch-<version>.apk`. Pushing a tag
`v*.*.*` or running the **Release** workflow manually selects an explicit version.

Either way the build produces **one signed APK** (universal — every ABI in a
single file, so there is nothing to choose between when sideloading), an AAB
for Play, SHA-256 checksums and generated release notes.

Required repository secret:

| Secret | How to produce it |
|---|---|
| `KEYSTORE_BASE64` | Base64 of the stable release keystore; use the alias and password documented in [docs/SIGNING.md](docs/SIGNING.md) |

Without this secret the release workflow still runs and signs with a temporary
debug keystore (marked clearly in the log), so forks can exercise the pipeline.
Those builds cannot update an existing installation in place. Keep the stable
release key to preserve the vessel's register across updates.

## Repository layout

Multi-module Gradle build (Kotlin DSL, version catalog, convention plugins in
`build-logic/`). See `MASTER_PROMPT.md` for the full specification,
`docs/DATA_MODEL.md` for the schema, `docs/DECISIONS.md` for decisions and
`docs/BACKLOG.md` for deferred work.

## Licence and content provenance

Code is MIT-licensed (see `LICENSE`). The **regulatory content, the typefaces
and the symbol artwork have their own provenance** and are not covered by the
code licence:

- Regulatory summaries: see `docs/REGULATORY_SOURCES.md` — every instrument
  cited, with capture date and verification status.
- Typefaces: Barlow, Barlow Condensed and Red Hat Mono, bundled under the SIL
  Open Font License, see `docs/FONT_LICENSING.md`.
- Symbol artwork: originally drawn to the published geometry/colour
  specifications, see `docs/SYMBOL_LICENSING.md`. Organisations deploying the
  app in a regulated signage context should obtain an ISO artwork licence.
