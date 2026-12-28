# Example: DefaultRegisterUserUseCaseTest

Tests of the use case in the `add-use-case` example. Banners are left out of the listings; real files have one.

`src/test/java/com/ferry/shop/core/user/register/DefaultRegisterUserUseCaseTest.java`

```java
package com.ferry.shop.core.user.register;

import com.ferry.shop.core.tools.IdGenerator;
import com.ferry.shop.core.user.UserGateway;
import com.ferry.shop.core.user.UserView;
import com.ferry.shop.domain.common.exception.ConflictException;
import com.ferry.shop.domain.common.exception.InvalidInputException;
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

import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class DefaultRegisterUserUseCaseTest{
	@Mock
	private UserGateway userGateway;
	@Mock
	private IdGenerator idGenerator;
	@Mock
	private RegisterUserPresenter presenter;
	@InjectMocks
	private DefaultRegisterUserUseCase useCase;
	@Captor
	private ArgumentCaptor<User> userCaptor;
	@Captor
	private ArgumentCaptor<UserView> viewCaptor;

	@Test
	void givenNoRequest_whenRegistering_thenRejects(){
		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(null, presenter))
				.isInstanceOf(InvalidInputException.class)
				.hasMessage("Request body is required"));

		then(userGateway).shouldHaveNoInteractions();
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenATooShortUsername_whenRegistering_thenRejects(){
		RegisterUserRequest request = new RegisterUserRequest("dewi", LocalDate.of(1990, 7, 1));

		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(request, presenter))
				.isInstanceOf(InvalidInputException.class)
				.hasMessage("Username must be 5-50 characters"));

		then(userGateway).shouldHaveNoInteractions();
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenATooLongUsername_whenRegistering_thenRejects(){
		RegisterUserRequest request = new RegisterUserRequest("w".repeat(51), LocalDate.of(1988, 1, 20));

		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(request, presenter))
				.isInstanceOf(InvalidInputException.class)
				.hasMessage("Username must be 5-50 characters"));

		then(userGateway).shouldHaveNoInteractions();
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenNoBirthDate_whenRegistering_thenRejects(){
		RegisterUserRequest request = new RegisterUserRequest("angelina", null);

		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(request, presenter))
				.isInstanceOf(InvalidInputException.class)
				.hasMessage("Birth date is required"));

		then(userGateway).shouldHaveNoInteractions();
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenAnUnderageBirthDate_whenRegistering_thenRejects(){
		RegisterUserRequest request = new RegisterUserRequest("siti_rahma", LocalDate.now().minusYears(17));

		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(request, presenter))
				.isInstanceOf(InvalidInputException.class)
				.hasMessage("User must be at least 18 years old"));

		then(userGateway).shouldHaveNoInteractions();
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenATakenUsername_whenRegistering_thenRejects(){
		RegisterUserRequest request = new RegisterUserRequest("dewi_lestari", LocalDate.of(1992, 11, 2));
		willReturn(true).given(userGateway).isUsernameTaken("dewi_lestari");

		thenSoftly(softly -> softly.thenThrownBy(() -> useCase.execute(request, presenter))
				.isInstanceOf(ConflictException.class)
				.hasMessage("Username is already taken"));

		then(userGateway).should(never()).save(any(User.class));
		then(presenter).shouldHaveNoInteractions();
	}

	@Test
	void givenValidDetails_whenRegistering_thenSavesTheUserAndPresentsTheSavedOne(){
		LocalDate birthDate = LocalDate.of(1997, 5, 9);
		User saved = new User("01JBUDI", "budi_santoso", birthDate, Instant.parse("2026-11-15T03:00:00Z"));
		willReturn(false).given(userGateway).isUsernameTaken("budi_santoso");
		willReturn("01JBUDI").given(idGenerator).generateId();
		willReturn(saved).given(userGateway).save(any(User.class));

		useCase.execute(new RegisterUserRequest("  budi_santoso ", birthDate), presenter);

		then(userGateway).should().save(userCaptor.capture());
		then(presenter).should().present(viewCaptor.capture());
		thenSoftly(softly -> {
			softly.then(userCaptor.getValue().id()).isEqualTo("01JBUDI");
			softly.then(userCaptor.getValue().username()).isEqualTo("budi_santoso");
			softly.then(userCaptor.getValue().birthDate()).isEqualTo(birthDate);
			softly.then(userCaptor.getValue().joinedAt()).isNotNull();
			softly.then(viewCaptor.getValue()).isEqualTo(UserView.of(saved));
		});
	}
}
```
