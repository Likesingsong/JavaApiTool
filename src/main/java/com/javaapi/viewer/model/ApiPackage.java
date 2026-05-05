/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * ApiPackage - API包模型
 * 存储包名、版本和描述信息。
 */
package com.javaapi.viewer.model;

public class ApiPackage {

    private int id;
    private String packageName;
    private String version;
    private String description;

    public ApiPackage() {
    }

    public ApiPackage(String packageName, String version) {
        this.packageName = packageName;
        this.version = version;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return packageName;
    }
}
