---
name: add-endpoint
description: Add or change a REST endpoint in the web-service module of a Quarkus Clean Architecture service, including its controller, web presenter, JSON response, OpenAPI annotations and exception-to-status mapping. Use when exposing a use case over HTTP or changing a path, response body, status code or error.
---

# Add an endpoint

The use case must exist first; if it doesn't, start with `add-use-case`. `references/example.md` has a complete endpoint.

Files go in `webservice/<aggregate>/<feature>/`.

## Controller: `XxxController`

- One controller per feature, with a class-level `@Path`, `@Tag` and `@RequiredArgsConstructor`. It injects the `XxxUseCase` interface.
- The path is `/<aggregate>/<feature>`, prefixed with `/public` only when it needs no token.
- `@Transactional` (Jakarta) goes on the method.
- **With a body**: take the core `XxxRequest` directly. Reject a missing body before calling the use case, because Quarkus passes `null` for one.
- **With path or query parameters**: name each one (`@QueryParam("username")`) and build the `XxxRequest` in the method.
- Leave validation to the use case. Don't put `@Valid` here.

## Presenter: `WebXxxPresenter`

- `@Getter` on the class and one `restResponse` field, set in `present(...)`.
- It picks the success status and formats values for the client. A creation returns 201.
- The controller creates it with `new` for each request.

## Response body: `XxxRestResponse`

- A record annotated `@Schema(name = "XxxResponse")`, with a description or `examples` on each component. `example` is deprecated.
- Expose only what the client needs. Never return a domain object, or fields such as `version` and `deleted`.
- Send instants as epoch milliseconds.

## Errors: `<Svc>WebExceptionHandler`

| Status | When |
|---|---|
| 400 | `ConstraintViolationException`, `InvalidXxxException`, unreadable or missing body |
| 404 | `NotFoundException` |
| 409 | conflict with the current state, e.g. `UsernameAlreadyTakenException` |
| 500 | anything else; the detail is always `Internal Error` |

- Add an `InvalidXxxException` to the list on `handleBadRequest`. For another status, add a `@ServerExceptionMapper` method that logs and calls `problem(...)`.
- Don't catch exceptions in the controller.
- Keep `MismatchedInputException` listed explicitly: Quarkus has its own mapper for it, which would otherwise win over the one for its parent class.

## OpenAPI

Add `@Operation` and one `@APIResponse` per status the endpoint can really return, including 500. Error responses use `ProblemDetail` under `ProblemDetail.MEDIA_TYPE`. Request constraints are read from the core record, so `core` needs no OpenAPI annotation.

## Finish

Add the endpoint to `README.md` with its parameters, response and error statuses. Give the user a `curl` call for the success case and for one error.
