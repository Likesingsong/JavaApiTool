/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * ClassDao - API类数据访问对象
 * 提供类的批量插入、按版本/包前缀/全限定名查询及包管理功能。
 */
package com.javaapi.viewer.db;

import com.javaapi.viewer.model.ApiClass;
import com.javaapi.viewer.model.ApiPackage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClassDao {

    private final DatabaseManager dbManager;

    public ClassDao() {
        this.dbManager = DatabaseManager.getInstance();
    }

    public void batchInsert(List<ApiClass> classes) {
        String sql = "INSERT OR IGNORE INTO classes "
                + "(class_name, package_name, qualified_name, version, type, description, relative_url, deprecated) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            Connection conn = dbManager.getConnection();
            conn.setAutoCommit(false);
            for (ApiClass cls : classes) {
                pstmt.setString(1, cls.getClassName());
                pstmt.setString(2, cls.getPackageName());
                pstmt.setString(3, cls.getQualifiedName());
                pstmt.setString(4, cls.getVersion());
                pstmt.setString(5, cls.getType());
                pstmt.setString(6, cls.getDescription());
                pstmt.setString(7, cls.getRelativeUrl());
                pstmt.setInt(8, cls.isDeprecated() ? 1 : 0);
                pstmt.addBatch();
            }
            pstmt.executeBatch();
            conn.commit();
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to batch insert classes", e);
        }
    }

    public List<ApiClass> findByVersion(String version) {
        String sql = "SELECT * FROM classes WHERE version = ? ORDER BY qualified_name";
        List<ApiClass> result = new ArrayList<>();
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            pstmt.setString(1, version);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find classes by version", e);
        }
        return result;
    }

    public List<ApiClass> findByPackagePrefix(String packageName, String version) {
        String sql = "SELECT * FROM classes "
                + "WHERE (package_name = ? OR package_name LIKE ?) AND version = ? "
                + "ORDER BY package_name, class_name";
        List<ApiClass> result = new ArrayList<>();
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            pstmt.setString(1, packageName);
            pstmt.setString(2, packageName + ".%");
            pstmt.setString(3, version);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find classes by package prefix", e);
        }
        return result;
    }

    public ApiClass findByQualifiedName(String qualifiedName, String version) {
        String sql = "SELECT * FROM classes WHERE qualified_name = ? AND version = ?";
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            pstmt.setString(1, qualifiedName);
            pstmt.setString(2, version);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find class by qualified name", e);
        }
        return null;
    }

    public int countByVersion(String version) {
        String sql = "SELECT COUNT(*) FROM classes WHERE version = ?";
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            pstmt.setString(1, version);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count classes", e);
        }
        return 0;
    }

    public List<ApiClass> findAll(String version) {
        return findByVersion(version);
    }

    public void insertPackages(List<ApiPackage> packages) {
        String sql = "INSERT OR IGNORE INTO packages (package_name, version, description) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            Connection conn = dbManager.getConnection();
            conn.setAutoCommit(false);
            for (ApiPackage pkg : packages) {
                pstmt.setString(1, pkg.getPackageName());
                pstmt.setString(2, pkg.getVersion());
                pstmt.setString(3, pkg.getDescription());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
            conn.commit();
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert packages", e);
        }
    }

    public List<ApiPackage> findPackagesByVersion(String version) {
        String sql = "SELECT * FROM packages WHERE version = ? ORDER BY package_name";
        List<ApiPackage> result = new ArrayList<>();
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            pstmt.setString(1, version);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    ApiPackage pkg = new ApiPackage();
                    pkg.setId(rs.getInt("id"));
                    pkg.setPackageName(rs.getString("package_name"));
                    pkg.setVersion(rs.getString("version"));
                    pkg.setDescription(rs.getString("description"));
                    result.add(pkg);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find packages", e);
        }
        return result;
    }

    private ApiClass mapRow(ResultSet rs) throws SQLException {
        ApiClass cls = new ApiClass();
        cls.setId(rs.getInt("id"));
        cls.setClassName(rs.getString("class_name"));
        cls.setPackageName(rs.getString("package_name"));
        cls.setQualifiedName(rs.getString("qualified_name"));
        cls.setVersion(rs.getString("version"));
        cls.setType(rs.getString("type"));
        cls.setDescription(rs.getString("description"));
        cls.setRelativeUrl(rs.getString("relative_url"));
        cls.setDeprecated(rs.getInt("deprecated") == 1);
        return cls;
    }
}
