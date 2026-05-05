/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * SearchEngine - 多维度评分搜索引擎
 * 支持精确匹配、前缀匹配、包含匹配、驼峰缩写匹配、子序列模糊匹配，
 * 结合包权重和弃用惩罚进行综合评分排序，结果限制100条。
 * 使用volatile+synchronized双重检查锁定保护版本级缓存。
 */
package com.javaapi.viewer.search;

import com.javaapi.viewer.db.ClassDao;
import com.javaapi.viewer.model.ApiClass;
import com.javaapi.viewer.model.SearchResult;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class SearchEngine {

    private static final Set<String> CORE_PACKAGES = Set.of(
            "java.lang", "java.util", "java.io", "java.net", "java.nio",
            "java.time", "java.text", "java.math", "java.util.stream",
            "java.util.function", "java.util.concurrent", "java.lang.reflect",
            "java.lang.invoke", "java.sql", "java.lang.annotation"
    );

    private final ClassDao classDao;
    private volatile List<ApiClass> cache;
    private volatile String cachedVersion;

    public SearchEngine() {
        this.classDao = new ClassDao();
    }

    public List<SearchResult> search(String query, String version) {
        if (query == null || query.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String trimmed = query.trim();
        List<ApiClass> allClasses = getClasses(version);

        return allClasses.stream()
                .map(cls -> {
                    double score = calculateScore(trimmed, cls);
                    return score > 0 ? new SearchResult(cls, score) : null;
                })
                .filter(r -> r != null)
                .sorted()
                .limit(100)
                .collect(Collectors.toList());
    }

    private double calculateScore(String query, ApiClass cls) {
        double relevance = calculateRelevance(query, cls);
        if (relevance <= 0) {
            return 0;
        }

        double packageMultiplier = getPackageMultiplier(cls.getPackageName());
        double score = relevance * packageMultiplier;

        if (cls.isDeprecated()) {
            score *= 0.5;
        }

        return score;
    }

    private double calculateRelevance(String query, ApiClass cls) {
        String className = cls.getClassName();
        String qualifiedName = cls.getQualifiedName();
        String queryLower = query.toLowerCase();
        String classLower = className.toLowerCase();

        if (className.equals(query)) {
            return 100.0;
        }
        if (className.equalsIgnoreCase(query)) {
            return 99.0;
        }
        if (qualifiedName.equals(query)) {
            return 98.0;
        }
        if (qualifiedName.equalsIgnoreCase(query)) {
            return 97.0;
        }

        if (className.startsWith(query)) {
            return 90.0 + lengthBonus(query, className);
        }
        if (classLower.startsWith(queryLower)) {
            return 85.0 + lengthBonus(query, className);
        }

        if (className.contains(query)) {
            int idx = className.indexOf(query);
            return 70.0 + lengthBonus(query, className) - idx * 0.5;
        }
        if (classLower.contains(queryLower)) {
            int idx = classLower.indexOf(queryLower);
            return 65.0 + lengthBonus(query, className) - idx * 0.5;
        }

        double camelScore = camelCaseMatch(query, className);
        if (camelScore > 0) {
            return camelScore;
        }

        if (qualifiedName.toLowerCase().contains(queryLower)) {
            return 40.0;
        }

        double subseqScore = subsequenceMatch(queryLower, classLower);
        if (subseqScore > 0) {
            return subseqScore;
        }

        return 0;
    }

    private double lengthBonus(String query, String text) {
        return (double) query.length() / text.length() * 10.0;
    }

    private double camelCaseMatch(String query, String text) {
        if (text.isEmpty()) {
            return 0;
        }

        StringBuilder camelPrefix = new StringBuilder();
        camelPrefix.append(Character.toLowerCase(text.charAt(0)));
        for (int i = 1; i < text.length(); i++) {
            if (Character.isUpperCase(text.charAt(i))) {
                camelPrefix.append(Character.toLowerCase(text.charAt(i)));
            }
        }

        String camelStr = camelPrefix.toString();
        String queryLower = query.toLowerCase();

        if (camelStr.equals(queryLower)) {
            return 80.0;
        }
        if (camelStr.startsWith(queryLower)) {
            return 60.0 + lengthBonus(query, camelStr);
        }
        if (camelStr.contains(queryLower)) {
            return 45.0;
        }

        return 0;
    }

    private double subsequenceMatch(String pattern, String text) {
        int patternIdx = 0;
        int textIdx = 0;
        int consecutive = 0;
        int maxConsecutive = 0;

        while (patternIdx < pattern.length() && textIdx < text.length()) {
            if (pattern.charAt(patternIdx) == text.charAt(textIdx)) {
                patternIdx++;
                consecutive++;
                maxConsecutive = Math.max(maxConsecutive, consecutive);
            } else {
                consecutive = 0;
            }
            textIdx++;
        }

        if (patternIdx != pattern.length()) {
            return 0;
        }

        double coverage = (double) pattern.length() / text.length();
        double consecBonus = (double) maxConsecutive / pattern.length();

        if (coverage > 0.5 && consecBonus > 0.5) {
            return 30.0 * coverage;
        }
        if (coverage > 0.3) {
            return 20.0 * coverage;
        }

        return 0;
    }

    private double getPackageMultiplier(String packageName) {
        if (packageName.startsWith("java.lang")) {
            return 1.15;
        }
        if (packageName.startsWith("java.util")) {
            return 1.12;
        }
        if (CORE_PACKAGES.contains(packageName)) {
            return 1.08;
        }
        if (packageName.startsWith("javax.")) {
            return 0.95;
        }
        if (packageName.startsWith("jdk.")) {
            return 0.90;
        }
        if (packageName.startsWith("com.sun.") || packageName.startsWith("sun.")) {
            return 0.80;
        }
        return 1.0;
    }

    private List<ApiClass> getClasses(String version) {
        if (cache == null || !version.equals(cachedVersion)) {
            synchronized (this) {
                if (cache == null || !version.equals(cachedVersion)) {
                    cache = classDao.findAll(version);
                    cachedVersion = version;
                }
            }
        }
        return cache;
    }

    public void invalidateCache() {
        synchronized (this) {
            cache = null;
            cachedVersion = null;
        }
    }

    public void invalidateCache(String version) {
        synchronized (this) {
            if (version.equals(cachedVersion)) {
                cache = null;
                cachedVersion = null;
            }
        }
    }
}
