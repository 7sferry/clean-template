# Example: user registration, domain and core

A username that is unique and 5 to 50 characters long, and a birth date at least 18 years ago. Banners are left out of the listings; real files have one.

`user-service/user-domain/src/main/java/com/ferry/user/domain/common/exception/InvalidUsernameException.java`

```java
package com.ferry.user.domain.common.exception;

public class InvalidUsernameException extends RuntimeException{
	public InvalidUsernameException(String message){
		super(message);
	}
}
```

`user-service/user-domain/src/main/java/com/ferry/user/domain/user/Username.java`

```java
package com.ferry.user.domain.user;

import com.ferry.user.domain.common.exception.InvalidUsernameException;

public record Username(String value){
	public static final int MIN_LENGTH = 5;
	public static final int MAX_LENGTH = 50;

	public Username{
		if(value == null || value.isBlank()){
			throw new InvalidUsernameException("Username must not be blank");
		}
		if(value.length() < MIN_LENGTH){
			throw new InvalidUsernameException("Username must be at least " + MIN_LENGTH + " characters long");
		}
		if(value.length() > MAX_LENGTH){
			throw new InvalidUsernameException("Username must be at most " + MAX_LENGTH + " characters long");
		}
	}
}
```

`user-service/user-domain/src/main/java/com/ferry/user/domain/common/exception/InvalidBirthDateException.java`

```java
package com.ferry.user.domain.common.exception;

public class InvalidBirthDateException extends RuntimeException{
	public InvalidBirthDateException(String message){
		super(message);
	}
}
```

`user-service/user-domain/src/main/java/com/ferry/user/domain/user/BirthDate.java`

```java
package com.ferry.user.domain.user;

import com.ferry.user.domain.common.exception.InvalidBirthDateException;

import java.time.LocalDate;

public record BirthDate(LocalDate value){
	public static final int MIN_AGE = 18;

	public BirthDate{
		if(value == null){
			throw new InvalidBirthDateException("Birth date must not be blank");
		}
		if(LocalDate.now().minusYears(MIN_AGE).isBefore(value)){
			throw new InvalidBirthDateException("Birth date must be at least " + MIN_AGE + " years old");
		}
	}
}
```

`user-service/user-domain/src/main/java/com/ferry/user/domain/user/User.java`

```java
package com.ferry.user.domain.user;

import com.ferry.user.domain.common.exception.InvalidBirthDateException;
import com.ferry.user.domain.common.exception.InvalidUsernameException;
import lombok.Builder;

import java.time.Instant;
import java.time.LocalDate;

@Builder(toBuilder = true)
public record User(
	String id,
	Username username,
	BirthDate birthDate,
	boolean active,
	Integer version,
	boolean deleted,
	Instant createdAt,
	String createdBy,
	Instant updatedAt,
	String updatedBy){
	public User{
		if(username == null){
			throw new InvalidUsernameException("Username must not be null");
		}
		if(birthDate == null){
			throw new InvalidBirthDateException("Birth date must not be null");
		}
	}

	public static User register(Username username, BirthDate birthDate){
		Instant now = Instant.now();
		return new User(null, username, birthDate, true, null, false, now, null, now, null);
	}

	public User ownedBy(String userId){
		return toBuilder()
				.createdBy(userId)
				.updatedBy(userId)
				.build();
	}

	public String usernameValue(){
		return username.value();
	}

	public LocalDate birthDateValue(){
		return birthDate.value();
	}

}
```

`user-service/user-domain/src/main/java/com/ferry/user/domain/user/registration/UsernameAlreadyTakenException.java`

```java
package com.ferry.user.domain.user.registration;

import com.ferry.user.domain.user.Username;

public class UsernameAlreadyTakenException extends RuntimeException{
	public UsernameAlreadyTakenException(Username username){
		super("Username already taken: " + username.value());
	}
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/registration/UserRegistrationRequest.java`

```java
package com.ferry.user.core.user.registration;

import com.ferry.user.core.tools.UserValidation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record UserRegistrationRequest(
	@NotBlank String username,
	@NotNull LocalDate birthDate) implements UserValidation{
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/registration/UserRegistrationResponse.java`

```java
package com.ferry.user.core.user.registration;

import com.ferry.user.domain.user.User;

public record UserRegistrationResponse(User user){
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/registration/UserRegistrationGateway.java`

```java
package com.ferry.user.core.user.registration;

import com.ferry.user.domain.user.User;
import com.ferry.user.domain.user.Username;

public interface UserRegistrationGateway{
	User save(User register);

	boolean existsByUsername(Username username);
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/registration/UserRegistrationPresenter.java`

```java
package com.ferry.user.core.user.registration;

public interface UserRegistrationPresenter{
	void present(UserRegistrationResponse response);
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/registration/UserRegistrationUseCase.java`

```java
package com.ferry.user.core.user.registration;

public interface UserRegistrationUseCase{
	void execute(UserRegistrationRequest request, UserRegistrationPresenter presenter);
}
```

`user-service/user-core/src/main/java/com/ferry/user/core/user/registration/DefaultUserRegistrationUseCase.java`

```java
package com.ferry.user.core.user.registration;

import com.ferry.user.domain.user.BirthDate;
import com.ferry.user.domain.user.User;
import com.ferry.user.domain.user.Username;
import com.ferry.user.domain.user.registration.UsernameAlreadyTakenException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class DefaultUserRegistrationUseCase implements UserRegistrationUseCase{
	private final UserRegistrationGateway gateway;

	@Override
	public void execute(UserRegistrationRequest request, UserRegistrationPresenter presenter){
		request.validate();
		Username username = new Username(request.username());
		BirthDate birthDate = new BirthDate(request.birthDate());
		if(gateway.existsByUsername(username)){
			throw new UsernameAlreadyTakenException(username);
		}
		User saved = gateway.save(User.register(username, birthDate));
		presenter.present(new UserRegistrationResponse(saved));
	}

}
```
