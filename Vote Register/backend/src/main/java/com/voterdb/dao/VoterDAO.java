package com.voterdb.dao;

import com.voterdb.config.DBConnection;
import com.voterdb.model.Voter;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC Data Access Object for the voters table and summary reports.
 */
public class VoterDAO {

    /** Projection record for constituency voter statistics. */
    public record ConstituencyReportRow(int constituencyId, String name, int totalVoters, int activeVoters, int inactiveVoters) { }

    /** Projection record for polling booth utilization statistics. */
    public record BoothReportRow(int boothId, String boothName, String constituencyName, int capacity, int assignedVoters) { }

    private static final String SELECT_WITH_DETAILS = """
        SELECT v.voter_id, v.voter_card_no, v.full_name, v.dob, v.gender, v.address, v.phone,
               v.constituency_id, c.name AS constituency_name,
               v.booth_id, b.booth_name AS booth_name,
               v.registered_on, v.status
        FROM voters v
        INNER JOIN constituencies c ON v.constituency_id = c.constituency_id
        LEFT JOIN polling_booths b ON v.booth_id = b.booth_id
        """;

    public int create(Voter voter) throws SQLException {
        String sql = """
            INSERT INTO voters (voter_card_no, full_name, dob, gender, address, phone,
                                constituency_id, booth_id, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, voter.getVoterCardNo());
            ps.setString(2, voter.getFullName());
            ps.setDate(3, Date.valueOf(voter.getDob()));
            ps.setString(4, voter.getGender());
            ps.setString(5, voter.getAddress());
            if (voter.getPhone() == null || voter.getPhone().isBlank()) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, voter.getPhone());
            }
            ps.setInt(7, voter.getConstituencyId());
            if (voter.getBoothId() == null) {
                ps.setNull(8, Types.INTEGER);
            } else {
                ps.setInt(8, voter.getBoothId());
            }
            ps.setString(9, voter.getStatus());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    voter.setVoterId(id);
                    return id;
                }
            }
            throw new SQLException("Creating voter failed, no ID obtained.");
        }
    }

    public Optional<Voter> findById(int id) throws SQLException {
        String sql = SELECT_WITH_DETAILS + " WHERE v.voter_id = ?";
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

    public Optional<Voter> findByCardNo(String cardNo) throws SQLException {
        String sql = SELECT_WITH_DETAILS + " WHERE v.voter_card_no = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cardNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<Voter> findAll() throws SQLException {
        String sql = SELECT_WITH_DETAILS + " ORDER BY v.voter_id";
        List<Voter> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Voter> search(String keyword) throws SQLException {
        String sql = SELECT_WITH_DETAILS + " WHERE v.full_name LIKE ? OR v.voter_card_no LIKE ? ORDER BY v.voter_id";
        String like = "%" + keyword + "%";
        List<Voter> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Voter> findByConstituency(int constituencyId) throws SQLException {
        String sql = SELECT_WITH_DETAILS + " WHERE v.constituency_id = ? ORDER BY v.voter_id";
        return queryBySingleInt(sql, constituencyId);
    }

    public List<Voter> findByBooth(int boothId) throws SQLException {
        String sql = SELECT_WITH_DETAILS + " WHERE v.booth_id = ? ORDER BY v.voter_id";
        return queryBySingleInt(sql, boothId);
    }

    public List<Voter> findUnassignedBoothVoters() throws SQLException {
        String sql = SELECT_WITH_DETAILS + " WHERE v.booth_id IS NULL ORDER BY v.voter_id";
        List<Voter> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Voter> findByStatus(String status) throws SQLException {
        String sql = SELECT_WITH_DETAILS + " WHERE v.status = ? ORDER BY v.voter_id";
        List<Voter> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean update(Voter voter) throws SQLException {
        String sql = """
            UPDATE voters
            SET voter_card_no = ?, full_name = ?, dob = ?, gender = ?, address = ?,
                phone = ?, constituency_id = ?, booth_id = ?, status = ?
            WHERE voter_id = ?
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, voter.getVoterCardNo());
            ps.setString(2, voter.getFullName());
            ps.setDate(3, Date.valueOf(voter.getDob()));
            ps.setString(4, voter.getGender());
            ps.setString(5, voter.getAddress());
            if (voter.getPhone() == null || voter.getPhone().isBlank()) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, voter.getPhone());
            }
            ps.setInt(7, voter.getConstituencyId());
            if (voter.getBoothId() == null) {
                ps.setNull(8, Types.INTEGER);
            } else {
                ps.setInt(8, voter.getBoothId());
            }
            ps.setString(9, voter.getStatus());
            ps.setInt(10, voter.getVoterId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(int voterId, String status) throws SQLException {
        String sql = "UPDATE voters SET status = ? WHERE voter_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, voterId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int voterId) throws SQLException {
        String sql = "DELETE FROM voters WHERE voter_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, voterId);
            return ps.executeUpdate() > 0;
        }
    }

    public List<ConstituencyReportRow> getConstituencyReport() throws SQLException {
        String sql = """
            SELECT c.constituency_id, c.name,
                   COUNT(v.voter_id) AS total_voters,
                   SUM(CASE WHEN v.status = 'Active' THEN 1 ELSE 0 END) AS active_voters,
                   SUM(CASE WHEN v.status = 'Inactive' THEN 1 ELSE 0 END) AS inactive_voters
            FROM constituencies c
            LEFT JOIN voters v ON c.constituency_id = v.constituency_id
            GROUP BY c.constituency_id, c.name
            ORDER BY c.constituency_id
            """;
        List<ConstituencyReportRow> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new ConstituencyReportRow(
                    rs.getInt("constituency_id"),
                    rs.getString("name"),
                    rs.getInt("total_voters"),
                    rs.getInt("active_voters"),
                    rs.getInt("inactive_voters")
                ));
            }
        }
        return rows;
    }

    public List<BoothReportRow> getBoothUtilizationReport() throws SQLException {
        String sql = """
            SELECT b.booth_id, b.booth_name, c.name AS constituency_name, b.capacity,
                   COUNT(v.voter_id) AS assigned_voters
            FROM polling_booths b
            INNER JOIN constituencies c ON b.constituency_id = c.constituency_id
            LEFT JOIN voters v ON b.booth_id = v.booth_id
            GROUP BY b.booth_id, b.booth_name, c.name, b.capacity
            ORDER BY b.booth_id
            """;
        List<BoothReportRow> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new BoothReportRow(
                    rs.getInt("booth_id"),
                    rs.getString("booth_name"),
                    rs.getString("constituency_name"),
                    rs.getInt("capacity"),
                    rs.getInt("assigned_voters")
                ));
            }
        }
        return rows;
    }

    public Map<String, Integer> countByGender() throws SQLException {
        String sql = "SELECT gender, COUNT(*) AS cnt FROM voters GROUP BY gender ORDER BY gender";
        Map<String, Integer> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("gender"), rs.getInt("cnt"));
            }
        }
        return counts;
    }

    public Map<String, Integer> countByStatus() throws SQLException {
        String sql = "SELECT status, COUNT(*) AS cnt FROM voters GROUP BY status ORDER BY status";
        Map<String, Integer> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("status"), rs.getInt("cnt"));
            }
        }
        return counts;
    }

    private List<Voter> queryBySingleInt(String sql, int value) throws SQLException {
        List<Voter> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private Voter mapRow(ResultSet rs) throws SQLException {
        Voter voter = new Voter();
        voter.setVoterId(rs.getInt("voter_id"));
        voter.setVoterCardNo(rs.getString("voter_card_no"));
        voter.setFullName(rs.getString("full_name"));
        Date dobSql = rs.getDate("dob");
        if (dobSql != null) {
            voter.setDob(dobSql.toLocalDate());
        }
        voter.setGender(rs.getString("gender"));
        voter.setAddress(rs.getString("address"));
        voter.setPhone(rs.getString("phone"));
        voter.setConstituencyId(rs.getInt("constituency_id"));
        voter.setConstituencyName(rs.getString("constituency_name"));
        int boothId = rs.getInt("booth_id");
        voter.setBoothId(rs.wasNull() ? null : boothId);
        voter.setBoothName(rs.getString("booth_name"));
        Date regSql = rs.getDate("registered_on");
        if (regSql != null) {
            voter.setRegisteredOn(regSql.toLocalDate());
        }
        voter.setStatus(rs.getString("status"));
        return voter;
    }
}
