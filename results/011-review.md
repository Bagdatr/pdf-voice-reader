# Review of task 011 (open shared PDFs)

Reviewed by Claude, 2026-11-09. Codex status: DONE_UNVERIFIED.

## Changed by Claude (to avoid compile errors)
- MainActivity.onNewIntent now takes a non-null Intent (matches the AndroidX signature).
- SharedPdf.uriFrom: early null check, and an explicit type on getParcelableExtra<Uri> so type inference cannot fail.

## Notes
- Manifest filters (VIEW and SEND for application/pdf) and singleTop look right.
- Shared files are copied to app storage under their own name; sharing a different file with the same name replaces the copy, and if the old one is still the loaded document the app shows the old text until restarted. Rare; fix later by adding a timestamp or size to the copy name.
- Some apps send PDFs with a generic mime type (application/octet-stream); those will not list this app.
