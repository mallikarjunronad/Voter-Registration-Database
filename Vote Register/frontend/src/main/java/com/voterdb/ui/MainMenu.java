package com.voterdb.ui;

import com.voterdb.config.DBConnection;
import com.voterdb.dao.VoterDAO;
import com.voterdb.model.Constituency;
import com.voterdb.model.PollingBooth;
import com.voterdb.model.Voter;
import com.voterdb.service.VoterService;
import com.voterdb.util.ValidationException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

/**
 * Console-based menu application (frontend) for the Voter Registration Database.
 * Delegates all persistence and business validation to the backend VoterService.
 */
public class MainMenu {

    private final VoterService service;
    private final Scanner scanner;

    public MainMenu() {
        this.service = new VoterService();
        this.scanner = new Scanner(System.in);
    }

    public static void main(String[] args) {
        new MainMenu().start();
    }

    public void start() {
        ConsoleHelper.printHeader("VOTER REGISTRATION DATABASE (voter_db)");
        System.out.println("  Government & Public Services | Java 17+ JDBC Demo");
        System.out.println("  Configured URL: " + DBConnection.getUrl());

        if (DBConnection.testConnection()) {
            System.out.println("  [OK] Connected to MySQL database successfully.");
        } else {
            System.out.println("  [!] Warning: Could not connect to MySQL right now.");
            System.out.println("      Check MySQL service, schema.sql, and db.properties (or DB_URL/DB_USER/DB_PASSWORD).");
        }

        boolean running = true;
        while (running) {
            ConsoleHelper.printHeader("MAIN MENU");
            System.out.println("  1. Manage Constituencies");
            System.out.println("  2. Manage Polling Booths");
            System.out.println("  3. Manage Voters");
            System.out.println("  4. Reports & Statistics");
            System.out.println("  5. Test Database Connection");
            System.out.println("  0. Exit");

            int choice = ConsoleHelper.readInt(scanner, "\nEnter choice: ");
            try {
                switch (choice) {
                    case 1 -> constituencyMenu();
                    case 2 -> boothMenu();
                    case 3 -> voterMenu();
                    case 4 -> reportsMenu();
                    case 5 -> checkConnection();
                    case 0 -> {
                        running = false;
                        System.out.println("\nExiting Voter Registration Database. Goodbye!");
                    }
                    default -> System.out.println("  [!] Invalid option. Choose between 0 and 5.");
                }
            } catch (ValidationException e) {
                System.out.println("  [Validation Error] " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("  [Database Error] " + e.getMessage());
            }
        }
        scanner.close();
    }

    private void checkConnection() {
        if (DBConnection.testConnection()) {
            System.out.println("  [OK] Connection active: " + DBConnection.getUrl());
        } else {
            System.out.println("  [FAIL] Unable to connect to: " + DBConnection.getUrl());
            System.out.println("  Verify MySQL 8 is running and credentials in db.properties are correct.");
        }
    }

    // ========================================================================
    // 1. Constituencies Menu
    // ========================================================================

    private void constituencyMenu() throws SQLException {
        while (true) {
            ConsoleHelper.printHeader("CONSTITUENCY MANAGEMENT");
            System.out.println("  1. View All Constituencies");
            System.out.println("  2. Add New Constituency");
            System.out.println("  3. Update Constituency");
            System.out.println("  4. Delete Constituency (ON DELETE RESTRICT demo)");
            System.out.println("  0. Back to Main Menu");

            int choice = ConsoleHelper.readInt(scanner, "\nEnter choice: ");
            try {
                switch (choice) {
                    case 1 -> listConstituencies();
                    case 2 -> addConstituency();
                    case 3 -> updateConstituency();
                    case 4 -> deleteConstituency();
                    case 0 -> { return; }
                    default -> System.out.println("  [!] Invalid option.");
                }
            } catch (ValidationException e) {
                System.out.println("  [Validation Error] " + e.getMessage());
            }
        }
    }

    private void listConstituencies() throws SQLException {
        List<Constituency> list = service.getAllConstituencies();
        if (list.isEmpty()) {
            System.out.println("  No constituencies found.");
            return;
        }
        System.out.println();
        System.out.printf("%-5s %-28s %-20s %-18s%n", "ID", "Name", "District", "State");
        ConsoleHelper.printLine(74);
        for (Constituency c : list) {
            System.out.printf("%-5d %-28s %-20s %-18s%n",
                c.getConstituencyId(),
                ConsoleHelper.truncate(c.getName(), 27),
                ConsoleHelper.truncate(c.getDistrict(), 19),
                ConsoleHelper.truncate(c.getState(), 17));
        }
    }

    private void addConstituency() throws SQLException {
        String name = ConsoleHelper.readRequiredString(scanner, "Constituency name: ");
        String district = ConsoleHelper.readRequiredString(scanner, "District: ");
        String state = ConsoleHelper.readRequiredString(scanner, "State: ");
        int id = service.addConstituency(name, district, state);
        System.out.println("  [OK] Constituency added with ID: " + id);
    }

    private void updateConstituency() throws SQLException {
        listConstituencies();
        int id = ConsoleHelper.readInt(scanner, "\nEnter Constituency ID to update: ");
        Optional<Constituency> existingOpt = service.getConstituencyById(id);
        if (existingOpt.isEmpty()) {
            System.out.println("  [!] Constituency ID " + id + " not found.");
            return;
        }
        Constituency c = existingOpt.get();
        System.out.println("  (Press Enter to keep current value)");
        c.setName(ConsoleHelper.readOptionalWithDefault(scanner, "Name", c.getName()));
        c.setDistrict(ConsoleHelper.readOptionalWithDefault(scanner, "District", c.getDistrict()));
        c.setState(ConsoleHelper.readOptionalWithDefault(scanner, "State", c.getState()));
        service.updateConstituency(c);
        System.out.println("  [OK] Constituency updated.");
    }

    private void deleteConstituency() throws SQLException {
        listConstituencies();
        int id = ConsoleHelper.readInt(scanner, "\nEnter Constituency ID to delete: ");
        if (ConsoleHelper.confirm(scanner, "Are you sure you want to delete Constituency ID " + id + "?")) {
            service.deleteConstituency(id);
            System.out.println("  [OK] Constituency deleted.");
        }
    }

    // ========================================================================
    // 2. Polling Booths Menu
    // ========================================================================

    private void boothMenu() throws SQLException {
        while (true) {
            ConsoleHelper.printHeader("POLLING BOOTH MANAGEMENT");
            System.out.println("  1. View All Polling Booths");
            System.out.println("  2. View Booths by Constituency");
            System.out.println("  3. Add New Polling Booth");
            System.out.println("  4. Update Polling Booth");
            System.out.println("  5. Delete Polling Booth (ON DELETE SET NULL demo)");
            System.out.println("  0. Back to Main Menu");

            int choice = ConsoleHelper.readInt(scanner, "\nEnter choice: ");
            try {
                switch (choice) {
                    case 1 -> listBooths(service.getAllPollingBooths());
                    case 2 -> {
                        listConstituencies();
                        int cid = ConsoleHelper.readInt(scanner, "\nEnter Constituency ID: ");
                        listBooths(service.getBoothsByConstituency(cid));
                    }
                    case 3 -> addBooth();
                    case 4 -> updateBooth();
                    case 5 -> deleteBooth();
                    case 0 -> { return; }
                    default -> System.out.println("  [!] Invalid option.");
                }
            } catch (ValidationException e) {
                System.out.println("  [Validation Error] " + e.getMessage());
            }
        }
    }

    private void listBooths(List<PollingBooth> booths) {
        if (booths.isEmpty()) {
            System.out.println("  No polling booths found.");
            return;
        }
        System.out.println();
        System.out.printf("%-5s %-28s %-26s %-22s %-8s%n", "ID", "Booth Name", "Location", "Constituency", "Capacity");
        ConsoleHelper.printLine(93);
        for (PollingBooth b : booths) {
            System.out.printf("%-5d %-28s %-26s %-22s %-8d%n",
                b.getBoothId(),
                ConsoleHelper.truncate(b.getBoothName(), 27),
                ConsoleHelper.truncate(b.getLocation(), 25),
                ConsoleHelper.truncate(b.getConstituencyName(), 21),
                b.getCapacity());
        }
    }

    private void addBooth() throws SQLException {
        listConstituencies();
        int constituencyId = ConsoleHelper.readInt(scanner, "\nConstituency ID: ");
        String name = ConsoleHelper.readRequiredString(scanner, "Booth name: ");
        String location = ConsoleHelper.readRequiredString(scanner, "Location: ");
        int capacity = ConsoleHelper.readInt(scanner, "Capacity: ");
        int id = service.addPollingBooth(name, location, constituencyId, capacity);
        System.out.println("  [OK] Polling booth added with ID: " + id);
    }

    private void updateBooth() throws SQLException {
        listBooths(service.getAllPollingBooths());
        int id = ConsoleHelper.readInt(scanner, "\nEnter Booth ID to update: ");
        Optional<PollingBooth> existingOpt = service.getPollingBoothById(id);
        if (existingOpt.isEmpty()) {
            System.out.println("  [!] Booth ID " + id + " not found.");
            return;
        }
        PollingBooth b = existingOpt.get();
        System.out.println("  (Press Enter to keep current value)");
        b.setBoothName(ConsoleHelper.readOptionalWithDefault(scanner, "Booth name", b.getBoothName()));
        b.setLocation(ConsoleHelper.readOptionalWithDefault(scanner, "Location", b.getLocation()));
        Integer newConst = ConsoleHelper.readOptionalInt(scanner, "Constituency ID [" + b.getConstituencyId() + "]: ");
        if (newConst != null) {
            b.setConstituencyId(newConst);
        }
        Integer newCap = ConsoleHelper.readOptionalInt(scanner, "Capacity [" + b.getCapacity() + "]: ");
        if (newCap != null) {
            b.setCapacity(newCap);
        }
        service.updatePollingBooth(b);
        System.out.println("  [OK] Polling booth updated.");
    }

    private void deleteBooth() throws SQLException {
        listBooths(service.getAllPollingBooths());
        int id = ConsoleHelper.readInt(scanner, "\nEnter Booth ID to delete: ");
        if (ConsoleHelper.confirm(scanner, "Delete Booth ID " + id + "? Assigned voters will have booth set to NULL.")) {
            int unassignedCount = service.deletePollingBooth(id);
            System.out.println("  [OK] Polling booth deleted. " + unassignedCount + " voter(s) now have no assigned booth (NULL).");
        }
    }

    // ========================================================================
    // 3. Voters Menu
    // ========================================================================

    private void voterMenu() throws SQLException {
        while (true) {
            ConsoleHelper.printHeader("VOTER MANAGEMENT");
            System.out.println("  1. Register New Voter (18+ verified)");
            System.out.println("  2. View All Voters");
            System.out.println("  3. Search Voter (by Name or Card No)");
            System.out.println("  4. Filter by Constituency");
            System.out.println("  5. Filter by Polling Booth");
            System.out.println("  6. Filter by Status (Active / Inactive)");
            System.out.println("  7. View Voters Without Assigned Booth (NULL booth_id)");
            System.out.println("  8. Update Voter Details");
            System.out.println("  9. Update Voter Status (Active / Inactive)");
            System.out.println(" 10. Delete Voter");
            System.out.println("  0. Back to Main Menu");

            int choice = ConsoleHelper.readInt(scanner, "\nEnter choice: ");
            try {
                switch (choice) {
                    case 1 -> registerVoter();
                    case 2 -> listVoters(service.getAllVoters());
                    case 3 -> searchVoters();
                    case 4 -> {
                        listConstituencies();
                        int cid = ConsoleHelper.readInt(scanner, "\nEnter Constituency ID: ");
                        listVoters(service.getVotersByConstituency(cid));
                    }
                    case 5 -> {
                        listBooths(service.getAllPollingBooths());
                        int bid = ConsoleHelper.readInt(scanner, "\nEnter Booth ID: ");
                        listVoters(service.getVotersByBooth(bid));
                    }
                    case 6 -> {
                        String status = ConsoleHelper.readRequiredString(scanner, "Status (Active/Inactive): ");
                        listVoters(service.getVotersByStatus(status));
                    }
                    case 7 -> listVoters(service.getUnassignedBoothVoters());
                    case 8 -> updateVoter();
                    case 9 -> toggleVoterStatus();
                    case 10 -> deleteVoter();
                    case 0 -> { return; }
                    default -> System.out.println("  [!] Invalid option.");
                }
            } catch (ValidationException e) {
                System.out.println("  [Validation Error] " + e.getMessage());
            }
        }
    }

    private void listVoters(List<Voter> voters) {
        if (voters.isEmpty()) {
            System.out.println("  No voters found.");
            return;
        }
        System.out.println();
        System.out.printf("%-4s %-13s %-19s %-4s %-7s %-12s %-18s %-20s %-9s%n",
            "ID", "Card No", "Full Name", "Age", "Gender", "Phone", "Constituency", "Booth", "Status");
        ConsoleHelper.printLine(112);
        for (Voter v : voters) {
            System.out.printf("%-4d %-13s %-19s %-4d %-7s %-12s %-18s %-20s %-9s%n",
                v.getVoterId(),
                ConsoleHelper.truncate(v.getVoterCardNo(), 12),
                ConsoleHelper.truncate(v.getFullName(), 18),
                v.getAge(),
                ConsoleHelper.truncate(v.getGender(), 6),
                ConsoleHelper.truncate(v.getPhone() == null ? "-" : v.getPhone(), 11),
                ConsoleHelper.truncate(v.getConstituencyName(), 17),
                ConsoleHelper.truncate(v.getBoothName() == null ? "(Unassigned)" : v.getBoothName(), 19),
                v.getStatus());
        }
        System.out.println("  Total shown: " + voters.size());
    }

    private void registerVoter() throws SQLException {
        String cardNo = ConsoleHelper.readRequiredString(scanner, "Voter Card No (e.g., IND-KA-1011): ");
        String fullName = ConsoleHelper.readRequiredString(scanner, "Full Name: ");
        LocalDate dob = ConsoleHelper.readDate(scanner, "Date of Birth");
        String gender = ConsoleHelper.readRequiredString(scanner, "Gender (Male/Female/Other): ");
        String address = ConsoleHelper.readRequiredString(scanner, "Address: ");
        String phone = ConsoleHelper.readLine(scanner, "Phone (10-15 digits, optional): ");

        listConstituencies();
        int constituencyId = ConsoleHelper.readInt(scanner, "\nConstituency ID: ");

        List<PollingBooth> booths = service.getBoothsByConstituency(constituencyId);
        Integer boothId = null;
        if (!booths.isEmpty()) {
            listBooths(booths);
            boothId = ConsoleHelper.readOptionalInt(scanner, "\nBooth ID (press Enter to leave unassigned): ");
        } else {
            System.out.println("  (No booths exist in this constituency yet; voter will be unassigned.)");
        }

        String status = ConsoleHelper.readLine(scanner, "Status (Active/Inactive, default Active): ");

        Voter voter = new Voter(cardNo, fullName, dob, gender, address, phone, constituencyId, boothId, status);
        int id = service.registerVoter(voter);
        System.out.println("  [OK] Voter registered successfully with ID: " + id + " (Age: " + voter.getAge() + ")");
    }

    private void searchVoters() throws SQLException {
        String keyword = ConsoleHelper.readRequiredString(scanner, "Enter name or voter card keyword: ");
        listVoters(service.searchVoters(keyword));
    }

    private void updateVoter() throws SQLException {
        listVoters(service.getAllVoters());
        int id = ConsoleHelper.readInt(scanner, "\nEnter Voter ID to update: ");
        Optional<Voter> existingOpt = service.getVoterById(id);
        if (existingOpt.isEmpty()) {
            System.out.println("  [!] Voter ID " + id + " not found.");
            return;
        }
        Voter v = existingOpt.get();
        System.out.println("  (Press Enter to keep current value)");
        v.setVoterCardNo(ConsoleHelper.readOptionalWithDefault(scanner, "Voter Card No", v.getVoterCardNo()));
        v.setFullName(ConsoleHelper.readOptionalWithDefault(scanner, "Full Name", v.getFullName()));
        v.setDob(ConsoleHelper.readOptionalDate(scanner, "DOB", v.getDob()));
        v.setGender(ConsoleHelper.readOptionalWithDefault(scanner, "Gender", v.getGender()));
        v.setAddress(ConsoleHelper.readOptionalWithDefault(scanner, "Address", v.getAddress()));
        v.setPhone(ConsoleHelper.readOptionalWithDefault(scanner, "Phone", v.getPhone()));

        listConstituencies();
        Integer newConst = ConsoleHelper.readOptionalInt(scanner, "Constituency ID [" + v.getConstituencyId() + "]: ");
        if (newConst != null) {
            v.setConstituencyId(newConst);
        }

        List<PollingBooth> booths = service.getBoothsByConstituency(v.getConstituencyId());
        listBooths(booths);
        String boothInput = ConsoleHelper.readLine(
            scanner,
            "Booth ID [" + (v.getBoothId() == null ? "NULL" : v.getBoothId()) + "] (type 0 to unassign, Enter to keep): "
        );
        if (!boothInput.isEmpty()) {
            try {
                int parsed = Integer.parseInt(boothInput);
                v.setBoothId(parsed == 0 ? null : parsed);
            } catch (NumberFormatException e) {
                throw new ValidationException("Booth ID must be a valid integer (or 0 to unassign).");
            }
        }

        v.setStatus(ConsoleHelper.readOptionalWithDefault(scanner, "Status", v.getStatus()));
        service.updateVoter(v);
        System.out.println("  [OK] Voter updated.");
    }

    private void toggleVoterStatus() throws SQLException {
        listVoters(service.getAllVoters());
        int id = ConsoleHelper.readInt(scanner, "\nEnter Voter ID: ");
        String status = ConsoleHelper.readRequiredString(scanner, "New status (Active/Inactive): ");
        service.setVoterStatus(id, status);
        System.out.println("  [OK] Voter status updated to " + status + ".");
    }

    private void deleteVoter() throws SQLException {
        listVoters(service.getAllVoters());
        int id = ConsoleHelper.readInt(scanner, "\nEnter Voter ID to delete: ");
        if (ConsoleHelper.confirm(scanner, "Are you sure you want to delete Voter ID " + id + "?")) {
            service.deleteVoter(id);
            System.out.println("  [OK] Voter deleted.");
        }
    }

    // ========================================================================
    // 4. Reports & Statistics Menu
    // ========================================================================

    private void reportsMenu() throws SQLException {
        ConsoleHelper.printHeader("REPORTS & STATISTICS");

        System.out.println("  [Constituency-wise Voter Summary]");
        System.out.printf("  %-4s %-28s %-8s %-8s %-8s%n", "ID", "Constituency", "Total", "Active", "Inactive");
        ConsoleHelper.printLine(64);
        for (VoterDAO.ConstituencyReportRow r : service.getConstituencyReport()) {
            System.out.printf("  %-4d %-28s %-8d %-8d %-8d%n",
                r.constituencyId(),
                ConsoleHelper.truncate(r.name(), 27),
                r.totalVoters(),
                r.activeVoters(),
                r.inactiveVoters());
        }

        System.out.println("\n  [Polling Booth Utilization]");
        System.out.printf("  %-4s %-26s %-20s %-9s %-9s%n", "ID", "Booth", "Constituency", "Assigned", "Capacity");
        ConsoleHelper.printLine(74);
        for (VoterDAO.BoothReportRow r : service.getBoothUtilizationReport()) {
            System.out.printf("  %-4d %-26s %-20s %-9d %-9d%n",
                r.boothId(),
                ConsoleHelper.truncate(r.boothName(), 25),
                ConsoleHelper.truncate(r.constituencyName(), 19),
                r.assignedVoters(),
                r.capacity());
        }

        System.out.println("\n  [Gender Breakdown]");
        Map<String, Integer> genders = service.getGenderBreakdown();
        genders.forEach((g, count) -> System.out.printf("  %-10s : %d%n", g, count));

        System.out.println("\n  [Status Breakdown]");
        Map<String, Integer> statuses = service.getStatusBreakdown();
        statuses.forEach((s, count) -> System.out.printf("  %-10s : %d%n", s, count));
    }
}
