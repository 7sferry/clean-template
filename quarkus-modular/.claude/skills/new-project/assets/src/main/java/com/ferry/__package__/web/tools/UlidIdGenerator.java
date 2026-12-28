package com.ferry.__package__.web.tools;

import com.ferry.__package__.core.tools.IdGenerator;
import de.huxhorn.sulky.ulid.ULID;

/************************
 * Made by [MR Ferry™]  *
 * __java_date__*
 ************************/

public class UlidIdGenerator implements IdGenerator{
	private static final ULID ULID = new ULID();

	@Override
	public String generateId(){
		return ULID.nextULID();
	}
}
