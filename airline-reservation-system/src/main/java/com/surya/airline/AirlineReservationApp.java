package com.surya.airline;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.time.LocalDate;
import java.util.Base64;

/**
 * Airline Reservation System
 * Java Swing + SQLite demonstration implementation.
 */
public class AirlineReservationApp {
    private static final String DB_URL = "jdbc:sqlite:airline_reservation.db";
    private static final Color NAVY = new Color(22, 45, 78);
    private static final Color BLUE = new Color(36, 111, 180);
    private static String loggedInEmail;
    private static String loggedInName;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                initializeDatabase();
                showLogin();
            } catch (Exception ex) {
                showError("Could not start application: " + ex.getMessage());
            }
        });
    }

    private static Connection connect() throws SQLException {
        Connection c = DriverManager.getConnection(DB_URL);
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
        }
        return c;
    }

    private static void initializeDatabase() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS users (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  full_name TEXT NOT NULL,
                  email TEXT NOT NULL UNIQUE,
                  phone TEXT,
                  password_hash TEXT NOT NULL,
                  created_at TEXT DEFAULT CURRENT_TIMESTAMP
                )
                """);
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS flights (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  flight_number TEXT NOT NULL UNIQUE,
                  flight_name TEXT NOT NULL,
                  origin TEXT NOT NULL,
                  destination TEXT NOT NULL,
                  departure_time TEXT NOT NULL,
                  arrival_time TEXT NOT NULL,
                  total_seats INTEGER NOT NULL CHECK(total_seats > 0),
                  available_seats INTEGER NOT NULL CHECK(available_seats >= 0),
                  fare REAL NOT NULL CHECK(fare >= 0)
                )
                """);
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS bookings (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  booking_ref TEXT NOT NULL UNIQUE,
                  user_id INTEGER NOT NULL,
                  flight_id INTEGER NOT NULL,
                  seats INTEGER NOT NULL CHECK(seats > 0),
                  total_amount REAL NOT NULL,
                  status TEXT NOT NULL DEFAULT 'CONFIRMED',
                  booked_at TEXT DEFAULT CURRENT_TIMESTAMP,
                  FOREIGN KEY(user_id) REFERENCES users(id),
                  FOREIGN KEY(flight_id) REFERENCES flights(id)
                )
                """);
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS payments (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  booking_id INTEGER NOT NULL,
                  payment_method TEXT NOT NULL,
                  amount REAL NOT NULL,
                  payment_status TEXT NOT NULL,
                  paid_at TEXT DEFAULT CURRENT_TIMESTAMP,
                  FOREIGN KEY(booking_id) REFERENCES bookings(id)
                )
                """);
        }
        try (Connection c = connect();
             PreparedStatement p = c.prepareStatement("SELECT COUNT(*) FROM flights");
             ResultSet rs = p.executeQuery()) {
            if (rs.next() && rs.getInt(1) == 0) seedFlights(c);
        }
    }

    private static void seedFlights(Connection c) throws SQLException {
        String[][] data = {
            {"AI101","Air India","Chennai","Mumbai","2027-01-10 06:00","2027-01-10 08:00","120","5200"},
            {"6E204","IndiGo","Chennai","Delhi","2027-01-10 09:30","2027-01-10 12:20","150","6100"},
            {"UK330","Vistara","Mumbai","Bengaluru","2027-01-11 07:15","2027-01-11 09:00","100","4300"},
            {"AI415","Air India","Delhi","Kolkata","2027-01-11 13:00","2027-01-11 15:10","110","4800"},
            {"6E512","IndiGo","Bengaluru","Chennai","2027-01-12 18:00","2027-01-12 19:05","160","3500"},
            {"SG620","SpiceJet","Hyderabad","Mumbai","2027-01-12 10:10","2027-01-12 11:45","90","3900"},
            {"AI720","Air India","Chennai","Hyderabad","2027-01-13 14:00","2027-01-13 15:15","100","3200"},
            {"6E808","IndiGo","Kolkata","Delhi","2027-01-14 08:20","2027-01-14 10:40","140","5600"}
        };
        String sql = """
            INSERT INTO flights(flight_number,flight_name,origin,destination,
            departure_time,arrival_time,total_seats,available_seats,fare)
            VALUES(?,?,?,?,?,?,?,?,?)
            """;
        try (PreparedStatement p = c.prepareStatement(sql)) {
            for (String[] row : data) {
                for (int i = 0; i < row.length; i++) p.setString(i + 1, row[i]);
                p.setInt(8, Integer.parseInt(row[6]));
                p.setDouble(9, Double.parseDouble(row[7]));
                p.addBatch();
            }
            p.executeBatch();
        }
    }

    private static String hashPassword(String password) throws Exception {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(salt);
        byte[] hash = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(salt) + ":" +
               Base64.getEncoder().encodeToString(hash);
    }

    private static boolean verifyPassword(String password, String stored) throws Exception {
        String[] parts = stored.split(":");
        byte[] salt = Base64.getDecoder().decode(parts[0]);
        byte[] expected = Base64.getDecoder().decode(parts[1]);
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(salt);
        byte[] actual = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return MessageDigest.isEqual(expected, actual);
    }

    private static void showLogin() {
        JFrame f = frame("Airline Reservation System - Login", 430, 330);
        JPanel panel = basePanel();
        panel.add(title("AIRLINE RESERVATION SYSTEM"));
        panel.add(label("Email address"));
        JTextField email = new JTextField();
        panel.add(email);
        panel.add(label("Password"));
        JPasswordField password = new JPasswordField();
        panel.add(password);
        JButton login = button("Login");
        JButton register = button("Create account");
        panel.add(login);
        panel.add(register);
        login.addActionListener(e -> {
            try (Connection c = connect();
                 PreparedStatement p = c.prepareStatement(
                     "SELECT id,full_name,password_hash FROM users WHERE email=?")) {
                p.setString(1, email.getText().trim().toLowerCase());
                try (ResultSet rs = p.executeQuery()) {
                    if (rs.next() && verifyPassword(new String(password.getPassword()), rs.getString(3))) {
                        loggedInEmail = email.getText().trim().toLowerCase();
                        loggedInName = rs.getString(2);
                        f.dispose();
                        showDashboard();
                    } else showError("Invalid email or password.");
                }
            } catch (Exception ex) { showError(ex.getMessage()); }
        });
        register.addActionListener(e -> { f.dispose(); showRegister(); });
        f.setContentPane(panel);
        f.setVisible(true);
    }

    private static void showRegister() {
        JFrame f = frame("Create customer account", 450, 420);
        JPanel p = basePanel();
        p.add(title("CUSTOMER REGISTRATION"));
        JTextField name = field(p, "Full name");
        JTextField email = field(p, "Email address");
        JTextField phone = field(p, "Phone number");
        JPasswordField pass = new JPasswordField();
        p.add(label("Password")); p.add(pass);
        JButton create = button("Register");
        JButton back = button("Back to login");
        p.add(create); p.add(back);
        create.addActionListener(e -> {
            if (name.getText().isBlank() || email.getText().isBlank() || pass.getPassword().length < 6) {
                showError("Enter your name and email. Password must contain at least 6 characters.");
                return;
            }
            try (Connection c = connect();
                 PreparedStatement q = c.prepareStatement(
                     "INSERT INTO users(full_name,email,phone,password_hash) VALUES(?,?,?,?)")) {
                q.setString(1, name.getText().trim());
                q.setString(2, email.getText().trim().toLowerCase());
                q.setString(3, phone.getText().trim());
                q.setString(4, hashPassword(new String(pass.getPassword())));
                q.executeUpdate();
                showMessage("Registration successful. Please log in.");
                f.dispose(); showLogin();
            } catch (SQLException ex) {
                showError(ex.getMessage().contains("UNIQUE") ? "This email is already registered." : ex.getMessage());
            } catch (Exception ex) { showError(ex.getMessage()); }
        });
        back.addActionListener(e -> { f.dispose(); showLogin(); });
        f.setContentPane(p); f.setVisible(true);
    }

    private static void showDashboard() {
        JFrame f = frame("Airline Reservation System", 900, 610);
        JPanel root = new JPanel(new BorderLayout(10,10));
        root.setBorder(new EmptyBorder(14,14,14,14));
        root.add(title("Welcome, " + loggedInName), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Search & Book Flights", bookingPanel(f));
        tabs.addTab("My Bookings", bookingsPanel());
        tabs.addTab("Cancel Ticket", cancellationPanel(f));
        root.add(tabs, BorderLayout.CENTER);

        JButton logout = button("Logout");
        logout.addActionListener(e -> { loggedInEmail = null; loggedInName = null; f.dispose(); showLogin(); });
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(logout);
        root.add(bottom, BorderLayout.SOUTH);
        f.setContentPane(root); f.setVisible(true);
    }

    private static JPanel bookingPanel(JFrame parent) {
        JPanel panel = new JPanel(new BorderLayout(8,8));
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField origin = new JTextField(10), destination = new JTextField(10);
        search.add(new JLabel("From:")); search.add(origin);
        search.add(new JLabel("To:")); search.add(destination);
        JButton find = button("Search");
        search.add(find);
        panel.add(search, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID","Flight No.","Airline","From","To","Departure","Arrival","Seats","Fare (INR)"},0) {
            public boolean isCellEditable(int r,int c){ return false; }
        };
        JTable table = new JTable(model);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel action = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JSpinner seats = new JSpinner(new SpinnerNumberModel(1,1,9,1));
        JComboBox<String> payment = new JComboBox<>(new String[]{"UPI (demo)","Card (demo)","Pay at counter (demo)"});
        JButton book = button("Book selected flight");
        action.add(new JLabel("Seats:")); action.add(seats);
        action.add(new JLabel("Payment:")); action.add(payment); action.add(book);
        panel.add(action, BorderLayout.SOUTH);

        Runnable load = () -> {
            model.setRowCount(0);
            String sql = """
                SELECT id,flight_number,flight_name,origin,destination,departure_time,
                arrival_time,available_seats,fare FROM flights
                WHERE available_seats > 0 AND lower(origin) LIKE ? AND lower(destination) LIKE ?
                ORDER BY departure_time
                """;
            try (Connection c = connect(); PreparedStatement p = c.prepareStatement(sql)) {
                p.setString(1, "%" + origin.getText().trim().toLowerCase() + "%");
                p.setString(2, "%" + destination.getText().trim().toLowerCase() + "%");
                try (ResultSet rs = p.executeQuery()) {
                    while (rs.next()) model.addRow(new Object[]{
                        rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),
                        rs.getString(5),rs.getString(6),rs.getString(7),rs.getInt(8),
                        String.format("%.2f",rs.getDouble(9))});
                }
            } catch (SQLException ex) { showError(ex.getMessage()); }
        };
        find.addActionListener(e -> load.run());
        book.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { showError("Select a flight first."); return; }
            int flightId = (int) model.getValueAt(row,0);
            int count = (int) seats.getValue();
            String method = (String) payment.getSelectedItem();
            try {
                String ref = reserveFlight(flightId, count, method);
                showMessage("Booking confirmed! Your booking reference is " + ref);
                load.run();
            } catch (Exception ex) { showError(ex.getMessage()); }
        });
        load.run();
        return panel;
    }

    private static String reserveFlight(int flightId, int seats, String paymentMethod) throws Exception {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try {
                double fare;
                try (PreparedStatement p = c.prepareStatement(
                    "SELECT fare,available_seats FROM flights WHERE id=?")) {
                    p.setInt(1,flightId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Flight not found.");
                        fare = rs.getDouble(1);
                        if (rs.getInt(2) < seats) throw new SQLException("Not enough seats available.");
                    }
                }
                try (PreparedStatement p = c.prepareStatement(
                    "UPDATE flights SET available_seats=available_seats-? WHERE id=? AND available_seats>=?")) {
                    p.setInt(1,seats); p.setInt(2,flightId); p.setInt(3,seats);
                    if (p.executeUpdate()!=1) throw new SQLException("Seats are no longer available. Search again.");
                }
                int userId = findUserId(c);
                String ref = "ARS" + System.currentTimeMillis();
                int bookingId;
                try (PreparedStatement p = c.prepareStatement("""
                    INSERT INTO bookings(booking_ref,user_id,flight_id,seats,total_amount,status)
                    VALUES(?,?,?,?,?,'CONFIRMED')
                    """, Statement.RETURN_GENERATED_KEYS)) {
                    p.setString(1,ref); p.setInt(2,userId); p.setInt(3,flightId);
                    p.setInt(4,seats); p.setDouble(5,fare*seats); p.executeUpdate();
                    try (ResultSet keys = p.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Could not create booking.");
                        bookingId = keys.getInt(1);
                    }
                }
                try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO payments(booking_id,payment_method,amount,payment_status) VALUES(?,?,?,'DEMO_RECORDED')")) {
                    p.setInt(1,bookingId); p.setString(2,paymentMethod); p.setDouble(3,fare*seats); p.executeUpdate();
                }
                c.commit();
                return ref;
            } catch (Exception ex) { c.rollback(); throw ex; }
            finally { c.setAutoCommit(true); }
        }
    }

    private static int findUserId(Connection c) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT id FROM users WHERE email=?")) {
            p.setString(1,loggedInEmail);
            try (ResultSet rs=p.executeQuery()) {
                if (!rs.next()) throw new SQLException("Customer account not found.");
                return rs.getInt(1);
            }
        }
    }

    private static JPanel bookingsPanel() {
        JPanel p = new JPanel(new BorderLayout(8,8));
        DefaultTableModel model = new DefaultTableModel(
            new String[]{"Booking Ref","Flight","Airline","From","To","Departure","Seats","Amount (INR)","Status"},0) {
            public boolean isCellEditable(int r,int c){ return false; }
        };
        JTable table = new JTable(model);
        p.add(new JScrollPane(table),BorderLayout.CENTER);
        JButton refresh = button("Refresh");
        refresh.addActionListener(e -> loadBookings(model));
        p.add(refresh,BorderLayout.SOUTH);
        loadBookings(model);
        return p;
    }

    private static void loadBookings(DefaultTableModel model) {
        model.setRowCount(0);
        String sql = """
            SELECT b.booking_ref,f.flight_number,f.flight_name,f.origin,f.destination,
            f.departure_time,b.seats,b.total_amount,b.status
            FROM bookings b JOIN users u ON b.user_id=u.id
            JOIN flights f ON b.flight_id=f.id WHERE u.email=? ORDER BY b.booked_at DESC
            """;
        try (Connection c=connect(); PreparedStatement p=c.prepareStatement(sql)) {
            p.setString(1,loggedInEmail);
            try(ResultSet rs=p.executeQuery()){
                while(rs.next()) model.addRow(new Object[]{rs.getString(1),rs.getString(2),
                    rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),
                    rs.getInt(7),String.format("%.2f",rs.getDouble(8)),rs.getString(9)});
            }
        } catch(SQLException ex){showError(ex.getMessage());}
    }

    private static JPanel cancellationPanel(JFrame parent) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField ref = new JTextField(22);
        JButton cancel = button("Cancel booking");
        p.add(new JLabel("Booking reference:")); p.add(ref); p.add(cancel);
        cancel.addActionListener(e -> {
            if(ref.getText().isBlank()){showError("Enter your booking reference.");return;}
            int answer=JOptionPane.showConfirmDialog(parent,
                "Are you sure you want to cancel this booking?","Confirm cancellation",
                JOptionPane.YES_NO_OPTION);
            if(answer!=JOptionPane.YES_OPTION)return;
            try(Connection c=connect()){
                c.setAutoCommit(false);
                try{
                    int bookingId, flightId, seats;
                    try(PreparedStatement q=c.prepareStatement("""
                        SELECT b.id,b.flight_id,b.seats FROM bookings b JOIN users u ON b.user_id=u.id
                        WHERE b.booking_ref=? AND u.email=? AND b.status='CONFIRMED'
                        """)){
                        q.setString(1,ref.getText().trim());q.setString(2,loggedInEmail);
                        try(ResultSet rs=q.executeQuery()){
                            if(!rs.next())throw new SQLException("Active booking not found for your account.");
                            bookingId=rs.getInt(1);flightId=rs.getInt(2);seats=rs.getInt(3);
                        }
                    }
                    try(PreparedStatement q=c.prepareStatement("UPDATE bookings SET status='CANCELLED' WHERE id=?")){
                        q.setInt(1,bookingId);q.executeUpdate();
                    }
                    try(PreparedStatement q=c.prepareStatement(
                        "UPDATE flights SET available_seats=available_seats+? WHERE id=?")){
                        q.setInt(1,seats);q.setInt(2,flightId);q.executeUpdate();
                    }
                    try(PreparedStatement q=c.prepareStatement(
                        "UPDATE payments SET payment_status='CANCELLED_DEMO' WHERE booking_id=?")){
                        q.setInt(1,bookingId);q.executeUpdate();
                    }
                    c.commit();showMessage("Booking cancelled successfully. Seats have been released.");
                    ref.setText("");
                }catch(Exception ex){c.rollback();showError(ex.getMessage());}
                finally{c.setAutoCommit(true);}
            }catch(SQLException ex){showError(ex.getMessage());}
        });
        return p;
    }

    private static JFrame frame(String title,int w,int h){
        JFrame f=new JFrame(title);f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setSize(w,h);f.setLocationRelativeTo(null);return f;
    }
    private static JPanel basePanel(){
        JPanel p=new JPanel();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(22,35,22,35));return p;
    }
    private static JLabel title(String s){
        JLabel l=new JLabel(s);l.setFont(new Font("SansSerif",Font.BOLD,20));
        l.setForeground(NAVY);l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(0,0,18,0));return l;
    }
    private static JLabel label(String s){
        JLabel l=new JLabel(s);l.setBorder(new EmptyBorder(7,0,4,0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);return l;
    }
    private static JTextField field(JPanel p,String caption){
        p.add(label(caption));JTextField f=new JTextField();p.add(f);return f;
    }
    private static JButton button(String s){
        JButton b=new JButton(s);b.setBackground(BLUE);b.setForeground(Color.WHITE);
        b.setFocusPainted(false);return b;
    }
    private static void showMessage(String s){JOptionPane.showMessageDialog(null,s,"Airline Reservation System",JOptionPane.INFORMATION_MESSAGE);}
    private static void showError(String s){JOptionPane.showMessageDialog(null,s,"Airline Reservation System",JOptionPane.ERROR_MESSAGE);}
}
