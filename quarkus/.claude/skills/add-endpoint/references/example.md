# Example: POST /public/user/registration

The web side of user registration. Banners are left out of the listings; real files have one.

`user-service/user-web-service/src/main/java/com/ferry/user/webservice/user/registration/UserRegistrationController.java`

```java
package com.ferry.user.webservice.user.registration;

import com.ferry.user.core.user.registration.UserRegistrationRequest;
import com.ferry.user.core.user.registration.UserRegistrationUseCase;
import com.ferry.user.webservice.config.ProblemDetail;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/public/user/registration")
@Tag(name = "User")
@RequiredArgsConstructor
public class UserRegistrationController{
	private final UserRegistrationUseCase userRegistrationUseCase;

	@POST
	@Transactional
	@Consumes(MediaType.APPLICATION_JSON)
	@Produces(MediaType.APPLICATION_JSON)
	@Operation(summary = "Register a user",
			description = "Creates an active user. The username must be 5 to 50 characters and unique, "
					+ "and the user must be at least 18 years old.")
	@APIResponse(responseCode = "201", description = "User registered",
			content = @Content(mediaType = MediaType.APPLICATION_JSON,
					schema = @Schema(implementation = UserRegistrationRestResponse.class)))
	@APIResponse(responseCode = "400",
			description = "Missing body, blank or missing field, invalid username or birth date, or malformed JSON",
			content = @Content(mediaType = ProblemDetail.MEDIA_TYPE,
					schema = @Schema(implementation = ProblemDetail.class)))
	@APIResponse(responseCode = "409", description = "Username already taken",
			content = @Content(mediaType = ProblemDetail.MEDIA_TYPE,
					schema = @Schema(implementation = ProblemDetail.class)))
	@APIResponse(responseCode = "500", description = "Unexpected error",
			content = @Content(mediaType = ProblemDetail.MEDIA_TYPE,
					schema = @Schema(implementation = ProblemDetail.class)))
	public RestResponse<UserRegistrationRestResponse> register(
			@RequestBody(content = @Content(mediaType = MediaType.APPLICATION_JSON,
					schema = @Schema(implementation = UserRegistrationRequest.class),
					examples = @ExampleObject(name = "budi",
							value = "{\"username\":\"budi_santoso\",\"birthDate\":\"1997-05-09\"}")))
			UserRegistrationRequest request){
		if(request == null){
			throw new BadRequestException("Request body is required");
		}
		WebUserRegistrationPresenter presenter = new WebUserRegistrationPresenter();
		userRegistrationUseCase.execute(request, presenter);
		return presenter.getRestResponse();
	}

}
```

`user-service/user-web-service/src/main/java/com/ferry/user/webservice/user/registration/WebUserRegistrationPresenter.java`

```java
package com.ferry.user.webservice.user.registration;

import com.ferry.user.core.user.registration.UserRegistrationPresenter;
import com.ferry.user.core.user.registration.UserRegistrationResponse;
import com.ferry.user.domain.user.User;
import lombok.Getter;
import org.jboss.resteasy.reactive.RestResponse;

@Getter
public class WebUserRegistrationPresenter implements UserRegistrationPresenter{
	private RestResponse<UserRegistrationRestResponse> restResponse;

	@Override
	public void present(UserRegistrationResponse response){
		User user = response.user();
		String status = user.active() ? "Active" : "Inactive";
		restResponse = RestResponse.status(RestResponse.Status.CREATED, new UserRegistrationRestResponse(user.id(),
				user.usernameValue(), status, user.createdAt().toEpochMilli()));
	}

}
```

`user-service/user-web-service/src/main/java/com/ferry/user/webservice/user/registration/UserRegistrationRestResponse.java`

```java
package com.ferry.user.webservice.user.registration;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(name = "UserRegistrationResponse")
public record UserRegistrationRestResponse(
	@Schema(description = "ULID", examples = "01KA4ZQ3V7T2M9XK8D5R6B1N0C") String id,
	@Schema(examples = "budi_santoso") String username,
	@Schema(enumeration = {"Active", "Inactive"}, examples = "Active") String status,
	@Schema(description = "Registration time, epoch milliseconds", examples = "1794715200000") long joinedAt){
}
```

Changes to `UserWebExceptionHandler`:

```java
	@ServerExceptionMapper({InvalidUsernameException.class, InvalidBirthDateException.class,
			ConstraintViolationException.class})
	RestResponse<ProblemDetail> handleBadRequest(RuntimeException e, UriInfo uriInfo){
		log.warn(e.getMessage(), e);
		return problem(Response.Status.BAD_REQUEST, e.getMessage(), uriInfo);
	}

	@ServerExceptionMapper(UsernameAlreadyTakenException.class)
	RestResponse<ProblemDetail> handleUsernameTaken(UsernameAlreadyTakenException e, UriInfo uriInfo){
		log.warn(e.getMessage(), e);
		return problem(Response.Status.CONFLICT, e.getMessage(), uriInfo);
	}
```
