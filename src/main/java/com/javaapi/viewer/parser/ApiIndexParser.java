/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * ApiIndexParser - API索引解析器
 * 解析Oracle官方JavaDoc的allclasses页面和element-list/package-list文件，
 * 提取类名、包名、类型和相对URL。Java 8使用不同的页面结构，
 * 通过supportsSearchIndex()区分处理。
 */
package com.javaapi.viewer.parser;

import com.javaapi.viewer.model.ApiClass;
import com.javaapi.viewer.model.ApiPackage;
import com.javaapi.viewer.model.JavaVersion;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ApiIndexParser {

    private static final int CONNECT_TIMEOUT = 15000;
    private static final int READ_TIMEOUT = 30000;

    private static final Pattern JAVA8_CLASS_PATTERN = Pattern.compile(
            "<a\\s+href=\"([^\"]+)\"\\s+(?:title=\"[^\"]*\"\\s+)?target=\"classFrame\">(.+?)</a>"
    );

    private static final Pattern CLASS_PATTERN = Pattern.compile(
            "<a\\s+href=\"([^\"]+)\"[^>]*class=\"([^\"]*)\"[^>]*>\\s*(?:<span[^>]*>)?([^<]+?)(?:</span>)?\\s*</a>",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern INTERFACE_SPAN_PATTERN = Pattern.compile(
            "<a\\s+href=\"([^\"]+)\"[^>]*>\\s*<span\\s+class=\"interfaceName\">([^<]+)</span>\\s*</a>"
    );

    public ParseResult parseIndex(JavaVersion version) throws IOException {
        List<ApiClass> classes = new ArrayList<>();
        Set<String> packageNames = new HashSet<>();

        parseAllClassesPage(version, classes, packageNames);
        parseElementList(version, packageNames);

        List<ApiPackage> packages = new ArrayList<>();
        for (String pkg : packageNames) {
            packages.add(new ApiPackage(pkg, version.getVersion()));
        }

        return new ParseResult(classes, packages);
    }

    private void parseAllClassesPage(JavaVersion version, List<ApiClass> classes, Set<String> packageNames)
            throws IOException {
        String html = fetchPage(version.getAllClassesUrl());
        if (html == null || html.isEmpty()) {
            throw new IOException("Failed to fetch all classes page for " + version.getDisplayName());
        }

        if (version == JavaVersion.JAVA_8) {
            parseJava8Classes(html, version, classes, packageNames);
        } else {
            parseModernClasses(html, version, classes, packageNames);
        }
    }

    private void parseJava8Classes(String html, JavaVersion version, List<ApiClass> classes, Set<String> packageNames) {
        Matcher matcher = JAVA8_CLASS_PATTERN.matcher(html);
        while (matcher.find()) {
            String href = matcher.group(1);
            String label = matcher.group(2).trim();

            String relativeUrl = href.startsWith("http") ? href : href;
            String className = extractClassName(label);
            String packageName = extractPackageFromUrl(relativeUrl, version);
            String type = detectType(label, html, matcher.start());

            if (className != null && !className.isEmpty()) {
                ApiClass apiClass = new ApiClass(className, packageName, version.getVersion(), type, relativeUrl);
                classes.add(apiClass);
                if (!packageName.isEmpty()) {
                    packageNames.add(packageName);
                }
            }
        }
    }

    private void parseModernClasses(String html, JavaVersion version, List<ApiClass> classes, Set<String> packageNames) {
        Matcher interfaceMatcher = INTERFACE_SPAN_PATTERN.matcher(html);
        Set<String> processedUrls = new HashSet<>();

        while (interfaceMatcher.find()) {
            String href = interfaceMatcher.group(1);
            String className = interfaceMatcher.group(2).trim();

            if (processedUrls.contains(href)) {
                continue;
            }
            processedUrls.add(href);

            String relativeUrl = href;
            String packageName = extractPackageFromUrl(relativeUrl, version);
            ApiClass apiClass = new ApiClass(className, packageName, version.getVersion(), "interface", relativeUrl);
            classes.add(apiClass);
            if (!packageName.isEmpty()) {
                packageNames.add(packageName);
            }
        }

        Matcher classMatcher = CLASS_PATTERN.matcher(html);
        while (classMatcher.find()) {
            String href = classMatcher.group(1);
            String cssClass = classMatcher.group(2);
            String label = classMatcher.group(3).trim();

            if (processedUrls.contains(href)) {
                continue;
            }
            processedUrls.add(href);

            String className = extractClassName(label);
            String relativeUrl = href;
            String packageName = extractPackageFromUrl(relativeUrl, version);
            String type = detectTypeFromCss(cssClass, label);

            if (className != null && !className.isEmpty()) {
                ApiClass apiClass = new ApiClass(className, packageName, version.getVersion(), type, relativeUrl);
                classes.add(apiClass);
                if (!packageName.isEmpty()) {
                    packageNames.add(packageName);
                }
            }
        }
    }

    private void parseElementList(JavaVersion version, Set<String> packageNames) {
        try {
            String content = fetchPage(version.getElementListUrl());
            if (content == null || content.isEmpty()) {
                return;
            }

            if (version == JavaVersion.JAVA_8) {
                String[] lines = content.split("\\n");
                for (String line : lines) {
                    line = line.trim();
                    if (!line.isEmpty() && line.matches("[\\w.]+")) {
                        packageNames.add(line);
                    }
                }
            } else {
                String[] lines = content.split("\\n");
                for (String line : lines) {
                    line = line.trim();
                    if (line.startsWith("module:")) {
                        continue;
                    }
                    if (!line.isEmpty() && line.matches("[\\w.]+")) {
                        packageNames.add(line);
                    }
                }
            }
        } catch (IOException e) {
            // element-list is supplementary, ignore failure
        }
    }

    private String extractClassName(String label) {
        String cleaned = label.replaceAll("<[^>]+>", "").trim();
        if (cleaned.contains(".")) {
            String[] parts = cleaned.split("\\.");
            return parts[parts.length - 1];
        }
        return cleaned;
    }

    private String extractPackageFromUrl(String url, JavaVersion version) {
        try {
            if (url.startsWith("http")) {
                String baseUrl = version.getApiBaseUrl();
                String relative = url.substring(baseUrl.length());
                return extractPackageFromRelativePath(relative);
            }
            return extractPackageFromRelativePath(url);
        } catch (Exception e) {
            return "";
        }
    }

    private String extractPackageFromRelativePath(String relativePath) {
        String normalized = relativePath.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        if (lastSlash <= 0) {
            return "";
        }
        String path = normalized.substring(0, lastSlash);
        if (path.startsWith("module:")) {
            int slashIdx = path.indexOf('/');
            if (slashIdx >= 0) {
                path = path.substring(slashIdx + 1);
            }
        }
        return path.replace('/', '.');
    }

    private String detectType(String label, String html, int position) {
        String lower = label.toLowerCase();
        if (lower.contains("interface")) {
            return "interface";
        }
        if (lower.contains("enum")) {
            return "enum";
        }
        if (lower.contains("annotation")) {
            return "annotation";
        }

        int contextStart = Math.max(0, position - 200);
        int contextEnd = Math.min(html.length(), position + 200);
        String context = html.substring(contextStart, contextEnd).toLowerCase();

        if (context.contains("interface") && context.indexOf("interface") < context.indexOf(label.toLowerCase())) {
            return "interface";
        }

        return "class";
    }

    private String detectTypeFromCss(String cssClass, String label) {
        String lower = cssClass.toLowerCase();
        if (lower.contains("interface")) {
            return "interface";
        }
        if (lower.contains("enum")) {
            return "enum";
        }
        if (lower.contains("annotation") || lower.contains("annotationtype")) {
            return "annotation";
        }
        if (lower.contains("record")) {
            return "record";
        }
        return "class";
    }

    private String fetchPage(String urlStr) throws IOException {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(urlStr);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT);
            connection.setReadTimeout(READ_TIMEOUT);
            connection.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return null;
            }

            StringBuilder content = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }
            }
            return content.toString();
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    public static class ParseResult {

        private final List<ApiClass> classes;
        private final List<ApiPackage> packages;

        public ParseResult(List<ApiClass> classes, List<ApiPackage> packages) {
            this.classes = classes;
            this.packages = packages;
        }

        public List<ApiClass> getClasses() {
            return classes;
        }

        public List<ApiPackage> getPackages() {
            return packages;
        }
    }
}
