package com.ferry.__package__.web.config;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/************************
 * Made by [MR Ferry™]  *
 * __java_date__*
 ************************/

@Schema(description = "RFC 9457 problem detail")
public record ProblemDetail(
	@Schema(examples = "about:blank") String type,
	@Schema(examples = "Bad Request") String title,
	@Schema(examples = "400") int status,
	@Schema(examples = "Request is malformed") String detail,
	@Schema(examples = "/api/examples") String instance){
	public static final String MEDIA_TYPE = "application/problem+json";
	private static final String DEFAULT_TYPE = "about:blank";

	public static ProblemDetail forStatusAndDetail(int status, String title, String detail, String instance){
		return new ProblemDetail(DEFAULT_TYPE, title, status, detail, instance);
	}
}
