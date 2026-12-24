# Catalogue entry audit

Purpose: visually inspect the installed app's accessible catalogue routes, as distinct from the existing 107-child source inventory and functional release smoke tests.

- Screen IDs 0–93 on Android 35: 94 catalogue routes (60 general, 31 PDF, 3 SVG). The conditional legacy Comic/Gallery screen ID is evaluated on Android 35.
- One emulator APK is built once, then six isolated CI devices visit catalogue routes through the actual Tools search. Each route produces accessibility XML, a screenshot, and a status/error record.
- Observe entry title, app-owned picker or system picker when identifiable. Search and ambiguous screen identification or navigation failures are separately recorded, not treated as verified screens.
- This is an entry-state audit only. It does not claim that every tool operation or loaded state works, and it does not replace release smoke tests. Internal settings, help, secondary tool modes, and dialogs still need additional targeted review.
- Do not use any user images or documents; no actual destructive operations, sign-in or export are performed by this audit.
- This audit runs independently of the release branch on `redesign/glass-noir-audit`. Review the actual PNG/XML results before making changes.
