package com.codegnan.app.cpms;

import java.sql.*;
import java.util.*;

import com.sun.jdi.connect.spi.Connection;

public class Main1 {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        String dbUrl = System.getenv().getOrDefault("CPMS_DB_URL", "jdbc:mysql://localhost:3306/campus_placement");
        String dbUser = System.getenv().getOrDefault("CPMS_DB_USER", "root");
        String dbPassword = System.getenv().getOrDefault("CPMS_DB_PASSWORD", "password");
        java.sql.Connection connection = null;

        try {
            connection = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
        } catch (SQLException e) {
            System.out.println("Could not connect to MySQL: " + e.getMessage());
            scanner.close();
            return;
        }

        boolean running = true;
        while (running) {
            System.out.println("\nMAIN MENU\n1. Register student\n2. Admin menu\n3. Student menu\n0. Exit");
            System.out.print("Choice: ");
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> {
                    System.out.print("Student name: ");
                    String studentName = scanner.nextLine().trim();
                    System.out.print("Department: ");
                    String department = scanner.nextLine().trim();
                    if (studentName.isBlank() || department.isBlank()) {
                        System.out.println("Name and department cannot be blank.");
                        break;
                    }
                    int[] marks = new int[6];
                    boolean validMarks = true;
                    for (int i = 0; i < marks.length; i++) {
                        System.out.print("Semester " + (i + 1) + " percentage (0-100): ");
                        String input = scanner.nextLine().trim();
                        try {
                            marks[i] = Integer.parseInt(input);
                            if (marks[i] < 0 || marks[i] > 100) throw new NumberFormatException();
                        } catch (NumberFormatException ex) {
                            System.out.println("Enter an integer from 0 to 100. Registration cancelled.");
                            validMarks = false;
                            break;
                        }
                    }
                    if (!validMarks) break;
                    System.out.print("Skills (comma-separated): ");
                    String skillInput = scanner.nextLine();
                    Set<String> skills = new HashSet<>();
                    for (String skill : skillInput.split(",")) {
                        String normalized = skill.trim().toUpperCase(Locale.ROOT);
                        if (!normalized.isBlank()) skills.add(normalized);
                    }
                    try {
                        connection.setAutoCommit(false);
                        int studentId;
                        try (PreparedStatement ps = connection.prepareStatement(
                                "INSERT INTO students(student_name, department) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                            ps.setString(1, studentName);
                            ps.setString(2, department);
                            ps.executeUpdate();
                            try (ResultSet keys = ps.getGeneratedKeys()) {
                                if (!keys.next()) throw new SQLException("Student ID was not generated.");
                                studentId = keys.getInt(1);
                            }
                        }
                        try (PreparedStatement ps = connection.prepareStatement(
                                "INSERT INTO student_semester_marks(student_id, semester_no, percentage) VALUES (?, ?, ?)")) {
                            for (int i = 0; i < marks.length; i++) {
                                ps.setInt(1, studentId);
                                ps.setInt(2, i + 1);
                                ps.setBigDecimal(3, new java.math.BigDecimal(marks[i]));
                                ps.addBatch();
                            }
                            ps.executeBatch();
                        }
                        try (PreparedStatement ps = connection.prepareStatement(
                                "INSERT INTO student_skills(student_id, skill_name) VALUES (?, ?)")) {
                            for (String skill : skills) {
                                ps.setInt(1, studentId);
                                ps.setString(2, skill);
                                ps.addBatch();
                            }
                            if (!skills.isEmpty()) ps.executeBatch();
                        }
                        connection.commit();
                        System.out.printf(Locale.ROOT, "Student saved. ID: %d | Average: %.2f%%%n", studentId,
                                Arrays.stream(marks).average().orElse(0));
                    } catch (SQLException e) {
                        try { connection.rollback(); } catch (SQLException rollbackError) {
                            System.out.println("Rollback failed: " + rollbackError.getMessage());
                        }
                        System.out.println("Registration failed: " + e.getMessage());
                    } finally {
                        try { connection.setAutoCommit(true); } catch (SQLException e) {
                            System.out.println("Could not restore auto-commit: " + e.getMessage());
                        }
                    }
                }
                case "2" -> {
                    boolean admin = true;
                    while (admin) {
                        System.out.println("\nADMIN MENU (0: College Admin)\n1. View all students\n2. Add a job\n3. View all jobs\n4. View all applications\n5. Update application status\n6. View reports\n0. Back to main menu");
                        System.out.print("Choice: ");
                        String adminChoice = scanner.nextLine().trim();
                        switch (adminChoice) {
                            case "1" -> {
                                String sql = "SELECT student_id, student_name, department FROM students ORDER BY student_id";
                                boolean found = false;
                                try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                                    while (rs.next()) {
                                        found = true;
                                        int id = rs.getInt("student_id");
                                        System.out.printf("ID %d | %s | %s%n", id, rs.getString("student_name"), rs.getString("department"));
                                        try (PreparedStatement marksPs = connection.prepareStatement(
                                                "SELECT semester_no, percentage FROM student_semester_marks WHERE student_id = ? ORDER BY semester_no")) {
                                            marksPs.setInt(1, id);
                                            try (ResultSet marksRs = marksPs.executeQuery()) {
                                                System.out.print("  Marks: ");
                                                while (marksRs.next()) System.out.print(marksRs.getInt(1) + ":" + marksRs.getBigDecimal(2) + "% ");
                                                System.out.println();
                                            }
                                        }
                                        try (PreparedStatement skillsPs = connection.prepareStatement(
                                                "SELECT skill_name FROM student_skills WHERE student_id = ? ORDER BY skill_name")) {
                                            skillsPs.setInt(1, id);
                                            try (ResultSet skillsRs = skillsPs.executeQuery()) {
                                                System.out.print("  Skills: ");
                                                boolean hasSkills = false;
                                                while (skillsRs.next()) { System.out.print(skillsRs.getString(1) + " "); hasSkills = true; }
                                                if (!hasSkills) System.out.print("None");
                                                System.out.println();
                                            }
                                        }
                                    }
                                } catch (SQLException e) { System.out.println("Could not read students: " + e.getMessage()); }
                                if (!found) System.out.println("No records found");
                            }
                            case "2" -> {
                                System.out.print("Company name: "); String company = scanner.nextLine().trim();
                                System.out.print("Job title: "); String title = scanner.nextLine().trim();
                                System.out.print("Minimum average percentage (0-100): "); String minText = scanner.nextLine().trim();
                                try {
                                    double min = Double.parseDouble(minText);
                                    if (company.isBlank() || title.isBlank() || min < 0 || min > 100) throw new IllegalArgumentException();
                                    try (PreparedStatement ps = connection.prepareStatement(
                                            "INSERT INTO jobs(company_name, job_title, min_percentage) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                                        ps.setString(1, company); ps.setString(2, title); ps.setBigDecimal(3, java.math.BigDecimal.valueOf(min));
                                        ps.executeUpdate();
                                        try (ResultSet keys = ps.getGeneratedKeys()) {
                                            if (keys.next()) System.out.println("Job saved. ID: " + keys.getInt(1));
                                            else System.out.println("Job saved, but no generated ID was returned.");
                                        }
                                    }
                                } catch (IllegalArgumentException e) {
                                    System.out.println("Enter nonblank names and a valid percentage from 0 to 100.");
                                } catch (SQLException e) { System.out.println("Could not add job: " + e.getMessage()); }
                            }
                            case "3" -> {
                                boolean found = false;
                                try (PreparedStatement ps = connection.prepareStatement(
                                        "SELECT job_id, company_name, job_title, min_percentage FROM jobs ORDER BY job_id"); ResultSet rs = ps.executeQuery()) {
                                    while (rs.next()) { found = true; System.out.printf(Locale.ROOT, "ID %d | %s | %s | Minimum %.2f%%%n", rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBigDecimal(4)); }
                                } catch (SQLException e) { System.out.println("Could not read jobs: " + e.getMessage()); }
                                if (!found) System.out.println("No records found");
                            }
                            case "4" -> {
                                boolean found = false;
                                String sql = "SELECT a.application_id, a.student_id, s.student_name, a.job_id, j.company_name, j.job_title, a.application_status FROM job_applications a JOIN students s ON s.student_id=a.student_id JOIN jobs j ON j.job_id=a.job_id ORDER BY a.application_id";
                                try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                                    while (rs.next()) { found = true; System.out.printf("Application %d | Student %d %s | Job %d %s - %s | %s%n", rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getInt(4), rs.getString(5), rs.getString(6), rs.getString(7)); }
                                } catch (SQLException e) { System.out.println("Could not read applications: " + e.getMessage()); }
                                if (!found) System.out.println("No records found");
                            }
                            case "5" -> {
                                System.out.print("Application ID: "); String idText = scanner.nextLine().trim();
                                System.out.print("New status (SELECTED or REJECTED): "); String status = scanner.nextLine().trim().toUpperCase(Locale.ROOT);
                                try {
                                    int id = Integer.parseInt(idText);
                                    if (id <= 0 || !(status.equals("SELECTED") || status.equals("REJECTED"))) throw new IllegalArgumentException();
                                    try (PreparedStatement ps = connection.prepareStatement(
                                            "UPDATE job_applications SET application_status = ? WHERE application_id = ? AND application_status = 'PENDING'")) {
                                        ps.setString(1, status); ps.setInt(2, id);
                                        if (ps.executeUpdate() == 1) System.out.println("Application status updated.");
                                        else System.out.println("Application not found or is no longer pending.");
                                    }
                                } catch (IllegalArgumentException e) { System.out.println("Enter a valid application ID and SELECTED or REJECTED."); }
                                catch (SQLException e) { System.out.println("Could not update application: " + e.getMessage()); }
                            }
                            case "6" -> {
                                try (PreparedStatement ps = connection.prepareStatement(
                                        "SELECT (SELECT COUNT(*) FROM students) AS total_students, (SELECT COUNT(*) FROM jobs) AS total_jobs, (SELECT COUNT(*) FROM job_applications) AS total_applications"); ResultSet rs = ps.executeQuery()) {
                                    if (rs.next()) System.out.printf("Students: %d | Jobs: %d | Applications: %d%n", rs.getLong(1), rs.getLong(2), rs.getLong(3));
                                } catch (SQLException e) { System.out.println("Could not read totals: " + e.getMessage()); }
                                long pending = 0, selected = 0, rejected = 0;
                                try (PreparedStatement ps = connection.prepareStatement(
                                        "SELECT application_status, COUNT(*) FROM job_applications GROUP BY application_status"); ResultSet rs = ps.executeQuery()) {
                                    while (rs.next()) {
                                        switch (rs.getString(1)) {
                                            case "PENDING" -> pending = rs.getLong(2);
                                            case "SELECTED" -> selected = rs.getLong(2);
                                            case "REJECTED" -> rejected = rs.getLong(2);
                                        }
                                    }
                                    System.out.printf("PENDING: %d | SELECTED: %d | REJECTED: %d%n", pending, selected, rejected);
                                } catch (SQLException e) { System.out.println("Could not read status counts: " + e.getMessage()); }
                            }
                            case "0" -> admin = false;
                            default -> System.out.println("Invalid choice. Enter a number from 0 to 6.");
                        }
                    }
                }
                case "3" -> {
                    System.out.print("Enter your student ID: ");
                    String idText = scanner.nextLine().trim();
                    try {
                        int studentId = Integer.parseInt(idText);
                        if (studentId <= 0) throw new NumberFormatException();
                        boolean studentExists;
                        try (PreparedStatement ps = connection.prepareStatement("SELECT student_name, department FROM students WHERE student_id = ?")) {
                            ps.setInt(1, studentId);
                            try (ResultSet rs = ps.executeQuery()) {
                                studentExists = rs.next();
                                if (studentExists) System.out.println("Student menu for " + rs.getString(1) + " (" + rs.getString(2) + ")");
                            }
                        }
                        if (!studentExists) { System.out.println("Student not found."); break; }
                        boolean studentMenu = true;
                        while (studentMenu) {
                            System.out.println("\nSTUDENT MENU\n1. View my profile\n2. View jobs\n3. Apply for a job\n4. View my applications\n0. Back to main menu");
                            System.out.print("Choice: ");
                            String studentChoice = scanner.nextLine().trim();
                            switch (studentChoice) {
                                case "1" -> {
                                    try (PreparedStatement ps = connection.prepareStatement("SELECT student_name, department FROM students WHERE student_id = ?")) {
                                        ps.setInt(1, studentId);
                                        try (ResultSet rs = ps.executeQuery()) { if (rs.next()) System.out.printf("ID %d | %s | %s%n", studentId, rs.getString(1), rs.getString(2)); }
                                    }
                                    try (PreparedStatement ps = connection.prepareStatement("SELECT semester_no, percentage FROM student_semester_marks WHERE student_id = ? ORDER BY semester_no")) {
                                        ps.setInt(1, studentId);
                                        try (ResultSet rs = ps.executeQuery()) {
                                            int count = 0; double total = 0; System.out.print("Marks: ");
                                            while (rs.next()) { double mark = rs.getBigDecimal(2).doubleValue(); total += mark; count++; System.out.print("S" + rs.getInt(1) + "=" + rs.getBigDecimal(2) + "% "); }
                                            if (count > 0) System.out.printf(Locale.ROOT, "| Average: %.2f%%%n", total / count); else System.out.println("No records found");
                                        }
                                    }
                                    try (PreparedStatement ps = connection.prepareStatement("SELECT skill_name FROM student_skills WHERE student_id = ? ORDER BY skill_name")) {
                                        ps.setInt(1, studentId);
                                        try (ResultSet rs = ps.executeQuery()) { System.out.print("Skills: "); boolean found = false; while (rs.next()) { found = true; System.out.print(rs.getString(1) + " "); } if (!found) System.out.print("None"); System.out.println(); }
                                    }
                                }
                                case "2" -> {
                                    boolean found = false;
                                    try (PreparedStatement ps = connection.prepareStatement("SELECT job_id, company_name, job_title, min_percentage FROM jobs ORDER BY job_id"); ResultSet rs = ps.executeQuery()) {
                                        while (rs.next()) { found = true; System.out.printf(Locale.ROOT, "ID %d | %s | %s | Minimum %.2f%%%n", rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBigDecimal(4)); }
                                    }
                                    if (!found) System.out.println("No records found");
                                }
                                case "3" -> {
                                    System.out.print("Job ID: "); String jobText = scanner.nextLine().trim();
                                    try {
                                        int jobId = Integer.parseInt(jobText);
                                        if (jobId <= 0) throw new NumberFormatException();
                                        double average;
                                        try (PreparedStatement ps = connection.prepareStatement("SELECT AVG(percentage), COUNT(*) FROM student_semester_marks WHERE student_id = ?")) {
                                            ps.setInt(1, studentId);
                                            try (ResultSet rs = ps.executeQuery()) { rs.next(); if (rs.getInt(2) != 6) { System.out.println("Student must have all six semester marks."); break; } average = rs.getDouble(1); }
                                        }
                                        java.math.BigDecimal minimum;
                                        try (PreparedStatement ps = connection.prepareStatement("SELECT min_percentage FROM jobs WHERE job_id = ?")) {
                                            ps.setInt(1, jobId);
                                            try (ResultSet rs = ps.executeQuery()) { if (!rs.next()) { System.out.println("Job not found."); break; } minimum = rs.getBigDecimal(1); }
                                        }
                                        if (java.math.BigDecimal.valueOf(average).compareTo(minimum) < 0) { System.out.printf(Locale.ROOT, "Not eligible. Average: %.2f%%; minimum: %s%%%n", average, minimum); break; }
                                        try (PreparedStatement check = connection.prepareStatement("SELECT 1 FROM job_applications WHERE student_id = ? AND job_id = ?")) {
                                            check.setInt(1, studentId); check.setInt(2, jobId);
                                            try (ResultSet rs = check.executeQuery()) { if (rs.next()) { System.out.println("You have already applied for this job."); break; } }
                                        }
                                        try (PreparedStatement ps = connection.prepareStatement("INSERT INTO job_applications(student_id, job_id, application_status) VALUES (?, ?, 'PENDING')")) {
                                            ps.setInt(1, studentId); ps.setInt(2, jobId); ps.executeUpdate(); System.out.println("Application submitted with status PENDING.");
                                        }
                                    } catch (NumberFormatException e) { System.out.println("Enter a valid job ID."); }
                                    catch (SQLException e) {
                                        if (e.getSQLState() != null && e.getSQLState().startsWith("23")) System.out.println("This application conflicts with an existing record.");
                                        else System.out.println("Could not submit application: " + e.getMessage());
                                    }
                                }
                                case "4" -> {
                                    boolean found = false;
                                    String sql = "SELECT a.application_id, j.job_title, j.company_name, a.application_status FROM job_applications a JOIN jobs j ON j.job_id=a.job_id WHERE a.student_id = ? ORDER BY a.application_id";
                                    try (PreparedStatement ps = connection.prepareStatement(sql)) {
                                        ps.setInt(1, studentId);
                                        try (ResultSet rs = ps.executeQuery()) { while (rs.next()) { found = true; System.out.printf("Application %d | %s - %s | %s%n", rs.getInt(1), rs.getString(3), rs.getString(2), rs.getString(4)); } }
                                    }
                                    if (!found) System.out.println("No records found");
                                }
                                case "0" -> studentMenu = false;
                                default -> System.out.println("Invalid choice. Enter a number from 0 to 4.");
                            }
                        }
                    } catch (NumberFormatException e) { System.out.println("Enter a valid student ID."); }
                    catch (SQLException e) { System.out.println("Student operation failed: " + e.getMessage()); }
                }
                case "0" -> running = false;
                default -> System.out.println("Invalid choice. Enter 0, 1, 2, or 3.");
            }
        }
        try { connection.close(); } catch (SQLException e) { System.out.println("Could not close database connection: " + e.getMessage()); }
        scanner.close();
        System.out.println("Goodbye.");
    }
}
