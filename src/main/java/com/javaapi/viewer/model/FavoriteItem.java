/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * FavoriteItem - 收藏项模型
 * 存储收藏的全限定类名、版本、分组名和创建时间。
 */
package com.javaapi.viewer.model;

public class FavoriteItem {

    private int id;
    private String qualifiedName;
    private String version;
    private String groupName;
    private long createdAt;

    public FavoriteItem() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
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

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return qualifiedName + " [" + version + "]";
    }
}
