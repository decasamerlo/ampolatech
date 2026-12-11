# Triage Labels

The skills speak in terms of five canonical triage roles. This file maps those roles to the actual label strings used in this repo's issue tracker.

| Label in mattpocock/skills | Label in our tracker | Meaning                                  |
| -------------------------- | -------------------- | ---------------------------------------- |
| `needs-triage`             | `needs-triage`       | Maintainer needs to evaluate this issue  |
| `needs-info`               | `needs-info`         | Waiting on reporter for more information |
| `ready-for-agent`          | `ready-for-agent`    | Fully specified, ready for an AFK agent  |
| `ready-for-human`          | `ready-for-human`    | Requires human implementation            |
| `wontfix`                  | `wontfix`            | Will not be actioned                     |
| none                       | `deferred`           | Nobody's turn until a named trigger      |

When a skill mentions a role (e.g. "apply the AFK-ready triage label"), use the corresponding label string from this table.

Edit the "Label in our tracker" column to match whatever vocabulary you actually use.

## `deferred`

`deferred` is this repo's own label, adapted from nesto's [triage-labels.md](https://github.com/decasamerlo/nesto/blob/main/docs/agents/triage-labels.md). Of the five roles, only `wontfix` says an issue is nobody's turn, and it says so for good. `deferred` marks work that is wanted and waits: **nobody's turn until a named trigger fires.**

- **An agent skips a deferred issue in every list of the open issues**: it implements, triages or relabels one only after the author says its trigger fired.
- **The issue stays open, with `deferred` as its only triage label.** A list of the open issues then still shows it when its trigger fires, which a closed issue never does.
- **Its body names the trigger in a line that starts `**Revisit:**`**, by number where an open issue stands for it: #183's reads "when #42 decides where AmpolaTech is deployed". A trigger no issue stands for is written out, as #5's is: "before a second pharmacy's data goes in".
- **It blocks no issue**: an edge it held is removed when it is deferred.
- **A `Decide …` question that waits is deferred the same way**, open and pending, as #177 and #183 are.
