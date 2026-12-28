package com.ferry.__package__.web.config;

import com.ferry.__package__.core.tools.IdGenerator;
import com.ferry.__package__.web.tools.UlidIdGenerator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/************************
 * Made by [MR Ferry™]  *
 * __java_date__*
 ************************/

@ApplicationScoped
public class ToolConfig{

	@Produces
	@ApplicationScoped
	IdGenerator idGenerator(){
		return new UlidIdGenerator();
	}
}
