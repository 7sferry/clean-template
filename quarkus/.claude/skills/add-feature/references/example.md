# Example: user detail, end to end

The request was "let clients look up a user by username". The service already had user registration, so the domain types, `UserJpa` and `UserPanacheRepository` existed (see the examples in `add-use-case` and `add-persistence`). Banners are left out of the listings; real files have one.

## Contract

- **Name**: `user/detail`
- **Endpoint**: `GET /public/user/detail?username=`, no token
- **Input**: `username`, required, 5 to 50 characters
- **Result**: 200 with `id`, `username`, `status`, `birthDate`, `joinedAt`

| Failure | Exception | Status |
|---|---|---|
| blank or missing username | `ConstraintViolationException` | 400 |
| username too short or too long | `InvalidUsernameException` | 400 |
| no active user with that name | `NotFoundException` | 404 |

All three exceptions were already mapped, so `UserWebExceptionHandler` didn't change.

## Core

`user-service/user-core/src/main/java/com/ferry/user/core/user/detail/UserDetailRequest.java`

```java
package com.ferry.user.core.user.detail;

import com.ferry.user.core.tools.UserValidation;
import jakarta.validation.constraints.NotBlank;

public record UserDetailRequest(@NotBlank String username) implements UserValidation{
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/detail/UserDetailResponse.java`

```java
package com.ferry.user.core.user.detail;

import com.ferry.user.domain.user.User;

public record UserDetailResponse(User user){
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/detail/UserDetailGateway.java`

```java
package com.ferry.user.core.user.detail;

import com.ferry.user.domain.user.User;
import com.ferry.user.domain.user.Username;

import java.util.Optional;

public interface UserDetailGateway{
	Optional<User> findByUsername(Username username);
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/detail/UserDetailPresenter.java`

```java
package com.ferry.user.core.user.detail;

public interface UserDetailPresenter{
	void present(UserDetailResponse response);
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/detail/UserDetailUseCase.java`

```java
package com.ferry.user.core.user.detail;

public interface UserDetailUseCase{
	void execute(UserDetailRequest request, UserDetailPresenter presenter);
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/detail/DefaultUserDetailUseCase.java`

```java
package com.ferry.user.core.user.detail;

import com.ferry.user.domain.common.exception.NotFoundException;
import com.ferry.user.domain.user.User;
import com.ferry.user.domain.user.Username;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DefaultUserDetailUseCase implements UserDetailUseCase{
	private final UserDetailGateway gateway;

	@Override
	public void execute(UserDetailRequest request, UserDetailPresenter presenter){
		request.validate();
		Username username = new Username(request.username());
		User user = gateway.findByUsername(username)
				.orElseThrow(() -> new NotFoundException("User Not Found"));
		presenter.present(new UserDetailResponse(user));
	}

}
```

## Test

`user-service/user-core/src/test/java/com/ferry/user/core/user/detail/DefaultUserDetailUseCaseTest.java`

```java
package com.ferry.user.core.user.detail;

import com.ferry.user.domain.common.exception.InvalidUsernameException;
import com.ferry.user.domain.common.exception.NotFoundException;
import com.ferry.user.domain.user.BirthDate;
import com.ferry.user.domain.user.User;
import com.ferry.user.domain.user.Username;
import jakarta.validation.ConstraintViolationException;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;

@ExtendWith(MockitoExtension.class)
class DefaultUserDetailUseCaseTest{

	private static final String USER_ID = "01USERROBERTWIJAYA000000";
	private static final String USERNAME = "robert_wijaya";

	@Mock
	UserDetailGateway gateway;
	@InjectMocks
	DefaultUserDetailUseCase useCase;
	@Mock
	UserDetailPresenter presenter;
	@Captor
	ArgumentCaptor<UserDetailResponse> responseCaptor;

	@Test
	void givenBlankUsername_thenThrowsConstraintViolationException(){
		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(new UserDetailRequest(" "), presenter))
				.isInstanceOf(ConstraintViolationException.class));

		then(gateway).shouldHaveNoInteractions();
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenTooShortUsername_thenThrowsInvalidUsernameException(){
		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(new UserDetailRequest("ani"), presenter))
				.isInstanceOf(InvalidUsernameException.class)
				.hasMessage("Username must be at least 5 characters long"));

		then(gateway).shouldHaveNoInteractions();
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenUnknownUsername_thenThrowsNotFoundException(){
		willReturn(Optional.empty()).given(gateway).findByUsername(eq(new Username("ghost_user")));

		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(new UserDetailRequest("ghost_user"), presenter))
				.isInstanceOf(NotFoundException.class)
				.hasMessage("User Not Found"));

		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenExistingUsername_thenPresentsUser(){
		Instant createdAt = Instant.parse("2026-10-02T08:30:00Z");
		User existing = User.builder()
				.id(USER_ID)
				.username(new Username(USERNAME))
				.birthDate(new BirthDate(LocalDate.of(1985, 12, 25)))
				.active(true)
				.version(2)
				.createdAt(createdAt)
				.createdBy(USER_ID)
				.updatedAt(createdAt)
				.updatedBy(USER_ID)
				.build();
		willReturn(Optional.of(existing)).given(gateway).findByUsername(eq(new Username(USERNAME)));

		useCase.execute(new UserDetailRequest(USERNAME), presenter);

		then(presenter).should().present(responseCaptor.capture());
		UserDetailResponse response = responseCaptor.getValue();

		thenSoftly(softly -> {
			softly.then(response.user().id()).isEqualTo(USER_ID);
			softly.then(response.user().usernameValue()).isEqualTo(USERNAME);
			softly.then(response.user().birthDateValue()).isEqualTo(LocalDate.of(1985, 12, 25));
			softly.then(response.user().active()).isTrue();
		});
	}

}
```

## Gateway

`user-service/user-gateway/src/main/java/com/ferry/user/gateway/user/PanacheUserDetailGateway.java`

```java
package com.ferry.user.gateway.user;

import com.ferry.user.core.user.detail.UserDetailGateway;
import com.ferry.user.domain.user.User;
import com.ferry.user.domain.user.Username;
import com.ferry.user.gateway.user.entity.UserJpa;
import com.ferry.user.gateway.user.repository.UserPanacheRepository;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class PanacheUserDetailGateway implements UserDetailGateway{
	private final UserPanacheRepository userPanacheRepository;

	@Override
	public Optional<User> findByUsername(Username username){
		return userPanacheRepository.findByUsernameAndDeletedIsFalse(username.value())
				.map(UserJpa::construct);
	}

}
```

## Web

`user-service/user-web-service/src/main/java/com/ferry/user/webservice/user/detail/UserDetailController.java`

```java
package com.ferry.user.webservice.user.detail;

import com.ferry.user.core.user.detail.UserDetailRequest;
import com.ferry.user.core.user.detail.UserDetailUseCase;
import com.ferry.user.webservice.config.ProblemDetail;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/public/user/detail")
@Tag(name = "User")
@RequiredArgsConstructor
public class UserDetailController{
	private final UserDetailUseCase userDetailUseCase;

	@GET
	@Transactional
	@Produces(MediaType.APPLICATION_JSON)
	@Operation(summary = "Get a user by username", description = "Returns an active user.")
	@APIResponse(responseCode = "200", description = "User found",
			content = @Content(mediaType = MediaType.APPLICATION_JSON,
					schema = @Schema(implementation = UserDetailRestResponse.class)))
	@APIResponse(responseCode = "400", description = "Blank, too short or too long username",
			content = @Content(mediaType = ProblemDetail.MEDIA_TYPE,
					schema = @Schema(implementation = ProblemDetail.class)))
	@APIResponse(responseCode = "404", description = "No active user with that username",
			content = @Content(mediaType = ProblemDetail.MEDIA_TYPE,
					schema = @Schema(implementation = ProblemDetail.class)))
	@APIResponse(responseCode = "500", description = "Unexpected error",
			content = @Content(mediaType = ProblemDetail.MEDIA_TYPE,
					schema = @Schema(implementation = ProblemDetail.class)))
	public RestResponse<UserDetailRestResponse> getDetail(
			@Parameter(description = "Username, 5 to 50 characters", required = true, example = "budi_santoso")
			@QueryParam("username") String username){
		WebUserDetailPresenter presenter = new WebUserDetailPresenter();
		userDetailUseCase.execute(new UserDetailRequest(username), presenter);
		return presenter.getRestResponse();
	}

}
```

`user-service/user-web-service/src/main/java/com/ferry/user/webservice/user/detail/WebUserDetailPresenter.java`

```java
package com.ferry.user.webservice.user.detail;

import com.ferry.user.core.user.detail.UserDetailPresenter;
import com.ferry.user.core.user.detail.UserDetailResponse;
import com.ferry.user.domain.user.User;
import lombok.Getter;
import org.jboss.resteasy.reactive.RestResponse;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Getter
public class WebUserDetailPresenter implements UserDetailPresenter{
	private static final DateTimeFormatter BIRTH_DATE_FORMATTER =
			DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.ENGLISH);

	private RestResponse<UserDetailRestResponse> restResponse;

	@Override
	public void present(UserDetailResponse response){
		User user = response.user();
		String status = user.active() ? "Active" : "Inactive";
		String birthDate = BIRTH_DATE_FORMATTER.format(user.birthDateValue());
		restResponse = RestResponse.ok(new UserDetailRestResponse(user.id(), user.usernameValue(), status,
				birthDate, user.createdAt().toEpochMilli()));
	}

}
```

`user-service/user-web-service/src/main/java/com/ferry/user/webservice/user/detail/UserDetailRestResponse.java`

```java
package com.ferry.user.webservice.user.detail;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(name = "UserDetailResponse")
public record UserDetailRestResponse(
	@Schema(description = "ULID", examples = "01KA4ZQ3V7T2M9XK8D5R6B1N0C") String id,
	@Schema(examples = "budi_santoso") String username,
	@Schema(enumeration = {"Active", "Inactive"}, examples = "Active") String status,
	@Schema(description = "Birth date as EEEE, dd MMMM yyyy", examples = "Friday, 09 May 1997") String birthDate,
	@Schema(description = "Registration time, epoch milliseconds", examples = "1794715200000") long joinedAt){
}
```

## Wiring

Added to `UserWebConfig`:

```java
	@Produces
	@ApplicationScoped
	UserDetailGateway userDetailGateway(UserPanacheRepository userPanacheRepository){
		return new PanacheUserDetailGateway(userPanacheRepository);
	}

	@Produces
	@ApplicationScoped
	UserDetailUseCase userDetailUseCase(UserDetailGateway userDetailGateway){
		return new DefaultUserDetailUseCase(userDetailGateway);
	}
```

## Check

```bash
curl -i 'http://localhost:8004/public/user/detail?username=budi_santoso'   # 200
curl -i 'http://localhost:8004/public/user/detail?username='               # 400
curl -i 'http://localhost:8004/public/user/detail?username=bud'            # 400
curl -i 'http://localhost:8004/public/user/detail?username=ghost_user'     # 404
```
