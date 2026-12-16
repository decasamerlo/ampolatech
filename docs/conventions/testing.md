# Testing

Which seam a test goes through, and what a test at each seam may use. No checker enforces it: review does.

## Seams

A seam is where a test meets the code: what it calls, and what it treats as the outside world. Each behaviour is tested at one seam.

- **The domain types**, for a rule a domain type enforces: a value it refuses, a value it derives, a change it allows. The test calls the type's constructors and methods in the `core` module, with JUnit and AssertJ alone. `core` depends on nothing but Lombok, which works at compile time only ([ADR 0007](../adr/0007-backend-modules.md), [ADR 0011](../adr/0011-lombok-in-both-backend-modules.md)), so a test that needs anything more is testing something other than the domain. `core` also holds the application services, and its tests are still the domain types' alone: a service is tested at the HTTP API.
- **The HTTP API**, for behaviour that crosses layers: what a client sees, what is stored, who is signed in, and the pharmacy filter of [ADR 0003](../adr/0003-one-instance-for-all-pharmacies.md). Application services and driving adapters are tested here too (below). The test starts the app against PostgreSQL in Testcontainers, with every module real, and calls it only over HTTP. Where no endpoint shows what a request stored, the test reads the rows as the database's owner, through `TestDatabase.owner()`, as `RegisterPrescriptionTest` does. Where what a request leaves in the logs is the behaviour, the test reads the app's output through Spring Boot's `OutputCaptureExtension`, as `ProblemLogTest` does ([logging.md](logging.md)). Every response is checked against the API's spec, `api/openapi.yaml` ([ADR 0006](../adr/0006-openapi-contract-first.md)): a status, content type or body the spec doesn't allow fails the test that made the request, a JSON success whose content type is left to negotiation included (*The generated code* in [api.md](api.md)). The request a test sends past that check, and the answer a test checks itself, are in *Errors* in [api.md](api.md). #2's *Testing Decisions* list what it covers in the first slice.
- **The app's start**, for a check that refuses to start the app, which no HTTP call can reach. The test calls `SpringApplication.run` with the profiles and properties under test and checks that the start fails, as `DemoSignInGuardTest` does.
- **The web app end to end**, for the journeys that need the real backend, nginx or the sign-in. *The web app end to end* below says what a test there uses.
- **The web app against a stubbed API**, for what the web app does with an answer: each state of a page, how it words and formats what it shows, and which failures it retries. *The web app against a stubbed API* below says what a test there uses.

A page state goes to the stubbed API, except one: the state that the only end-to-end test of an endpoint checks, since that test is the only check of what the real backend answers there. So `web/e2e/orders.spec.ts`, the journey that registers an order, keeps the Orders list showing that order, the only check of `/api/orders`, while the empty list is the stubbed API's; and `web/e2e/signed-in-user.spec.ts` keeps the header's line, the only check of `/api/me`.

`ArchitectureTest`, in `app`, sits outside the five: it checks the backend's layout, where code lives and what it may use ([hexagonal.md](hexagonal.md)), not a behaviour.

## Domain unit tests

- **Every rule a domain type enforces has a test**, in the same change as the rule. A refused `null` counts: it makes a missing value fail where it comes in, not later, far from its cause.
- **A test pins the rule's boundary**: the values the rule refuses, and the closest one it accepts. `UserTest` checks that `User` refuses `""`, `"   "` and `"\t\n"` as a name and accepts `"A"`.
- **The rule's cases live here.** At the HTTP API, one case shows what a client sees when the rule refuses a request: the status, the body, and nothing stored.

## Application services and driving adapters

An application service is tested through the HTTP API, against the real adapters. It only coordinates ([hexagonal.md](hexagonal.md)), so a unit test would replace its ports with mocks and could then check only which calls the service made: it would break whenever the service changed how it calls them, with behaviour intact. How such a test fixes the time is in hexagonal.md's *Who implements a driving port*.

A driving adapter is tested there too, with the framework running: sign-in and the HTTP binding are what it adds.

## The web app end to end

A browser test, in `web/e2e/`, opens the app at nginx's port with Playwright and checks what a user sees there, through the page alone. It holds the journeys that need the real backend, nginx or the sign-in (*Seams*).

- **The whole stack, fresh.** Playwright's global setup starts `compose.yaml`'s stack on an empty database, on ports of the tests' own and under a Compose project of the checkout's own, `ampolatech-e2e-` followed by a hash of the checkout's path (`web/e2e/stack.ts`), so it runs beside the stack `docker compose up` runs and leaves another checkout's browser-test stack alone. Every checkout's run uses the same ports, so one run goes at a time on a machine: when another Compose project's containers hold the ports, the setup stops before it builds anything, with a message that names that project, its folder and the command that removes it. An agent that meets that message reports the holder and stops: a run may be under way there, and removing another checkout's stack is the author's to decide. The global teardown, which runs after a failed setup too, writes the stack's logs to `web/test-results/stack.log`, then removes the stack, its volume and built images included. Each Docker call the setup and the teardown make has a time limit, 10 minutes on `up --wait`, which builds both images and waits until the app is healthy, and 1 minute on every other: a call past its limit fails the run as any other failure does, with an error that names the call and the limit.
- **The demo sign-in.** Every test runs as the user the local profile seeds, whom the demo sign-in signs everyone in as, and expects that seed's values.
- **Two projects, both Chromium**, the engine of the Chrome and Edge [ADR 0001](../adr/0001-hosted-web-app.md) names: Desktop Chrome, and Playwright's Galaxy Tab S9, an Android tablet 640 px wide, until the first pharmacy's tablet model is known.
- **A file opened in a new tab is an image, never a PDF.** Both projects run Chromium's headless shell, which downloads a PDF served inline and shows a PNG, and the PDF viewer is Chrome's own. A test that opens a file checks the new tab's path and its `document.contentType`, and the HTTP API's tests check a PDF's `Content-Type` and its `Content-Disposition: inline`. #9 turned down moving the tests to `channel: "chromium"`, whose browser shows a PDF in the viewer.
- **Run by CI** ([git.md](git.md)), and by hand with `pnpm test:e2e` in `web/`, which needs Docker.

## The web app against a stubbed API

A test in `web/stubbed-api/` opens a route the app's own router serves, such as `/orders`, and answers the app's requests to `/api` in the browser, with Playwright's `page.route`. It checks what a user sees, through the page alone. The options weighed and what the probes found are in #118's closing comment.

- **The built app, with no backend.** `web/playwright.stubbed-api.config.ts` builds the app and serves `web/dist/` with `vite preview`. It has no global setup, so a run needs no Docker.
- **Typed stubs.** Each answer the spec declares, a problem body included, is a literal in `web/stubbed-api/stubs.ts` typed with `satisfies` against the models Orval generates, so a stub fails `pnpm typecheck` once the spec renames a property or drops a value it holds. A test gives it to the page through the helpers in `web/stubbed-api/api.ts`, which key an answer by its operation's method and path, `GET /api/orders`, and parse every success stub with the zod schema Orval generates from the spec for that answer before the page gets it: a type lets through a malformed value, such as an id that isn't a uuid or a date with no time, and the parse fails its test. An answer the spec doesn't declare, such as a proxy's 502, is the one a test writes inline.
- **A request no stub answers fails its test**, with the request's method and path. The `test` that `api.ts` exports routes every request to `/api` before the test's own stubs, and Playwright runs the most recently registered matching route first, so that route gets only what no stub took. Without it the request would leave the browser: `vite preview` sends `/api` to the port `web/vite.config.ts` names, where a backend `docker compose up` runs may be listening.
- **A link that opens a new tab is checked, never followed**: the test checks its `href` and `target`. `page.route` routes the page that opens it alone, so the new tab's request passes every stub and the route that fails an unanswered request, and `vite preview` sends it to the port `web/vite.config.ts` names, as a probe on 2026-12-08 found.
- **One helper skips the retry waits.** The app tries a read the API wasn't reached for 3 more times, about 7 seconds of waits, past the 5 seconds Playwright waits on an assertion, and shows a problem the API answered after one request ([api.md](api.md)). Only the tests of a read the API wasn't reached for open their page through `openSkippingRetryWaits` in `web/stubbed-api/retry-waits.ts`, which moves the page's clock forward with `page.clock`; a test of a problem answer opens it with `page.goto`, since it has no wait to skip. No test raises its timeout to wait them out, and none runs the app with a `QueryClient` without retries, which would test something other than the app.
- **The two projects** *The web app end to end* names, for the same reason.
- **Run by CI** ([git.md](git.md)), before the browser tests, and by hand with `pnpm test:stubbed-api` in `web/`, which needs no Docker.

A component no route shows, such as a `shared/ui` piece no page renders yet, brings in a component runner: Playwright's `mount` fixture or Vitest Browser Mode.

## Sources

- nesto's [domain-layer isolation](https://github.com/decasamerlo/nesto/blob/main/docs/conventions/domain-layer-isolation.md): "Domain logic must be unit-testable with zero Spring context and zero DB."
- Vladimir Khorikov, [How to do painless TDD](https://enterprisecraftsmanship.com/posts/painless-tdd/): "you need to unit test only the domain-related code", since a domain model "is self-contained, it doesn't depend on the external world. It means that you don't need to use any mocks to test it, nor should you." Code that only coordinates "doesn't contain any essential logic itself", and unit-testing it "brings more costs than profits".
