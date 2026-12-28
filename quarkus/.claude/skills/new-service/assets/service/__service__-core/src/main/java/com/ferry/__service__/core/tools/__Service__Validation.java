package com.ferry.__service__.core.tools;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

import java.util.Set;

/************************
 * Made by [MR Ferry™]  *
 * __java_date__*
 ************************/

public interface __Service__Validation{
	default void validate(){
		Set<ConstraintViolation<__Service__Validation>> violations = __Service__ValidationUtils.validate(this);
		if(!violations.isEmpty()){
			throw new ConstraintViolationException(violations);
		}
	}
}
