package com.voterdb.dao;

import com.voterdb.config.DBConnection;
import com.voterdb.model.PollingBooth;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for the polling_booths table.
 */
public class PollingBoothDAO {

    private static final String SELECT_WITH_CONSTITUENCY = """
        SELECT b.booth_id, b.booth_name, b.location, b.constituency_id, c.name AS constituency_name, b.capacity
        FROM polling_booths b
        INNER JOIN constituencies c ON b.constituency_id = c.constituency_id
        """;

    public int create(PollingBooth booth) throws SQLException {
        String sql = "INSERT INTO polling_booths (booth_name, location, constituency_id, capacity) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, booth.getBoothName());
            ps.setString(2, booth.getLocation());
            ps.setInt(3, booth.getConstituencyId());
            ps.setInt(4, booth.getCapacity());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    booth.setBoothId(id);
                    return id;
                }
            }
            throw new SQLException("Creating polling booth failed, no ID obtained.");
        }
    }

    public Optional<PollingBooth> findById(int id) throws SQLException {
        String sql = SELECT_WITH_CONSTITUENCY + " WHERE b.booth_id = ?";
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

    public List<PollingBooth> findAll() throws SQLException {
        String sql = SELECT_WITH_CONSTITUENCY + " ORDER BY b.booth_id";
        List<PollingBooth> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<PollingBooth> findByConstituency(int constituencyId) throws SQLException {
        String sql = SELECT_WITH_CONSTITUENCY + " WHERE b.constituency_id = ? ORDER BY b.booth_id";
        List<PollingBooth> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, constituencyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public int countAssignedVoters(int boothId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM voters WHERE booth_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, boothId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    public boolean update(PollingBooth booth) throws SQLException {
        String sql = """
            UPDATE polling_booths
            SET booth_name = ?, location = ?, constituency_id = ?, capacity = ?
            WHERE booth_id = ?
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, booth.getBoothName());
            ps.setString(2, booth.getLocation());
            ps.setInt(3, booth.getConstituencyId());
            ps.setInt(4, booth.getCapacity());
            ps.setInt(5, booth.getBoothId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a polling booth. Because voters.booth_id uses ON DELETE SET NULL,
     * voters assigned to this booth remain in the database with booth_id = NULL.
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM polling_booths WHERE booth_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private PollingBooth mapRow(ResultSet rs) throws SQLException {
        PollingBooth booth = new PollingBooth(
            rs.getInt("booth_id"),
            rs.getString("booth_name"),
            rs.getString("location"),
            rs.getInt("constituency_id"),
            rs.getInt("capacity")
        );
        booth.setConstituencyName(rs.getString("constituency_name"));
        return booth;
    }
}
