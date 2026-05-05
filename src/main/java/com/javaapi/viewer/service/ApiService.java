/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * ApiService - 业务逻辑服务层
 * 协调索引解析、数据库操作、搜索引擎和收藏管理，
 * 提供版本索引、搜索、类详情查询、URL生成等核心业务接口。
 */
package com.javaapi.viewer.service;

import com.javaapi.viewer.db.ClassDao;
import com.javaapi.viewer.db.DatabaseManager;
import com.javaapi.viewer.db.FavoriteDao;
import com.javaapi.viewer.model.ApiClass;
import com.javaapi.viewer.model.ApiPackage;
import com.javaapi.viewer.model.FavoriteItem;
import com.javaapi.viewer.model.JavaVersion;
import com.javaapi.viewer.model.SearchResult;
import com.javaapi.viewer.parser.ApiIndexParser;
import com.javaapi.viewer.search.SearchEngine;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

public class ApiService {

    private final ClassDao classDao;
    private final FavoriteDao favoriteDao;
    private final SearchEngine searchEngine;
    private final ApiIndexParser indexParser;

    public ApiService() {
        this.classDao = new ClassDao();
        this.favoriteDao = new FavoriteDao();
        this.searchEngine = new SearchEngine();
        this.indexParser = new ApiIndexParser();
    }

    public boolean isVersionIndexed(String version) {
        return classDao.countByVersion(version) > 0;
    }

    public void indexVersion(JavaVersion version, Consumer<String> progressCallback) throws IOException {
        progressCallback.accept("Fetching index for " + version.getDisplayName() + "...");
        DatabaseManager.getInstance().clearVersionData(version.getVersion());

        ApiIndexParser.ParseResult result = indexParser.parseIndex(version);
        progressCallback.accept("Found " + result.getClasses().size() + " classes, "
                + result.getPackages().size() + " packages");

        progressCallback.accept("Saving packages...");
        classDao.insertPackages(result.getPackages());

        progressCallback.accept("Saving classes...");
        int batchSize = 500;
        List<ApiClass> classes = result.getClasses();
        for (int i = 0; i < classes.size(); i += batchSize) {
            int end = Math.min(i + batchSize, classes.size());
            classDao.batchInsert(classes.subList(i, end));
            progressCallback.accept("Saved " + end + " / " + classes.size() + " classes");
        }

        searchEngine.invalidateCache(version.getVersion());
        progressCallback.accept("Indexing complete for " + version.getDisplayName());
    }

    public List<ApiPackage> getPackages(String version) {
        return classDao.findPackagesByVersion(version);
    }

    public List<ApiClass> getClassesByPackagePrefix(String packageName, String version) {
        return classDao.findByPackagePrefix(packageName, version);
    }

    public List<SearchResult> search(String query, String version) {
        return searchEngine.search(query, version);
    }

    public void addFavorite(String qualifiedName, String version, String groupName) {
        favoriteDao.addFavorite(qualifiedName, version, groupName);
    }

    public void removeFavorite(String qualifiedName, String version) {
        favoriteDao.removeFavorite(qualifiedName, version);
    }

    public boolean isFavorite(String qualifiedName, String version) {
        return favoriteDao.isFavorite(qualifiedName, version);
    }

    public List<FavoriteItem> getAllFavorites() {
        return favoriteDao.findAll();
    }

    public String getClassUrl(ApiClass apiClass) {
        JavaVersion version = JavaVersion.valueOf("JAVA_" + apiClass.getVersion());
        return version.getApiBaseUrl() + apiClass.getRelativeUrl();
    }

    public ApiClass getClassByQualifiedName(String qualifiedName, String version) {
        return classDao.findByQualifiedName(qualifiedName, version);
    }
}
