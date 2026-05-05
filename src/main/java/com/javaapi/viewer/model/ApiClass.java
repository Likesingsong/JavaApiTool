/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * ApiClass - API类模型
 * 存储类名、包名、全限定名、类型(class/interface/enum/annotation/record)、
 * 描述、相对URL和弃用状态。
 */
package com.javaapi.viewer.model;

public class ApiClass {

    private int id;
    private String className;
    private String packageName;
    private String qualifiedName;
    private String version;
    private String type;
    private String description;
    private String relativeUrl;
    private boolean deprecated;

    public ApiClass() {
    }

    public ApiClass(String className, String packageName, String version, String type, String relativeUrl) {
        this.className = className;
        this.packageName = packageName;
        this.qualifiedName = packageName.isEmpty() ? className : packageName + "." + className;
        this.version = version;
        this.type = type;
        this.relativeUrl = relativeUrl;
        this.deprecated = false;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getQualifiedName() {
        return qualifiedName;
    }

    public void setQualifiedName(String qualifiedName) {
        this.qualifiedName = qualifiedName;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRelativeUrl() {
        return relativeUrl;
    }

    public void setRelativeUrl(String relativeUrl) {
        this.relativeUrl = relativeUrl;
    }

    public boolean isDeprecated() {
        return deprecated;
    }

    public void setDeprecated(boolean deprecated) {
        this.deprecated = deprecated;
    }

    @Override
    public String toString() {
        return qualifiedName;
    }
}
