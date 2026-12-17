# A request's id ties its problem to its log lines, which name its actor

When a request fails, finding it in the logs takes knowing which request it was and who made it. So where a request's id comes from, which member of a problem carries it, and what a log line holds are decided once, for every request the web adapter serves. [logging.md](../conventions/logging.md) holds the rules later code follows.

- **The web adapter makes the id**: a random UUID for each request, never read from a request header, so no client sets it.
- **A servlet filter makes it, first in the chain**: `RequestCorrelationFilter`, in `adapter.in.web.rest`. It puts the id in SLF4J's MDC and in a request attribute the advice reads, and clears what it put in the MDC in a `finally`. It calls nothing that can throw: an exception in a filter answers every request with the container's own error, a 404 and a 405 included. A filter's MDC values reach every body the advice writes, the 405 and the 400 of a multipart body cut short among them, which a `HandlerInterceptor`'s miss.
- **The same filter names the actor**: it reads the actor through `CurrentActor.find()`, which answers an empty `Optional` with nobody signed in and never throws for it, and puts the user's id and the pharmacy's id in the MDC. With nobody signed in, the request's lines carry no actor, and the request answers what it would answer otherwise. A filter ahead of a Spring Security chain never sees the signed-in user, so the slice that brings the Google sign-in ([ADR 0004](0004-google-sign-in.md)) moves the actor's read behind that chain, and the id stays first.
- **Every problem body carries the id in RFC 9457's `instance`**, "a URI reference that identifies the specific occurrence of the problem", written `urn:uuid:<the UUID>` and required in all four problem schemas ([ADR 0013](0013-problem-type-and-codes.md)). RFC 9457 §3.1.5 says an `instance` that isn't dereferenceable "serves as a unique identifier for the problem occurrence", and recommends an absolute URI: a client resolves a bare UUID against the request's URL, so one answered to `GET /api/orders` would read as `/api/<the UUID>`. The log lines and the web app show the UUID alone.
- **Lines print as plain text**: `logging.pattern.correlation`, in `application.yml`, prints the three MDC keys, `requestId`, `userId` and `pharmacyId`, on an event's first line. Spring Boot's default pattern prints nothing of the MDC, and no pattern prints it on a stack trace's lines.
- **The advice logs one line for each problem body it writes.** A 4xx's line is a WARN with no stack trace, holding the status, the problem's `type`, its codes and fields, and the permission a 403 refused, which the body itself never names ([ADR 0014](0014-roles-grant-permissions-in-code.md)). A 5xx's is an ERROR with its stack trace, and no second line. A request that succeeds leaves no line of its own.
- **A line the app words carries ids and codes, never a value a client sent**, nor an exception's message. A line the framework or a library words, such as the framework's WARN for a 405 or a 500's stack trace, can still quote one. The app sets PostgreSQL's driver's `logServerErrorDetail` to `false`, so a row the database refuses leaves out the detail that quotes the row, a patient's name included, and keeps the constraint's name.
- **The web app shows the id beside its one problem text**, the text for a problem it has no words of its own for, as text the person can select, so a person can report it and a developer find the request and its actor.

**The trigger to revisit where the id comes from**: a tracing server is adopted, or a second service handles part of a request. Micrometer Tracing's trace id is then weighed again, and so is the id's form in `instance`, since `urn:uuid:` takes a UUID.

**The trigger to revisit how a line prints**: the app is deployed (#245) where a service collects its logs. JSON lines, `logging.structured.format.console=ecs`, are then weighed again.

## Considered options

- **Micrometer Tracing's trace id.** It needs no tracing server, but adds 12 or 36 jars, and a client sets it with a well-formed `traceparent` header.
- **nginx's `$request_id`.** A request that skips nginx, such as one through Vite's dev server, has none.
- **Tomcat's own request id.** A counter that starts again with the app, and repeats.
- **An extension member such as `requestId`.** A sixth member beside RFC 9457's five, on a problem with no `type` too.
- **A response header alone.** The web app's `callApi` drops the headers of a problem it answers.
- **A `HandlerInterceptor` that calls `CurrentActor.get()`.** Its values miss the 405's line and the 400 of a multipart body cut short, and with nobody signed in it turns a 404 into a 500.
- **The filter calling `get()` as it is**, which throws with nobody signed in, so every request would answer Spring Boot's own JSON 500. **Leaving the actor to the Google sign-in** leaves every line without it until then.
- **One line per request, successes included.** It gives the status, not the permission a 403 refused.
- **`spring.mvc.log-resolved-exception=true`.** Its lines repeat values the client sent.
- **Logging a 500 with no exception's message.** It makes a 500 harder to diagnose, and leaving the driver's detail in, excepting the stack trace from the rule, logs a patient's name.

The options weighed, what the probes found and each trigger are in #43's body.
