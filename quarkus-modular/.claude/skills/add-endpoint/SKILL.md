---
name: add-endpoint
description: Add or change a REST endpoint in the web package of a single-module Quarkus Clean Architecture project, including its controller method, request body, presenter, OpenAPI annotations and exception-to-status mapping. Use when exposing a use case over HTTP or changing a path, response body, status code or error.
---

# Add an endpoint

The use case must exist first; if it doesn't, start with `add-use-case`. `references/example.md` has a complete endpoint.

## Controller: `web/<aggregate>/<Aggregate>Controller`

- One controller per aggregate, with a class-level `@Path`, `@Produces(MediaType.APPLICATION_JSON)`, `@Tag` and `@RequiredArgsConstructor`. It injects use case interfaces.
- `/api` comes from `quarkus.rest.path`, so leave it out of `@Path`.
- Split a controller when it covers a second concern, e.g. `UserAdminController`.
- `@Transactional` (Jakarta) goes on every method that writes.
- Leave validation to the use case. Don't put `@Valid` here.

## Input

- **Body only**: take the core `XxxRequest` directly. Quarkus passes `null` for a missing body, and the use case rejects it.
- **Body plus path, query or caller**: take an `XxxBody` record from `web/<aggregate>` and build the `XxxRequest` from it. Check the body for null first and throw `InvalidInputException("Request body is required")`, otherwise it becomes a 500.
- Name every parameter: `@PathParam("username")`.

## Output

- Capture the result with `ResponseHolder` and return it with its status: 201 for a creation, 200 otherwise, `RestResponse.noContent()` when there is nothing to return.
- Write a `WebXxxPresenter` when presenting takes more than that, such as a cookie, a header or a status that depends on the result. It holds one request's state, so create it in the method and never make it a CDI bean.

## Errors: `WebExceptionHandler`

- The five shared exceptions, unreadable bodies and framework errors are mapped already. Anything else is a 500 with the detail `Internal Error`.
- For a new domain exception, add a `@ServerExceptionMapper` method that logs and calls `problem(...)`, in the same change.
- Don't catch exceptions in the controller.
- Keep `MismatchedInputException` listed explicitly: Quarkus has its own mapper for it, which would otherwise win over the one for its parent class.

## OpenAPI

Add `@Operation(summary = ...)`, one `@APIResponseSchema` for success, and one `@APIResponse` with a description for each error the endpoint can return. These annotations stay in `web`; schemas of core records are generated without any.

## Finish

Add the endpoint to `README.md` with its input, response and error statuses. Give the user a `curl` call for the success case and for one error.
