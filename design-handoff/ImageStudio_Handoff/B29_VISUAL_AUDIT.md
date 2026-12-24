# B28 entry-state visual audit / B29 response

B28 release passed 12 unit tests, 3 instrumented tests and real emulator workflows including exact output PDF content and original-source SHA. The parallel audit used the actual app build from the same app source, with audit-only changes on branch redesign/glass-noir-audit.

## Evidence
- Run [51631659014](https://github.com/aria0939/ImageStudio/actions/runs/51631659014), all six shards completed.
- 94 public Screen IDs, 94 distinct entry screenshots and XML records. 89 expected entry titles were observed automatically. Manual image review confirmed the three alternate titles: Single Edit → Image editor, Resize by Weight → Compress image, PDF Tools → PDF Studio.
- Two routes, Metadata and Extract Images, remained in the broader Tools search because their cards were below other matching entries, rather than a demonstrated app failure. Added direct PDF-specific catalogue entry tests.
- This is entry-state visual coverage, not an assertion that all 92 opened routes have been tested with loaded data, all submodes or every dialog.

## Observed design issues and B29 targeted changes
- A number of image/file tools had a small top intake and repeated floating Pick CTA. Fifteen explicitly reviewed entries now use one centered source hero, a distinct alternate-source button when the original long press existed, and preserve distinct middle operations such as Document Scanner photo import. No changes to the engines.
- GIF/APNG/WEBP/TIFF/JXL/Archive mode lists retained the former long rows. A dedicated two-column operation workspace on standard phones (single column for large text/narrow width) now exposes all original callbacks and JXL disabled-warning behavior. Default Pick duplication is removed where it selects the same workflow. Archive's independent generic file entry remains.
- Gallery had a red broad-access warning and empty broken-image state. It now shares the optional extra-file information card, glass theme, spaced photos, and an intentional blank-album panel, retaining existing media permissions, album/search/indexing functions.
- Further priority: direct Image Preview/Color Picker/Compare empty and loaded states, mode-selection cards for creative/edit tools and SVG, generators/code/texture controls with crowded or overlapping docks, individual settings and specialized loaded PDF panels. These require additional purposeful, tested stages; this is not a claim of full redesign.

B29 release remains test-only, same package/signing key, versionCode 309. New device scenarios exercise the Crop alternative source dialog, real GIF route selection and two-image loaded transition, Gallery media and optional-access sheet and the missing two PDF entries, alongside prior verified outputs. 
