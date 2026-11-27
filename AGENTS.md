# Instructions for Codex (coder)

Claude is the architect. You are the coder. Build exactly what a task file says.

## How work is handed over
1. Tasks are in `tasks/NNN-name.md`. Do one task at a time, lowest number not yet done.
2. Read `docs/plan.md` (product plan) and `DECISIONS.md` (architecture decisions) first.
3. When done, write `results/NNN-result.md` using the format in `tasks/TEMPLATE.md`.
4. Do not make design decisions. If a task is unclear, conflicts with `DECISIONS.md`, or needs a new dependency not listed in the task, stop, write the question in the result file with status `BLOCKED`, and make no further changes.
5. Do not add features, screens or libraries beyond the task.

## Code rules
- Kotlin, Jetpack Compose, Material 3. Package root: see `DECISIONS.md`.
- Code comments are one line only. No multi-line comment blocks.
- Keep code simple and small. Prefer clear names over comments.
- Add unit tests for pure logic (text cleaning, chunking, position handling).

## Git rules
- Commit messages are a subject line only: no body, no explanation.
- Never put personal names in commit messages.

## Result honesty
- Report the exact commands you ran and the tail of their output.
- If a build or test fails, say so with the error. Never mark `DONE` unless the acceptance checks pass.
- If your environment cannot complete a Gradle build or test run, do not retry it more than once. Finish the code, mark the status `DONE_UNVERIFIED`, and list the exact commands the owner must run in Android Studio. The architect and owner verify builds.

## iOS tasks (tasks numbered 100 and above)
- iOS code lives only in `ios/`. Swift and SwiftUI, one statement per line, one-line comments only.
- Read the "iOS version" section of `DECISIONS.md` first. Do not create an `.xcodeproj`; edit `ios/project.yml` instead.
- You cannot compile Swift on this machine. Be careful with API names and types, prefer simple APIs you are sure exist in iOS 16, and avoid anything newer.
- Always mark iOS tasks `DONE_UNVERIFIED`. In the result file list the new or changed files so the owner can push them and run the cloud build.
- Do not change Android code (`app/`) in an iOS task.
