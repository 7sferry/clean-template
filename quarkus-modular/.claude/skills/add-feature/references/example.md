# Example: user detail, end to end

The request was "let clients look up a user by username". The app could already register users, so the domain types, `UserView`, `UserGateway` and its Panache classes existed (see the examples in `add-use-case`, `add-persistence` and `add-endpoint`). Banners are left out of the listings; real files have one.

## Contract

- **Name**: `user/detail`
- **Endpoint**: `GET /api/users/{username}`, no token
- **Input**: `username`, 5 to 50 characters
- **Result**: 200 with `id`, `username`, `birthDate`, `joinedAt`

| Failure | Exception | Status |
|---|---|---|
| username too short or too long | `InvalidInputException` | 400 |
| no user with that name | `NotFoundException` | 404 |

## Core

Added to `UserGateway`:

```java
	Optional<User> findByUsername(String username);
```

`src/main/java/com/ferry/shop/core/user/detail/UserDetailRequest.java`

```java
package com.ferry.shop.core.user.detail;

public record UserDetailRequest(String username){
}
```

`src/main/java/com/ferry/shop/core/user/detail/UserDetailPresenter.java`

```java
package com.ferry.shop.core.user.detail;

import com.ferry.shop.core.user.UserView;

public interface UserDetailPresenter{
	void present(UserView response);
}
```

`src/main/java/com/ferry/shop/core/user/detail/UserDetailUseCase.java`

```java
package com.ferry.shop.core.user.detail;

public interface UserDetailUseCase{
	void execute(UserDetailRequest request, UserDetailPresenter presenter);
}
```

`src/main/java/com/ferry/shop/core/user/detail/DefaultUserDetailUseCase.java`

```java
package com.ferry.shop.core.user.detail;

import com.ferry.shop.core.user.UserGateway;
import com.ferry.shop.core.user.UserView;
import com.ferry.shop.domain.common.exception.InvalidInputException;
import com.ferry.shop.domain.common.exception.NotFoundException;
import com.ferry.shop.domain.user.User;
import com.ferry.shop.domain.user.Username;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DefaultUserDetailUseCase implements UserDetailUseCase{
	private final UserGateway userGateway;

	@Override
	public void execute(UserDetailRequest request, UserDetailPresenter presenter){
		if(request == null){
			throw new InvalidInputException("Username is required");
		}
		Username username = new Username(request.username());
		User user = userGateway.findByUsername(username.value())
				.orElseThrow(() -> new NotFoundException("User not found"));
		presenter.present(UserView.of(user));
	}
}
```

## Test

`src/test/java/com/ferry/shop/core/user/detail/DefaultUserDetailUseCaseTest.java`

```java
package com.ferry.shop.core.user.detail;

import com.ferry.shop.core.user.UserGateway;
import com.ferry.shop.core.user.UserView;
import com.ferry.shop.domain.common.exception.InvalidInputException;
import com.ferry.shop.domain.common.exception.NotFoundException;
import com.ferry.shop.domain.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;

@ExtendWith(MockitoExtension.class)
class DefaultUserDetailUseCaseTest{
	@Mock
	private UserGateway userGateway;
	@Mock
	private UserDetailPresenter presenter;
	@InjectMocks
	private DefaultUserDetailUseCase useCase;
	@Captor
	private ArgumentCaptor<UserView> viewCaptor;

	@Test
	void givenNoRequest_whenLookingUpAUser_thenRejects(){
		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(null, presenter))
				.isInstanceOf(InvalidInputException.class)
				.hasMessage("Username is required"));

		then(userGateway).shouldHaveNoInteractions();
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenATooShortUsername_whenLookingUpAUser_thenRejects(){
		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(new UserDetailRequest("ani"), presenter))
				.isInstanceOf(InvalidInputException.class)
				.hasMessage("Username must be 5-50 characters"));

		then(userGateway).shouldHaveNoInteractions();
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenAnUnknownUsername_whenLookingUpAUser_thenRejects(){
		willReturn(Optional.empty()).given(userGateway).findByUsername("ghost_user");

		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(new UserDetailRequest("ghost_user"), presenter))
				.isInstanceOf(NotFoundException.class)
				.hasMessage("User not found"));

		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenAKnownUsername_whenLookingUpAUser_thenPresentsTheUser(){
		Instant joinedAt = Instant.parse("2026-10-02T08:30:00Z");
		User user = new User("01JROBERT", "robert_wijaya", LocalDate.of(1985, 12, 25), joinedAt);
		willReturn(Optional.of(user)).given(userGateway).findByUsername("robert_wijaya");

		useCase.execute(new UserDetailRequest("robert_wijaya"), presenter);

		then(presenter).should().present(viewCaptor.capture());
		thenSoftly(softly -> softly.then(viewCaptor.getValue())
				.isEqualTo(new UserView("01JROBERT", "robert_wijaya", LocalDate.of(1985, 12, 25), joinedAt)));
	}
}
```

## Gateway

Added to `UserPanacheRepository`:

```java
	public Optional<UserJpa> findByUsername(String username){
		return find("username", username).firstResultOptional();
	}
```

Added to `PanacheUserGateway`:

```java
	@Override
	public Optional<User> findByUsername(String username){
		return repository.findByUsername(username).map(PanacheUserGateway::construct);
	}
```

## Web

Added to `UserController`, with `UserDetailUseCase` as a second field:

```java
	@GET
	@Path("/{username}")
	@Operation(summary = "Get a user by username")
	@APIResponseSchema(value = UserView.class, responseCode = "200", responseDescription = "User found")
	@APIResponse(responseCode = "400", description = "Username is not 5-50 characters")
	@APIResponse(responseCode = "404", description = "User not found")
	public RestResponse<UserView> detail(@PathParam("username") String username){
		ResponseHolder<UserView> holder = new ResponseHolder<>();
		userDetailUseCase.execute(new UserDetailRequest(username), holder::set);
		return RestResponse.ok(holder.get());
	}
```

Added to `UseCaseConfig`:

```java
	@Produces
	@ApplicationScoped
	UserDetailUseCase userDetailUseCase(UserGateway userGateway){
		return new DefaultUserDetailUseCase(userGateway);
	}
```

## Check

```bash
curl -i http://localhost:8104/api/users/budi_santoso   # 200
curl -i http://localhost:8104/api/users/bud            # 400
curl -i http://localhost:8104/api/users/ghost_user     # 404
```
