/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * SearchResult - 搜索结果模型
 * 封装ApiClass及其搜索评分，实现Comparable按评分降序排序。
 */
package com.javaapi.viewer.model;

public class SearchResult implements Comparable<SearchResult> {

    private final ApiClass apiClass;
    private final double score;

    public SearchResult(ApiClass apiClass, double score) {
        this.apiClass = apiClass;
        this.score = score;
    }

    public ApiClass getApiClass() {
        return apiClass;
    }

    public double getScore() {
        return score;
    }

    @Override
    public int compareTo(SearchResult other) {
        return Double.compare(other.score, this.score);
    }

    @Override
    public String toString() {
        return apiClass.getQualifiedName() + " (score: " + score + ")";
    }
}
