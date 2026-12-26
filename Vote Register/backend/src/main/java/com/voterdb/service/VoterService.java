package com.voterdb.service;

import com.voterdb.dao.ConstituencyDAO;
import com.voterdb.dao.PollingBoothDAO;
import com.voterdb.dao.VoterDAO;
import com.voterdb.model.Constituency;
import com.voterdb.model.PollingBooth;
import com.voterdb.model.Voter;
import com.voterdb.util.InputValidator;
import com.voterdb.util.ValidationException;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Service layer that enforces business rules (age >= 18, booth capacity,
 * constituency consistency, friendly FK/unique error messages) over DAOs.
 */
public class VoterService {

    private final ConstituencyDAO constituencyDAO;
    private final PollingBoothDAO boothDAO;
    private final VoterDAO voterDAO;

    public VoterService() {
        this(new ConstituencyDAO(), new PollingBoothDAO(), new VoterDAO());
    }

    public VoterService(ConstituencyDAO constituencyDAO, PollingBoothDAO boothDAO, VoterDAO voterDAO) {
        this.constituencyDAO = constituencyDAO;
        this.boothDAO = boothDAO;
        this.voterDAO = voterDAO;
    }

    // ========================================================================
    // Constituency Operations
    // ========================================================================

    public int addConstituency(String name, String district, String state) throws SQLException {
        InputValidator.requireNonBlank(name, "Constituency name");
        InputValidator.requireNonBlank(district, "District");
        InputValidator.requireNonBlank(state, "State");

        Constituency c = new Constituency(name.trim(), district.trim(), state.trim());
        try {
            return constituencyDAO.create(c);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new ValidationException("A constituency named '" + c.getName() + "' already exists.");
        }
    }

    public List<Constituency> getAllConstituencies() throws SQLException {
        return constituencyDAO.findAll();
    }

    public Optional<Constituency> getConstituencyById(int id) throws SQLException {
        return constituencyDAO.findById(id);
    }

    public void updateConstituency(Constituency constituency) throws SQLException {
        InputValidator.requireNonBlank(constituency.getName(), "Constituency name");
        InputValidator.requireNonBlank(constituency.getDistrict(), "District");
        InputValidator.requireNonBlank(constituency.getState(), "State");
        constituency.setName(constituency.getName().trim());
        constituency.setDistrict(constituency.getDistrict().trim());
        constituency.setState(constituency.getState().trim());

        try {
            if (!constituencyDAO.update(constituency)) {
                throw new ValidationException("Constituency ID " + constituency.getConstituencyId() + " not found.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new ValidationException("A constituency named '" + constituency.getName() + "' already exists.");
        }
    }

    public void deleteConstituency(int constituencyId) throws SQLException {
        try {
            if (!constituencyDAO.delete(constituencyId)) {
                throw new ValidationException("Constituency ID " + constituencyId + " not found.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new ValidationException(
                "Cannot delete constituency ID " + constituencyId +
                " because polling booths or voters still belong to it (ON DELETE RESTRICT)."
            );
        }
    }

    // ========================================================================
    // Polling Booth Operations
    // ========================================================================

    public int addPollingBooth(String boothName, String location, int constituencyId, int capacity) throws SQLException {
        InputValidator.requireNonBlank(boothName, "Booth name");
        InputValidator.requireNonBlank(location, "Location");
        if (capacity <= 0) {
            throw new ValidationException("Booth capacity must be a positive number.");
        }
        ensureConstituencyExists(constituencyId);

        PollingBooth booth = new PollingBooth(boothName.trim(), location.trim(), constituencyId, capacity);
        return boothDAO.create(booth);
    }

    public List<PollingBooth> getAllPollingBooths() throws SQLException {
        return boothDAO.findAll();
    }

    public List<PollingBooth> getBoothsByConstituency(int constituencyId) throws SQLException {
        return boothDAO.findByConstituency(constituencyId);
    }

    public Optional<PollingBooth> getPollingBoothById(int id) throws SQLException {
        return boothDAO.findById(id);
    }

    public void updatePollingBooth(PollingBooth booth) throws SQLException {
        InputValidator.requireNonBlank(booth.getBoothName(), "Booth name");
        InputValidator.requireNonBlank(booth.getLocation(), "Location");
        if (booth.getCapacity() <= 0) {
            throw new ValidationException("Booth capacity must be a positive number.");
        }
        ensureConstituencyExists(booth.getConstituencyId());

        int assigned = boothDAO.countAssignedVoters(booth.getBoothId());
        if (booth.getCapacity() < assigned) {
            throw new ValidationException(
                "Capacity cannot be less than currently assigned voters (" + assigned + ")."
            );
        }

        booth.setBoothName(booth.getBoothName().trim());
        booth.setLocation(booth.getLocation().trim());
        if (!boothDAO.update(booth)) {
            throw new ValidationException("Polling booth ID " + booth.getBoothId() + " not found.");
        }
    }

    /**
     * Deletes a booth; assigned voters automatically have booth_id set to NULL.
     * Returns the number of voters that became unassigned.
     */
    public int deletePollingBooth(int boothId) throws SQLException {
        int affectedVoters = boothDAO.countAssignedVoters(boothId);
        if (!boothDAO.delete(boothId)) {
            throw new ValidationException("Polling booth ID " + boothId + " not found.");
        }
        return affectedVoters;
    }

    // ========================================================================
    // Voter Operations
    // ========================================================================

    public int registerVoter(Voter voter) throws SQLException {
        normalizeAndValidateVoter(voter, null);
        try {
            return voterDAO.create(voter);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new ValidationException("Voter Card Number '" + voter.getVoterCardNo() + "' is already registered.");
        }
    }

    public void updateVoter(Voter voter) throws SQLException {
        Voter existing = voterDAO.findById(voter.getVoterId())
            .orElseThrow(() -> new ValidationException("Voter ID " + voter.getVoterId() + " not found."));

        normalizeAndValidateVoter(voter, existing);
        try {
            if (!voterDAO.update(voter)) {
                throw new ValidationException("Voter ID " + voter.getVoterId() + " not found.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new ValidationException("Voter Card Number '" + voter.getVoterCardNo() + "' is already registered.");
        }
    }

    public void setVoterStatus(int voterId, String status) throws SQLException {
        String normalized = InputValidator.normalizeStatus(status);
        if (!voterDAO.updateStatus(voterId, normalized)) {
            throw new ValidationException("Voter ID " + voterId + " not found.");
        }
    }

    public void deleteVoter(int voterId) throws SQLException {
        if (!voterDAO.delete(voterId)) {
            throw new ValidationException("Voter ID " + voterId + " not found.");
        }
    }

    public Optional<Voter> getVoterById(int voterId) throws SQLException {
        return voterDAO.findById(voterId);
    }

    public Optional<Voter> getVoterByCardNo(String cardNo) throws SQLException {
        InputValidator.requireNonBlank(cardNo, "Voter Card Number");
        return voterDAO.findByCardNo(cardNo.trim().toUpperCase());
    }

    public List<Voter> getAllVoters() throws SQLException {
        return voterDAO.findAll();
    }

    public List<Voter> searchVoters(String keyword) throws SQLException {
        InputValidator.requireNonBlank(keyword, "Search keyword");
        return voterDAO.search(keyword.trim());
    }

    public List<Voter> getVotersByConstituency(int constituencyId) throws SQLException {
        return voterDAO.findByConstituency(constituencyId);
    }

    public List<Voter> getVotersByBooth(int boothId) throws SQLException {
        return voterDAO.findByBooth(boothId);
    }

    public List<Voter> getUnassignedBoothVoters() throws SQLException {
        return voterDAO.findUnassignedBoothVoters();
    }

    public List<Voter> getVotersByStatus(String status) throws SQLException {
        return voterDAO.findByStatus(InputValidator.normalizeStatus(status));
    }

    // ========================================================================
    // Reports
    // ========================================================================

    public List<VoterDAO.ConstituencyReportRow> getConstituencyReport() throws SQLException {
        return voterDAO.getConstituencyReport();
    }

    public List<VoterDAO.BoothReportRow> getBoothUtilizationReport() throws SQLException {
        return voterDAO.getBoothUtilizationReport();
    }

    public Map<String, Integer> getGenderBreakdown() throws SQLException {
        return voterDAO.countByGender();
    }

    public Map<String, Integer> getStatusBreakdown() throws SQLException {
        return voterDAO.countByStatus();
    }

    // ========================================================================
    // Internal Helpers
    // ========================================================================

    private void ensureConstituencyExists(int constituencyId) throws SQLException {
        if (constituencyDAO.findById(constituencyId).isEmpty()) {
            throw new ValidationException("Constituency ID " + constituencyId + " does not exist.");
        }
    }

    private void normalizeAndValidateVoter(Voter voter, Voter existing) throws SQLException {
        voter.setVoterCardNo(InputValidator.normalizeCardNo(voter.getVoterCardNo()));
        InputValidator.requireNonBlank(voter.getFullName(), "Full name");
        voter.setFullName(voter.getFullName().trim());
        InputValidator.validateAge18OrOlder(voter.getDob());
        voter.setGender(InputValidator.normalizeGender(voter.getGender()));
        InputValidator.requireNonBlank(voter.getAddress(), "Address");
        voter.setAddress(voter.getAddress().trim());
        voter.setPhone(InputValidator.normalizePhone(voter.getPhone()));
        voter.setStatus(InputValidator.normalizeStatus(voter.getStatus()));

        ensureConstituencyExists(voter.getConstituencyId());

        Integer boothId = voter.getBoothId();
        if (boothId != null) {
            PollingBooth booth = boothDAO.findById(boothId)
                .orElseThrow(() -> new ValidationException("Polling booth ID " + boothId + " does not exist."));

            if (booth.getConstituencyId() != voter.getConstituencyId()) {
                throw new ValidationException(
                    "Booth '" + booth.getBoothName() + "' belongs to constituency ID " +
                    booth.getConstituencyId() + ", not constituency ID " + voter.getConstituencyId() + "."
                );
            }

            boolean movingIntoBooth = (existing == null) || !Objects.equals(existing.getBoothId(), boothId);
            if (movingIntoBooth) {
                int assigned = boothDAO.countAssignedVoters(boothId);
                if (assigned >= booth.getCapacity()) {
                    throw new ValidationException(
                        "Booth '" + booth.getBoothName() + "' is at full capacity (" + booth.getCapacity() + ")."
                    );
                }
            }
        }
    }
}
