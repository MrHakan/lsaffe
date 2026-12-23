# FONT LICENSING

Four font files ship in `core/core-designsystem/src/main/res/font`. All four are under the **SIL Open
Font License 1.1**, which allows bundling and redistribution inside an application; the licence texts
are in `docs/fonts/` and both families are credited in the app under More → About.

| File | Family | Used for | SHA-256 |
|---|---|---|---|
| `barlow_medium.ttf` | Barlow Medium 1.408 | Reading text | `6a392eda881d51d4dca0b01819104a3adb3e06bdf58c97967d0da4fcd62e7457` |
| `barlow_semibold.ttf` | Barlow SemiBold 1.408 | Titles and labels | `9f6c46959508d972ae38f91136bf8d0086eb5104e9b3a8e77c55ca08578ccf34` |
| `barlow_condensed_semibold.ttf` | Barlow Condensed SemiBold 1.408 | Headings and counts | `93f26f4c0303c4b79962b47cf9e2392670c755679478c4251aa733efb794741b` |
| `red_hat_mono_semibold.ttf` | Red Hat Mono SemiBold 1.030 | Tags, serials, certificate numbers | `8563f213e9f7f5f98836b765bcd281f4245f8586e084aef98e93fcb137aa5613` |

They were downloaded from Google Fonts (`fonts.googleapis.com`, Latin and Latin Extended subset) on
2026-12-23 and are unmodified.

## Provenance rule

Do not commit a font whose source and licence cannot be stated in this table. A replacement has to
cover Turkish (`ğ Ğ ş Ş ı İ`), and the monospace has to tell `0` from `O` and `1` from `l` and `I` —
that is the reason a font is bundled at all.
