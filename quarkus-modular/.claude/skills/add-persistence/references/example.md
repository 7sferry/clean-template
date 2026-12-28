# Example: storing a user

The gateway side of registering a user, on PostgreSQL. Banners are left out of the listings; real files have one.

`src/main/resources/db/migration/V1__users.sql`

```sql
create table users
(
	id         varchar(26)              not null primary key,
	username   varchar(50)              not null,
	birth_date date                     not null,
	version    integer                  not null,
	created_at timestamp with time zone not null,
	updated_at timestamp with time zone not null,
	constraint uk_users_username unique (username)
);
```

`src/main/java/com/ferry/shop/gateway/user/UserJpa.java`

```java
package com.ferry.shop.gateway.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@EqualsAndHashCode(of = "id")
@Entity
@Table(name = "users")
public class UserJpa{
	@Id
	@Column(length = 26)
	private String id;
	@Column(nullable = false, length = 50)
	private String username;
	@Column(name = "birth_date", nullable = false)
	private LocalDate birthDate;
	@Version
	@Column(nullable = false)
	private Integer version;
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
```

`src/main/java/com/ferry/shop/gateway/user/UserPanacheRepository.java`

```java
package com.ferry.shop.gateway.user;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class UserPanacheRepository implements PanacheRepositoryBase<UserJpa, String>{

	public boolean isUsernameTaken(String username){
		return count("username", username) > 0;
	}
}
```

`src/main/java/com/ferry/shop/gateway/user/PanacheUserGateway.java`

```java
package com.ferry.shop.gateway.user;

import com.ferry.shop.core.user.UserGateway;
import com.ferry.shop.domain.common.exception.ConflictException;
import com.ferry.shop.domain.user.User;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;

import java.time.Instant;

@ApplicationScoped
@RequiredArgsConstructor
public class PanacheUserGateway implements UserGateway{
	private final UserPanacheRepository repository;

	@Override
	public boolean isUsernameTaken(String username){
		return repository.isUsernameTaken(username);
	}

	@Override
	public User save(User user){
		UserJpa entity = repository.findByIdOptional(user.id()).orElseGet(() -> {
			UserJpa created = new UserJpa();
			created.setId(user.id());
			created.setCreatedAt(user.joinedAt());
			return created;
		});
		entity.setUsername(user.username());
		entity.setBirthDate(user.birthDate());
		entity.setUpdatedAt(Instant.now());
		try{
			repository.persistAndFlush(entity);
		} catch(ConstraintViolationException e){
			throw new ConflictException("Username is already taken");
		}
		return construct(entity);
	}

	private static User construct(UserJpa entity){
		return new User(entity.getId(), entity.getUsername(), entity.getBirthDate(), entity.getCreatedAt());
	}
}
```
