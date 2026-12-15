# A problem tells a client what went wrong by its type and codes

The API answers an error with RFC 9457 problem details ([ADR 0006](0006-openapi-contract-first.md)). #109 brings the first refusal a client acts on, a request with no file, and the operations after it refuse inputs and answer a not-found. So what a problem carries, which status it answers and what its body tells a person are decided once, for them all. [api.md](../conventions/api.md) says how the spec declares each problem and how the web adapter writes it, and [hexagonal.md](../conventions/hexagonal.md) how `core` signals one.

- **A client acts on a problem's `type`, and on the codes its type defines.** Each problem the application raises carries its category's `type`, named by what happened: `/problems/invalid-input` for a refused input, `/problems/not-found` for something a request named that isn't there. A problem Spring raises carries no `type`, which RFC 9457 reads as `about:blank`, a problem with "no additional semantics beyond that of the HTTP status code" (§4.2.1), so it carries no code either.
- **A refused input carries one entry per field it refused**, in `errors`: `{"field":"file","code":"REQUIRED"}`. `field` names the request's property or multipart part, and `code` the rule the field broke. A field that breaks two rules gets one entry, its code chosen in a fixed order: missing, then blank or length, then format. `core` reports its first refusal only.
- **A not-found carries a `code`** that names what is missing, such as `ORDER_NOT_FOUND`: an extension member its type defines (RFC 9457 §3.2).
- **A code is upper snake case**, as the spec's `Role` values are. A field entry's code names the rule broken, such as `REQUIRED`, `BLANK` or `TOO_LONG`, with no prefix, since its field sits beside it.
- **An input refused for its content answers 400**, whichever place refuses it: the spec's schema, a `Command`, a domain type or a service. A blank name that `Order` refuses answers 400, not 422. An id an input refers to that isn't there, such as the prescription an order is registered from, is a refused input of that field.
- **A not-found answers 404**, and an order of another pharmacy answers it as an order that doesn't exist does.
- **Spring's refusals of a request's form keep Spring's status and problem**: 413 for an upload over the container's limit, 415 for a body whose media type the operation doesn't take, and 400, with no entry, for an unreadable body, a JSON type Jackson can't read or a value outside an enum.
- **A missing required part or parameter answers an entry**, `REQUIRED` for its field, as a missing JSON property does. This departs from Spring's default, Spring's own 400 with no entry, whose English `detail` names the part. The spec states a part's or a parameter's presence as it states a property's, so a client gets one refusal for one rule however the request carries the field, and a form shows its message beside the field the entry names.
- **The web app builds what a person reads, in Portuguese, from the `type` and the codes**, never from a body's `title` or `detail`. It knows the codes through the TypeScript types Orval writes from the spec's `enum`s. Spring's problems keep Spring's `title` and `detail`, a problem the application raises carries no `detail`, and no body carries an exception's message, which can name a stored record's id.
- **No body sets `instance`** until #43 decides which member carries a request's id.
- **`core` raises three categories**, a refused input, a not-found and a refused permission, which [ADR 0014](0014-roles-grant-permissions-in-code.md) adds. A conflict and a refusal by a rule each wait for their first case.

## Considered options

- **A `type` per code.** The web app would need a type guard, a check that tells TypeScript which problem a body is, for each code, and the backend would turn each code into a URI.
- **A `code` member with no `type`.** The problem would be `about:blank`, whose semantics RFC 9457 limits to the status, and a code would contradict them.
- **422 for the domain's refusals and 400 for the schema's**, or **422 for every refused input**. Where an input is refused is the backend's layout, and a client acts on the problem alike wherever it comes from.
- **An English `detail` per code, or per field entry.** The web app shows none of them, and each is a second wording of its code to keep.
- **The advice turning each of Spring's refusals into an entry**, beyond a missing part or parameter. An unreadable body, a JSON type Jackson can't read and a value outside an enum come from a request the spec's types rule out, which a form built on the generated client doesn't send. A 415 refuses the request before Spring reads it, and a 413 can't promise an entry: over the request's limit it names no part, and far over it the container may not answer at all. Each would also be one more departure from Spring's defaults.
- **Orval's zod schemas for the codes**, as ADR 0006 had them. At Orval 8.45.0, its zod output leaves the error responses out unless `override.zod.generateReusableSchemas` is set.

Every option weighed, and what the probes found, are in #85's closing comment.
