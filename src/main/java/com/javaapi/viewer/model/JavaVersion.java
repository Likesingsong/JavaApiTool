/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * JavaVersion - Java版本枚举
 * 定义Java 8/11/17/21各版本的API基础URL、索引文件URL和显示名称。
 */
package com.javaapi.viewer.model;

public enum JavaVersion {

    JAVA_8("Java 8", "8", "https://docs.oracle.com/javase/8/docs/api/"),
    JAVA_11("Java 11", "11", "https://docs.oracle.com/en/java/javase/11/docs/api/"),
    JAVA_17("Java 17", "17", "https://docs.oracle.com/en/java/javase/17/docs/api/"),
    JAVA_21("Java 21", "21", "https://docs.oracle.com/en/java/javase/21/docs/api/");

    private final String displayName;
    private final String version;
    private final String apiBaseUrl;

    JavaVersion(String displayName, String version, String apiBaseUrl) {
        this.displayName = displayName;
        this.version = version;
        this.apiBaseUrl = apiBaseUrl;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getVersion() {
        return version;
    }

    public String getApiBaseUrl() {
        return apiBaseUrl;
    }

    public String getAllClassesUrl() {
        if (this == JAVA_8) {
            return apiBaseUrl + "allclasses-noframe.html";
        }
        return apiBaseUrl + "allclasses.html";
    }

    public String getPackageListUrl() {
        if (this == JAVA_8) {
            return apiBaseUrl + "overview-summary.html";
        }
        return apiBaseUrl + "index.html";
    }

    public String getElementListUrl() {
        if (this == JAVA_8) {
            return apiBaseUrl + "package-list";
        }
        return apiBaseUrl + "element-list";
    }

    public String getTypeSearchIndexUrl() {
        return apiBaseUrl + "type-search-index.js";
    }

    public String getMemberSearchIndexUrl() {
        return apiBaseUrl + "member-search-index.js";
    }

    public String getPackageSearchIndexUrl() {
        return apiBaseUrl + "package-search-index.js";
    }

    public String getAllClassesFrameUrl() {
        if (this == JAVA_8) {
            return apiBaseUrl + "allclasses-frame.html";
        }
        return apiBaseUrl + "allclasses.html";
    }

    public boolean supportsSearchIndex() {
        return this != JAVA_8;
    }
}
