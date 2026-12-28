# Example: storing a user

The gateway side of user registration. A user who registers owns their own row, so `ownedBy(id)` fills `createdBy` and `updatedBy` with the new id; in other features the acting user's id comes in through the request. Banners are left out of the listings; real files have one.

`user-service/user-gateway/src/main/java/com/ferry/user/gateway/user/entity/UserJpa.java`

```java
package com.ferry.user.gateway.user.entity;

import com.ferry.user.domain.user.BirthDate;
import com.ferry.user.domain.user.User;
import com.ferry.user.domain.user.Username;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_username", columnNames = "username"))
public class UserJpa{

	@Id
	@Column(nullable = false, length = 50)
	private String id;
	@Column(nullable = false, length = 50)
	private String username;
	@Column(nullable = false)
	private LocalDate birthDate;
	@Column(nullable = false)
	private boolean active;
	@Version
	private Integer version;
	@Column(nullable = false)
	private boolean deleted;
	@Column(nullable = false, length = 50, updatable = false)
	private String createdBy;
	@Column(nullable = false, updatable = false)
	private Instant createdAt;
	@Column(nullable = false, length = 50)
	private String updatedBy;
	@Column(nullable = false)
	private Instant updatedAt;

	public static UserJpa construct(String id, User user){
		UserJpa entity = new UserJpa();
		entity.setId(id);
		entity.setUsername(user.usernameValue());
		entity.setBirthDate(user.birthDateValue());
		entity.setActive(user.active());
		entity.setVersion(user.version());
		entity.setDeleted(user.deleted());
		entity.setCreatedBy(user.createdBy());
		entity.setCreatedAt(user.createdAt());
		entity.setUpdatedBy(user.updatedBy());
		entity.setUpdatedAt(user.updatedAt());
		return entity;
	}

	public static User construct(UserJpa saved){
		return new User(saved.getId(), new Username(saved.getUsername()), new BirthDate(saved.getBirthDate()),
				saved.isActive(), saved.getVersion(), saved.isDeleted(), saved.getCreatedAt(), saved.getCreatedBy(),
				saved.getUpdatedAt(), saved.getUpdatedBy());
	}

}
```

`user-service/user-gateway/src/main/java/com/ferry/user/gateway/user/repository/UserPanacheRepository.java`

```java
package com.ferry.user.gateway.user.repository;

import com.ferry.user.gateway.user.entity.UserJpa;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class UserPanacheRepository implements PanacheRepositoryBase<UserJpa, String>{

	public Optional<UserJpa> findByUsernameAndDeletedIsFalse(String username){
		return find("username = :username and deleted is false", Map.of("username", username))
				.firstResultOptional();
	}

	public boolean existsByUsername(String username){
		return count("username = :username", Map.of("username", username)) > 0;
	}

}
```

`user-service/user-gateway/src/main/java/com/ferry/user/gateway/user/PanacheUserRegistrationGateway.java`

```java
package com.ferry.user.gateway.user;

import com.ferry.user.core.user.registration.UserRegistrationGateway;
import com.ferry.user.domain.user.User;
import com.ferry.user.domain.user.Username;
import com.ferry.user.gateway.user.entity.UserJpa;
import com.ferry.user.gateway.user.repository.UserPanacheRepository;
import com.ferry.utils.generator.IdGenerator;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PanacheUserRegistrationGateway implements UserRegistrationGateway{
	private final UserPanacheRepository userPanacheRepository;
	private final IdGenerator idGenerator;

	@Override
	public User save(User register){
		String id = idGenerator.generateId();
		UserJpa entity = UserJpa.construct(id, register.ownedBy(id));
		userPanacheRepository.persistAndFlush(entity);
		return UserJpa.construct(entity);
	}

	@Override
	public boolean existsByUsername(Username username){
		return userPanacheRepository.existsByUsername(username.value());
	}

}
```
