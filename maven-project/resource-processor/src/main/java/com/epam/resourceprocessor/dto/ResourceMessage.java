package com.epam.resourceprocessor.dto;

import java.util.List;

public class ResourceMessage {

	private boolean isList;
	
	private Integer resourceId;
	
	private List<Integer> resourceIds;

	public boolean isList() {
		return isList;
	}

	public void setList(boolean isList) {
		this.isList = isList;
	}

	public Integer getResourceId() {
		return resourceId;
	}

	public void setResourceId(Integer resourceId) {
		this.resourceId = resourceId;
	}

	public List<Integer> getResourceIds() {
		return resourceIds;
	}

	public void setResourceIds(List<Integer> resourceIds) {
		this.resourceIds = resourceIds;
	}

}
