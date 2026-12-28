package com.ferry.__package__.web.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.ferry.__package__.domain.common.exception.ConflictException;
import com.ferry.__package__.domain.common.exception.ForbiddenException;
import com.ferry.__package__.domain.common.exception.InvalidInputException;
import com.ferry.__package__.domain.common.exception.NotFoundException;
import com.ferry.__package__.domain.common.exception.UnauthorizedException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import lombok.extern.slf4j.Slf4j;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/************************
 * Made by [MR Ferry™]  *
 * __java_date__*
 ************************/

@Slf4j
public class WebExceptionHandler{

	@ServerExceptionMapper
	RestResponse<ProblemDetail> handleInvalidInput(InvalidInputException e, UriInfo uriInfo){
		log.debug(e.getMessage());
		return problem(Response.Status.BAD_REQUEST, e.getMessage(), uriInfo);
	}

	@ServerExceptionMapper({JsonProcessingException.class, MismatchedInputException.class})
	RestResponse<ProblemDetail> handleUnreadable(JsonProcessingException e, UriInfo uriInfo){
		log.debug(e.getMessage());
		return problem(Response.Status.BAD_REQUEST, "Request is malformed", uriInfo);
	}

	@ServerExceptionMapper
	RestResponse<ProblemDetail> handleUnauthorized(UnauthorizedException e, UriInfo uriInfo){
		log.debug(e.getMessage());
		return problem(Response.Status.UNAUTHORIZED, e.getMessage(), uriInfo);
	}

	@ServerExceptionMapper
	RestResponse<ProblemDetail> handleForbidden(ForbiddenException e, UriInfo uriInfo){
		log.debug(e.getMessage());
		return problem(Response.Status.FORBIDDEN, e.getMessage(), uriInfo);
	}

	@ServerExceptionMapper
	RestResponse<ProblemDetail> handleNotFound(NotFoundException e, UriInfo uriInfo){
		log.debug(e.getMessage());
		return problem(Response.Status.NOT_FOUND, e.getMessage(), uriInfo);
	}

	@ServerExceptionMapper
	RestResponse<ProblemDetail> handleConflict(ConflictException e, UriInfo uriInfo){
		log.debug(e.getMessage());
		return problem(Response.Status.CONFLICT, e.getMessage(), uriInfo);
	}

	@ServerExceptionMapper
	RestResponse<ProblemDetail> handleWebApplication(WebApplicationException e, UriInfo uriInfo){
		log.debug(e.getMessage());
		Response.StatusType status = e.getResponse().getStatusInfo();
		return problem(status, e.getMessage(), uriInfo);
	}

	@ServerExceptionMapper
	RestResponse<ProblemDetail> handleError(Throwable e, UriInfo uriInfo){
		log.error(e.getMessage(), e);
		return problem(Response.Status.INTERNAL_SERVER_ERROR, "Internal Error", uriInfo);
	}

	private static RestResponse<ProblemDetail> problem(Response.StatusType status, String detail, UriInfo uriInfo){
		ProblemDetail body = ProblemDetail.forStatusAndDetail(status.getStatusCode(), status.getReasonPhrase(), detail,
				uriInfo.getRequestUri().getPath());
		return RestResponse.ResponseBuilder.<ProblemDetail>create(status.getStatusCode())
				.entity(body)
				.type(ProblemDetail.MEDIA_TYPE)
				.build();
	}
}
