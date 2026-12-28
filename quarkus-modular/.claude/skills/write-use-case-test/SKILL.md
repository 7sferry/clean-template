---
name: write-use-case-test
description: Write or change a unit test for a use case or core collaborator, in BDD style with JUnit 5, Mockito annotations, BDDMockito and AssertJ soft assertions. Use whenever a test of a class in the core package is added, fixed or reviewed.
---

# Write a use case test

The test sits in the same package as the class, under `src/test/java`, as `Default<Xxx>UseCaseTest`. `references/example.md` has a complete one.

## Setup

- `@ExtendWith(MockitoExtension.class)`, with `@Mock` for every dependency and the presenter, `@InjectMocks` for the class under test, and `@Captor` for captors.
- No `mock(...)`, `ArgumentCaptor.forClass(...)` or `SoftAssertionsExtension`.
- Build the object by hand in a `@BeforeEach` named `given<Context>` only when `@InjectMocks` can't, e.g. for a primitive constructor argument.
- The class under test is the only real object. Mock a collaborator and test it in its own class. Domain records are values, so use real ones.

## Each test

- One scenario per test. Two different givens make two tests.
- Name it `given<Context>_when<Action>_then<Outcome>`, or `given<Context>_then<Outcome>` when there is no separate action.
- Write stubs and data inline. No stub or fixture helpers, and no stubbing in `@BeforeEach`.
- Use varied, realistic sample data.

| Purpose | Write | Not |
|---|---|---|
| Stub | `willReturn(x).given(gateway).findById(id)` | `given(gateway.findById(id)).willReturn(x)`, `when(...)` |
| Stub a failure | `willThrow(e).given(gateway).save(any(User.class))` | `doThrow(...)` |
| Verify | `then(gateway).should().save(captor.capture())` | `verify(...)` |
| Assert | `thenSoftly(softly -> softly.then(actual).isEqualTo(expected))` | `assertThat(...)` |
| Assert a throw | `thenSoftly(softly -> softly.thenThrownBy(() -> ...).isInstanceOf(...))` | `assertThatThrownBy(...)`, `assertThrows(...)` |
| Match any | `any(User.class)`, `anyString()` | `any()` |

`then` is always BDDMockito's. Import `thenSoftly` statically from `BDDSoftAssertions`.

## What to cover

1. **Each invalid input**, one test per rule: the exception type and its message. The shared exceptions cover many rules, so the message is what tells them apart. Neither the gateway nor the presenter is touched.
2. **Each rule that depends on a gateway**: the exception, no write, nothing presented.
3. **Success**: capture what was sent to the gateway and what was presented, and check the fields the use case is responsible for.

Test limits at the edge: with a maximum of 50, use 51. Compute dates that depend on today (`LocalDate.now().minusYears(17)`) so the test doesn't expire.
