## Commit patterns

Format: `type: message`

The subject is one line, lowercase message, no period at the end. Under it every commit has a description, see
rules 32, 41 and 43.

Short names used below: `ui/`, `ring/`, `logic/` and `data/` are the folders in
`clock/src/main/java/com/nicitaacom/alarm/`.

### Types (from most to least used)

| type    | when                                                                       |
| ------- | -------------------------------------------------------------------------- |
| `fix`   | bug fix                                                                    |
| `upd`   | update existing behavior/code (not a new feature, not a fix)               |
| `style` | look only: colors, sizes, shapes, icons, layout of a screen, same behavior |
| `docs`  | changes to `dev_readme-alarm.md` or `commit-patterns.md`                   |
| `feat`  | new feature                                                                |
| `chore` | renames, cleanup, Gradle files, imports, lint, non-behavior changes        |

### Type self-check (before you write the type)

**Step 0, before the 3 below: does every changed line only change the look?** Yes -> `style:` /
`style(fix):`, stop here - the 3 questions never run.

What counts as look only in this repo:

- a `Modifier` chain: `padding`, `height`, `width`, `weight`, `background`, `clip`
- a color in `ui/Theme.kt`
- a shape or a color in `ui/Buttons.kt`
- `fontSize`, `fontWeight`, `style = MaterialTheme.typography...`
- a drawing in `clock/src/main/res/drawable/`
- one composable swapped for another one that does the same thing (`TextButton` -> `SecondaryButton`)

A row laid out again for a narrow phone is still only `Modifier`, so it is `style`, never `upd:` / `fix:`.
Step 2's "was it broken before" splits `fix:` from `upd:` for a logic change - it never turns a `Modifier`
diff into `upd:`.

Bad: `upd: DayPicker responsive pass` (diff: `padding(horizontal = 10.dp)` -> `weight(1f)`, nothing else)<br/>
Good: `style(fix): day btns differ in width`

Ask these 3, in this order, before picking `feat`/`upd`/`fix` - and ask the same 3 again on the subject line
right before `git commit`, not only when the message was first drafted (a message drafted early sometimes
stops matching the final diff):

1. **Does the FLOW being touched already exist?** No -> `feat:`. Yes -> keep going.
   The flow, not the function: a brand-new function inside a flow that already works is `upd:`. Name the flow
   out loud ("an alarm rings again after Snooze") and ask when THAT first worked - never whether the function
   in the diff is new (rule 20's own example).
2. **Was it broken before this commit** (wrong output, a crash, a stuck state)? Yes -> `fix:`.
   No -> keep going.
   Text on the screen is not this step. A label, a toast, a notification line: changing it, including taking
   one sentence out, is `upd:` (`upd: toast text "Rings in"`). `-fix:` means removing a fix (rule 4).
3. Neither above fired -> `upd:` - it already existed, it wasn't broken, this commit only changes how it
   behaves (rule 20 below has the full version of this test).

### Reason-tags (optional, `(fix)`/`(perf)` only)

`chore` and `style` are both catch-alls that can mean either "a deliberate choice" or "a bug got corrected" -
when that distinction matters for review, tag it in parens right after the type. Only these two words exist
as tags, on `chore`, `style` and `fix`:

**`(perf)` splits by who waits** - `chore(perf):` is a speed win only a Gradle build sees. `fix(perf):` is a
speed win felt on the phone - a tap, a list that scrolls, a screen that opens.

| tag                        | when                                                                                         |
| -------------------------- | -------------------------------------------------------------------------------------------- |
| `chore(fix):`              | a bug corrected, but only in Gradle/build/lint setup - nothing seen on the phone (else `fix:`) |
| `chore(perf):`             | a build or a test task made faster - nobody waits on it on the phone                         |
| `fix(perf):`               | a screen got faster - same behavior, shorter wait (`fix(perf): alarm list image 300ms`)      |
| `style(fix):`              | a visual bug corrected (an element jumping/misaligned) - vs. bare `style:` for a new design  |
| `chore:`/`style:` (no tag) | everything else for that type                                                                |

`fix(fix):` does not exist - `fix:` already covers it.

**`style(fix):` vs `style:` - what the screen showed, not when it broke.** Content spilling past its box, a
label on a 2nd line, text cut off, an element jumping -> `style(fix):`, even when it looked like that since
the file was written (`style(fix): alarm name cut off`). Nothing looked broken, the design changes on
purpose -> `style:` (`style: text btns -> filled btns`).

### Feature-scopes (optional, `feat:` only, whitelist only)

`feat:` MAY hold a feature-scope in parens - but only one of these 4:

| scope       | what it covers                                                          |
| ----------- | ----------------------------------------------------------------------- |
| `alarm`     | `TAB_ALARM` in `ui/MainActivity.kt`: the alarm list and the editor      |
| `timer`     | `TAB_TIMER` in `ui/MainActivity.kt`: running timers and saved timers    |
| `stopwatch` | `TAB_STOPWATCH` in `ui/MainActivity.kt`: laps and saved times           |
| `ring`      | the folder `ring/`: scheduling, sound, vibration, notifications         |

Never invent a scope that isn't in this table. A 4th tab in `ui/MainActivity.kt` adds its row here in the same
commit.

### Examples

- `fix: 9% volume rings too loud` (names the real number that was set and what was heard)
- `fix: no vibration in preview` (quotes the button's own word, "Preview")
- `fix: alarm silent after reboot` (what happened on the phone, not which class was wrong)
- `fix: snooze lost on time zone change`
- `fix(perf): alarm list image 300ms -> 40ms`
- `upd: snooze 5 -> 10 min`
- `upd: max 3 lines in alarm name`
- `upd: missed ring after 10 -> 15 min` (upd of an existing flow - it's not a new feat)
- `style: text btns -> filled btns`
- `style: Accent color in Theme.kt` (subject first, then the source - the way it is named in code)
- `style(fix): RunningCard jumping`
- `style(fix): song name overflow` (not "overlap" - overflow = content spills past its container; overlap =
  two separate elements sit on top of each other - pick whichever one names the mechanism)
- `docs: commit-patterns`
- `feat: secundomer laps`
- `feat(alarm): own image while it rings`
- `feat(timer): saved timers`
- `-chore: ic_timer.xml` (shorthand for `chore: removed ic_timer.xml`)
- `upd: toast text "Rings in"` (text on the screen changed - `-fix:` would mean removing a fix)
- `chore: secondsText -> durationText`
- `chore: lint UnusedResources`
- `chore: kotlin 2.0.21 -> 2.1.0`
- `chore(fix): build w JDK 17 only`
- `chore(perf): gradle config cache`
- `chore: mv DAY_NAMES to Times.kt`

### Rules

1.  **Length limit**: 12-45 chars HARD LIMIT.
2.  **Simple words, no jargon**: keep the message short - one line, simple words. Write what is seen or heard on
    the phone, not the Android term behind it.

    Bad: `fix: PendingIntent mutability on S+`<br/>
    Good: `fix: alarm never rings on android 12`

    The Android term goes into the description, where a search finds it.
3.  **Renames**: go `old -> new` (e.g. `chore: secondsText -> durationText`).
4.  **Removal shorthand**: a leading `-` before the type is shorthand for "removed" (e.g.
    `-chore: ic_timer.xml` = `chore: removed ic_timer.xml`). Use it only when the whole commit deletes a whole
    thing - a file, a screen, a dependency.

    One sentence taken out of text on the screen is not that shorthand. It is `upd:`.

    `-fix:` means removing a fix. It does not mean a bugfix, and it does not mean a label was taken out.

    Bad: `-fix: "shown while it rings" in name label`<br/>
    Good: `upd: name label text`

    The label in `ui/AlarmEditor.kt` already existed. A part of it changed. Text on the screen, so `upd:`.
5.  **No new types**: don't invent new types - if none of the 6 fit, ask before adding one. Same for
    reason-tags (`(fix)`/`(perf)` only) and feature-scopes (the 4 in the table above only).
6.  **No made-up scopes**: the only parens allowed are the reason-tags on `chore`/`style`/`fix` and `feat`'s 4
    feature-scopes. `fix(RingService):` is not a thing - the class name goes into the description.
7.  **Manual-step TODO**: if a commit leaves a step the AI has NO way to do itself (allow a permission on the
    phone, listen to a volume, the Play Console, a keystore password), then the description opens with a
    "🚨 TODO" numbered list - full shape and what never belongs there in the section at the end.
    `git push` is not a TODO. Installing the APK with adb is not a TODO.
8.  **feat: bar**: `feat:` ONLY if it can be shown to a person holding the phone as something new they can do.
9.  **Tag chore/style correctly**: `chore`/`style` alone don't distinguish whether something was actually
    broken - the `(fix)`/`(perf)` tag does.

    **Bad:** `clock/build.gradle.kts` picked the wrong JVM target (a real bug) -> `chore: jvm target 17`<br/>
    **Good:** same fix -> `chore(fix): wrong jvm target`

    Why: `(fix)` = "this was broken before." `(perf)` = "this only got faster, nothing else changed." Leave it
    untagged when neither is true - a bare rename (`chore: err -> error`) isn't a bug fix or a speed win, just
    a deliberate choice.

10. **Lint naming**: a commit made because of Android Lint puts "lint" as the first word of the message, right
    after the type, then the rule id the report prints (e.g. `chore: lint UnusedResources`). The report comes
    from `./gradlew :clock:lintDebug`.
11. **Build fix/perf needs both states**: a `chore(fix):` / `chore(perf):` commit on `clock/build.gradle.kts`,
    `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties` or `gradle/libs.versions.toml` describes the
    state before and the state after. The one-line subject alone doesn't hold enough for later review.

12. **Codebase verbs**: reuse this codebase's own words in the message and the description (`ring`, `snooze`,
    `schedule`, `preview`, `lap`) instead of a generic English verb, and quote exact labels and names
    (`"Own song"`, `snoozeAt`) rather than paraphrasing them.

    | say        | not                    | where the word comes from           |
    | ---------- | ---------------------- | ----------------------------------- |
    | ring       | fire, trigger, go off  | `RingService`, `RingItem`           |
    | snooze     | delay, postpone        | `ACTION_SNOOZE`, `snoozeAt`         |
    | missed     | expired, timed out     | `Notifications.showMissed`          |
    | preset     | template, saved config | `TimerPreset`                       |
    | secundomer | stopwatch (on screen)  | the tab label in `ui/MainActivity.kt` |
    | lap        | split, round           | `Stopwatch.laps`                    |

13. **Name the real layout bug**: for a visual-bug word, name the actual mechanism, not a similar-sounding
    word. Pick whichever one actually happened:

    | word       | what the phone shows                                      | usual cause in Compose                 |
    | ---------- | --------------------------------------------------------- | -------------------------------------- |
    | overflow   | content spills past its own container                     | a fixed `width` / `height`             |
    | overlap    | 2 separate elements sit on top of each other              | a `Box` with no padding for the 2nd one |
    | cut off    | text ends in "…" or in the middle of a word               | `maxLines` with `TextOverflow`         |
    | jumping    | an element moves when a value changes                     | a width that follows its text          |
    | under bar  | content sits below the status bar or the footer           | a missing `safeDrawingPadding`         |
    | behind kbd | the keyboard covers a field                               | a missing `imePadding`                 |

14. **Commit size by change type**: the amount of files in 1 commit depends on its purpose.
    A lint fix goes into 1 commit per 1 lint rule.<br/>
    Something that touches several files, e.g. 1 new composable used on every screen, goes in 1 commit of ~20
    files.<br/>
    But _usually_ (almost always) it's 1 commit per task.
    Just don't create commit spam where 1 commit holds 1 changed file and there are 3+ such commits.<br/>
    ❌️ wrong: 3 commits, each clears `UnusedResources` in 1 file<br/>
    ✅️ correct: 1 commit clears `UnusedResources` everywhere

15. **No commas**: no commas in a commit name. Listing 2+ things with commas or with the word "and"
    (`upd: alarm volume in db and new buttons`) means the commit does 2+ unrelated things - split it.

    Good, the same work as 3 commits:

    ```
    fix: 9% volume rings too loud
    style: text btns -> filled btns
    fix: no vibration in preview
    ```

16. **One commit, one area**: 1 commit message names 1 area (`volume`, `snooze`, `laps`, ...) - every file added
    to the commit must belong to that area.

    Bad: `git add clock/src` -> `fix: no vibration in preview` (the new buttons rode along too)<br/>
    Good: `git add` with `ring/RingOutput.kt` + `ui/RingSettingsSection.kt` -> `fix: no vibration in preview`

    Why: a file added earlier rides along silently. `git diff --cached --stat` right before `git commit` is the
    check that catches this.

    One file can hold 2 areas - `ui/RingSettingsSection.kt` holds the volume, the buttons and the preview. Then
    the file goes into several commits, each time with only that commit's lines.

17. **Credit the check that forced the change**: a lint rule or a compiler warning made you rename/move/suppress
    something -> name which one, so future-you knows WHY.

    Bad: `chore: drop Vibrator call` (description: empty, or missing)

    Good: `chore: lint Deprecation in vibrate` (description: `Deprecation: vibrate(effect, AudioAttributes) is
    replaced from Android 13 on`)

    Why: without the rule name, a future rename looks like a random preference. Put the rule id in the subject
    if it fits 12-45 chars, else in the description. A new `@Suppress(...)` always names its reason there.

18. **Re-check the files added right before committing, not just once**.

    Bad: check `git diff --cached --stat` once, early -> `git commit` -> never look again

    Good: check `git diff --cached --stat` again right before `git commit`, then `git show --stat HEAD` right after

    Why: Android Studio adds new files to git by itself when that setting is on, and GitHub Desktop ticks every
    changed file. The list that was right 10 minutes ago can hold 3 more files now.

19. **Commit only the current task's files**: other files sitting modified in `git status` are someone else's
    unfinished work, not yours to touch.

    Bad: `git add -A` / `git add .`

    Good: `git add clock/src/main/java/com/nicitaacom/alarm/ring/Scheduler.kt` (the exact path this task touched)

    Why: `-A`/`.` pulls in every other modified file in the tree, even from earlier, unrelated work.

    Never commit what `.gitignore` lists: `local.properties`, `build/`, `.gradle/`, `.kotlin/`, any `*.apk`.
    Never add one of them with `git add -f`.

20. **`feat:` is for the moment a capability is born, not every commit that touches it after**: once a screen or a
    flow exists and does the thing, every later commit that changes HOW it does that thing is `upd:`, even when
    the change is nice to look at.

    Bad: the timer already has saved timers -> the next commit lets a tap on one fill the fields above ->
    `feat: tap a saved timer to edit it`

    Good: same change -> `upd: tap fills timer fields` (saved timers were the `feat:`; what a tap on one does is
    a change to how it works, not a new capability)

    **A NEW FUNCTION IS NOT A NEW CAPABILITY.** The trap: the diff adds a function that never existed, so the
    commit reads as `feat:` - while the FLOW that function serves already works.

    Bad: an alarm already rings at a chosen volume. A commit makes that volume exact through the brand-new
    `playerGain` -> `feat: volume in db`

    Good: same diff -> `fix: 9% volume rings too loud` (the flow existed and was wrong, so step 2 answers it)

    **The test is the FLOW, never the function.** A new `.kt` file, a new `@Composable`, a new `object`, a new
    `const val` - none of them answer the question this rule asks.

21. **"lose"/"lost" explains nothing - name what the code did**: a commit name has exactly two ways to talk about
    something no longer being there, and they mean opposite things.

    - `-type:` (rule 4) = **THIS COMMIT** takes it out on purpose. `-chore: ic_timer.xml` = the drawing is
      gone because this commit deleted it. `-fix:` means removing a fix.
    - a `fix:` = **THE CODE** was taking it out by itself, and this commit stops that. Nothing is deleted here;
      something starts staying.

    `lose`/`lost` picks neither, so it reads as both at once.

    Bad: `fix: reboot loses snooze` (lost by whom - did the commit remove it?)

    Good: `fix: snooze gone after reboot` (states what was on the phone, and `fix:` already shows it is a bug
    being stopped)

22. **Every commit builds on its own**<br/>
    Commit files in a way that this is always green:

    ```
    ./gradlew :clock:assembleDebug :clock:testDebugUnitTest
    ```

    **Bad 1:** moved a function to another file - committed deleting it there - but not the file that has it now<br/>
    **Bad 2:** renamed a field in `data/Models.kt` and committed, but not the screens that read it<br/>
    **Bad 3:** committed `ui/Buttons.kt` with `R.drawable.ic_plus` but not
    `clock/src/main/res/drawable/ic_plus.xml`<br/>
    **Bad 4:** added a library in `clock/build.gradle.kts` but not its line in `gradle/libs.versions.toml`<br/>
    **Good:** the rename AND every place that uses the name are in the same commit

    One task split into several commits: build each step before its commit, not only the last one. A commit in
    the middle that does not build makes `git bisect` stop there for no reason.

23. **Never a follow-up commit that fixes the commit before it — while it is still UNPUSHED**: a wrong label, a
    stale comment, a missed rename, a typo in a message - all of these get folded into the commit that
    introduced them, never stacked on top as a second commit. Two commits where one belongs makes the history
    read as two decisions when only one was made.

    **Check `git log --oneline origin/production..HEAD` first.** Rewriting a commit that is already on GitHub
    breaks it for anyone who pulled it - a pushed mistake gets a revert or a follow-up, never an amend.

    | ❌ what got committed                                    | ✅ what to do instead                         |
    | -------------------------------------------------------- | --------------------------------------------- |
    | `feat: X` then `fix: X had the wrong label`              | `git commit --amend` before it is pushed      |
    | `upd: snooze 10 min` then `-upd: snooze 10 min`          | undo the working tree, commit once, correctly |
    | `chore: rename` then `chore: rename the one I missed`    | finish the rename, then one commit            |
    | `docs: X` then `docs: X but written properly`            | write it properly the first time              |

    **The three tools, in order of how much they disturb:**

    - **not pushed yet, last commit** → `git commit --amend` (re-check the message too - amend keeps the old one
      unless `-m` is given)
    - **not pushed yet, further back** → `git rebase -i` is unavailable for the AI, so undo with
      `git reset --soft` and commit the sequence again
    - **already pushed** → a revert is honest history and belongs there; a `-fix:` on top does not

    **The one exception:** a change asked for AFTER seeing the first commit is a new decision, not a fix to the
    old one - that is a normal second commit.

24. **AI memory and hooks are never in this repo**: they live in `~/.claude/`, outside of it. A commit here holds
    the alarm clock and its 2 docs, `dev_readme-alarm.md` and `commit-patterns.md`.

25. **No AI co-author byline**: Nikita is the sole author of every commit here, whatever tool produced the diff.
    Never add `Co-Authored-By: <any AI model name>` or any other contributor line to a commit message.

    His words (28.12.2026):

    > "don't add contributors"

26. **`moved from:` holds exactly one before path + one after path**: the pair is read top-to-bottom; 3 paths
    under one header reads as a cross-mapping to untangle. Two files moved -> repeat the whole `moved from:`
    block, each with its own pair:

    ```
    moved from:
    clock/src/main/java/com/nicitaacom/alarm/ui/<File>.kt
    clock/src/main/java/com/nicitaacom/alarm/logic/<File>.kt
    ```

    A moved Kotlin file also changes its `package` line and every `import` of it - all of them go into the same
    commit (rule 22).

27. **No run-on reasoning line**: one text line over 120 chars with 15+ words reads as lorem ipsum in GitHub
    Desktop - split it into short `- ` lines, one idea per line. Path lines and the `⛔ Error:` line are the
    exception.

28. **No narrator voice**: a commit body describes the CHANGE, not who asked for it or who committed it. Never
    third person about the author (`Nikita's build found X`) and never first person as the AI (`I fixed X`,
    `blocked in my environment`) - state the fact (`X is fixed`, `blocked by Y`). The only place a person may be
    addressed is the 🚨 TODO block. A quote from chat is fine: it stands alone as `- "..."`, with no "he asked".

29. **A commit and its revert cancel out - undo the 1st commit, never add a 2nd one that takes it out**: an
    UNPUSHED commit that turned out to be the wrong idea does not get a `git revert` on top. Two commits that
    together change nothing are two commits that should not be in `git log` at all.

    **A revert is any commit that takes an unpushed commit back** - `git revert`, `-feat: X`, `chore: remove X`,
    `upd: X back to old` alike. A `Log.d` line or a test toast that an unpushed commit added has to go -> undo
    that commit, never write a new one.

    His words:

    > "you have undo you have ammend you have rebase"

    > "so you don't need 2 commits for change and revert because it not commited"

    Bad: `feat: ring 10 s after save` (for a test) -> it has to go -> `chore: remove test ring`<br/>
    Good: `git log --oneline origin/production..HEAD` -> unpushed -> `git reset --soft` to the commit before it ->
    the pair's net diff is 0 -> commit again only what sat between them

    **🍃 Nature analogy - mathematics.** In maths you simplify before you write the answer down. The same factor
    top and bottom cancels; you do not hand someone the long form and a note saying "ignore this part":

    ```
    x² − 5x + 6     (x − 3)(x − 2)     (x − 3)
    ───────────  =  ──────────────  =  ───────
      2(x − 2)          2(x − 2)          2
                            ↑
                     (x − 2) cancels - it never reaches the answer
    ```

    A commit and its revert are that `(x − 2)`. Cancel them before the history is read.

    | ❌ what lands                                                     | ✅ what to do instead                             |
    | ----------------------------------------------------------------- | ------------------------------------------------- |
    | `fix: X` then `Revert "fix: X"`                                   | `git reset --soft HEAD~2`, undo the tree, move on |
    | `feat: Y` then `-feat: Y` an hour later                           | reset it away - it was never a decision           |
    | `feat: Y` then `chore: remove Y` after "remove it"                | reset both, commit again what sat between them    |

    **How this differs from rule 23.** Rule 23 is about a commit that DESERVED to exist and landed with something
    wrong inside it. There the work was right and the packaging was not, so ONE commit remains.

    Rule 29 is about a commit that deserved to exist at NO point. Both commits come out and ZERO remain.

    **The exception is the same as rule 23's: has it been pushed?** A revert on a PUSHED commit is honest history
    and belongs in the log. Only an unpushed pair gets cancelled.

30. **A `fix:` in `logic/` brings its unit test in the same commit**: `logic/` holds only Kotlin with no Android
    classes, so every bug there can be shown by a test in `clock/src/test/java/com/nicitaacom/alarm/logic/`.

    | the fix is in                       | the test goes to |
    | ----------------------------------- | ---------------- |
    | `logic/Times.kt`, `logic/Digits.kt` | `TimesTest.kt`   |
    | `logic/Volume.kt`                   | `VolumeTest.kt`  |

    The test name says what the phone does, not which function is called:

    Bad: `fun testNextTrigger2()`<br/>
    Good: `fun weekdayAlarmSetOnSundayRingsOnMonday()`

    Check that the test is real: it is red without the fix and green with it. A bug in `ring/` or `ui/` needs the
    phone - move the part that counts or decides into `logic/` when it can live there, then test it.

31. **A version bump names the version in the subject, as `v.N.N`**: any commit that changes `versionName` in
    `clock/build.gradle.kts` IS a version bump. The subject holds the literal `v.` plus the numbers, anywhere in
    the message.

    Bad: `upd: new version` (which one? the log answers nothing)<br/>
    Good: `upd: v.1.1 volume in db`

    `versionCode` goes up by 1 in the same commit, always: Android refuses to install a lower one over a higher
    one. Why the `v.`: searching `v.` in GitHub Desktop History returns every bump.

32. **Per-type description opening**:

    | type                                | opens with                                     |
    | ----------------------------------- | ---------------------------------------------- |
    | `fix:`                              | `📍 Current flow:` / `🎯 Expected flow:`       |
    | `style:`                            | `👈 BEFORE:` / `👌 AFTER:`                     |
    | `upd:`, a `chore:` that changes code | `👈 prev:` / `👌 current:`                     |
    | `feat:`                             | a verbatim quote of what was asked for         |

    The order in the description: 🚨 TODO when there is one (rule 7) -> what changed + the quotes (rule 43) ->
    this opening -> short `- ` lines -> `🔎 ctrl+f:` (rule 41).

33. **A library change names the library and its version**: `chore: <library> <old> -> <new>` for an update,
    `chore: add <library> <version>` for a new one. The version sits in `gradle/libs.versions.toml` only, never
    as a number inside `clock/build.gradle.kts`.

    Bad: `chore: upd deps`<br/>
    Good: `chore: activity 1.9.3 -> 1.10.0`

    1 library = 1 commit, so a phone that starts crashing leads to 1 library. The exception is a pair that only
    works together, such as `kotlin` and its Compose plugin - they already share 1 version line.

    A new library's description says why the Android SDK or Compose does not already do it.

34. **Clearing every hit of one lint rule gets its own exact subject that skips the length rule**:
    `chore: FIX lint <RuleId>` - nothing else in the subject, the id spelled the way the report prints it
    (e.g. `chore: FIX lint UnusedMaterial3ScaffoldPaddingParameter`). Such an id alone can be longer than rule 1's
    45 chars - this exact shape is the one exception. A commit that touches 1 or 2 files for another reason and
    also clears a warning stays a normal `fix:`/`upd:`/`chore:` inside the limit.

35. **An obvious next step is not a new decision (rule 23's exception has a limit)**: rule 23 lets a change asked
    for AFTER a commit land as a normal second commit - that exception is for a genuinely NEW decision, not for a
    step the first commit already made obvious. Before committing a change to a screen, ask: does this leave some
    OTHER element visibly redundant, contradictory or incomplete?

    - a new setting in the editor that the alarm list still shows the old way
    - a control changed for alarms while the Timer tab has the same one
    - a new `Snooze` text on the ringing screen while the notification still has the old one

    If yes, that is the TAIL of the same decision - finish both before the first commit.

    Bad: `upd: volume in db` (the editor) then `upd: db in alarm list` - two commits, one obvious change<br/>
    Good: one commit holding both - "9%" in the list was already wrong the moment the editor showed dB

36. **A chat edit request is not a commit request, and a green build is not "verified" for anything judged by
    looking or listening**. His words:

    > "not commit / I not told you that it works / why would you commit something that it's not done"

    > "every my edit 'tweak' is not a commit"

    > "if I aske you here in chat to edit something it doesn't mean to create a commit spam."

    Two separate asks:

    - "edit X" = edit X. Write the code, put it on the phone, describe what changed, STOP.
    - "commit it" = the separate, later instruction that actually triggers `git commit`.

    A green build proves the code compiles. It shows nothing about how loud −42 dB is, whether a color is right,
    or whether a slider feels smooth. Those are judged on the phone.

37. **The subject names what changed - a composable's name alone is not a commit name**: a name + a word for the
    activity (`responsive pass`, `polish`, `tweaks`) shows nothing about what looks different now. The subject
    holds the change itself: the bug word (rule 13: overflow, cut off, jumping) + the element.

    Bad: `upd: AlarmEditor polish`<br/>
    Good: `style(fix): "Save" under status bar`

    Test: read ONLY the subject - does it show what is different on the phone? No -> rewrite it.

38. **A change to saved data says what happens to the alarms already on the phone**: `data/Store.kt` keeps
    everything as 1 JSON string, written by `toJson` and read by `fromJson` in `data/Models.kt`. A new, renamed or
    removed key meets alarms that were saved by the version before.

    | change to a key | what `fromJson` has to do                                             |
    | --------------- | --------------------------------------------------------------------- |
    | new key         | read it with a default, `json.has("...")` first                       |
    | renamed key     | read the new one, else the old one                                    |
    | new unit        | read the new key, else turn the old value into it (`percentToDb`)     |
    | removed key     | stop reading it, the old value is dropped at the next save            |

    A bare `json.getInt("newKey")` throws `JSONException` on old data, and `Store.init` is called at every start -
    so 1 missed key means the alarm clock does not open and no alarm rings.

    The description holds 1 line about it:

    ```
    - an alarm saved with "volume" in percent is read as dB, nothing to set again
    ```

    Check it on a phone that has alarms saved by the older version: install over it with `adb install -r`, never
    uninstall first - that deletes the saved alarms, songs and images.

39. **A short cut of an obvious word is allowed in the subject - and 2-3 verbatim lines go in the description**:
    the words around a cut already name what it stands for, so the subject stays inside rule 1's 45 chars. The full
    words then live in the description, so a search for them still finds the commit.

    His words (06.10.2026):

    > "I just save chars in this way / make sure that you alow commit like this"

    > "but also add 2-3 verbatims into commit description so in this way commit description is searchable"

    Cuts in use: `btn` button, `msg` message, `ntfcn` notification, `upd` update, `mv` move, `w` with, `th` than,
    `vol` volume. A cut he wrote himself is never expanded back into the full word.

40. **A `fix:` holds the whole error line - or the 📍/🎯 pair when no error message was shown**: a search for any
    part of the error has to find the commit that fixed it.

    His words (24.10.2026):

    > "so if fix: then error should be / or if no error message then should be current and expected flow"

    ```
    ❌ fix: crash when volume is set
       🎯 Expected flow: ... -> no more SecurityException

    ✅ fix: crash when volume is set
       ⛔ Error: java.lang.SecurityException: Not allowed to change Do Not Disturb state
    ```

    The line comes from `adb logcat -d`, the first line under `FATAL EXCEPTION`. It is copied whole, never
    reworded and never cut - it skips the 120-char line limit, a reworded error is the exact miss this rule exists
    for. A compiler error is copied the same way, from its `e:` line. `⛔ Error: none` is rejected - no error
    message means the 📍 Current flow + 🎯 Expected flow pair instead. `fix(perf):` and `-fix:` are skipped.

41. **`🔎 ctrl+f:` closes every description - the names a GitHub Desktop search types in**: the composable or class
    name, `type: realFunctionName`, every top-level name the diff declares, spelled the way the code has it, and
    the verbatims from chat as `- "..."`. At the bottom, after everything.

    His words (03.11.2026):

    > "And that should be at bottom (after everything)"

    ```
    ❌ RingOutput                     (the name sits on top, percentToDb is nowhere)
       fix: setVolume
       📍 Current flow: ...

    ✅ 📍 Current flow: ...
       🎯 Expected flow: ...

       🔎 ctrl+f:
       RingOutput
       fix: setVolume
       fun percentToDb
       const MIN_DB
       - "still loud AF"
    ```

    Top-level names in Kotlin are every `fun`, `val`, `const val`, `class`, `data class`, `enum class` and `object`
    that starts at column 0, `private` ones too.

42. **A permission change names the permission in the subject**: a commit that adds or removes a `uses-permission`
    line in `clock/src/main/AndroidManifest.xml` holds the last part of its name (e.g. `chore: add VIBRATE`).

    The description answers 3 things:

    - which screen or class needs it
    - from which Android version on it is needed (`android:maxSdkVersion` when it stops being needed)
    - whether the phone asks for it, and what still works after "Don't allow"

    A permission the phone asks for also needs its check, like `AskForNotifications` in `ui/MainActivity.kt` - the
    manifest line alone gives nothing.

43. **The description opens with what was asked for - verbatims, never a label of my own**: line 1 is what changed,
    in 1 line. Right under it, every ask from the prompt as its own `- "..."` line, word for word, typos kept. Only
    after that: the type's own opening (rule 32) and anything else.

    His words (03.11.2026):

    > "after that I'd write what I asked (and in general at a top firstly write what I asked for)"

    > "I mean it's better to use my verbatims there and not invent own terminology"

    ```
    ❌ - improves the preview UX and aligns haptic feedback
    ✅ - "preview not plays vibration"
       - "but it should"
    ```

<br/>

<hr/>

## A whole commit, start to end

```
fix: no vibration in preview

"Preview" vibrates the same way as the real alarm
- "preview not plays vibration"
- "but it should"

📍 Current flow: tap "Preview" -> output.start with vibrate = false -> only the song plays
🎯 Expected flow: tap "Preview" -> output.start with the alarm's own settings -> song + vibration

- "Preview" also shows when "Sound" is off and "Vibration" is on
- the "Vibration" switch starts or stops the vibration while the preview plays

🔎 ctrl+f:
RingSettingsSection
RingOutput
fix: setVibration
- "preview not plays vibration"
```

The steps that lead to it:

1. `git status --short` - which files belong to this task (rule 19)
2. `./gradlew :clock:assembleDebug :clock:testDebugUnitTest` - green (rule 22)
3. on the phone: the thing that was asked for works (rule 36)
4. "commit it" was written in chat (rule 36)
5. `git add` with each path by name (rule 19)
6. `git diff --cached --stat` - 1 area only (rules 16 and 18)
7. the subject: 12-45 chars, no comma, no "and" (rules 1 and 15)
8. `git commit -F <file>` with the description, no co-author line (rule 25)
9. `git show --stat HEAD` - the same files as in step 6 (rule 18)

<br/>

<hr/>

## 🚨 TODO — only what the AI has no way to do

**The test for an item: could the AI have done it itself? Then it is not a TODO.**

| Belongs in the block                                         | Never in the block                             |
| ------------------------------------------------------------ | ---------------------------------------------- |
| tap "Allow" on your phone for a new permission               | `./gradlew` with any task                      |
| allow full screen alarms in your phone's settings            | `adb install`, `adb logcat`, a screenshot      |
| listen on your phone whether a volume or a song is right     | a unit test, Android Lint                      |
| allow USB debugging on your phone                            | editing a file, reading a diff                 |
| the Play Console: upload, store text, review answers         | `git add` / `git commit` / `git checkout`      |
| a keystore password for a signed release                     | `git push`, including "push this commit"       |
| check on a 2nd phone that is not connected                   | an old saved alarm that `fromJson` reads itself |

`git push` is not a TODO. It gets pushed anyway, a push line is not a step.
A changed key in the saved JSON is not a TODO either, `fromJson` has to read the old one by itself (rule 38).

```
upd: ring over the lock screen

🚨 TODO

1. on your phone: open Alarm -> tap "Allow" on the card "Full screen alarms are off" -> switch it on ->
   go back -> the card is gone
```

**Each item is a chain, never a bare command.** `1. allow notifications` is rejected: it explains nothing about
where to tap, what it changes, or how to confirm it worked. An item names WHERE to go, WHAT to do there, and HOW
you know it worked.

**A make-work item is rejected:**

```
❌ 🚨 TODO

1. open a terminal in alarm -> run ./gradlew :clock:testDebugUnitTest -> expect 0 failures
```

A perfect chain, and still wrong: the AI has that terminal. It does the tests itself and the result becomes a fact
in the commit description — `- the unit tests pass, 0 failures`.

**Nothing out of its reach? Then there is NO block.** Write the why on its own:

```
chore: lint UnusedResources

- 2 drawings that no screen uses are deleted
- the build is green, the APK is 4 KB smaller
```

A filler `1. nothing - applied and verified here` is **rejected** for the same reason. Both shapes — filler and
make-work — train the reader to skip the block, and then the one that matters gets skipped too.

**The block is needed whenever the commit adds** a `uses-permission` that the phone asks for, or a feature that only
works after a switch in the phone's settings.

### What is checked, and what has to be remembered

This repo has no git hook. One check exists, and it sits outside the repo:
`~/.claude/hooks/commit-rule-emoji-guard.py`. It stops an AI commit before git starts. A commit made in GitHub
Desktop or Android Studio is never checked.

| checked by that hook                                         | rule        |
| ------------------------------------------------------------ | ----------- |
| the description is missing                                   | 32, 43      |
| a `fix:` has no `⛔ Error:` line and no 📍/🎯 pair           | 40          |
| `moved from:` does not hold exactly 2 paths                  | 26          |
| a text line over 120 chars with 15+ words                    | 27          |
| narrator voice                                               | 28          |
| a 🚨 TODO item is filler, a terminal command or no chain     | 7           |

Every other rule is only remembered: read this file again before each commit.

### 🚨 After a fresh clone or an OS reinstall

A clone brings back the code, this file and `dev_readme-alarm.md`. 3 things are missing after it:

1. `local.properties` with the line `sdk.dir=/usr/lib/android-sdk` - git ignores that file
2. a JDK 17 in `JAVA_HOME` - the exact line is in `dev_readme-alarm.md` under "Build and install"
3. `~/.claude/` with the hook above - without it nothing checks an AI commit

Check that it builds before the first commit (rule 22).
