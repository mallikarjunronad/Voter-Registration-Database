package com.voterdb.dao;

import com.voterdb.config.DBConnection;
import com.voterdb.model.Constituency;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for the constituencies table.
 */
public class ConstituencyDAO {

    public int create(Constituency constituency) throws SQLException {
        String sql = "INSERT INTO constituencies (name, district, state) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, constituency.getName());
            ps.setString(2, constituency.getDistrict());
            ps.setString(3, constituency.getState());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    constituency.setConstituencyId(id);
                    return id;
                }
            }
            throw new SQLException("Creating constituency failed, no ID obtained.");
        }
    }

    public Optional<Constituency> findById(int id) throws SQLException {
        String sql = "SELECT constituency_id, name, district, state FROM constituencies WHERE constituency_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<Constituency> findAll() throws SQLException {
        String sql = "SELECT constituency_id, name, district, state FROM constituencies ORDER BY constituency_id";
        List<Constituency> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public boolean update(Constituency constituency) throws SQLException {
        String sql = "UPDATE constituencies SET name = ?, district = ?, state = ? WHERE constituency_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, constituency.getName());
            ps.setString(2, constituency.getDistrict());
            ps.setString(3, constituency.getState());
            ps.setInt(4, constituency.getConstituencyId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a constituency. Will throw SQLIntegrityConstraintViolationException
     * if polling booths or voters still reference it (ON DELETE RESTRICT).
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM constituencies WHERE constituency_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private Constituency mapRow(ResultSet rs) throws SQLException {
        return new Constituency(
            rs.getInt("constituency_id"),
            rs.getString("name"),
            rs.getString("district"),
            rs.getString("state")
        );
    }
}
