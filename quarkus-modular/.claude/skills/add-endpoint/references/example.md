# Example: POST /api/users

The web side of registering a user. Banners are left out of the listings; real files have one.

`src/main/java/com/ferry/shop/web/user/UserController.java`

```java
package com.ferry.shop.web.user;

import com.ferry.shop.core.user.UserView;
import com.ferry.shop.core.user.register.RegisterUserRequest;
import com.ferry.shop.core.user.register.RegisterUserUseCase;
import com.ferry.shop.web.tools.ResponseHolder;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "User")
@RequiredArgsConstructor
public class UserController{
	private final RegisterUserUseCase registerUserUseCase;

	@POST
	@Transactional
	@Operation(summary = "Register a user")
	@APIResponseSchema(value = UserView.class, responseCode = "201", responseDescription = "User registered")
	@APIResponse(responseCode = "400", description = "Missing body, invalid username or birth date")
	@APIResponse(responseCode = "409", description = "Username is already taken")
	public RestResponse<UserView> register(RegisterUserRequest request){
		ResponseHolder<UserView> holder = new ResponseHolder<>();
		registerUserUseCase.execute(request, holder::set);
		return RestResponse.status(RestResponse.Status.CREATED, holder.get());
	}
}
```

Added to `UseCaseConfig`:

```java
	@Produces
	@ApplicationScoped
	RegisterUserUseCase registerUserUseCase(UserGateway userGateway, IdGenerator idGenerator){
		return new DefaultRegisterUserUseCase(userGateway, idGenerator);
	}
```
