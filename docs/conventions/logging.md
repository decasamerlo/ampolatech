# Logging

What a log line the backend writes may hold, and which lines it writes for a request. [ADR 0015](../adr/0015-request-id-in-problems-and-logs.md) records the decisions and the options turned down. Review enforces these rules: no check reads a line's content.

## What a line holds

- **A line the app words carries ids and codes, never a value a client sent**: a user's, a pharmacy's or a request's id, a problem's `type`, a code, a field's name, a permission. Never a name, a file's name, an id the client typed, or an exception's message, which can quote any of them.
- **A line the framework or a library words can still quote such a value**, and the app doesn't reword it: the framework's WARN for a 405 quotes the request's method, and a 500's stack trace quotes its exception's message. PostgreSQL's driver runs with `logServerErrorDetail: false` (`spring.datasource.hikari.data-source-properties` in `application.yml`), so a row the database refuses leaves its values out of the stack trace, and keeps the constraint's name.

## Which lines a request leaves

- **Every line written while the web adapter serves a request names it**: `RequestCorrelationFilter` puts the request's id and the signed-in actor's user and pharmacy ids in SLF4J's MDC, and `logging.pattern.correlation` prints them, as `[requestId=… userId=… pharmacyId=…]`, on an event's first line. With nobody signed in, the two actor ids print empty. A stack trace's lines carry none.
- **The advice logs one line for each problem body it writes.** A 4xx's is a WARN, `Problem answered: status=… type=…`, followed by the codes and fields, or the permission a 403 refused. A 5xx's is an ERROR with its stack trace, and no second line. Code that answers a problem goes through `ProblemDetailsAdvice`, so it gets its line there.
- **A request that succeeds leaves no line of its own.**
- **Lines outside a request print the three ids empty**, as `[requestId= userId= pharmacyId=]`: the app's start, and the lines Tomcat and `DispatcherServlet` write before the filter runs.
