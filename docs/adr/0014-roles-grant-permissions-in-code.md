# Roles grant permissions in code, and the application service checks them

A user holds roles, any number of them, none included, and nothing they could do depended on which: every operation answered every signed-in user. So what a permission is, where a role's grants live, where the check runs and what a refusal answers are decided once, before the first operation one role lacks, such as adding a master formula.

- **A permission is one thing a user may do in their pharmacy**, each covering one operation, named after it, verb first, in upper snake case, the same in Java and in the spec: `LIST_ORDERS`, `OPEN_PRESCRIPTION_FILE`, `REGISTER_ORDER` and `REGISTER_PRESCRIPTION`. A user holds a permission only through a role that grants it.
- **Roles and their grants are fixed in code.** `Permission` is an enum in `core`'s `domain`, each `Role` lists the permissions it grants, and a grant changes by pull request.
- **Deny by default.** Every operation but `getSignedInUser` names a permission. `PHARMACIST` and `SALES_AGENT` each grant all four, and a user with no role is refused everything but `GET /api/me`. Trimming what each role grants waits on what a pharmacy tells #212.
- **The check reads the roles the actor carries**, `Actor.roles()`, and looks no user up: the sign-in answers for the actor's roles matching the stored user's.
- **The application service runs the check, as its first statement**: it asks the actor for the operation's permission, `actor.requirePermission(…)`, before it reads or writes anything. One test at the HTTP API holds each gated operation. `ArchitectureTest` has no rule for it.
- **The request's own checks come first.** The spec and Spring check a request in the web adapter, and only then does the service check the permission, so a request the spec refuses, from a user without the permission, answers 400, not 403. That answer tells such a user nothing they couldn't read elsewhere: the repository and `api/openapi.yaml` are public, and the web bundle carries the request schemas. A refusal `core` makes, such as a blank name, comes after the check, and that user gets 403.
- **A refused permission answers 403**, as a third problem category beside a refused input and a not-found ([ADR 0013](0013-problem-type-and-codes.md)): the `type` `/problems/permission-denied`, the schema `PermissionDeniedProblem` on the shared response `Forbidden`, and the exception `PermissionDeniedException` in `domain`, which a handler of its own in `ProblemDetailsAdvice` answers. The problem carries no code until a client must tell one permission from another.
- **A client sees the permissions, never the roles, to decide.** `SignedInUser` carries the permissions the actor's roles grant, and the web app hides each action by them, never by a role. A refused permission shows a Portuguese text of its own, worded from the problem's `type`.

**The trigger to revisit where roles are defined**: the first time a pharmacy needs to change a role, its grants or who holds it without a release. Roles then become rows each pharmacy edits, together with the screens to edit roles and to assign them.

**The triggers to revisit who may hold the pharmacist role**: the first operation that assigns a role, or the first label that names the pharmacy's responsible pharmacist. AmpolaTech gives the role to whoever the pharmacy names and checks no licence, an assumed restriction ([author-values.md](../conventions/author-values.md)). RDC 67/2007 has each preparation's label name the _farmacêutico responsável técnico_ with their number at the Conselho Regional de Farmácia (Annex I 12.1 (m), 12.2 (j)), so tightening it costs a CRF number on the user and a check where a role is assigned. #212 holds the question for the pharmacy.

## Considered options

- **Roles and grants as global rows AmpolaTech administers.** Each change would still take a release, through a changeset, and no operator user exists to make it: every user works for exactly one pharmacy.
- **Roles each pharmacy edits now.** No pharmacy has asked for it.
- **Permissions named as lower-case `verb:area` strings.** The enum's constants, and the spec's `Role` values, are upper snake case.
- **No client seeing a permission**, or **the web app gating on roles.** A role's grants change by pull request, and a web app that gated on roles would change with them.
- **Each controller checking by hand**, or **Spring Security's method security.** The check belongs with the operation, in `core`, which depends on no framework ([ADR 0007](0007-backend-modules.md)).
- **A `HandlerInterceptor` with a permission table**, or **Spring Security's URL rules**, either checking the permission before the request's own checks. A table of paths beside the spec is a second place to keep each operation, and the request shapes they would hide are public.
- **403 with no `type`**, or **404.** A client then can't tell a refused permission from any other 403, or from something that isn't there.
- **Open unless restricted**, or **deny by default plus a set every signed-in user holds.** An operation added without a permission would answer everyone.
- **The docs alone, with the code at the first restricted operation**, or **a mechanism that refuses nobody.** Nothing would refuse a request, so no test would show the check working until an operation one role lacks arrives with it.

The options weighed, what the probes found and each trigger are in #116's closing comment.
