package com.ferry.__package__.web.tools;

/************************
 * Made by [MR Ferry™]  *
 * __java_date__*
 ************************/

public class ResponseHolder<T>{
	private T value;

	public void set(T value){
		this.value = value;
	}

	public T get(){
		return value;
	}
}
