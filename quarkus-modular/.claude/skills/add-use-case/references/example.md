# Example: register a user, domain and core

A username that is unique and 5 to 50 characters long, and a birth date at least 18 years ago. The app is called `shop`. Banners are left out of the listings; real files have one.

`src/main/java/com/ferry/shop/domain/user/Username.java`

```java
package com.ferry.shop.domain.user;

import com.ferry.shop.domain.common.exception.InvalidInputException;

public record Username(String value){
	public static final int MIN_LENGTH = 5;
	public static final int MAX_LENGTH = 50;

	public Username{
		value = value == null ? "" : value.strip();
		if(value.length() < MIN_LENGTH || value.length() > MAX_LENGTH){
			throw new InvalidInputException("Username must be " + MIN_LENGTH + "-" + MAX_LENGTH + " characters");
		}
	}
}
```

`src/main/java/com/ferry/shop/domain/user/BirthDate.java`

```java
package com.ferry.shop.domain.user;

import com.ferry.shop.domain.common.exception.InvalidInputException;

import java.time.LocalDate;

public record BirthDate(LocalDate value){
	public static final int MIN_AGE = 18;

	public BirthDate{
		if(value == null){
			throw new InvalidInputException("Birth date is required");
		}
		if(value.isAfter(LocalDate.now().minusYears(MIN_AGE))){
			throw new InvalidInputException("User must be at least " + MIN_AGE + " years old");
		}
	}
}
```

`src/main/java/com/ferry/shop/domain/user/User.java`

```java
package com.ferry.shop.domain.user;

import java.time.Instant;
import java.time.LocalDate;

public record User(String id, String username, LocalDate birthDate, Instant joinedAt){

	public static User register(String id, Username username, BirthDate birthDate, Instant joinedAt){
		return new User(id, username.value(), birthDate.value(), joinedAt);
	}
}
```

`src/main/java/com/ferry/shop/core/user/UserGateway.java`

```java
package com.ferry.shop.core.user;

import com.ferry.shop.domain.user.User;

public interface UserGateway{
	boolean isUsernameTaken(String username);

	User save(User user);
}
```

`src/main/java/com/ferry/shop/core/user/UserView.java`

```java
package com.ferry.shop.core.user;

import com.ferry.shop.domain.user.User;

import java.time.Instant;
import java.time.LocalDate;

public record UserView(String id, String username, LocalDate birthDate, Instant joinedAt){

	public static UserView of(User user){
		return new UserView(user.id(), user.username(), user.birthDate(), user.joinedAt());
	}
}
```

`src/main/java/com/ferry/shop/core/user/register/RegisterUserRequest.java`

```java
package com.ferry.shop.core.user.register;

import java.time.LocalDate;

public record RegisterUserRequest(String username, LocalDate birthDate){
}
```

`src/main/java/com/ferry/shop/core/user/register/RegisterUserPresenter.java`

```java
package com.ferry.shop.core.user.register;

import com.ferry.shop.core.user.UserView;

public interface RegisterUserPresenter{
	void present(UserView response);
}
```

`src/main/java/com/ferry/shop/core/user/register/RegisterUserUseCase.java`

```java
package com.ferry.shop.core.user.register;

public interface RegisterUserUseCase{
	void execute(RegisterUserRequest request, RegisterUserPresenter presenter);
}
```

`src/main/java/com/ferry/shop/core/user/register/DefaultRegisterUserUseCase.java`

```java
package com.ferry.shop.core.user.register;

import com.ferry.shop.core.tools.IdGenerator;
import com.ferry.shop.core.user.UserGateway;
import com.ferry.shop.core.user.UserView;
import com.ferry.shop.domain.common.exception.ConflictException;
import com.ferry.shop.domain.common.exception.InvalidInputException;
import com.ferry.shop.domain.user.BirthDate;
import com.ferry.shop.domain.user.User;
import com.ferry.shop.domain.user.Username;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@RequiredArgsConstructor
public class DefaultRegisterUserUseCase implements RegisterUserUseCase{
	private final UserGateway userGateway;
	private final IdGenerator idGenerator;

	@Override
	public void execute(RegisterUserRequest request, RegisterUserPresenter presenter){
		if(request == null){
			throw new InvalidInputException("Request body is required");
		}
		Username username = new Username(request.username());
		BirthDate birthDate = new BirthDate(request.birthDate());
		if(userGateway.isUsernameTaken(username.value())){
			throw new ConflictException("Username is already taken");
		}
		Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		User user = userGateway.save(User.register(idGenerator.generateId(), username, birthDate, now));
		presenter.present(UserView.of(user));
	}
}
```
