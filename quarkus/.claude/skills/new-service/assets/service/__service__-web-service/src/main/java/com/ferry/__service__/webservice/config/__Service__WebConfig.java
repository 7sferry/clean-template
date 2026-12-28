package com.ferry.__service__.webservice.config;

import com.ferry.utils.generator.IdGenerator;
import com.ferry.utils.generator.UlidGenerator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/************************
 * Made by [MR Ferry™]  *
 * __java_date__*
 ************************/

@ApplicationScoped
public class __Service__WebConfig{

	@Produces
	@ApplicationScoped
	IdGenerator idGenerator(){
		return new UlidGenerator();
	}

}
