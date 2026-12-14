# API

How `api/openapi.yaml` is written, and how the backend's web adapter meets it. The backend's build generates code from it, and [ADR 0006](../adr/0006-openapi-contract-first.md) has the web app's do the same, so a name in it reaches both sides, and renaming it later changes both. No checker enforces these rules: review does, as with [java.md](java.md).

## Who decides

**Every path, tag, schema, property and enum value in the spec is a name or a shape a client sees**, so *Choosing or asking* in [author-values.md](author-values.md) applies: when the issue leaves one open, the agent asks the author first, with a proposal. A name taken from a probe, a draft or an example is a proposal too.

## One file

**The spec is one file, `api/openapi.yaml`**: every path and every schema goes into it. Split into files, it doesn't build at the pinned versions: openapi-generator 7.27.0 gives a schema that a path's file or another schema's file refers to a name taken from its operation or its parent property, and the web adapter's code stops compiling.

**The trigger for splitting it**: the first openapi-generator release that keeps a schema's name across files on OpenAPI 3.1. [swagger-api/swagger-parser#2266](https://github.com/swagger-api/swagger-parser/issues/2266) reports the cause, and [swagger-api/swagger-parser#2272](https://github.com/swagger-api/swagger-parser/pull/2272) proposes its fix. The split also changes Orval's config: Orval 8.45.0 refuses an external `$ref` unless its config allows it.

## Names

- **A tag is the plural noun of the collection its operations serve**: `users`. A collection takes the plural, as in resource paths ([AIP-122](https://google.aip.dev/122)), and the backend's generator names the interface after the tag: `UsersApi`.
- **A schema is named after what it holds, in the glossary's terms**: `Pharmacy`, or `SignedInUser`, the glossary's user with a qualifier that says which one. A qualifier that names a shape instead, such as `Summary` or `Detail`, belongs beside a second shape of the same thing, to tell the two apart. Alone, it says another shape exists when none does: a misleading name, which [author-values.md](author-values.md) counts as a defect.
- **A request body is a named schema, named after its operation and its shape: `<OperationId>Request`**, as `registerPrescription`'s multipart body is `RegisterPrescriptionRequest`. The rule above doesn't fit it: a body holds what one operation takes, not a thing of the glossary, and `Request` names a shape with no first shape beside it. Left inline, a body takes the name each generator derives, such as Orval's `RegisterPrescriptionBody`, which no one chose.
- **A problem schema is named after its `type`**: `/problems/<category>` is `<Category>Problem`, as `/problems/invalid-input` is `InvalidInputProblem` and `/problems/not-found` is `NotFoundProblem`. One word then names a category in its `type`, its schema and `core`'s exception ([hexagonal.md](hexagonal.md)). `Problem`, which pins no `type`, keeps RFC 9457's name, and a shared response takes its status's, as `BadRequest` and `NotFound` do.

## The generated code

- **A schema takes the bare name, and its Java model adds `Dto`**: `Pharmacy` in the spec, `PharmacyDto` in the backend (`modelNameSuffix` in `backend/app/build.gradle.kts`). The suffix is the backend's: it keeps a Java model from sharing a simple name with a domain type, such as `Pharmacy`. A client sees the bare name.
- **A binary answer is declared as `type: string, format: binary`** under each media type it may take, as `getOrderPrescriptionFile`'s 200 declares `image/jpeg`, `image/png` and `application/pdf`. It is the one form the pinned openapi-generator, 7.27.0, types as a body, `ResponseEntity<Resource>`. OpenAPI 3.1's own forms generate `ResponseEntity<Void>` for an empty media type object, `ResponseEntity<String>` for `type: string` with `contentMediaType`, and `ResponseEntity<Object>` for `contentMediaType` alone, none of which carries the file. **The trigger to revisit it**: the first openapi-generator release that types OpenAPI 3.1's own form.
- **The web adapter's mapper turns a domain enum into its model with an exhaustive `switch`** ([hexagonal.md](hexagonal.md) says where the mapper sits), and the generator maps no schema to a domain type (`schemaMappings`, `importMappings`, `typeMappings`). A constant the domain adds then fails the compile until someone decides what the API says about it, and renaming a domain constant leaves the API as it was. `ProblemDetailsAdvice` holds the same `switch` for a refused input's code, since it writes every problem body and a refusal belongs to no aggregate's mapper.

## Errors

How the spec declares the problems [ADR 0013](../adr/0013-problem-type-and-codes.md) defines, how the web adapter writes them, and which failures the web app retries. An error answers `application/problem+json` with RFC 9457's problem details, each schema written flat, as ADR 0006 says.

- **Three problem schemas, each on a shared response.**

  | Schema | Holds | Shared response |
  | --- | --- | --- |
  | `Problem` | RFC 9457's five members, `type`, `title`, `status`, `detail` and `instance`, for a problem with no `type`: Spring's own, and the 500 | `InternalServerError`, and `ContentTooLarge`, for 413 |
  | `InvalidInputProblem` | the five, a required `type` pinned to `/problems/invalid-input`, and a required `errors`, each entry a `FieldError` of `field` and `code`, the codes one `enum`, `FieldErrorCode` | `BadRequest`, for 400 |
  | `NotFoundProblem` | the five, a required `type` pinned to `/problems/not-found`, and a required `code`, an `enum` | `NotFound`, for 404 |

- **A refused input's 400 is declared as `InvalidInputProblem` on `BadRequest`**, not as `Problem` with an optional `errors`, which every problem response would then allow. Spring's other 400s, below, are `Problem`s, which `BadRequest` leaves out: Spring answers one when it can't read or bind a request's body, and the tests' spec validator fails such a request whatever its answer, except an integer past Java's range where the spec gives no `format`.
- **A code a change adds goes in its schema's `enum`.** The web app knows the codes through the TypeScript types Orval writes from it, and builds what a person reads from them, in Portuguese, never from a body's `title` or `detail`.
- **The spec's schema refuses what its validation states exactly: presence and length.** Each refusal answers an entry. "Not blank" stays with the domain, since the generated Java reads a `pattern` as a full match and the tests' spec validator reads it as a search, so `pattern: '\S'` refuses "Ana Lima" in the app and passes it in the tests ([hexagonal.md](hexagonal.md) has the domain refuse an input whatever the schema checked).
- **A missing required part or parameter answers an entry**, `REQUIRED` for its field, as a missing JSON property does. A parameter is a query parameter, or a multipart text field, which the generator binds as `@RequestParam`. Spring raises its missing-part and missing-parameter exceptions before validation, and the advice handles them to write the entry, a departure from Spring's default that ADR 0013 records.
- **A refusal of one element of a list names the element by its position**, counting from 0, after the list's name: `files[1]` is the second `files` part of a request. `core` writes that name ([hexagonal.md](hexagonal.md)), so the domain's list is named as the request's is.
- **Spring's other refusals keep Spring's problem**, a `Problem` with Spring's `title` and `detail` and no entry: 400 for an unreadable body, a JSON type Jackson can't read, a value outside an enum, or a path parameter that isn't of its type or breaks its `minimum`, such as an order id that isn't a uuid or a negative position, 413 for an upload over the container's limit, 415 for a media type the operation doesn't take. A malformed multipart body, cut short or with no boundary, is an unreadable body that Spring's own handlers leave out, so the advice answers its 400, a `Problem` with no `detail`.
- **The container's upload limit sits above the domain's size rule**, so a file over the domain's limit reaches the domain and answers an entry. `spring.servlet.multipart.max-file-size` and `max-request-size` go in `backend/app/src/main/resources/application.yml`: under Spring Boot's defaults, 1 MB a file and 10 MB a request, a larger file never reaches the controller.
- **`ProblemDetailsAdvice`, in `adapter.in.web.rest`, writes every problem body**: a refused input as `InvalidInputProblem`, whether the spec's schema, Spring's missing-part or missing-parameter exception or `core` refused it; `core`'s not-found as `NotFoundProblem`; and every other exception as `Problem`. Each of `core`'s categories has a handler of its own ([hexagonal.md](hexagonal.md)). A problem the application raises carries no `detail`, no body carries an exception's message, and none sets `instance` until #43 decides which member carries a request's id.
- **An HTTP-seam test that gets a problem back holds its body to the spec**, since the generated interfaces type only the success response. A 400 that `BadRequest` leaves out is the exception: the tests' spec validator fails its answer, so its test sends the request with a plain HTTP client and checks the whole body itself, as `RegisterPrescriptionTest` does for a malformed multipart body. A request the tests' spec validator refuses, whose answer the spec declares, such as a JSON body that lacks a required property, is sent without that check and its answer alone held to the spec, through `HttpSeamTest`'s `postPastTheRequestCheck`, as `RegisterOrderTest` sends a missing name.
- **The web app retries a read only when the API wasn't reached.** A read that failed with `ApiUnreachableError`, in `web/src/shared/api/call-api.ts`, is tried up to 3 more times before its alert shows; a read the API answered with a problem, `ApiResponseError`, shows its alert after one request. The rule reads the error's class alone, never its status or its headers, so a 503 problem or one with a `Retry-After` is requested once, as a 500 is: the web app can't tell a 500 a retry clears, such as a stopped database's, from a defect's 500, which a retry gets again with the same body. `web/src/app/main.tsx` holds the rule.
  - **A write is never retried**, even when the API wasn't reached, since a write that got no response may have landed. `main.tsx` writes out `mutations: { retry: 0 }`, TanStack Query's default.
  - **An offline browser pauses a read**, under the network mode `main.tsx` writes out, TanStack Query's default `"online"`: the page shows "Carregando…" and no alert until the browser is back online, and the read then runs its remaining tries.
  - **The trigger that reopens the rule** is the first problem the API answers that says it is temporary: a 503, a 429, a `Retry-After` or a problem `type`. #180's closing comment records the options weighed and what the probes found.

## Sources

- [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457), Problem Details for HTTP APIs.
- Google's [AIP-122](https://google.aip.dev/122), Resource names: "Collection identifiers must be plural."
- openapi-generator's [`spring` generator options at 7.27.0](https://github.com/OpenAPITools/openapi-generator/blob/v7.27.0/docs/generators/spring.md): `useTags` names each interface after its tag.
