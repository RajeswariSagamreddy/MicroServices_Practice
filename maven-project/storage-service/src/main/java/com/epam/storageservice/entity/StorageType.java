package com.epam.storageservice.entity;

public enum StorageType {
	STAGING("STAGING"),
    PERMANENT("PERMANENT");

    private final String value;

    StorageType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
