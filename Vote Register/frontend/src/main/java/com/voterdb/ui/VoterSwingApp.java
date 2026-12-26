package com.voterdb.ui;

import com.voterdb.config.DBConnection;
import com.voterdb.dao.VoterDAO;
import com.voterdb.model.Constituency;
import com.voterdb.model.PollingBooth;
import com.voterdb.model.Voter;
import com.voterdb.service.VoterService;
import com.voterdb.util.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Modern Java Swing desktop GUI for the Voter Registration Database.
 * Connects to MySQL 8 via the existing VoterService and DBConnection backend.
 */
public class VoterSwingApp extends JFrame {

    // ---- Color Palette ----
    private static final Color NAVY_DARK   = new Color(15, 41, 66);
    private static final Color NAVY_MID    = new Color(24, 58, 92);
    private static final Color NAVY_ACTIVE = new Color(37, 99, 235);
    private static final Color CANVAS_BG   = new Color(241, 245, 249);
    private static final Color CARD_BG     = Color.WHITE;
    private static final Color BORDER_CLR  = new Color(226, 232, 240);
    private static final Color TEXT_DARK   = new Color(15, 23, 42);
    private static final Color TEXT_MUTED  = new Color(100, 116, 139);
    private static final Color PRIMARY     = new Color(29, 78, 216);
    private static final Color PRIMARY_HVR = new Color(30, 64, 175);
    private static final Color SUCCESS     = new Color(5, 150, 105);
    private static final Color SUCCESS_BG  = new Color(209, 250, 229);
    private static final Color WARNING     = new Color(217, 119, 6);
    private static final Color WARNING_BG  = new Color(254, 243, 199);
    private static final Color DANGER      = new Color(220, 38, 38);
    private static final Color DANGER_BG   = new Color(254, 226, 226);
    private static final Color ROW_ALT     = new Color(248, 250, 252);
    private static final Color ROW_SELECT  = new Color(219, 234, 254);

    // ---- Fonts ----
    private static final String FONT_FAMILY = pickFont();
    private static final Font FONT_TITLE    = new Font(FONT_FAMILY, Font.BOLD, 20);
    private static final Font FONT_H2       = new Font(FONT_FAMILY, Font.BOLD, 16);
    private static final Font FONT_H3       = new Font(FONT_FAMILY, Font.BOLD, 14);
    private static final Font FONT_KPI      = new Font(FONT_FAMILY, Font.BOLD, 28);
    private static final Font FONT_BODY     = new Font(FONT_FAMILY, Font.PLAIN, 13);
    private static final Font FONT_BOLD     = new Font(FONT_FAMILY, Font.BOLD, 13);
    private static final Font FONT_SMALL    = new Font(FONT_FAMILY, Font.PLAIN, 12);

    // ---- Backend & Cached Data ----
    private final VoterService service = new VoterService();
    private List<Constituency> cachedConstituencies = new ArrayList<>();
    private List<PollingBooth> cachedBooths = new ArrayList<>();
    private List<Voter> cachedVoters = new ArrayList<>();
    private Map<Integer, Integer> boothAssignedMap = new LinkedHashMap<>();

    // ---- Layout & Navigation ----
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final JLabel dbStatusLabel = new JLabel("Checking MySQL...");
    private final JLabel statusBarLabel = new JLabel("Ready");
    private JButton refreshBtn;

    // ---- Dashboard Components ----
    private JLabel kpiTotalVoters;
    private JLabel kpiActiveVoters;
    private JLabel kpiConstituencies;
    private JLabel kpiBooths;
    private JLabel kpiUnassigned;
    private DefaultTableModel dashConstituencyModel;
    private DefaultTableModel dashBoothModel;
    private JPanel genderPanel;
    private JPanel statusDistPanel;

    // ---- Voters Tab Components ----
    private JTextField voterSearchField;
    private JComboBox<FilterItem> voterConstFilter;
    private JComboBox<String> voterStatusFilter;
    private JCheckBox voterUnassignedCheck;
    private DefaultTableModel voterTableModel;
    private JTable voterTable;
    private boolean updatingFilters = false;

    // ---- Booths Tab Components ----
    private DefaultTableModel boothTableModel;
    private JTable boothTable;

    // ---- Constituencies Tab Components ----
    private DefaultTableModel constituencyTableModel;
    private JTable constituencyTable;

    public VoterSwingApp() {
        super("Voter Registration Database — Java Swing");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        setSize(1280, 780);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.NORTH);
        add(buildSidebar(), BorderLayout.WEST);

        contentCards.setBackground(CANVAS_BG);
        contentCards.add(buildDashboardPanel(), "dashboard");
        contentCards.add(buildVotersPanel(), "voters");
        contentCards.add(buildBoothsPanel(), "booths");
        contentCards.add(buildConstituenciesPanel(), "constituencies");
        add(contentCards, BorderLayout.CENTER);

        add(buildStatusBar(), BorderLayout.SOUTH);

        selectNav("dashboard");
        refreshAllData();
    }

    private static String pickFont() {
        return "Segoe UI";
    }

    // ========================================================================
    // Shell: Header, Sidebar, Status Bar
    // ========================================================================

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(NAVY_DARK);
        header.setBorder(new EmptyBorder(14, 22, 14, 22));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Voter Registration Database");
        title.setFont(FONT_TITLE);
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Government & Public Services  •  Java Swing + JDBC + MySQL");
        subtitle.setFont(FONT_SMALL);
        subtitle.setForeground(new Color(186, 206, 226));

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subtitle);
        header.add(titleBox, BorderLayout.WEST);

        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightBox.setOpaque(false);

        dbStatusLabel.setFont(FONT_BOLD);
        dbStatusLabel.setOpaque(true);
        dbStatusLabel.setBorder(new EmptyBorder(6, 12, 6, 12));
        setDbStatusBadge(false, "Checking MySQL...");

        refreshBtn = createButton("Refresh Data", new Color(41, 78, 114), Color.WHITE);
        refreshBtn.addActionListener(e -> refreshAllData());

        rightBox.add(dbStatusLabel);
        rightBox.add(refreshBtn);
        header.add(rightBox, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(225, 0));
        sidebar.setBackground(NAVY_MID);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(18, 12, 18, 12));

        JLabel navHeading = new JLabel("NAVIGATION");
        navHeading.setFont(new Font(FONT_FAMILY, Font.BOLD, 11));
        navHeading.setForeground(new Color(148, 179, 209));
        navHeading.setBorder(new EmptyBorder(0, 12, 10, 0));
        navHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(navHeading);

        addNavButton(sidebar, "dashboard", "Dashboard & Reports");
        addNavButton(sidebar, "voters", "Voters Registry");
        addNavButton(sidebar, "booths", "Polling Booths");
        addNavButton(sidebar, "constituencies", "Constituencies");

        sidebar.add(Box.createVerticalGlue());

        JPanel infoCard = new JPanel();
        infoCard.setBackground(NAVY_DARK);
        infoCard.setBorder(new EmptyBorder(12, 12, 12, 12));
        infoCard.setLayout(new BoxLayout(infoCard, BoxLayout.Y_AXIS));
        infoCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JLabel infoTitle = new JLabel("Demo Rules Enforced");
        infoTitle.setFont(FONT_BOLD);
        infoTitle.setForeground(Color.WHITE);
        JLabel r1 = new JLabel("• Age 18+ validation");
        JLabel r2 = new JLabel("• Unique voter card no.");
        JLabel r3 = new JLabel("• ON DELETE RESTRICT");
        JLabel r4 = new JLabel("• ON DELETE SET NULL");
        for (JLabel lbl : new JLabel[]{r1, r2, r3, r4}) {
            lbl.setFont(FONT_SMALL);
            lbl.setForeground(new Color(186, 206, 226));
        }

        infoCard.add(infoTitle);
        infoCard.add(Box.createVerticalStrut(6));
        infoCard.add(r1);
        infoCard.add(r2);
        infoCard.add(r3);
        infoCard.add(r4);
        sidebar.add(infoCard);

        return sidebar;
    }

    private void addNavButton(JPanel sidebar, String key, String label) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(FONT_BOLD);
        btn.setForeground(new Color(226, 232, 240));
        btn.setBackground(NAVY_MID);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(11, 14, 11, 14));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> selectNav(key));

        navButtons.put(key, btn);
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(6));
    }

    private void selectNav(String key) {
        cardLayout.show(contentCards, key);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            JButton btn = entry.getValue();
            btn.setBackground(active ? NAVY_ACTIVE : NAVY_MID);
            btn.setForeground(active ? Color.WHITE : new Color(214, 226, 240));
        }
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_CLR),
            new EmptyBorder(7, 18, 7, 18)
        ));
        statusBarLabel.setFont(FONT_SMALL);
        statusBarLabel.setForeground(TEXT_MUTED);
        bar.add(statusBarLabel, BorderLayout.WEST);

        JLabel urlLbl = new JLabel(safeUrlLabel());
        urlLbl.setFont(FONT_SMALL);
        urlLbl.setForeground(TEXT_MUTED);
        bar.add(urlLbl, BorderLayout.EAST);
        return bar;
    }

    private String safeUrlLabel() {
        try {
            String url = DBConnection.getUrl();
            if (url != null) {
                int q = url.indexOf('?');
                return "JDBC: " + (q > 0 ? url.substring(0, q) : url);
            }
        } catch (Throwable ignored) {
        }
        return "JDBC: MySQL";
    }

    private void setDbStatusBadge(boolean connected, String text) {
        dbStatusLabel.setText(text);
        if (connected) {
            dbStatusLabel.setBackground(SUCCESS_BG);
            dbStatusLabel.setForeground(new Color(6, 95, 70));
        } else {
            dbStatusLabel.setBackground(DANGER_BG);
            dbStatusLabel.setForeground(new Color(153, 27, 27));
        }
    }

    // ========================================================================
    // 1. Dashboard & Reports Panel
    // ========================================================================

    private JPanel buildDashboardPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBackground(CANVAS_BG);
        panel.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);

        JLabel heading = new JLabel("Dashboard & Election Roll Statistics");
        heading.setFont(FONT_H2);
        heading.setForeground(TEXT_DARK);
        top.add(heading, BorderLayout.NORTH);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 5, 14, 0));
        kpiGrid.setOpaque(false);
        kpiTotalVoters = new JLabel("0");
        kpiActiveVoters = new JLabel("0");
        kpiConstituencies = new JLabel("0");
        kpiBooths = new JLabel("0");
        kpiUnassigned = new JLabel("0");

        kpiGrid.add(createKpiCard("Total Voters", kpiTotalVoters, PRIMARY));
        kpiGrid.add(createKpiCard("Active Voters", kpiActiveVoters, SUCCESS));
        kpiGrid.add(createKpiCard("Constituencies", kpiConstituencies, new Color(79, 70, 229)));
        kpiGrid.add(createKpiCard("Polling Booths", kpiBooths, new Color(2, 132, 199)));
        kpiGrid.add(createKpiCard("Unassigned Booth", kpiUnassigned, WARNING));

        top.add(kpiGrid, BorderLayout.CENTER);
        panel.add(top, BorderLayout.NORTH);

        // Center tables split horizontally
        dashConstituencyModel = readOnlyModel("ID", "Constituency", "Total Voters", "Active", "Inactive");
        JTable constTable = styleTable(new JTable(dashConstituencyModel));
        JPanel constCard = createCardPanel("Voters by Constituency", new JScrollPane(constTable));

        dashBoothModel = readOnlyModel("ID", "Polling Booth", "Constituency", "Assigned / Cap", "Utilization");
        JTable bTable = styleTable(new JTable(dashBoothModel));
        bTable.getColumnModel().getColumn(4).setCellRenderer(new ProgressRenderer());
        JPanel boothCard = createCardPanel("Polling Booth Utilization", new JScrollPane(bTable));

        JSplitPane centerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, constCard, boothCard);
        centerSplit.setResizeWeight(0.46);
        centerSplit.setBorder(null);
        centerSplit.setDividerSize(10);
        centerSplit.setOpaque(false);
        panel.add(centerSplit, BorderLayout.CENTER);

        // Bottom breakdowns
        JPanel bottomGrid = new JPanel(new GridLayout(1, 2, 14, 0));
        bottomGrid.setOpaque(false);
        bottomGrid.setPreferredSize(new Dimension(0, 145));

        genderPanel = new JPanel();
        genderPanel.setLayout(new BoxLayout(genderPanel, BoxLayout.Y_AXIS));
        genderPanel.setBackground(CARD_BG);
        genderPanel.setBorder(new EmptyBorder(8, 2, 2, 2));

        statusDistPanel = new JPanel();
        statusDistPanel.setLayout(new BoxLayout(statusDistPanel, BoxLayout.Y_AXIS));
        statusDistPanel.setBackground(CARD_BG);
        statusDistPanel.setBorder(new EmptyBorder(8, 2, 2, 2));

        bottomGrid.add(createCardPanel("Gender Breakdown", genderPanel));
        bottomGrid.add(createCardPanel("Registration Status Breakdown", statusDistPanel));
        panel.add(bottomGrid, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createKpiCard(String label, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(3, 0, 0, 0, accent),
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_CLR, 1),
                new EmptyBorder(14, 16, 14, 16)
            )
        ));

        JLabel titleLbl = new JLabel(label);
        titleLbl.setFont(FONT_SMALL);
        titleLbl.setForeground(TEXT_MUTED);

        valueLabel.setFont(FONT_KPI);
        valueLabel.setForeground(TEXT_DARK);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private void populateBarPanel(JPanel container, Map<String, Integer> data, int total, Color defaultColor) {
        container.removeAll();
        if (data.isEmpty()) {
            JLabel empty = new JLabel("No records yet.");
            empty.setFont(FONT_SMALL);
            empty.setForeground(TEXT_MUTED);
            container.add(empty);
        } else {
            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                int count = entry.getValue();
                int pct = total > 0 ? Math.round((count * 100f) / total) : 0;

                JPanel row = new JPanel(new BorderLayout(10, 0));
                row.setOpaque(false);
                row.setBorder(new EmptyBorder(4, 0, 4, 0));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

                JLabel lbl = new JLabel(entry.getKey());
                lbl.setFont(FONT_BOLD);
                lbl.setForeground(TEXT_DARK);
                lbl.setPreferredSize(new Dimension(90, 20));

                JProgressBar bar = new JProgressBar(0, 100);
                bar.setValue(pct);
                bar.setStringPainted(false);
                bar.setForeground(pickBarColor(entry.getKey(), defaultColor));
                bar.setBackground(new Color(226, 232, 240));
                bar.setBorderPainted(false);
                bar.setPreferredSize(new Dimension(120, 14));

                JLabel val = new JLabel(count + " (" + pct + "%)");
                val.setFont(FONT_SMALL);
                val.setForeground(TEXT_MUTED);
                val.setHorizontalAlignment(SwingConstants.RIGHT);
                val.setPreferredSize(new Dimension(80, 20));

                row.add(lbl, BorderLayout.WEST);
                row.add(bar, BorderLayout.CENTER);
                row.add(val, BorderLayout.EAST);
                container.add(row);
            }
        }
        container.revalidate();
        container.repaint();
    }

    private Color pickBarColor(String key, Color fallback) {
        if ("Active".equalsIgnoreCase(key)) return SUCCESS;
        if ("Inactive".equalsIgnoreCase(key)) return DANGER;
        if ("Female".equalsIgnoreCase(key)) return new Color(147, 51, 234);
        if ("Other".equalsIgnoreCase(key)) return new Color(13, 148, 136);
        return fallback;
    }

    // ========================================================================
    // 2. Voters Panel
    // ========================================================================

    private JPanel buildVotersPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(CANVAS_BG);
        panel.setBorder(new EmptyBorder(20, 22, 20, 22));

        // Top Heading + Action Buttons
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JLabel heading = new JLabel("Voters Registry");
        heading.setFont(FONT_H2);
        heading.setForeground(TEXT_DARK);
        header.add(heading, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton addBtn = createButton("+ Register Voter", PRIMARY, Color.WHITE);
        JButton editBtn = createButton("Edit Selected", new Color(71, 85, 105), Color.WHITE);
        JButton toggleBtn = createButton("Toggle Status", new Color(13, 148, 136), Color.WHITE);
        JButton deleteBtn = createButton("Delete", DANGER, Color.WHITE);

        addBtn.addActionListener(e -> openVoterDialog(null));
        editBtn.addActionListener(e -> editSelectedVoter());
        toggleBtn.addActionListener(e -> toggleSelectedVoterStatus());
        deleteBtn.addActionListener(e -> deleteSelectedVoter());

        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(toggleBtn);
        actions.add(deleteBtn);
        header.add(actions, BorderLayout.EAST);

        // Filter Bar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        filterBar.setBackground(CARD_BG);
        filterBar.setBorder(BorderFactory.createLineBorder(BORDER_CLR, 1));

        voterSearchField = new JTextField(18);
        voterSearchField.setFont(FONT_BODY);
        voterSearchField.setToolTipText("Search by card no, name, or phone");
        voterSearchField.addActionListener(e -> applyVoterFilters());

        voterConstFilter = new JComboBox<>();
        voterConstFilter.setFont(FONT_BODY);
        voterConstFilter.addActionListener(e -> {
            if (!updatingFilters) applyVoterFilters();
        });

        voterStatusFilter = new JComboBox<>(new String[]{"All Statuses", "Active", "Inactive"});
        voterStatusFilter.setFont(FONT_BODY);
        voterStatusFilter.addActionListener(e -> {
            if (!updatingFilters) applyVoterFilters();
        });

        voterUnassignedCheck = new JCheckBox("Unassigned Booth Only");
        voterUnassignedCheck.setFont(FONT_BODY);
        voterUnassignedCheck.setOpaque(false);
        voterUnassignedCheck.addActionListener(e -> {
            if (!updatingFilters) applyVoterFilters();
        });

        JButton searchBtn = createButton("Filter", PRIMARY, Color.WHITE);
        searchBtn.addActionListener(e -> applyVoterFilters());

        JButton resetBtn = createButton("Reset", new Color(100, 116, 139), Color.WHITE);
        resetBtn.addActionListener(e -> {
            updatingFilters = true;
            voterSearchField.setText("");
            voterConstFilter.setSelectedIndex(0);
            voterStatusFilter.setSelectedIndex(0);
            voterUnassignedCheck.setSelected(false);
            updatingFilters = false;
            applyVoterFilters();
        });

        filterBar.add(labeled("Search:", voterSearchField));
        filterBar.add(labeled("Constituency:", voterConstFilter));
        filterBar.add(labeled("Status:", voterStatusFilter));
        filterBar.add(voterUnassignedCheck);
        filterBar.add(searchBtn);
        filterBar.add(resetBtn);

        JPanel topStack = new JPanel(new BorderLayout(0, 10));
        topStack.setOpaque(false);
        topStack.add(header, BorderLayout.NORTH);
        topStack.add(filterBar, BorderLayout.CENTER);
        panel.add(topStack, BorderLayout.NORTH);

        // Table
        voterTableModel = readOnlyModel(
            "ID", "Card No.", "Full Name", "DOB (Age)", "Gender", "Phone", "Constituency", "Polling Booth", "Status"
        );
        voterTable = styleTable(new JTable(voterTableModel));
        voterTable.getColumnModel().getColumn(0).setPreferredWidth(48);
        voterTable.getColumnModel().getColumn(1).setPreferredWidth(115);
        voterTable.getColumnModel().getColumn(2).setPreferredWidth(155);
        voterTable.getColumnModel().getColumn(3).setPreferredWidth(115);
        voterTable.getColumnModel().getColumn(4).setPreferredWidth(70);
        voterTable.getColumnModel().getColumn(5).setPreferredWidth(105);
        voterTable.getColumnModel().getColumn(6).setPreferredWidth(135);
        voterTable.getColumnModel().getColumn(7).setPreferredWidth(155);
        voterTable.getColumnModel().getColumn(8).setPreferredWidth(85);
        voterTable.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());
        voterTable.getColumnModel().getColumn(7).setCellRenderer(new UnassignedRenderer());
        voterTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && voterTable.getSelectedRow() >= 0) {
                    editSelectedVoter();
                }
            }
        });

        panel.add(createCardPanel("Registered Voters (double-click a row to edit)", new JScrollPane(voterTable)), BorderLayout.CENTER);
        return panel;
    }

    private void applyVoterFilters() {
        String keyword = voterSearchField.getText().trim().toLowerCase();
        FilterItem constItem = (FilterItem) voterConstFilter.getSelectedItem();
        Integer constId = constItem != null ? constItem.id : null;
        String status = (String) voterStatusFilter.getSelectedItem();
        boolean unassignedOnly = voterUnassignedCheck.isSelected();

        voterTableModel.setRowCount(0);
        int shown = 0;
        for (Voter v : cachedVoters) {
            if (!keyword.isEmpty()) {
                boolean match = contains(v.getVoterCardNo(), keyword)
                    || contains(v.getFullName(), keyword)
                    || contains(v.getPhone(), keyword)
                    || contains(v.getAddress(), keyword);
                if (!match) continue;
            }
            if (constId != null && v.getConstituencyId() != constId) continue;
            if (status != null && !"All Statuses".equals(status) && !status.equalsIgnoreCase(v.getStatus())) continue;
            if (unassignedOnly && v.getBoothId() != null) continue;

            voterTableModel.addRow(new Object[]{
                v.getVoterId(),
                v.getVoterCardNo(),
                v.getFullName(),
                v.getDob() + " (" + v.getAge() + ")",
                v.getGender(),
                v.getPhone() == null || v.getPhone().isBlank() ? "—" : v.getPhone(),
                v.getConstituencyName(),
                v.getBoothName() == null ? "Unassigned" : v.getBoothName(),
                v.getStatus()
            });
            shown++;
        }
        statusBarLabel.setText("Showing " + shown + " of " + cachedVoters.size() + " voters");
    }

    private boolean contains(String haystack, String lowerNeedle) {
        return haystack != null && haystack.toLowerCase().contains(lowerNeedle);
    }

    private Voter getSelectedVoter() {
        int row = voterTable.getSelectedRow();
        if (row < 0) {
            showInfo("Please select a voter row first.");
            return null;
        }
        int modelRow = voterTable.convertRowIndexToModel(row);
        int id = (int) voterTableModel.getValueAt(modelRow, 0);
        return cachedVoters.stream().filter(v -> v.getVoterId() == id).findFirst().orElse(null);
    }

    private void editSelectedVoter() {
        Voter selected = getSelectedVoter();
        if (selected != null) {
            openVoterDialog(selected);
        }
    }

    private void toggleSelectedVoterStatus() {
        Voter selected = getSelectedVoter();
        if (selected == null) return;
        String newStatus = "Active".equalsIgnoreCase(selected.getStatus()) ? "Inactive" : "Active";
        runDbAction("Updating voter status...", () -> {
            service.setVoterStatus(selected.getVoterId(), newStatus);
            return "Voter " + selected.getVoterCardNo() + " marked as " + newStatus + ".";
        });
    }

    private void deleteSelectedVoter() {
        Voter selected = getSelectedVoter();
        if (selected == null) return;
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Delete voter '" + selected.getFullName() + "' (" + selected.getVoterCardNo() + ")?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) return;
        runDbAction("Deleting voter...", () -> {
            service.deleteVoter(selected.getVoterId());
            return "Deleted voter " + selected.getVoterCardNo() + ".";
        });
    }

    private void openVoterDialog(Voter existing) {
        if (cachedConstituencies.isEmpty()) {
            showError("Validation", "Please add at least one constituency before registering voters.");
            return;
        }
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog(this, isEdit ? "Edit Voter" : "Register New Voter", true);
        dialog.setLayout(new BorderLayout(0, 12));
        dialog.getRootPane().setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel form = new JPanel(new GridBagLayout());
        JTextField cardField = new JTextField(isEdit ? existing.getVoterCardNo() : "", 22);
        JTextField nameField = new JTextField(isEdit ? existing.getFullName() : "", 22);
        JTextField dobField = new JTextField(isEdit && existing.getDob() != null ? existing.getDob().toString() : "2000-01-01", 22);
        JComboBox<String> genderBox = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        if (isEdit) genderBox.setSelectedItem(existing.getGender());
        JTextField phoneField = new JTextField(isEdit && existing.getPhone() != null ? existing.getPhone() : "", 22);
        JTextField addressField = new JTextField(isEdit ? existing.getAddress() : "", 22);

        DefaultComboBoxModel<FilterItem> constModel = new DefaultComboBoxModel<>();
        for (Constituency c : cachedConstituencies) {
            constModel.addElement(new FilterItem(c.getConstituencyId(), c.getName() + " (" + c.getDistrict() + ")"));
        }
        JComboBox<FilterItem> constBox = new JComboBox<>(constModel);
        if (isEdit) {
            selectComboById(constBox, existing.getConstituencyId());
        }

        JComboBox<FilterItem> boothBox = new JComboBox<>();
        Runnable populateBooths = () -> {
            FilterItem cItem = (FilterItem) constBox.getSelectedItem();
            DefaultComboBoxModel<FilterItem> bm = new DefaultComboBoxModel<>();
            bm.addElement(new FilterItem(null, "— None (Unassigned) —"));
            if (cItem != null && cItem.id != null) {
                for (PollingBooth b : cachedBooths) {
                    if (b.getConstituencyId() == cItem.id) {
                        int assigned = boothAssignedMap.getOrDefault(b.getBoothId(), 0);
                        bm.addElement(new FilterItem(b.getBoothId(), b.getBoothName() + " [" + assigned + "/" + b.getCapacity() + "]"));
                    }
                }
            }
            boothBox.setModel(bm);
        };
        populateBooths.run();
        if (isEdit) {
            selectComboById(boothBox, existing.getBoothId());
        }
        constBox.addActionListener(e -> populateBooths.run());

        JComboBox<String> statusBox = new JComboBox<>(new String[]{"Active", "Inactive"});
        if (isEdit) statusBox.setSelectedItem(existing.getStatus());

        int r = 0;
        addFormRow(form, r++, "Voter Card No. *", cardField);
        addFormRow(form, r++, "Full Name *", nameField);
        addFormRow(form, r++, "Date of Birth (YYYY-MM-DD) *", dobField);
        addFormRow(form, r++, "Gender *", genderBox);
        addFormRow(form, r++, "Phone", phoneField);
        addFormRow(form, r++, "Address *", addressField);
        addFormRow(form, r++, "Constituency *", constBox);
        addFormRow(form, r++, "Polling Booth", boothBox);
        addFormRow(form, r++, "Status *", statusBox);

        JLabel hint = new JLabel("Note: Voter must be at least 18 years old. Booths are filtered by constituency.");
        hint.setFont(FONT_SMALL);
        hint.setForeground(TEXT_MUTED);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancelBtn = createButton("Cancel", new Color(100, 116, 139), Color.WHITE);
        JButton saveBtn = createButton(isEdit ? "Save Changes" : "Register Voter", PRIMARY, Color.WHITE);
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                LocalDate dob = LocalDate.parse(dobField.getText().trim());
                FilterItem cItem = (FilterItem) constBox.getSelectedItem();
                FilterItem bItem = (FilterItem) boothBox.getSelectedItem();
                Voter v = isEdit ? existing : new Voter();
                v.setVoterCardNo(cardField.getText());
                v.setFullName(nameField.getText());
                v.setDob(dob);
                v.setGender((String) genderBox.getSelectedItem());
                v.setPhone(phoneField.getText());
                v.setAddress(addressField.getText());
                v.setConstituencyId(Objects.requireNonNull(cItem).id);
                v.setBoothId(bItem != null ? bItem.id : null);
                v.setStatus((String) statusBox.getSelectedItem());

                if (isEdit) {
                    service.updateVoter(v);
                    statusBarLabel.setText("Updated voter " + v.getVoterCardNo());
                } else {
                    int id = service.registerVoter(v);
                    statusBarLabel.setText("Registered voter #" + id + " (" + v.getVoterCardNo() + ")");
                }
                dialog.dispose();
                refreshAllData();
            } catch (DateTimeParseException ex) {
                showError("Invalid Date", "Please enter Date of Birth in YYYY-MM-DD format (e.g. 2000-05-15).");
            } catch (ValidationException ex) {
                showError("Validation Error", ex.getMessage());
            } catch (SQLException ex) {
                showError("Database Error", ex.getMessage());
            }
        });
        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(hint, BorderLayout.NORTH);
        south.add(btnRow, BorderLayout.SOUTH);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(south, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ========================================================================
    // 3. Polling Booths Panel
    // ========================================================================

    private JPanel buildBoothsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(CANVAS_BG);
        panel.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel heading = new JLabel("Polling Booths");
        heading.setFont(FONT_H2);
        heading.setForeground(TEXT_DARK);
        header.add(heading, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton addBtn = createButton("+ Add Booth", PRIMARY, Color.WHITE);
        JButton editBtn = createButton("Edit Selected", new Color(71, 85, 105), Color.WHITE);
        JButton deleteBtn = createButton("Delete", DANGER, Color.WHITE);

        addBtn.addActionListener(e -> openBoothDialog(null));
        editBtn.addActionListener(e -> {
            PollingBooth b = getSelectedBooth();
            if (b != null) openBoothDialog(b);
        });
        deleteBtn.addActionListener(e -> deleteSelectedBooth());

        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(deleteBtn);
        header.add(actions, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);

        boothTableModel = readOnlyModel("ID", "Booth Name", "Location", "Constituency", "Capacity", "Assigned", "Utilization");
        boothTable = styleTable(new JTable(boothTableModel));
        boothTable.getColumnModel().getColumn(6).setCellRenderer(new ProgressRenderer());
        boothTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && boothTable.getSelectedRow() >= 0) {
                    PollingBooth b = getSelectedBooth();
                    if (b != null) openBoothDialog(b);
                }
            }
        });

        panel.add(createCardPanel("All Polling Booths (deleting sets assigned voters' booth to NULL)", new JScrollPane(boothTable)), BorderLayout.CENTER);
        return panel;
    }

    private PollingBooth getSelectedBooth() {
        int row = boothTable.getSelectedRow();
        if (row < 0) {
            showInfo("Please select a polling booth row first.");
            return null;
        }
        int id = (int) boothTableModel.getValueAt(boothTable.convertRowIndexToModel(row), 0);
        return cachedBooths.stream().filter(b -> b.getBoothId() == id).findFirst().orElse(null);
    }

    private void deleteSelectedBooth() {
        PollingBooth b = getSelectedBooth();
        if (b == null) return;
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Delete booth '" + b.getBoothName() + "'?\nAssigned voters will remain registered with booth set to NULL (ON DELETE SET NULL).",
            "Confirm Delete Booth",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) return;
        runDbAction("Deleting polling booth...", () -> {
            int unassigned = service.deletePollingBooth(b.getBoothId());
            return "Deleted booth '" + b.getBoothName() + "'. " + unassigned + " voter(s) became unassigned.";
        });
    }

    private void openBoothDialog(PollingBooth existing) {
        if (cachedConstituencies.isEmpty()) {
            showError("Validation", "Please add at least one constituency first.");
            return;
        }
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog(this, isEdit ? "Edit Polling Booth" : "Add Polling Booth", true);
        dialog.setLayout(new BorderLayout(0, 12));
        dialog.getRootPane().setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel form = new JPanel(new GridBagLayout());
        JTextField nameField = new JTextField(isEdit ? existing.getBoothName() : "", 22);
        JTextField locField = new JTextField(isEdit ? existing.getLocation() : "", 22);
        DefaultComboBoxModel<FilterItem> cm = new DefaultComboBoxModel<>();
        for (Constituency c : cachedConstituencies) {
            cm.addElement(new FilterItem(c.getConstituencyId(), c.getName()));
        }
        JComboBox<FilterItem> constBox = new JComboBox<>(cm);
        if (isEdit) selectComboById(constBox, existing.getConstituencyId());
        JTextField capField = new JTextField(isEdit ? String.valueOf(existing.getCapacity()) : "100", 22);

        int r = 0;
        addFormRow(form, r++, "Booth Name *", nameField);
        addFormRow(form, r++, "Location *", locField);
        addFormRow(form, r++, "Constituency *", constBox);
        addFormRow(form, r++, "Capacity *", capField);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancelBtn = createButton("Cancel", new Color(100, 116, 139), Color.WHITE);
        JButton saveBtn = createButton(isEdit ? "Save Changes" : "Add Booth", PRIMARY, Color.WHITE);
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                int cap = Integer.parseInt(capField.getText().trim());
                int cid = Objects.requireNonNull((FilterItem) constBox.getSelectedItem()).id;
                if (isEdit) {
                    existing.setBoothName(nameField.getText());
                    existing.setLocation(locField.getText());
                    existing.setConstituencyId(cid);
                    existing.setCapacity(cap);
                    service.updatePollingBooth(existing);
                    statusBarLabel.setText("Updated polling booth '" + existing.getBoothName() + "'");
                } else {
                    int id = service.addPollingBooth(nameField.getText(), locField.getText(), cid, cap);
                    statusBarLabel.setText("Added polling booth #" + id);
                }
                dialog.dispose();
                refreshAllData();
            } catch (NumberFormatException ex) {
                showError("Invalid Number", "Capacity must be a whole positive number.");
            } catch (ValidationException ex) {
                showError("Validation Error", ex.getMessage());
            } catch (SQLException ex) {
                showError("Database Error", ex.getMessage());
            }
        });
        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(btnRow, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ========================================================================
    // 4. Constituencies Panel
    // ========================================================================

    private JPanel buildConstituenciesPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(CANVAS_BG);
        panel.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel heading = new JLabel("Constituencies");
        heading.setFont(FONT_H2);
        heading.setForeground(TEXT_DARK);
        header.add(heading, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton addBtn = createButton("+ Add Constituency", PRIMARY, Color.WHITE);
        JButton editBtn = createButton("Edit Selected", new Color(71, 85, 105), Color.WHITE);
        JButton deleteBtn = createButton("Delete", DANGER, Color.WHITE);

        addBtn.addActionListener(e -> openConstituencyDialog(null));
        editBtn.addActionListener(e -> {
            Constituency c = getSelectedConstituency();
            if (c != null) openConstituencyDialog(c);
        });
        deleteBtn.addActionListener(e -> deleteSelectedConstituency());

        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(deleteBtn);
        header.add(actions, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);

        constituencyTableModel = readOnlyModel("ID", "Constituency Name", "District", "State");
        constituencyTable = styleTable(new JTable(constituencyTableModel));
        constituencyTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && constituencyTable.getSelectedRow() >= 0) {
                    Constituency c = getSelectedConstituency();
                    if (c != null) openConstituencyDialog(c);
                }
            }
        });

        panel.add(createCardPanel("All Constituencies (protected by ON DELETE RESTRICT)", new JScrollPane(constituencyTable)), BorderLayout.CENTER);
        return panel;
    }

    private Constituency getSelectedConstituency() {
        int row = constituencyTable.getSelectedRow();
        if (row < 0) {
            showInfo("Please select a constituency row first.");
            return null;
        }
        int id = (int) constituencyTableModel.getValueAt(constituencyTable.convertRowIndexToModel(row), 0);
        return cachedConstituencies.stream().filter(c -> c.getConstituencyId() == id).findFirst().orElse(null);
    }

    private void deleteSelectedConstituency() {
        Constituency c = getSelectedConstituency();
        if (c == null) return;
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Delete constituency '" + c.getName() + "'?",
            "Confirm Delete Constituency",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) return;
        runDbAction("Deleting constituency...", () -> {
            service.deleteConstituency(c.getConstituencyId());
            return "Deleted constituency '" + c.getName() + "'.";
        });
    }

    private void openConstituencyDialog(Constituency existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog(this, isEdit ? "Edit Constituency" : "Add Constituency", true);
        dialog.setLayout(new BorderLayout(0, 12));
        dialog.getRootPane().setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel form = new JPanel(new GridBagLayout());
        JTextField nameField = new JTextField(isEdit ? existing.getName() : "", 22);
        JTextField districtField = new JTextField(isEdit ? existing.getDistrict() : "", 22);
        JTextField stateField = new JTextField(isEdit ? existing.getState() : "", 22);

        int r = 0;
        addFormRow(form, r++, "Constituency Name *", nameField);
        addFormRow(form, r++, "District *", districtField);
        addFormRow(form, r++, "State *", stateField);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton cancelBtn = createButton("Cancel", new Color(100, 116, 139), Color.WHITE);
        JButton saveBtn = createButton(isEdit ? "Save Changes" : "Add Constituency", PRIMARY, Color.WHITE);
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                if (isEdit) {
                    existing.setName(nameField.getText());
                    existing.setDistrict(districtField.getText());
                    existing.setState(stateField.getText());
                    service.updateConstituency(existing);
                    statusBarLabel.setText("Updated constituency '" + existing.getName() + "'");
                } else {
                    int id = service.addConstituency(nameField.getText(), districtField.getText(), stateField.getText());
                    statusBarLabel.setText("Added constituency #" + id);
                }
                dialog.dispose();
                refreshAllData();
            } catch (ValidationException ex) {
                showError("Validation Error", ex.getMessage());
            } catch (SQLException ex) {
                showError("Database Error", ex.getMessage());
            }
        });
        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(btnRow, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ========================================================================
    // Async Data Loading & Actions
    // ========================================================================

    private record DashboardBundle(
        List<Constituency> constituencies,
        List<PollingBooth> booths,
        List<Voter> voters,
        List<VoterDAO.ConstituencyReportRow> constReport,
        List<VoterDAO.BoothReportRow> boothReport,
        Map<String, Integer> genderMap,
        Map<String, Integer> statusMap
    ) {}

    private void refreshAllData() {
        refreshBtn.setEnabled(false);
        statusBarLabel.setText("Loading data from MySQL...");

        new SwingWorker<DashboardBundle, Void>() {
            @Override
            protected DashboardBundle doInBackground() throws Exception {
                return new DashboardBundle(
                    service.getAllConstituencies(),
                    service.getAllPollingBooths(),
                    service.getAllVoters(),
                    service.getConstituencyReport(),
                    service.getBoothUtilizationReport(),
                    service.getGenderBreakdown(),
                    service.getStatusBreakdown()
                );
            }

            @Override
            protected void done() {
                refreshBtn.setEnabled(true);
                try {
                    DashboardBundle b = get();
                    cachedConstituencies = b.constituencies;
                    cachedBooths = b.booths;
                    cachedVoters = b.voters;
                    boothAssignedMap.clear();
                    for (VoterDAO.BoothReportRow br : b.boothReport) {
                        boothAssignedMap.put(br.boothId(), br.assignedVoters());
                    }

                    setDbStatusBadge(true, "● MySQL Connected");
                    updateDashboardUI(b);
                    updateFilterDropdown();
                    applyVoterFilters();
                    updateBoothTable(b.boothReport);
                    updateConstituencyTable();
                    statusBarLabel.setText(
                        "Loaded " + cachedVoters.size() + " voters, " +
                        cachedBooths.size() + " booths, " +
                        cachedConstituencies.size() + " constituencies."
                    );
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    setDbStatusBadge(false, "● MySQL Disconnected");
                    statusBarLabel.setText("Connection error: " + cause.getMessage());
                    showError(
                        "MySQL Connection Failed",
                        "Could not connect to voter_db.\n\nDetails: " + cause.getMessage() +
                        "\n\nCheck that MySQL is running and db.properties (or DB_PASSWORD) has the right password."
                    );
                }
            }
        }.execute();
    }

    private void updateDashboardUI(DashboardBundle b) {
        int total = b.voters.size();
        int active = b.statusMap.getOrDefault("Active", 0);
        int unassigned = (int) b.voters.stream().filter(v -> v.getBoothId() == null).count();

        kpiTotalVoters.setText(String.valueOf(total));
        kpiActiveVoters.setText(String.valueOf(active));
        kpiConstituencies.setText(String.valueOf(b.constituencies.size()));
        kpiBooths.setText(String.valueOf(b.booths.size()));
        kpiUnassigned.setText(String.valueOf(unassigned));

        dashConstituencyModel.setRowCount(0);
        for (VoterDAO.ConstituencyReportRow r : b.constReport) {
            dashConstituencyModel.addRow(new Object[]{
                r.constituencyId(), r.name(), r.totalVoters(), r.activeVoters(), r.inactiveVoters()
            });
        }

        dashBoothModel.setRowCount(0);
        for (VoterDAO.BoothReportRow br : b.boothReport) {
            int pct = br.capacity() > 0 ? Math.min(100, Math.round((br.assignedVoters() * 100f) / br.capacity())) : 0;
            dashBoothModel.addRow(new Object[]{
                br.boothId(), br.boothName(), br.constituencyName(),
                br.assignedVoters() + " / " + br.capacity(), pct
            });
        }

        populateBarPanel(genderPanel, b.genderMap, total, PRIMARY);
        populateBarPanel(statusDistPanel, b.statusMap, total, SUCCESS);
    }

    private void updateFilterDropdown() {
        updatingFilters = true;
        FilterItem prev = (FilterItem) voterConstFilter.getSelectedItem();
        Integer prevId = prev != null ? prev.id : null;
        DefaultComboBoxModel<FilterItem> model = new DefaultComboBoxModel<>();
        model.addElement(new FilterItem(null, "All Constituencies"));
        for (Constituency c : cachedConstituencies) {
            model.addElement(new FilterItem(c.getConstituencyId(), c.getName()));
        }
        voterConstFilter.setModel(model);
        if (prevId != null) selectComboById(voterConstFilter, prevId);
        updatingFilters = false;
    }

    private void updateBoothTable(List<VoterDAO.BoothReportRow> boothReport) {
        boothTableModel.setRowCount(0);
        for (PollingBooth b : cachedBooths) {
            int assigned = boothAssignedMap.getOrDefault(b.getBoothId(), 0);
            int pct = b.getCapacity() > 0 ? Math.min(100, Math.round((assigned * 100f) / b.getCapacity())) : 0;
            boothTableModel.addRow(new Object[]{
                b.getBoothId(), b.getBoothName(), b.getLocation(),
                b.getConstituencyName(), b.getCapacity(), assigned, pct
            });
        }
    }

    private void updateConstituencyTable() {
        constituencyTableModel.setRowCount(0);
        for (Constituency c : cachedConstituencies) {
            constituencyTableModel.addRow(new Object[]{
                c.getConstituencyId(), c.getName(), c.getDistrict(), c.getState()
            });
        }
    }

    @FunctionalInterface
    private interface DbTask {
        String run() throws Exception;
    }

    private void runDbAction(String busyMsg, DbTask task) {
        statusBarLabel.setText(busyMsg);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return task.run();
            }

            @Override
            protected void done() {
                try {
                    String msg = get();
                    refreshAllData();
                    statusBarLabel.setText(msg);
                    JOptionPane.showMessageDialog(VoterSwingApp.this, msg, "Success", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String title = cause instanceof ValidationException ? "Rule Violation" : "Database Error";
                    showError(title, cause.getMessage());
                    statusBarLabel.setText(title + ": " + cause.getMessage());
                }
            }
        }.execute();
    }

    // ========================================================================
    // UI Helpers & Custom Renderers
    // ========================================================================

    private JPanel createCardPanel(String title, JComponent content) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_CLR, 1),
            new EmptyBorder(14, 16, 14, 16)
        ));
        JLabel lbl = new JLabel(title);
        lbl.setFont(FONT_H3);
        lbl.setForeground(TEXT_DARK);
        card.add(lbl, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JButton createButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (bg.equals(PRIMARY)) btn.setBackground(PRIMARY_HVR);
            }
            @Override
            public void mouseExited(MouseEvent e) {
                if (bg.equals(PRIMARY)) btn.setBackground(PRIMARY);
            }
        });
        return btn;
    }

    private JPanel labeled(String text, JComponent field) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setOpaque(false);
        JLabel l = new JLabel(text);
        l.setFont(FONT_BOLD);
        l.setForeground(TEXT_MUTED);
        p.add(l);
        p.add(field);
        return p;
    }

    private void addFormRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 4, 6, 10);
        gc.anchor = GridBagConstraints.WEST;
        gc.gridx = 0;
        gc.gridy = row;
        JLabel l = new JLabel(label);
        l.setFont(FONT_BOLD);
        l.setForeground(TEXT_DARK);
        form.add(l, gc);

        gc.gridx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1.0;
        field.setFont(FONT_BODY);
        form.add(field, gc);
    }

    private DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setRowHeight(32);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(BORDER_CLR);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BOLD);
        header.setBackground(new Color(248, 250, 252));
        header.setForeground(TEXT_MUTED);
        header.setPreferredSize(new Dimension(0, 34));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer base = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean focus, int r, int c) {
                Component comp = super.getTableCellRendererComponent(tbl, val, sel, focus, r, c);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (sel) {
                    comp.setBackground(ROW_SELECT);
                    comp.setForeground(TEXT_DARK);
                } else {
                    comp.setBackground(r % 2 == 0 ? Color.WHITE : ROW_ALT);
                    comp.setForeground(TEXT_DARK);
                }
                return comp;
            }
        };
        table.setDefaultRenderer(Object.class, base);
        return table;
    }

    private void selectComboById(JComboBox<FilterItem> combo, Integer id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (Objects.equals(combo.getItemAt(i).id, id)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Notice", JOptionPane.INFORMATION_MESSAGE);
    }

    private static final class FilterItem {
        final Integer id;
        final String label;
        FilterItem(Integer id, String label) {
            this.id = id;
            this.label = label;
        }
        @Override
        public String toString() {
            return label;
        }
    }

    private static final class StatusBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean focus, int r, int c) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, sel, focus, r, c);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(FONT_BOLD);
            String s = val == null ? "" : val.toString();
            if (sel) {
                lbl.setBackground(ROW_SELECT);
                lbl.setForeground(TEXT_DARK);
            } else if ("Active".equalsIgnoreCase(s)) {
                lbl.setBackground(SUCCESS_BG);
                lbl.setForeground(new Color(6, 95, 70));
            } else {
                lbl.setBackground(DANGER_BG);
                lbl.setForeground(new Color(153, 27, 27));
            }
            return lbl;
        }
    }

    private static final class UnassignedRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean focus, int r, int c) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, sel, focus, r, c);
            lbl.setBorder(new EmptyBorder(0, 10, 0, 10));
            String s = val == null ? "" : val.toString();
            if (sel) {
                lbl.setBackground(ROW_SELECT);
                lbl.setForeground(TEXT_DARK);
            } else if ("Unassigned".equalsIgnoreCase(s)) {
                lbl.setBackground(WARNING_BG);
                lbl.setForeground(new Color(146, 64, 14));
                lbl.setFont(FONT_BOLD);
            } else {
                lbl.setBackground(r % 2 == 0 ? Color.WHITE : ROW_ALT);
                lbl.setForeground(TEXT_DARK);
                lbl.setFont(FONT_BODY);
            }
            return lbl;
        }
    }

    private static final class ProgressRenderer extends JProgressBar implements javax.swing.table.TableCellRenderer {
        ProgressRenderer() {
            super(0, 100);
            setStringPainted(true);
            setBorderPainted(false);
            setFont(FONT_SMALL);
        }
        @Override
        public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean focus, int r, int c) {
            int pct = val instanceof Number ? ((Number) val).intValue() : 0;
            setValue(pct);
            setString(pct + "%");
            setBackground(sel ? ROW_SELECT : new Color(226, 232, 240));
            if (pct >= 90) setForeground(DANGER);
            else if (pct >= 65) setForeground(WARNING);
            else setForeground(SUCCESS);
            return this;
        }
    }

    // ========================================================================
    // Entry Point
    // ========================================================================

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new VoterSwingApp().setVisible(true);
        });
    }
}
