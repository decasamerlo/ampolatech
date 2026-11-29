# The author's values

How an agent weighs one way of doing something against another: a layout, a tool, a library, a place for code, a fix, a domain restriction. It applies when an agent makes a choice, recommends one, or reviews a change. The author makes the decisions; this convention says which option an agent puts forward, and when it takes one without asking.

## The values

Each value is a question to ask of every option.

- **Correct over fast.** Which option is right for the pinned versions and the domain, even when another one gets there sooner?
- **Explicit over magic.** Can a reader tell from the code alone what happens, without knowing a framework default, a naming rule or reflection?
- **Principled.** Does the reason hold beyond this case? A documented practice, a published standard or a constraint the code can prove holds; "it works" and "it's quicker" don't.
- **Extra code is no cost** when it buys one of the three above.

## What right looks like

When sources disagree, the higher one wins:

1. **This repository's ADRs and conventions.** Departing from one takes a new ADR or a change to the convention.
2. **A published standard or regulation** for the subject, such as RFC 9457 or RDC 67/2007.
3. **The tool's own documentation for the version the repository pins.** It is usually where the tool writes down its own state of the art.
4. **The state of the art**: the newest approach that does better on the values than the market standard, released as stable (no preview, alpha, beta or incubating release), working with the pinned versions of the rest of the stack, and maintained. Few users is no cost here: one author, a young codebase, nothing to migrate.
5. **The market standard**: what mature projects in the ecosystem do.
6. **A scaffold, a template, a blog post or an answer.** Never a reason on its own.

When the choice is whether to change an ADR or a convention, that document is what is being decided, not a source above the options: the other ADRs and conventions, and the sources below them, weigh the options.

A departure from 2 to 5 needs a reason that is one of the values. The reason goes in the commit body, and in a comment too when the code would otherwise look wrong ([comments.md](comments.md)).

Two checks come before a reason is used:

- **Check what's current.** An agent's first answer is the market standard as its training data knew it. Before recommending a library, a tool or an approach, read the release pages, the changelogs and the tool's docs for the pinned version, and name the state-of-the-art option whenever one exists, even when recommending another.
- **Check the reason here.** A reason that decides a choice is checked in this repository at the pinned version. One that can't be is written down as its source's claim, with the source.

## What wrong looks like

These are signs, not bans: each one stays when its reason is written beside it.

- **A workaround** makes a symptom go away and leaves its cause: a swallowed exception, a retry or a sleep around a race, a skipped test, a suppressed warning, `--no-verify`, a hard-coded value where data should flow, a flag that bypasses a check.
- **Misplaced code** works, but sits where the layout says it doesn't belong: a business rule in an adapter, a framework type in the domain, build logic outside the build's documented home, a helper copied instead of shared.
- **A misleading name** works, but tells a reader something the code isn't: a package named for a direction its code doesn't take, a driven port the application never calls, a Java type carrying a prefix only its table needs. No compiler or test catches it, and every reader pays for it until it is renamed. A move or a rename leaves one behind most often: whoever moves or renames something checks the packages, names and comments that described it, including the layers above it in a stack.
- **Inherited code** is there only because a scaffold, a template or the code before it did it that way.

## Explicit over magic

- **The standard tool is used with its defaults.** "Explicit" governs this repository's code, not a framework's internals. Adopting a tool that works mainly through lookups a reader can't see takes an ADR.
- **A default the code relies on is written out**, unless it never varies: a reader predicts it every time, and writing it out would change nothing.
- **Once one member of a category needs an explicit value, the whole category is written out**, so a reader never has to tell an override from a derived value. A category is what a reader sees side by side: the fields of one entity, the tables of one schema, the beans of one module.

## When rework decides

The more correct option often costs rework: restacking layers, redoing what a lower layer added, a second PR. Take it and state the cost. Who would pay decides whether the cost counts:

- **The author's own work** never tips the choice, reviewed or not, stacked or not.
- **History on `main`** stays as merged, so there the more correct option becomes a follow-up PR with its own issue.
- **A pharmacy waiting for a fix** gets the narrow fix first, in its own PR, and the correct one follows under an issue. The cost decides the order, never where the code ends up.

Something wrong found outside the task is fixed in the layer that introduced it, when that layer is in the stack being worked on. On `main`, it gets an issue labelled `needs-triage` and a line in the agent's report, and the current PR keeps its scope.

## When a rule gets a check

A rule is held by a check, which fails the pre-push hook or CI on a breach, or by review. What a check costs separates two kinds, and bounds "Extra code is no cost" in *The values*: a rule a tool already in the build ships takes a switch in that tool's config (the second bullet), and a check the repository writes and keeps goes in only under the first.

- **A check goes in when a breach breaks something no existing check catches, and a check the repository writes and keeps goes in only then.** Such a check is a test, a script, or a rule of the repository's own in `ArchitectureTest` or `web/.dependency-cruiser.cjs`. A breach breaks one of four things:
  - behaviour;
  - the build;
  - a boundary an ADR or a convention sets that nothing else holds, as `ArchitectureTest` holds the backend's layers;
  - what can't be put right once it is on `main`, as `scripts/check-commits.sh` holds a commit message's form.

  An existing check is anything the pre-push hook or CI already fails on, such as the compiler, `ddl-auto: validate` or a test at a seam ([testing.md](testing.md)). A check a framework ships and a setting turns on, as `ddl-auto: validate` is, is weighed by this bullet like any other.
- **A rule a convention already states, which a tool already in the build ships to check the repository's code, is held by turning it on in that tool's config**, even when a breach breaks nothing. Such a rule is a lint or a format rule, and the tools are Biome, google-java-format through Spotless, markdownlint and shellcheck. The convention states the rule first, and the switch follows it. A switch has upkeep too: the first route file with a parameter, such as `orders.$orderId.tsx`, adds an exception to `web/biome.json` ([typescript.md](typescript.md)). A setting that changes what a framework does with the repository's code, rather than checking it, stays under *Explicit over magic*: the standard tool is used with its defaults.
- **A breach that costs only readability and stays fixable stays with review**, where no tool in the build ships its rule. A rule whose breach review let through to `main` is weighed again by the two bullets above, with what the slip showed. A slip that broke one of the four things moves the rule under the first bullet. A slip that cost only readability is fixed by hand and leaves the rule with review, however many such slips reach `main`.
- **That agents write the code is not, alone, a reason for a check.**

Whether other projects check a rule is weighed as *What right looks like* weighs any source: the tool's own documentation for the pinned version at rank 3, the market standard at rank 5.

The options weighed and what the probes found are in #159's closing comment.

## Choosing or asking

An agent takes the more correct option without stopping when the values settle the choice and its cost falls only on the author. It says so in its report, and the commit body names the alternative it rejected and the cost it took on, as [git.md](git.md) asks. It asks the author first when:

- the cost falls on someone else;
- the options are close on the values;
- the choice is hard to reverse, the kind an ADR records;
- the choice is a name or a shape a client sees and the issue leaves it open, such as a schema in the API's spec ([api.md](api.md)).

**A domain restriction counts as assumed** until a pharmacy or a regulation confirms it, whether a spec, the glossary or the code states it. For an assumed restriction, an agent recommends the permissive option and says what tightening it later would cost. A spec, an issue or a design an agent drafts or reviews marks each restriction it states as confirmed or assumed. The author wants the first pharmacy to see a working app before the domain model takes on a restriction no pharmacy has confirmed, and accepts dropping the database or rewriting code to add one later, while no pharmacy's data is stored.

## In review

A reviewer weighs its own suggested fixes by this convention, and a check it is about to suggest by *When a rule gets a check*. In a diff, it flags these as judgement calls:

- a commit body that gives speed or less rework as the reason for a choice;
- a departure from a tool's documented practice with no reason given;
- a claim that decides a choice and is neither checked here nor attributed to its source;
- a check the diff adds where *When a rule gets a check* leaves the rule with review.

It reports a misleading name as a defect rather than a judgement call, fixed in the layer that introduced it (*When rework decides*), and looks for one past the diff, as the sign in *What wrong looks like* describes.

## Examples

- **`build-logic` over `buildSrc`.** Gradle 9.8.2's `init` puts convention plugins in `buildSrc`; its [best-practices page](https://docs.gradle.org/9.8.2/userguide/best_practices_structuring_builds.html) prefers an included build named `build-logic`. The documentation outranks the scaffold. Moving an existing plugin means restacking unreviewed layers, a cost only to the author, so it doesn't decide.
- **Every JPA column named.** The column a naming strategy derives from a field is a default a reader can't always predict, so every column of an entity is written out ([database-naming.md](database-naming.md#every-table-and-column-is-named-explicitly)).
- **Records.** The language generates a record's accessors, `equals`, `hashCode` and `toString` the same way every time: a default that never varies.
- **TanStack Router over the more widely used React Router** ([ADR 0002](../adr/0002-stack.md)): newer, stable and maintained, with type-checked routes and search params.
- **OpenAPI 3.1, not 3.2.** 3.2 is the newest version of the specification, but the pinned openapi-generator rejects it ([API contract research](../research/api-contract.md)), so it fails the test of working with the pinned versions.
- **Entity names left to review.** #114 turned down three options for holding the names an entity writes ([database-naming.md](database-naming.md#every-table-and-column-is-named-explicitly)). A rule in `ArchitectureTest` and a naming strategy that refuses to start the app on a derived name are checks the repository would write, and a name that breaks the rule breaks nothing `ddl-auto: validate` doesn't already catch. Hibernate's identity physical naming strategy is a setting that changes what a framework does, a departure from the tool's defaults.
- **Two naming rules turned on in Biome.** [typescript.md](typescript.md) states that a file is named in kebab-case and exports by name, and Biome ships a rule for each, so #154 turned both on in `web/biome.json`. A file not named in kebab-case, and a default export imported as a default, pass the type-check, `pnpm check:imports` and the build; the breaches that change behaviour, such as a default export imported by name, fail the type-check.
- **A script refuses a nested `.gitignore`.** `scripts/check-gitignore.sh` is a check the repository writes, and its breach breaks a step of the build, `pnpm check`, where no existing check catches it: with `web/dist/` ignored by a `web/.gitignore`, the step fails in a checkout after a local build and passes in the pre-push hook and in CI. The comment that opens [the root `.gitignore`](../../.gitignore) gives the mechanism.
- **An order apart from its prescription.** No pharmacy had said whether an order needs its prescription, so #111 let the two exist apart: an order may carry the prescription it was registered from.
