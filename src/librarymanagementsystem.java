import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;

/**
 * Simple Library Management System using Java Swing + JDBC (MySQL via XAMPP)
 *
 * Note: Update DB_USER / DB_PASSWORD if needed.
 */
public class librarymanagementsystem extends JFrame {
    // DB config - update if your XAMPP uses a password
    private static final String DB_URL = "jdbc:mysql://localhost:3306/librarydb?serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = ""; // set if you have a password

    // UI components for Books
    private JTable booksTable;
    private DefaultTableModel booksModel;
    private JTextField bTitleField, bAuthorField, bPublisherField, bQuantityField, bSearchField;
    private JButton bAddBtn, bUpdateBtn, bDeleteBtn, bSearchBtn, bRefreshBooksBtn;

    // UI components for Members
    private JTable membersTable;
    private DefaultTableModel membersModel;
    private JTextField mNameField, mContactField, mSearchField;
    private JButton mAddBtn, mUpdateBtn, mDeleteBtn, mSearchMemberBtn, mRefreshMembersBtn;

    // UI components for Issue/Return
    private JComboBox<String> cbBooksForIssue, cbMembersForIssue;
    private JButton issueBtn, returnBtn;
    private JTextArea issueLogArea;

    public librarymanagementsystem() {
        setTitle("Library Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Books", buildBooksPanel());
        tabs.addTab("Members", buildMembersPanel());
        tabs.addTab("Issue/Return", buildIssuePanel());

        add(tabs);
        initListeners();

        // load initial data
        refreshBooksTable();
        refreshMembersTable();
        populateIssueCombos();
    }

    // ---------- UI BUILDERS ----------
    private JPanel buildBooksPanel() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));

        bTitleField = new JTextField(15);
        bAuthorField = new JTextField(12);
        bPublisherField = new JTextField(12);
        bQuantityField = new JTextField(4);

        bAddBtn = new JButton("Add Book");
        bUpdateBtn = new JButton("Update Selected");
        bDeleteBtn = new JButton("Delete Selected");
        bSearchField = new JTextField(12);
        bSearchBtn = new JButton("Search");
        bRefreshBooksBtn = new JButton("Refresh");

        top.add(new JLabel("Title:")); top.add(bTitleField);
        top.add(new JLabel("Author:")); top.add(bAuthorField);
        top.add(new JLabel("Publisher:")); top.add(bPublisherField);
        top.add(new JLabel("Qty:")); top.add(bQuantityField);
        top.add(bAddBtn); top.add(bUpdateBtn); top.add(bDeleteBtn);
        top.add(new JLabel("Search:")); top.add(bSearchField); top.add(bSearchBtn); top.add(bRefreshBooksBtn);

        booksModel = new DefaultTableModel(new String[]{"ID","Title","Author","Publisher","Qty"}, 0) {
            public boolean isCellEditable(int r, int c){ return false; }
        };
        booksTable = new JTable(booksModel);
        booksTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(booksTable);

        p.add(top, BorderLayout.NORTH);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildMembersPanel() {
        JPanel p = new JPanel(new BorderLayout(8,8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));

        mNameField = new JTextField(15);
        mContactField = new JTextField(12);

        mAddBtn = new JButton("Add Member");
        mUpdateBtn = new JButton("Update Selected");
        mDeleteBtn = new JButton("Delete Selected");
        mSearchField = new JTextField(12);
        mSearchMemberBtn = new JButton("Search");
        mRefreshMembersBtn = new JButton("Refresh");

        top.add(new JLabel("Name:")); top.add(mNameField);
        top.add(new JLabel("Contact:")); top.add(mContactField);
        top.add(mAddBtn); top.add(mUpdateBtn); top.add(mDeleteBtn);
        top.add(new JLabel("Search:")); top.add(mSearchField); top.add(mSearchMemberBtn); top.add(mRefreshMembersBtn);

        membersModel = new DefaultTableModel(new String[]{"ID","Name","Contact"}, 0) {
            public boolean isCellEditable(int r, int c){ return false; }
        };
        membersTable = new JTable(membersModel);
        membersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scroll = new JScrollPane(membersTable);

        p.add(top, BorderLayout.NORTH);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildIssuePanel() {
        JPanel p = new JPanel(new BorderLayout(8,8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));

        cbBooksForIssue = new JComboBox<>();
        cbMembersForIssue = new JComboBox<>();
        issueBtn = new JButton("Issue Book");
        returnBtn = new JButton("Return Book");

        top.add(new JLabel("Book:")); top.add(cbBooksForIssue);
        top.add(new JLabel("Member:")); top.add(cbMembersForIssue);
        top.add(issueBtn); top.add(returnBtn);

        issueLogArea = new JTextArea(12, 60);
        issueLogArea.setEditable(false);
        JScrollPane logScroll = new JScrollPane(issueLogArea);

        p.add(top, BorderLayout.NORTH);
        p.add(logScroll, BorderLayout.CENTER);
        return p;
    }

    // ---------- Listeners ----------
    private void initListeners() {
        bAddBtn.addActionListener(e -> addBook());
        bUpdateBtn.addActionListener(e -> updateSelectedBook());
        bDeleteBtn.addActionListener(e -> deleteSelectedBook());
        bSearchBtn.addActionListener(e -> searchBooks());
        bRefreshBooksBtn.addActionListener(e -> refreshBooksTable());

        mAddBtn.addActionListener(e -> addMember());
        mUpdateBtn.addActionListener(e -> updateSelectedMember());
        mDeleteBtn.addActionListener(e -> deleteSelectedMember());
        mSearchMemberBtn.addActionListener(e -> searchMembers());
        mRefreshMembersBtn.addActionListener(e -> refreshMembersTable());

        issueBtn.addActionListener(e -> issueBook());
        returnBtn.addActionListener(e -> returnBook());

        // when selecting a book in table, populate fields for convenience
        booksTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && booksTable.getSelectedRow() != -1) {
                int r = booksTable.getSelectedRow();
                bTitleField.setText(booksModel.getValueAt(r,1).toString());
                bAuthorField.setText(booksModel.getValueAt(r,2).toString());
                bPublisherField.setText(booksModel.getValueAt(r,3).toString());
                bQuantityField.setText(booksModel.getValueAt(r,4).toString());
            }
        });

        membersTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && membersTable.getSelectedRow() != -1) {
                int r = membersTable.getSelectedRow();
                mNameField.setText(membersModel.getValueAt(r,1).toString());
                mContactField.setText(membersModel.getValueAt(r,2).toString());
            }
        });
    }

    // ---------- Book operations ----------
    private void addBook() {
        String title = bTitleField.getText().trim();
        String author = bAuthorField.getText().trim();
        String publisher = bPublisherField.getText().trim();
        String qtys = bQuantityField.getText().trim();
        if (title.isEmpty()) { showError("Title is required."); return; }
        int qty = parseIntSafe(qtys, 0);
        String sql = "INSERT INTO books (title, author, publisher, quantity) VALUES (?,?,?,?)";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setString(3, publisher);
            ps.setInt(4, qty);
            ps.executeUpdate();
            showInfo("Book added.");
            refreshBooksTable();
            clearBookFields();
            populateIssueCombos();
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    private void updateSelectedBook() {
        int r = booksTable.getSelectedRow();
        if (r == -1) { showError("Select a book row to update."); return; }
        int id = Integer.parseInt(booksModel.getValueAt(r,0).toString());
        String title = bTitleField.getText().trim();
        String author = bAuthorField.getText().trim();
        String publisher = bPublisherField.getText().trim();
        int qty = parseIntSafe(bQuantityField.getText().trim(), 0);
        if (title.isEmpty()) { showError("Title is required."); return; }
        String sql = "UPDATE books SET title=?,author=?,publisher=?,quantity=? WHERE id=?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1,title); ps.setString(2,author); ps.setString(3,publisher); ps.setInt(4,qty); ps.setInt(5,id);
            ps.executeUpdate();
            showInfo("Book updated.");
            refreshBooksTable();
            populateIssueCombos();
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    private void deleteSelectedBook() {
        int r = booksTable.getSelectedRow();
        if (r == -1) { showError("Select a book row to delete."); return; }
        int id = Integer.parseInt(booksModel.getValueAt(r,0).toString());
        if (confirm("Delete selected book?")) {
            String sql = "DELETE FROM books WHERE id=?";
            try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, id); ps.executeUpdate();
                showInfo("Deleted.");
                refreshBooksTable();
                populateIssueCombos();
            } catch (SQLException ex) { showError(ex.getMessage()); }
        }
    }

    private void searchBooks() {
        String term = bSearchField.getText().trim();
        if (term.isEmpty()) { refreshBooksTable(); return; }
        booksModel.setRowCount(0);
        String sql = "SELECT id,title,author,publisher,quantity FROM books WHERE title LIKE ? OR author LIKE ? OR publisher LIKE ?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            String p = "%" + term + "%";
            ps.setString(1,p); ps.setString(2,p); ps.setString(3,p);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                booksModel.addRow(new Object[]{
                        rs.getInt("id"), rs.getString("title"), rs.getString("author"),
                        rs.getString("publisher"), rs.getInt("quantity")
                });
            }
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    private void refreshBooksTable() {
        booksModel.setRowCount(0);
        String sql = "SELECT id,title,author,publisher,quantity FROM books ORDER BY id DESC";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                booksModel.addRow(new Object[]{
                        rs.getInt("id"), rs.getString("title"), rs.getString("author"),
                        rs.getString("publisher"), rs.getInt("quantity")
                });
            }
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    // ---------- Member operations ----------
    private void addMember() {
        String name = mNameField.getText().trim();
        String contact = mContactField.getText().trim();
        if (name.isEmpty()) { showError("Name is required."); return; }
        String sql = "INSERT INTO members (name, contact) VALUES (?,?)";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name); ps.setString(2, contact); ps.executeUpdate();
            showInfo("Member added.");
            refreshMembersTable();
            clearMemberFields();
            populateIssueCombos();
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    private void updateSelectedMember() {
        int r = membersTable.getSelectedRow();
        if (r == -1) { showError("Select a member to update."); return; }
        int id = Integer.parseInt(membersModel.getValueAt(r,0).toString());
        String name = mNameField.getText().trim();
        String contact = mContactField.getText().trim();
        if (name.isEmpty()) { showError("Name is required."); return; }
        String sql = "UPDATE members SET name=?, contact=? WHERE id=?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name); ps.setString(2, contact); ps.setInt(3, id); ps.executeUpdate();
            showInfo("Member updated.");
            refreshMembersTable();
            populateIssueCombos();
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    private void deleteSelectedMember() {
        int r = membersTable.getSelectedRow();
        if (r == -1) { showError("Select a member to delete."); return; }
        int id = Integer.parseInt(membersModel.getValueAt(r,0).toString());
        if (confirm("Delete selected member?")) {
            String sql = "DELETE FROM members WHERE id=?";
            try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, id); ps.executeUpdate(); showInfo("Deleted.");
                refreshMembersTable();
                populateIssueCombos();
            } catch (SQLException ex) { showError(ex.getMessage()); }
        }
    }

    private void searchMembers() {
        String term = mSearchField.getText().trim();
        if (term.isEmpty()) { refreshMembersTable(); return; }
        membersModel.setRowCount(0);
        String sql = "SELECT id,name,contact FROM members WHERE name LIKE ? OR contact LIKE ?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            String p = "%" + term + "%";
            ps.setString(1,p); ps.setString(2,p);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                membersModel.addRow(new Object[]{
                        rs.getInt("id"), rs.getString("name"), rs.getString("contact")
                });
            }
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    private void refreshMembersTable() {
        membersModel.setRowCount(0);
        String sql = "SELECT id,name,contact FROM members ORDER BY id DESC";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                membersModel.addRow(new Object[]{
                        rs.getInt("id"), rs.getString("name"), rs.getString("contact")
                });
            }
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    // ---------- Issue / Return ----------
    private void issueBook() {
        String bookSelection = (String) cbBooksForIssue.getSelectedItem();
        String memberSelection = (String) cbMembersForIssue.getSelectedItem();
        if (bookSelection == null || memberSelection == null) { showError("Select book and member."); return; }

        int bookId = parseIdFromCombo(bookSelection);
        int memberId = parseIdFromCombo(memberSelection);

        // check quantity
        String qsql = "SELECT quantity, title FROM books WHERE id=?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(qsql)) {
            ps.setInt(1, bookId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) { showError("Book not found."); return; }
            int qty = rs.getInt("quantity");
            String title = rs.getString("title");
            if (qty <= 0) { showError("No copies available to issue."); return; }

            // insert into issues
            String isql = "INSERT INTO issues (book_id, member_id, issue_date) VALUES (?,?,?)";
            try (PreparedStatement ips = c.prepareStatement(isql)) {
                ips.setInt(1, bookId);
                ips.setInt(2, memberId);
                ips.setDate(3, Date.valueOf(LocalDate.now()));
                ips.executeUpdate();
            }
            // decrement quantity
            String dsql = "UPDATE books SET quantity = quantity - 1 WHERE id=?";
            try (PreparedStatement dps = c.prepareStatement(dsql)) {
                dps.setInt(1, bookId);
                dps.executeUpdate();
            }

            String log = String.format("Issued '%s' to member id %d on %s\n", title, memberId, LocalDate.now());
            issueLogArea.append(log);
            showInfo("Book issued.");
            refreshBooksTable();
            populateIssueCombos();
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    private void returnBook() {
        // For simplicity: ask user for issue id to return
        String sid = JOptionPane.showInputDialog(this, "Enter Issue ID to return (from issues table):");
        if (sid == null || sid.trim().isEmpty()) return;
        int issueId;
        try { issueId = Integer.parseInt(sid.trim()); } catch (NumberFormatException ex) { showError("Invalid id"); return; }

        String q = "SELECT book_id, return_date FROM issues WHERE id=?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(q)) {
            ps.setInt(1, issueId);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) { showError("Issue record not found."); return; }
            Date ret = rs.getDate("return_date");
            if (ret != null) { showError("This issue is already returned on " + ret); return; }
            int bookId = rs.getInt("book_id");

            // update return_date
            String us = "UPDATE issues SET return_date = ? WHERE id=?";
            try (PreparedStatement ups = c.prepareStatement(us)) {
                ups.setDate(1, Date.valueOf(LocalDate.now())); ups.setInt(2, issueId); ups.executeUpdate();
            }
            // increment quantity
            String inc = "UPDATE books SET quantity = quantity + 1 WHERE id=?";
            try (PreparedStatement ips = c.prepareStatement(inc)) {
                ips.setInt(1, bookId); ips.executeUpdate();
            }
            issueLogArea.append(String.format("Returned issue id %d on %s\n", issueId, LocalDate.now()));
            showInfo("Book returned.");
            refreshBooksTable();
            populateIssueCombos();
        } catch (SQLException ex) { showError(ex.getMessage()); }
    }

    // ---------- Helpers ----------
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    private int parseIntSafe(String s, int defaultVal) {
        try { return Integer.parseInt(s); } catch (Exception e) { return defaultVal; }
    }

    private void showError(String msg) { JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE); }
    private void showInfo(String msg) { JOptionPane.showMessageDialog(this, msg, "Info", JOptionPane.INFORMATION_MESSAGE); }
    private boolean confirm(String msg) { return JOptionPane.showConfirmDialog(this, msg, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION; }

    private void clearBookFields() {
        bTitleField.setText(""); bAuthorField.setText(""); bPublisherField.setText(""); bQuantityField.setText("");
    }

    private void clearMemberFields() {
        mNameField.setText(""); mContactField.setText("");
    }

    private void populateIssueCombos() {
        cbBooksForIssue.removeAllItems();
        cbMembersForIssue.removeAllItems();
        // books
        String bsql = "SELECT id, title, quantity FROM books ORDER BY title";
        String msql = "SELECT id, name FROM members ORDER BY name";
        try (Connection c = getConnection();
             PreparedStatement bp = c.prepareStatement(bsql);
             ResultSet brs = bp.executeQuery()) {
            while (brs.next()) {
                int id = brs.getInt("id");
                String t = brs.getString("title");
                int q = brs.getInt("quantity");
                cbBooksForIssue.addItem(id + " - " + t + " (qty:" + q + ")");
            }
            try (PreparedStatement mp = c.prepareStatement(msql);
                 ResultSet mrs = mp.executeQuery()) {
                while (mrs.next()) {
                    int id = mrs.getInt("id");
                    String n = mrs.getString("name");
                    cbMembersForIssue.addItem(id + " - " + n);
                }
            }
        } catch (SQLException ex) {
            // ignore if tables empty or DB not ready
        }
    }

    private int parseIdFromCombo(String combo) {
        // expects "123 - Title..."
        try {
            String[] parts = combo.split("\\s*-\\s*", 2);
            return Integer.parseInt(parts[0].trim());
        } catch (Exception e) { return -1; }
    }

    // ---------- main ----------
    public static void main(String[] args) {
        // Ensure JDBC driver present: automatic for newer connectors, else Class.forName
        SwingUtilities.invokeLater(() -> {
            librarymanagementsystem app = new librarymanagementsystem();
            app.setVisible(true);
        });
    }
}