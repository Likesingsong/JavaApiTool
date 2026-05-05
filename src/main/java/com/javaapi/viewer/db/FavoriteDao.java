/**
 * Copyright (c) 2026 cloud_code. All rights reserved.
 *
 * FavoriteDao - 收藏数据访问对象
 * 提供收藏的增删查功能。
 */
package com.javaapi.viewer.db;

import com.javaapi.viewer.model.FavoriteItem;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class FavoriteDao {

    private final DatabaseManager dbManager;

    public FavoriteDao() {
        this.dbManager = DatabaseManager.getInstance();
    }

    public void addFavorite(String qualifiedName, String version, String groupName) {
        String sql = "INSERT OR IGNORE INTO favorites "
                + "(qualified_name, version, group_name, created_at) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            pstmt.setString(1, qualifiedName);
            pstmt.setString(2, version);
            pstmt.setString(3, groupName);
            pstmt.setLong(4, System.currentTimeMillis());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to add favorite", e);
        }
    }

    public void removeFavorite(String qualifiedName, String version) {
        String sql = "DELETE FROM favorites WHERE qualified_name = ? AND version = ?";
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            pstmt.setString(1, qualifiedName);
            pstmt.setString(2, version);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to remove favorite", e);
        }
    }

    public boolean isFavorite(String qualifiedName, String version) {
        String sql = "SELECT COUNT(*) FROM favorites WHERE qualified_name = ? AND version = ?";
        try (PreparedStatement pstmt = dbManager.getConnection().prepareStatement(sql)) {
            pstmt.setString(1, qualifiedName);
            pstmt.setString(2, version);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check favorite", e);
        }
        return false;
    }

    public List<FavoriteItem> findAll() {
        String sql = "SELECT * FROM favorites ORDER BY group_name, created_at DESC";
        List<FavoriteItem> result = new ArrayList<>();
        try (Statement stmt = dbManager.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find favorites", e);
        }
        return result;
    }

    private FavoriteItem mapRow(ResultSet rs) throws SQLException {
        FavoriteItem item = new FavoriteItem();
        item.setId(rs.getInt("id"));
        item.setQualifiedName(rs.getString("qualified_name"));
        item.setVersion(rs.getString("version"));
        item.setGroupName(rs.getString("group_name"));
        item.setCreatedAt(rs.getLong("created_at"));
        return item;
    }
}
