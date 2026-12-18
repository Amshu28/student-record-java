import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

/**
 * Case Study 1: Student Record Management System
 * AMC Engineering College (Autonomous) - Dept. of CSE - 25BCS302 (Module 2)
 *
 * Key OOP Concepts Demonstrated:
 *  - Encapsulation (private fields, getters/setters, input validation)
 *  - Constructor Overloading (Subject-Wise Marks vs Direct CGPA Entry)
 *  - Collections & Comparators (ArrayList, LinkedHashMap, custom sorting)
 *  - Exception Handling & Safe Input Parsing
 *  - File I/O Persistence (UTF-8 CSV load/save, CSV/JSON export, Marksheet .txt)
 *  - Basic Authentication (SHA-256 hashed passwords stored locally)
 */
public class StudentRecordManagementSystem {

    private static final String STUDENTS_FILE = "students_data.csv";
    private static final String USERS_FILE = "users_data.csv";

    private static final String[] BRANCHES = {
        "CSE", "ISE", "AI & ML", "AI & DS", "ECE", "EEE", "ME", "CE"
    };

    private static final String[] DEFAULT_SUBJECTS = {
        "Mathematics", "Data Structures", "OOP with Java", "Digital Logic", "Operating Systems"
    };

    private static final Scanner SCANNER = new Scanner(System.in);

    // ==================== 1. MODEL CLASSES ====================

    static class FacultyUser {
        private final String username;
        private final String passwordHash;
        private final String displayName;
        private final String role;

        public FacultyUser(String username, String passwordHash, String displayName, String role) {
            this.username = username;
            this.passwordHash = passwordHash;
            this.displayName = displayName;
            this.role = role;
        }

        public String getUsername() { return username; }
        public String getPasswordHash() { return passwordHash; }
        public String getDisplayName() { return displayName; }
        public String getRole() { return role; }
    }

    static class SubjectMark {
        private final String subjectName;
        private final double marks; // Out of 100

        public SubjectMark(String subjectName, double marks) {
            this.subjectName = subjectName.trim();
            this.marks = clamp(marks, 0.0, 100.0);
        }

        public String getSubjectName() { return subjectName; }
        public double getMarks() { return marks; }
        public String getLetterGrade() {
            if (marks >= 90) return "O";
            if (marks >= 80) return "A";
            if (marks >= 70) return "B+";
            if (marks >= 60) return "B";
            if (marks >= 50) return "C";
            if (marks >= 35) return "P";
            return "F";
        }
    }

    static class Student {
        private final String usn;
        private String fullName;
        private String branch;
        private int semester;
        private String phone;
        private String email;
        private double attendance;
        private String entryMode; // "SUBJECT_WISE" or "DIRECT_CGPA"
        private List<SubjectMark> subjects;
        private double totalMarks;
        private double maxMarks;
        private double percentage;
        private double cgpa;
        private String grade;

        // Overloaded Constructor 1: Subject-Wise Marks Entry
        public Student(String usn, String fullName, String branch, int semester,
                       String phone, String email, double attendance,
                       List<SubjectMark> subjects) {
            this.usn = usn.trim().toUpperCase(Locale.US);
            this.fullName = fullName.trim();
            this.branch = branch;
            this.semester = semester;
            this.phone = phone.trim();
            this.email = email == null ? "" : email.trim();
            this.attendance = roundTwo(clamp(attendance, 0.0, 100.0));
            this.subjects = new ArrayList<SubjectMark>(subjects);
            this.entryMode = "SUBJECT_WISE";
            recalculateFromSubjects();
        }

        // Overloaded Constructor 2: Direct CGPA Entry
        public Student(String usn, String fullName, String branch, int semester,
                       String phone, String email, double attendance,
                       double directCgpa) {
            this.usn = usn.trim().toUpperCase(Locale.US);
            this.fullName = fullName.trim();
            this.branch = branch;
            this.semester = semester;
            this.phone = phone.trim();
            this.email = email == null ? "" : email.trim();
            this.attendance = roundTwo(clamp(attendance, 0.0, 100.0));
            this.subjects = new ArrayList<SubjectMark>();
            this.entryMode = "DIRECT_CGPA";
            applyDirectCgpa(directCgpa);
        }

        private void recalculateFromSubjects() {
            if (subjects.isEmpty()) {
                this.totalMarks = 0.0;
                this.maxMarks = 0.0;
                this.percentage = 0.0;
                this.cgpa = 0.0;
                this.grade = "F";
                return;
            }
            double total = 0.0;
            boolean failedAnySubject = false;
            for (SubjectMark sm : subjects) {
                total += sm.getMarks();
                if (sm.getMarks() < 35.0) {
                    failedAnySubject = true;
                }
            }
            this.totalMarks = roundTwo(total);
            this.maxMarks = subjects.size() * 100.0;
            this.percentage = roundTwo((this.totalMarks / this.maxMarks) * 100.0);
            this.cgpa = roundTwo(clamp(this.percentage / 10.0, 0.0, 10.0));
            this.grade = failedAnySubject ? "F" : computeGrade(this.cgpa);
        }

        private void applyDirectCgpa(double directCgpa) {
            this.subjects.clear();
            this.totalMarks = 0.0;
            this.maxMarks = 0.0;
            this.cgpa = roundTwo(clamp(directCgpa, 0.0, 10.0));
            this.percentage = roundTwo(this.cgpa * 10.0);
            this.grade = computeGrade(this.cgpa);
        }

        public static String computeGrade(double cgpa) {
            if (cgpa >= 9.0) return "O";
            if (cgpa >= 8.0) return "A";
            if (cgpa >= 7.0) return "B+";
            if (cgpa >= 6.0) return "B";
            if (cgpa >= 5.0) return "C";
            if (cgpa >= 4.0) return "P";
            return "F";
        }

        public void updateSubjects(List<SubjectMark> newSubjects) {
            this.subjects = new ArrayList<SubjectMark>(newSubjects);
            this.entryMode = "SUBJECT_WISE";
            recalculateFromSubjects();
        }

        public void updateDirectCgpa(double newCgpa) {
            this.entryMode = "DIRECT_CGPA";
            applyDirectCgpa(newCgpa);
        }

        public String getAttendanceStatus() {
            if (attendance < 75.0) return "Shortage (<75%)";
            if (attendance < 85.0) return "Satisfactory";
            return "Good";
        }

        public String getResultStatus() {
            if ("F".equals(grade)) return "FAIL";
            if (attendance < 75.0) return "PASS (Low Att.)";
            return "PASS";
        }

        public boolean isPassed() {
            return !"F".equals(grade);
        }

        // Getters & Setters
        public String getUsn() { return usn; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName.trim(); }
        public String getBranch() { return branch; }
        public void setBranch(String branch) { this.branch = branch; }
        public int getSemester() { return semester; }
        public void setSemester(int semester) { this.semester = semester; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone.trim(); }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email == null ? "" : email.trim(); }
        public double getAttendance() { return attendance; }
        public void setAttendance(double attendance) { this.attendance = roundTwo(clamp(attendance, 0.0, 100.0)); }
        public String getEntryMode() { return entryMode; }
        public List<SubjectMark> getSubjects() { return Collections.unmodifiableList(subjects); }
        public double getTotalMarks() { return totalMarks; }
        public double getMaxMarks() { return maxMarks; }
        public double getPercentage() { return percentage; }
        public double getCgpa() { return cgpa; }
        public String getGrade() { return grade; }

        public String serializeSubjects() {
            if (subjects.isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < subjects.size(); i++) {
                if (i > 0) sb.append("|");
                SubjectMark sm = subjects.get(i);
                String safeName = sm.getSubjectName().replace("|", "/").replace("~", "-");
                sb.append(safeName).append("~").append(String.format(Locale.US, "%.2f", sm.getMarks()));
            }
            return sb.toString();
        }
    }

    // ==================== 2. AUTH MANAGER ====================

    static class AuthManager {
        private final Map<String, FacultyUser> users = new LinkedHashMap<String, FacultyUser>();

        public AuthManager() {
            loadUsers();
            // Ensure default faculty credentials always exist (for academic demo use)
            addDefaultUser("admin", "admin123", "System Administrator", "Admin");
            addDefaultUser("faculty", "amc2026", "Faculty Member", "Faculty");
            saveUsers();
        }

        private void addDefaultUser(String username, String rawPass, String displayName, String role) {
            String key = username.toLowerCase(Locale.US);
            if (!users.containsKey(key)) {
                users.put(key, new FacultyUser(key, hashPassword(rawPass), displayName, role));
            }
        }

        public FacultyUser login(String username, String password) {
            if (username == null || password == null) return null;
            FacultyUser user = users.get(username.trim().toLowerCase(Locale.US));
            if (user != null && user.getPasswordHash().equals(hashPassword(password))) {
                return user;
            }
            return null;
        }

        public boolean register(String username, String password, String displayName, String role) {
            String key = username.trim().toLowerCase(Locale.US);
            if (key.isEmpty() || password.length() < 4 || users.containsKey(key)) {
                return false;
            }
            users.put(key, new FacultyUser(key, hashPassword(password), displayName.trim(), role.trim()));
            saveUsers();
            return true;
        }

        public boolean userExists(String username) {
            return users.containsKey(username.trim().toLowerCase(Locale.US));
        }

        private void loadUsers() {
            File file = new File(USERS_FILE);
            if (!file.exists()) return;
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                boolean first = true;
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    List<String> cols = parseCsvLine(line);
                    if (first && !cols.isEmpty() && cols.get(0).equalsIgnoreCase("username")) {
                        first = false;
                        continue;
                    }
                    first = false;
                    if (cols.size() >= 4) {
                        String u = cols.get(0).trim().toLowerCase(Locale.US);
                        users.put(u, new FacultyUser(u, cols.get(1), cols.get(2), cols.get(3)));
                    }
                }
            } catch (IOException e) {
                System.out.println("[Warning] Could not read " + USERS_FILE + ": " + e.getMessage());
            }
        }

        private void saveUsers() {
            try (BufferedWriter bw = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(USERS_FILE), StandardCharsets.UTF_8))) {
                bw.write("username,passwordHash,displayName,role");
                bw.newLine();
                for (FacultyUser u : users.values()) {
                    bw.write(escapeCsv(u.getUsername()) + "," +
                             escapeCsv(u.getPasswordHash()) + "," +
                             escapeCsv(u.getDisplayName()) + "," +
                             escapeCsv(u.getRole()));
                    bw.newLine();
                }
            } catch (IOException e) {
                System.out.println("[Warning] Could not save " + USERS_FILE + ": " + e.getMessage());
            }
        }

        private static String hashPassword(String input) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
                StringBuilder hex = new StringBuilder();
                for (byte b : bytes) {
                    hex.append(String.format(Locale.US, "%02x", b));
                }
                return hex.toString();
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("SHA-256 algorithm not available.", e);
            }
        }
    }

    // ==================== 3. STUDENT MANAGER (CRUD + PERSISTENCE) ====================

    static class StudentManager {
        private final List<Student> students = new ArrayList<Student>();

        public StudentManager() {
            loadFromCsv(STUDENTS_FILE, false);
        }

        public List<Student> getAll() {
            return new ArrayList<Student>(students);
        }

        public int count() {
            return students.size();
        }

        public Student findByUsn(String usn) {
            if (usn == null) return null;
            String target = usn.trim().toUpperCase(Locale.US);
            for (Student s : students) {
                if (s.getUsn().equals(target)) {
                    return s;
                }
            }
            return null;
        }

        public boolean add(Student student) {
            if (findByUsn(student.getUsn()) != null) {
                return false;
            }
            students.add(student);
            saveToCsv(STUDENTS_FILE);
            return true;
        }

        public boolean delete(String usn) {
            Student s = findByUsn(usn);
            if (s == null) return false;
            students.remove(s);
            saveToCsv(STUDENTS_FILE);
            return true;
        }

        public void clearAll() {
            students.clear();
            saveToCsv(STUDENTS_FILE);
        }

        public void save() {
            saveToCsv(STUDENTS_FILE);
        }

        public boolean saveToCsv(String filePath) {
            try (BufferedWriter bw = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(filePath), StandardCharsets.UTF_8))) {
                bw.write("usn,fullName,branch,semester,phone,email,attendance,entryMode,cgpa,subjectsData");
                bw.newLine();
                for (Student s : students) {
                    bw.write(escapeCsv(s.getUsn()) + "," +
                             escapeCsv(s.getFullName()) + "," +
                             escapeCsv(s.getBranch()) + "," +
                             s.getSemester() + "," +
                             escapeCsv(s.getPhone()) + "," +
                             escapeCsv(s.getEmail()) + "," +
                             String.format(Locale.US, "%.2f", s.getAttendance()) + "," +
                             escapeCsv(s.getEntryMode()) + "," +
                             String.format(Locale.US, "%.2f", s.getCgpa()) + "," +
                             escapeCsv(s.serializeSubjects()));
                    bw.newLine();
                }
                return true;
            } catch (IOException e) {
                System.out.println("[Error] Failed to write CSV '" + filePath + "': " + e.getMessage());
                return false;
            }
        }

        public int loadFromCsv(String filePath, boolean reportErrors) {
            File file = new File(filePath);
            if (!file.exists()) {
                if (reportErrors) {
                    System.out.println("[Error] File not found: " + filePath);
                }
                return 0;
            }
            int imported = 0;
            int skipped = 0;
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                boolean first = true;
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    List<String> cols = parseCsvLine(line);
                    if (first && !cols.isEmpty() && cols.get(0).trim().equalsIgnoreCase("usn")) {
                        first = false;
                        continue;
                    }
                    first = false;
                    if (cols.size() < 9) {
                        skipped++;
                        continue;
                    }
                    try {
                        String usn = cols.get(0).trim().toUpperCase(Locale.US);
                        if (usn.isEmpty() || findByUsn(usn) != null) {
                            skipped++;
                            continue;
                        }
                        String name = cols.get(1).trim();
                        String branch = cols.get(2).trim();
                        int sem = Integer.parseInt(cols.get(3).trim());
                        if (sem < 1 || sem > 8) sem = 1;
                        String phone = cols.get(4).trim();
                        String email = cols.get(5).trim();
                        double attendance = Double.parseDouble(cols.get(6).trim());
                        String mode = cols.get(7).trim();
                        double cgpa = Double.parseDouble(cols.get(8).trim());
                        String subjData = cols.size() >= 10 ? cols.get(9).trim() : "";

                        Student st;
                        if ("SUBJECT_WISE".equalsIgnoreCase(mode) && !subjData.isEmpty()) {
                            List<SubjectMark> parsedSubjects = parseSubjects(subjData);
                            if (!parsedSubjects.isEmpty()) {
                                st = new Student(usn, name, branch, sem, phone, email, attendance, parsedSubjects);
                            } else {
                                st = new Student(usn, name, branch, sem, phone, email, attendance, cgpa);
                            }
                        } else {
                            st = new Student(usn, name, branch, sem, phone, email, attendance, cgpa);
                        }
                        students.add(st);
                        imported++;
                    } catch (NumberFormatException ex) {
                        skipped++;
                    }
                }
                if (reportErrors) {
                    saveToCsv(STUDENTS_FILE);
                    System.out.println("Import complete: " + imported + " added, " + skipped + " skipped (duplicates/invalid).");
                }
            } catch (IOException e) {
                if (reportErrors) {
                    System.out.println("[Error] Failed to read CSV: " + e.getMessage());
                }
            }
            return imported;
        }

        private List<SubjectMark> parseSubjects(String data) {
            List<SubjectMark> list = new ArrayList<SubjectMark>();
            String[] entries = data.split("\\|");
            for (String entry : entries) {
                if (entry.trim().isEmpty()) continue;
                String[] parts = entry.split("~", 2);
                if (parts.length == 2) {
                    try {
                        double m = Double.parseDouble(parts[1].trim());
                        list.add(new SubjectMark(parts[0].trim(), m));
                    } catch (NumberFormatException ignored) {
                        // Skip malformed subject token
                    }
                }
            }
            return list;
        }

        public boolean exportToJson(String filePath) {
            try (BufferedWriter bw = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(filePath), StandardCharsets.UTF_8))) {
                bw.write("[\n");
                for (int i = 0; i < students.size(); i++) {
                    Student s = students.get(i);
                    bw.write("  {\n");
                    bw.write("    \"usn\": \"" + escapeJson(s.getUsn()) + "\",\n");
                    bw.write("    \"fullName\": \"" + escapeJson(s.getFullName()) + "\",\n");
                    bw.write("    \"branch\": \"" + escapeJson(s.getBranch()) + "\",\n");
                    bw.write("    \"semester\": " + s.getSemester() + ",\n");
                    bw.write("    \"phone\": \"" + escapeJson(s.getPhone()) + "\",\n");
                    bw.write("    \"email\": \"" + escapeJson(s.getEmail()) + "\",\n");
                    bw.write("    \"attendance\": " + String.format(Locale.US, "%.2f", s.getAttendance()) + ",\n");
                    bw.write("    \"entryMode\": \"" + escapeJson(s.getEntryMode()) + "\",\n");
                    bw.write("    \"cgpa\": " + String.format(Locale.US, "%.2f", s.getCgpa()) + ",\n");
                    bw.write("    \"percentage\": " + String.format(Locale.US, "%.2f", s.getPercentage()) + ",\n");
                    bw.write("    \"grade\": \"" + escapeJson(s.getGrade()) + "\",\n");
                    bw.write("    \"status\": \"" + escapeJson(s.getResultStatus()) + "\",\n");
                    bw.write("    \"subjects\": [");
                    List<SubjectMark> subs = s.getSubjects();
                    if (!subs.isEmpty()) bw.write("\n");
                    for (int j = 0; j < subs.size(); j++) {
                        SubjectMark sm = subs.get(j);
                        bw.write("      {\"name\": \"" + escapeJson(sm.getSubjectName()) +
                                 "\", \"marks\": " + String.format(Locale.US, "%.2f", sm.getMarks()) +
                                 ", \"grade\": \"" + sm.getLetterGrade() + "\"}");
                        if (j < subs.size() - 1) bw.write(",");
                        bw.write("\n");
                    }
                    if (!subs.isEmpty()) bw.write("    ");
                    bw.write("]\n");
                    bw.write("  }");
                    if (i < students.size() - 1) bw.write(",");
                    bw.write("\n");
                }
                bw.write("]\n");
                return true;
            } catch (IOException e) {
                System.out.println("[Error] Failed to write JSON: " + e.getMessage());
                return false;
            }
        }
    }

    // ==================== 4. MAIN APPLICATION LOOP ====================

    public static void main(String[] args) {
        AuthManager auth = new AuthManager();
        StudentManager manager = new StudentManager();

        while (true) {
            FacultyUser loggedIn = runAuthGate(auth);
            if (loggedIn == null) {
                System.out.println("\nThank you for using Student Record Management System. Goodbye!");
                break;
            }
            runPortal(loggedIn, manager);
        }
    }

    // ==================== 5. LOGIN & REGISTRATION GATE ====================

    private static FacultyUser runAuthGate(AuthManager auth) {
        while (true) {
            printBanner("STUDENT RECORD MANAGEMENT SYSTEM",
                    "AMC Engineering College (Autonomous) | Dept. of CSE | 25BCS302");
            System.out.println("  Demo Accounts: admin / admin123  |  faculty / amc2026");
            printLine('-', 68);
            System.out.println("  1. Sign In");
            System.out.println("  2. Register New Account");
            System.out.println("  0. Exit Application");
            printLine('-', 68);

            int choice = readInt("Select option (0-2): ", 0, 2);
            if (choice == 0) {
                return null;
            } else if (choice == 1) {
                String user = readNonEmpty("Username: ");
                String pass = readNonEmpty("Password: ");
                FacultyUser account = auth.login(user, pass);
                if (account != null) {
                    System.out.println("\n[Success] Welcome, " + account.getDisplayName()
                            + " (" + account.getRole() + ")!");
                    return account;
                }
                System.out.println("\n[Error] Invalid username or password. Please try again.\n");
            } else {
                String username = readNonEmpty("Choose username: ").toLowerCase(Locale.US);
                if (auth.userExists(username)) {
                    System.out.println("\n[Error] Username already exists.\n");
                    continue;
                }
                String displayName = readNonEmpty("Full Name / Display Name: ");
                String role = readLineWithDefault("Role (default Faculty): ", "Faculty");
                String password = readNonEmpty("Create password (min 4 chars): ");
                if (password.length() < 4) {
                    System.out.println("\n[Error] Password must be at least 4 characters.\n");
                    continue;
                }
                if (auth.register(username, password, displayName, role)) {
                    System.out.println("\n[Success] Account created! You can now sign in.\n");
                } else {
                    System.out.println("\n[Error] Registration failed.\n");
                }
            }
        }
    }

    // ==================== 6. MAIN 4-PAGE PORTAL ====================

    private static void runPortal(FacultyUser user, StudentManager manager) {
        while (true) {
            printBanner("MAIN PORTAL  |  Signed in: " + user.getDisplayName() + " [" + user.getRole() + "]",
                    "Stored Records: " + manager.count() + "  |  Persistence: " + STUDENTS_FILE);
            System.out.println("  1. Add Student Details      (Subject-Wise Marks / Direct CGPA)");
            System.out.println("  2. Get Student Details      (View, Search, Filter, Edit, Marksheet, CSV/JSON)");
            System.out.println("  3. Analytics & Insights     (KPIs, Charts, Leaderboard, Alerts)");
            System.out.println("  4. Compare Students         (Side-by-Side Comparison & Winner)");
            System.out.println("  5. Logout");
            System.out.println("  0. Exit Application");
            printLine('=', 74);

            int choice = readInt("Select page (0-5): ", 0, 5);
            switch (choice) {
                case 1:
                    pageAddStudent(manager);
                    break;
                case 2:
                    pageGetStudents(manager);
                    break;
                case 3:
                    pageAnalytics(manager);
                    break;
                case 4:
                    pageCompareStudents(manager);
                    break;
                case 5:
                    System.out.println("\nLogged out successfully. Your data remains saved.");
                    return;
                case 0:
                    System.out.println("\nExiting Student Record Management System. Goodbye!");
                    System.exit(0);
                    break;
                default:
                    break;
            }
        }
    }

    // ==================== PAGE 1: ADD STUDENT DETAILS ====================

    private static void pageAddStudent(StudentManager manager) {
        printBanner("PAGE 1: ADD STUDENT DETAILS & MARKS",
                "Enrolls a new student using overloaded constructors.");

        String usn;
        while (true) {
            usn = readNonEmpty("USN (e.g., 1AM25CS001): ").toUpperCase(Locale.US);
            if (!usn.matches("[A-Z0-9]{4,20}")) {
                System.out.println("[Error] USN should be 4-20 letters/digits without spaces.");
                continue;
            }
            if (manager.findByUsn(usn) != null) {
                System.out.println("[Error] A student with USN '" + usn + "' already exists.");
                continue;
            }
            break;
        }

        String fullName = readNonEmpty("Full Name: ");
        String branch = selectBranch();
        int semester = readInt("Semester (1-8): ", 1, 8);
        String phone = readPhone();
        String email = readOptionalEmail();
        double attendance = readDouble("Attendance % (0-100): ", 0.0, 100.0);

        System.out.println("\nAcademic Entry Mode (Constructor Overloading):");
        System.out.println("  1. Subject-Wise Marks Entry");
        System.out.println("  2. Direct CGPA Entry");
        int mode = readInt("Select mode (1-2): ", 1, 2);

        Student student;
        if (mode == 1) {
            List<SubjectMark> subjects = readSubjectMarks();
            student = new Student(usn, fullName, branch, semester, phone, email, attendance, subjects);
        } else {
            double directCgpa = readDouble("Direct CGPA (0.0 - 10.0): ", 0.0, 10.0);
            student = new Student(usn, fullName, branch, semester, phone, email, attendance, directCgpa);
        }

        if (manager.add(student)) {
            System.out.println("\n[Saved] " + student.getFullName() + " (" + student.getUsn() + ")"
                    + " | CGPA: " + formatTwo(student.getCgpa())
                    + " | Grade: " + student.getGrade());
            printLiveScorecard(student);
        } else {
            System.out.println("[Error] Could not save student record.");
        }
        pause();
    }

    private static List<SubjectMark> readSubjectMarks() {
        int count = readInt("Number of subjects (1-8, default 5): ", 1, 8, 5);
        List<SubjectMark> list = new ArrayList<SubjectMark>();
        System.out.println("Press Enter on subject name to accept the suggested default.");
        for (int i = 0; i < count; i++) {
            String suggested = i < DEFAULT_SUBJECTS.length ? DEFAULT_SUBJECTS[i] : "Subject " + (i + 1);
            String name = readLineWithDefault("  Subject " + (i + 1) + " name [" + suggested + "]: ", suggested);
            double marks = readDouble("  Marks for " + name + " (0-100): ", 0.0, 100.0);
            list.add(new SubjectMark(name, marks));
        }
        return list;
    }

    private static void printLiveScorecard(Student s) {
        printLine('-', 64);
        System.out.println("  LIVE SCORECARD PREVIEW");
        printLine('-', 64);
        System.out.println("  Student    : " + s.getFullName() + " (" + s.getUsn() + ")");
        System.out.println("  Branch/Sem : " + s.getBranch() + " | Semester " + s.getSemester());
        System.out.println("  Entry Mode : " + ("SUBJECT_WISE".equals(s.getEntryMode())
                ? "Subject-Wise Marks (" + s.getSubjects().size() + " subjects)" : "Direct CGPA"));
        if ("SUBJECT_WISE".equals(s.getEntryMode())) {
            System.out.println("  Total Marks: " + formatTwo(s.getTotalMarks()) + " / " + formatTwo(s.getMaxMarks())
                    + " (" + formatTwo(s.getPercentage()) + "%)");
        }
        System.out.println("  CGPA/Grade : " + formatTwo(s.getCgpa()) + " / 10.0  [Grade " + s.getGrade() + "]");
        System.out.println("  Attendance : " + formatTwo(s.getAttendance()) + "% (" + s.getAttendanceStatus() + ")");
        System.out.println("  Result     : " + s.getResultStatus());
        printLine('-', 64);
    }

    // ==================== PAGE 2: GET STUDENT DETAILS ====================

    private static void pageGetStudents(StudentManager manager) {
        while (true) {
            printBanner("PAGE 2: GET STUDENT DETAILS & DIRECTORY",
                    "Total Stored Records: " + manager.count());
            System.out.println("  1. View All Students (Table)");
            System.out.println("  2. Search by USN or Name");
            System.out.println("  3. Filter (Branch / Semester / Grade)");
            System.out.println("  4. Sort & View Records");
            System.out.println("  5. View / Print Official Marksheet (.txt export)");
            System.out.println("  6. Edit Student Record");
            System.out.println("  7. Delete Student Record");
            System.out.println("  8. Export CSV");
            System.out.println("  9. Export JSON");
            System.out.println(" 10. Import CSV");
            System.out.println(" 11. Clear All Records");
            System.out.println("  0. Back to Main Portal");
            printLine('-', 74);

            int choice = readInt("Select action (0-11): ", 0, 11);
            switch (choice) {
                case 0:
                    return;
                case 1:
                    printStudentTable(manager.getAll(), "ALL STUDENT RECORDS");
                    pause();
                    break;
                case 2:
                    searchStudents(manager);
                    break;
                case 3:
                    filterStudents(manager);
                    break;
                case 4:
                    sortStudents(manager);
                    break;
                case 5:
                    viewOfficialMarksheet(manager);
                    break;
                case 6:
                    editStudent(manager);
                    break;
                case 7:
                    deleteStudent(manager);
                    break;
                case 8: {
                    String path = readLineWithDefault("Export CSV filename [students_export.csv]: ", "students_export.csv");
                    if (manager.saveToCsv(path)) {
                        System.out.println("[Success] Exported " + manager.count() + " record(s) to " + path);
                    }
                    pause();
                    break;
                }
                case 9: {
                    String path = readLineWithDefault("Export JSON filename [students_export.json]: ", "students_export.json");
                    if (manager.exportToJson(path)) {
                        System.out.println("[Success] Exported " + manager.count() + " record(s) to " + path);
                    }
                    pause();
                    break;
                }
                case 10: {
                    String path = readNonEmpty("Enter CSV file path to import: ");
                    manager.loadFromCsv(path, true);
                    pause();
                    break;
                }
                case 11: {
                    if (manager.count() == 0) {
                        System.out.println("Directory is already empty.");
                    } else {
                        String confirm = readNonEmpty("Type CONFIRM to delete ALL " + manager.count() + " records: ");
                        if ("CONFIRM".equals(confirm)) {
                            manager.clearAll();
                            System.out.println("[Done] All records deleted.");
                        } else {
                            System.out.println("Cancelled.");
                        }
                    }
                    pause();
                    break;
                }
                default:
                    break;
            }
        }
    }

    private static void printStudentTable(List<Student> list, String heading) {
        System.out.println("\n--- " + heading + " (" + list.size() + ") ---");
        if (list.isEmpty()) {
            System.out.println("  No matching student records found.");
            return;
        }
        printLine('-', 104);
        System.out.printf(Locale.US, "%-13s | %-20s | %-8s | %3s | %-7s | %5s | %-5s | %6s | %-15s%n",
                "USN", "FULL NAME", "BRANCH", "SEM", "MODE", "CGPA", "GRADE", "ATT %", "STATUS");
        printLine('-', 104);
        for (Student s : list) {
            String modeShort = "SUBJECT_WISE".equals(s.getEntryMode()) ? "Subj" : "Direct";
            System.out.printf(Locale.US, "%-13s | %-20s | %-8s | %3d | %-7s | %5.2f | %-5s | %5.1f%% | %-15s%n",
                    truncate(s.getUsn(), 13),
                    truncate(s.getFullName(), 20),
                    truncate(s.getBranch(), 8),
                    s.getSemester(),
                    modeShort,
                    s.getCgpa(),
                    s.getGrade(),
                    s.getAttendance(),
                    truncate(s.getResultStatus(), 15));
        }
        printLine('-', 104);
    }

    private static void searchStudents(StudentManager manager) {
        String query = readNonEmpty("Search USN or Name keyword: ").toLowerCase(Locale.US);
        List<Student> matches = new ArrayList<Student>();
        for (Student s : manager.getAll()) {
            if (s.getUsn().toLowerCase(Locale.US).contains(query) ||
                s.getFullName().toLowerCase(Locale.US).contains(query)) {
                matches.add(s);
            }
        }
        printStudentTable(matches, "SEARCH RESULTS FOR '" + query + "'");
        pause();
    }

    private static void filterStudents(StudentManager manager) {
        System.out.println("  1. Filter by Branch");
        System.out.println("  2. Filter by Semester");
        System.out.println("  3. Filter by Grade");
        int option = readInt("Select filter (1-3): ", 1, 3);

        List<Student> filtered = new ArrayList<Student>();
        String title = "";
        if (option == 1) {
            String branch = selectBranch();
            title = "BRANCH = " + branch;
            for (Student s : manager.getAll()) {
                if (s.getBranch().equalsIgnoreCase(branch)) filtered.add(s);
            }
        } else if (option == 2) {
            int sem = readInt("Semester (1-8): ", 1, 8);
            title = "SEMESTER = " + sem;
            for (Student s : manager.getAll()) {
                if (s.getSemester() == sem) filtered.add(s);
            }
        } else {
            String grade = readNonEmpty("Grade (O, A, B+, B, C, P, F): ").toUpperCase(Locale.US);
            title = "GRADE = " + grade;
            for (Student s : manager.getAll()) {
                if (s.getGrade().equalsIgnoreCase(grade)) filtered.add(s);
            }
        }
        printStudentTable(filtered, "FILTERED: " + title);
        pause();
    }

    private static void sortStudents(StudentManager manager) {
        List<Student> list = manager.getAll();
        if (list.isEmpty()) {
            System.out.println("No student records to sort.");
            pause();
            return;
        }
        System.out.println("  1. CGPA (High to Low)");
        System.out.println("  2. CGPA (Low to High)");
        System.out.println("  3. Name (A to Z)");
        System.out.println("  4. Attendance (High to Low)");
        System.out.println("  5. USN (Ascending)");
        int choice = readInt("Sort by (1-5): ", 1, 5);

        String title;
        switch (choice) {
            case 1:
                title = "SORTED BY CGPA (HIGH -> LOW)";
                Collections.sort(list, new Comparator<Student>() {
                    public int compare(Student a, Student b) {
                        return Double.compare(b.getCgpa(), a.getCgpa());
                    }
                });
                break;
            case 2:
                title = "SORTED BY CGPA (LOW -> HIGH)";
                Collections.sort(list, new Comparator<Student>() {
                    public int compare(Student a, Student b) {
                        return Double.compare(a.getCgpa(), b.getCgpa());
                    }
                });
                break;
            case 3:
                title = "SORTED BY NAME (A -> Z)";
                Collections.sort(list, new Comparator<Student>() {
                    public int compare(Student a, Student b) {
                        return a.getFullName().compareToIgnoreCase(b.getFullName());
                    }
                });
                break;
            case 4:
                title = "SORTED BY ATTENDANCE (HIGH -> LOW)";
                Collections.sort(list, new Comparator<Student>() {
                    public int compare(Student a, Student b) {
                        return Double.compare(b.getAttendance(), a.getAttendance());
                    }
                });
                break;
            default:
                title = "SORTED BY USN (ASCENDING)";
                Collections.sort(list, new Comparator<Student>() {
                    public int compare(Student a, Student b) {
                        return a.getUsn().compareToIgnoreCase(b.getUsn());
                    }
                });
                break;
        }
        printStudentTable(list, title);
        pause();
    }

    private static void viewOfficialMarksheet(StudentManager manager) {
        if (manager.count() == 0) {
            System.out.println("No student records available.");
            pause();
            return;
        }
        String usn = readNonEmpty("Enter USN for Official Marksheet: ");
        Student s = manager.findByUsn(usn);
        if (s == null) {
            System.out.println("[Error] Student not found: " + usn);
            pause();
            return;
        }
        String sheet = buildOfficialMarksheetText(s);
        System.out.println("\n" + sheet);

        if (readYesNo("Save this Official Marksheet to a printable .txt file? (y/n): ")) {
            String safeUsn = s.getUsn().replaceAll("[^A-Za-z0-9_-]", "_");
            String fileName = safeUsn + "_marksheet.txt";
            try (BufferedWriter bw = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(fileName), StandardCharsets.UTF_8))) {
                bw.write(sheet);
                System.out.println("[Saved] Marksheet written to: " + fileName);
            } catch (IOException e) {
                System.out.println("[Error] Could not save marksheet file: " + e.getMessage());
            }
        }
        pause();
    }

    private static String buildOfficialMarksheetText(Student s) {
        String date = new SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.US).format(new Date());
        StringBuilder sb = new StringBuilder();
        sb.append(repeatChar('=', 68)).append("\n");
        sb.append("            AMC ENGINEERING COLLEGE (AUTONOMOUS)\n");
        sb.append("         Department of Computer Science & Engineering\n");
        sb.append("            OFFICIAL PROVISIONAL STUDENT MARKSHEET\n");
        sb.append(repeatChar('=', 68)).append("\n");
        sb.append(String.format(Locale.US, " USN          : %-22s Semester   : %d%n", s.getUsn(), s.getSemester()));
        sb.append(String.format(Locale.US, " Full Name    : %-22s Branch     : %s%n", truncate(s.getFullName(), 22), s.getBranch()));
        sb.append(String.format(Locale.US, " Phone        : %-22s Attendance : %.2f%%%n", s.getPhone(), s.getAttendance()));
        sb.append(String.format(Locale.US, " Email        : %-22s Issued On  : %s%n",
                s.getEmail().isEmpty() ? "N/A" : truncate(s.getEmail(), 22), date));
        sb.append(repeatChar('-', 68)).append("\n");

        if ("SUBJECT_WISE".equals(s.getEntryMode()) && !s.getSubjects().isEmpty()) {
            sb.append(String.format(Locale.US, " %-4s | %-34s | %8s | %6s | %5s%n",
                    "NO.", "SUBJECT", "MARKS", "MAX", "GRADE"));
            sb.append(repeatChar('-', 68)).append("\n");
            List<SubjectMark> subs = s.getSubjects();
            for (int i = 0; i < subs.size(); i++) {
                SubjectMark sm = subs.get(i);
                sb.append(String.format(Locale.US, " %-4d | %-34s | %8.2f | %6d |   %-3s%n",
                        (i + 1), truncate(sm.getSubjectName(), 34), sm.getMarks(), 100, sm.getLetterGrade()));
            }
            sb.append(repeatChar('-', 68)).append("\n");
            sb.append(String.format(Locale.US, " Total Marks  : %.2f / %.2f (%.2f%%)%n",
                    s.getTotalMarks(), s.getMaxMarks(), s.getPercentage()));
        } else {
            sb.append(" Entry Mode   : Direct CGPA Record (No subject-wise breakdown)\n");
            sb.append(String.format(Locale.US, " Equiv. %%     : %.2f%%%n", s.getPercentage()));
        }

        sb.append(String.format(Locale.US, " Final CGPA   : %.2f / 10.00      Final Grade : %s%n", s.getCgpa(), s.getGrade()));
        sb.append(String.format(Locale.US, " Att. Status  : %-17s Result      : %s%n",
                s.getAttendanceStatus(), s.getResultStatus()));
        sb.append(repeatChar('=', 68)).append("\n");
        sb.append("       This is a computer-generated provisional grade sheet.\n");
        sb.append(repeatChar('=', 68)).append("\n");
        return sb.toString();
    }

    private static void editStudent(StudentManager manager) {
        if (manager.count() == 0) {
            System.out.println("No student records available.");
            pause();
            return;
        }
        String usn = readNonEmpty("Enter USN to edit: ");
        Student s = manager.findByUsn(usn);
        if (s == null) {
            System.out.println("[Error] Student not found.");
            pause();
            return;
        }

        System.out.println("\nEditing " + s.getFullName() + " (" + s.getUsn() + ")");
        System.out.println("Press Enter to keep existing values.");
        s.setFullName(readLineWithDefault("Full Name [" + s.getFullName() + "]: ", s.getFullName()));

        if (readYesNo("Change branch (" + s.getBranch() + ")? (y/n): ")) {
            s.setBranch(selectBranch());
        }
        s.setSemester(readInt("Semester (1-8) [" + s.getSemester() + "]: ", 1, 8, s.getSemester()));

        String newPhone = readLineWithDefault("Phone (10 digits) [" + s.getPhone() + "]: ", s.getPhone());
        if (newPhone.matches("\\d{10}")) {
            s.setPhone(newPhone);
        } else {
            System.out.println("[Notice] Invalid phone kept as previous value: " + s.getPhone());
        }

        String newEmail = readLineWithDefault("Email [" + s.getEmail() + "]: ", s.getEmail());
        if (newEmail.isEmpty() || newEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            s.setEmail(newEmail);
        } else {
            System.out.println("[Notice] Invalid email format; kept previous value.");
        }

        s.setAttendance(readDouble("Attendance % (0-100) [" + formatTwo(s.getAttendance()) + "]: ",
                0.0, 100.0, s.getAttendance()));

        if (readYesNo("Update academic marks/CGPA? (y/n): ")) {
            System.out.println("  1. Re-enter Subject-Wise Marks");
            System.out.println("  2. Enter Direct CGPA");
            int mode = readInt("Select mode (1-2): ", 1, 2);
            if (mode == 1) {
                s.updateSubjects(readSubjectMarks());
            } else {
                s.updateDirectCgpa(readDouble("New CGPA (0.0-10.0): ", 0.0, 10.0));
            }
        }

        manager.save();
        System.out.println("\n[Updated] Record saved successfully.");
        printLiveScorecard(s);
        pause();
    }

    private static void deleteStudent(StudentManager manager) {
        if (manager.count() == 0) {
            System.out.println("No student records available.");
            pause();
            return;
        }
        String usn = readNonEmpty("Enter USN to delete: ");
        Student s = manager.findByUsn(usn);
        if (s == null) {
            System.out.println("[Error] Student not found.");
            pause();
            return;
        }
        if (readYesNo("Delete " + s.getFullName() + " (" + s.getUsn() + ")? (y/n): ")) {
            manager.delete(usn);
            System.out.println("[Deleted] Record removed.");
        } else {
            System.out.println("Cancelled.");
        }
        pause();
    }

    // ==================== PAGE 3: ANALYTICS & INSIGHTS ====================

    private static void pageAnalytics(StudentManager manager) {
        List<Student> list = manager.getAll();
        printBanner("PAGE 3: ANALYTICS & INSIGHTS",
                "KPI Metrics, ASCII Charts, Leaderboard & Risk Alerts");

        if (list.isEmpty()) {
            System.out.println("  No records available yet. Add students on Page 1 to see analytics.");
            pause();
            return;
        }

        double sumCgpa = 0.0;
        double sumAtt = 0.0;
        int passCount = 0;
        int subjModeCount = 0;
        Student topStudent = list.get(0);

        Map<String, Integer> branchCounts = new LinkedHashMap<String, Integer>();
        Map<String, Integer> gradeCounts = new LinkedHashMap<String, Integer>();
        String[] gradesOrder = {"O", "A", "B+", "B", "C", "P", "F"};
        for (String g : gradesOrder) gradeCounts.put(g, 0);

        List<Student> lowAttendanceAlerts = new ArrayList<Student>();
        List<Student> failingAlerts = new ArrayList<Student>();

        for (Student s : list) {
            sumCgpa += s.getCgpa();
            sumAtt += s.getAttendance();
            if (s.isPassed()) passCount++;
            if ("SUBJECT_WISE".equals(s.getEntryMode())) subjModeCount++;
            if (s.getCgpa() > topStudent.getCgpa()) topStudent = s;

            branchCounts.put(s.getBranch(), branchCounts.containsKey(s.getBranch())
                    ? branchCounts.get(s.getBranch()) + 1 : 1);
            gradeCounts.put(s.getGrade(), gradeCounts.containsKey(s.getGrade())
                    ? gradeCounts.get(s.getGrade()) + 1 : 1);

            if (s.getAttendance() < 75.0) lowAttendanceAlerts.add(s);
            if (!s.isPassed()) failingAlerts.add(s);
        }

        int total = list.size();
        System.out.println("  [KPI SUMMARY]");
        printLine('-', 74);
        System.out.printf(Locale.US, "  Total Students     : %d%n", total);
        System.out.printf(Locale.US, "  Average CGPA       : %.2f / 10.00%n", sumCgpa / total);
        System.out.printf(Locale.US, "  Average Attendance : %.2f%%%n", sumAtt / total);
        System.out.printf(Locale.US, "  Highest CGPA       : %.2f (%s - %s)%n",
                topStudent.getCgpa(), topStudent.getFullName(), topStudent.getUsn());
        System.out.printf(Locale.US, "  Pass Rate          : %.1f%% (%d/%d passed)%n",
                (passCount * 100.0) / total, passCount, total);
        System.out.printf(Locale.US, "  Entry Modes        : %d Subject-Wise | %d Direct CGPA%n",
                subjModeCount, total - subjModeCount);

        // Branch distribution bar chart
        System.out.println("\n  [BRANCH DISTRIBUTION]");
        printLine('-', 74);
        printBarChart(branchCounts, total);

        // Grade distribution bar chart
        System.out.println("\n  [GRADE DISTRIBUTION]");
        printLine('-', 74);
        printBarChart(gradeCounts, total);

        // Top 5 Performers
        List<Student> ranked = new ArrayList<Student>(list);
        Collections.sort(ranked, new Comparator<Student>() {
            public int compare(Student a, Student b) {
                int cmp = Double.compare(b.getCgpa(), a.getCgpa());
                return cmp != 0 ? cmp : Double.compare(b.getAttendance(), a.getAttendance());
            }
        });
        System.out.println("\n  [TOP 5 PERFORMERS LEADERBOARD]");
        printLine('-', 74);
        int limit = Math.min(5, ranked.size());
        for (int i = 0; i < limit; i++) {
            Student s = ranked.get(i);
            System.out.printf(Locale.US, "  #%d  %-12s | %-20s | %-8s | CGPA: %5.2f (%-2s) | Att: %5.1f%%%n",
                    (i + 1), truncate(s.getUsn(), 12), truncate(s.getFullName(), 20),
                    truncate(s.getBranch(), 8), s.getCgpa(), s.getGrade(), s.getAttendance());
        }

        // Risk Alerts
        System.out.println("\n  [ACADEMIC & ATTENDANCE ALERTS]");
        printLine('-', 74);
        if (lowAttendanceAlerts.isEmpty() && failingAlerts.isEmpty()) {
            System.out.println("  All students meet attendance (>=75%) and passing thresholds.");
        } else {
            for (Student s : failingAlerts) {
                System.out.printf(Locale.US, "  [ACADEMIC]   %s (%s) - Grade F, CGPA %.2f%n",
                        s.getFullName(), s.getUsn(), s.getCgpa());
            }
            for (Student s : lowAttendanceAlerts) {
                System.out.printf(Locale.US, "  [ATTENDANCE] %s (%s) - %.2f%% (< 75%% required)%n",
                        s.getFullName(), s.getUsn(), s.getAttendance());
            }
        }
        pause();
    }

    private static void printBarChart(Map<String, Integer> counts, int total) {
        int maxCount = 1;
        for (int v : counts.values()) {
            if (v > maxCount) maxCount = v;
        }
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            int val = entry.getValue();
            int barLen = (int) Math.round((val * 24.0) / maxCount);
            double pct = (val * 100.0) / total;
            System.out.printf(Locale.US, "  %-8s | %-24s %3d (%5.1f%%)%n",
                    truncate(entry.getKey(), 8), repeatChar('#', barLen), val, pct);
        }
    }

    // ==================== PAGE 4: COMPARE STUDENTS ====================

    private static void pageCompareStudents(StudentManager manager) {
        List<Student> list = manager.getAll();
        printBanner("PAGE 4: COMPARE STUDENTS",
                "Side-by-side metric comparison with automatic winner highlights.");

        if (list.size() < 2) {
            System.out.println("  Add at least 2 students first to use Compare Students.");
            pause();
            return;
        }

        System.out.println("  Available Students:");
        for (Student s : list) {
            System.out.printf(Locale.US, "    - %-12s : %s (%s, CGPA %.2f)%n",
                    s.getUsn(), s.getFullName(), s.getBranch(), s.getCgpa());
        }
        printLine('-', 74);

        Student a = manager.findByUsn(readNonEmpty("Enter first student USN: "));
        if (a == null) {
            System.out.println("[Error] First student USN not found.");
            pause();
            return;
        }
        Student b = manager.findByUsn(readNonEmpty("Enter second student USN: "));
        if (b == null) {
            System.out.println("[Error] Second student USN not found.");
            pause();
            return;
        }
        if (a.getUsn().equals(b.getUsn())) {
            System.out.println("[Error] Please select two different students to compare.");
            pause();
            return;
        }

        System.out.println();
        printLine('=', 74);
        System.out.printf(Locale.US, " %-20s | %-23s | %-23s%n",
                "METRIC", truncate(a.getFullName(), 23), truncate(b.getFullName(), 23));
        printLine('=', 74);
        printCompRow("USN", a.getUsn(), b.getUsn());
        printCompRow("Branch", a.getBranch(), b.getBranch());
        printCompRow("Semester", "Sem " + a.getSemester(), "Sem " + b.getSemester());
        printCompRow("Entry Mode",
                "SUBJECT_WISE".equals(a.getEntryMode()) ? "Subject-Wise Marks" : "Direct CGPA",
                "SUBJECT_WISE".equals(b.getEntryMode()) ? "Subject-Wise Marks" : "Direct CGPA");
        printCompRow("Total Marks",
                "SUBJECT_WISE".equals(a.getEntryMode())
                        ? formatTwo(a.getTotalMarks()) + " / " + formatTwo(a.getMaxMarks()) : "N/A (Direct)",
                "SUBJECT_WISE".equals(b.getEntryMode())
                        ? formatTwo(b.getTotalMarks()) + " / " + formatTwo(b.getMaxMarks()) : "N/A (Direct)");
        printCompRow("CGPA", formatTwo(a.getCgpa()) + " / 10.0", formatTwo(b.getCgpa()) + " / 10.0");
        printCompRow("Grade", a.getGrade(), b.getGrade());
        printCompRow("Attendance %", formatTwo(a.getAttendance()) + "%", formatTwo(b.getAttendance()) + "%");
        printCompRow("Result Status", a.getResultStatus(), b.getResultStatus());
        printCompRow("Phone", a.getPhone(), b.getPhone());
        printCompRow("Email", a.getEmail().isEmpty() ? "N/A" : a.getEmail(),
                b.getEmail().isEmpty() ? "N/A" : b.getEmail());
        printLine('-', 74);

        // Winner Summary
        System.out.println("  [WINNER HIGHLIGHTS]");
        if (a.getCgpa() > b.getCgpa()) {
            System.out.printf(Locale.US, "  CGPA Winner       : %s (+%.2f higher)%n",
                    a.getFullName(), a.getCgpa() - b.getCgpa());
        } else if (b.getCgpa() > a.getCgpa()) {
            System.out.printf(Locale.US, "  CGPA Winner       : %s (+%.2f higher)%n",
                    b.getFullName(), b.getCgpa() - a.getCgpa());
        } else {
            System.out.println("  CGPA Winner       : Tie!");
        }

        if (a.getAttendance() > b.getAttendance()) {
            System.out.printf(Locale.US, "  Attendance Winner : %s (+%.2f%% higher)%n",
                    a.getFullName(), a.getAttendance() - b.getAttendance());
        } else if (b.getAttendance() > a.getAttendance()) {
            System.out.printf(Locale.US, "  Attendance Winner : %s (+%.2f%% higher)%n",
                    b.getFullName(), b.getAttendance() - a.getAttendance());
        } else {
            System.out.println("  Attendance Winner : Tie!");
        }

        if ("SUBJECT_WISE".equals(a.getEntryMode()) && "SUBJECT_WISE".equals(b.getEntryMode())) {
            if (a.getPercentage() > b.getPercentage()) {
                System.out.printf(Locale.US, "  Marks %% Winner    : %s (+%.2f%% higher)%n",
                        a.getFullName(), a.getPercentage() - b.getPercentage());
            } else if (b.getPercentage() > a.getPercentage()) {
                System.out.printf(Locale.US, "  Marks %% Winner    : %s (+%.2f%% higher)%n",
                        b.getFullName(), b.getPercentage() - a.getPercentage());
            } else {
                System.out.println("  Marks % Winner    : Tie!");
            }
        }
        printLine('=', 74);
        pause();
    }

    private static void printCompRow(String label, String valA, String valB) {
        System.out.printf(Locale.US, " %-20s | %-23s | %-23s%n",
                truncate(label, 20), truncate(valA, 23), truncate(valB, 23));
    }

    // ==================== 7. INPUT & UTILITY HELPERS ====================

    private static String selectBranch() {
        System.out.println("Select Branch:");
        for (int i = 0; i < BRANCHES.length; i++) {
            System.out.print("  " + (i + 1) + ". " + BRANCHES[i]);
            if ((i + 1) % 4 == 0) System.out.println();
        }
        if (BRANCHES.length % 4 != 0) System.out.println();
        int idx = readInt("Branch number (1-" + BRANCHES.length + "): ", 1, BRANCHES.length);
        return BRANCHES[idx - 1];
    }

    private static String readPhone() {
        while (true) {
            String phone = readNonEmpty("Phone Number (10 digits): ");
            if (phone.matches("\\d{10}")) {
                return phone;
            }
            System.out.println("[Error] Enter exactly 10 numeric digits.");
        }
    }

    private static String readOptionalEmail() {
        while (true) {
            System.out.print("Email (optional, press Enter to skip): ");
            String email = SCANNER.nextLine().trim();
            if (email.isEmpty() || email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                return email;
            }
            System.out.println("[Error] Invalid email format. Try again or press Enter to skip.");
        }
    }

    private static String readNonEmpty(String prompt) {
        while (true) {
            System.out.print(prompt);
            String val = SCANNER.nextLine().trim();
            if (!val.isEmpty()) return val;
            System.out.println("[Error] Input cannot be empty.");
        }
    }

    private static String readLineWithDefault(String prompt, String defaultVal) {
        System.out.print(prompt);
        String val = SCANNER.nextLine().trim();
        return val.isEmpty() ? defaultVal : val;
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String raw = SCANNER.nextLine().trim();
            try {
                int v = Integer.parseInt(raw);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) {
                // Retry below
            }
            System.out.println("[Error] Enter a valid whole number between " + min + " and " + max + ".");
        }
    }

    private static int readInt(String prompt, int min, int max, int defaultVal) {
        while (true) {
            System.out.print(prompt);
            String raw = SCANNER.nextLine().trim();
            if (raw.isEmpty()) return defaultVal;
            try {
                int v = Integer.parseInt(raw);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) {
                // Retry below
            }
            System.out.println("[Error] Enter a whole number between " + min + " and " + max + ", or press Enter.");
        }
    }

    private static double readDouble(String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt);
            String raw = SCANNER.nextLine().trim();
            try {
                double v = Double.parseDouble(raw);
                if (!Double.isNaN(v) && !Double.isInfinite(v) && v >= min && v <= max) {
                    return v;
                }
            } catch (NumberFormatException ignored) {
                // Retry below
            }
            System.out.println("[Error] Enter a valid number between " + min + " and " + max + ".");
        }
    }

    private static double readDouble(String prompt, double min, double max, double defaultVal) {
        while (true) {
            System.out.print(prompt);
            String raw = SCANNER.nextLine().trim();
            if (raw.isEmpty()) return defaultVal;
            try {
                double v = Double.parseDouble(raw);
                if (!Double.isNaN(v) && !Double.isInfinite(v) && v >= min && v <= max) {
                    return v;
                }
            } catch (NumberFormatException ignored) {
                // Retry below
            }
            System.out.println("[Error] Enter a number between " + min + " and " + max + ", or press Enter.");
        }
    }

    private static boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt);
            String ans = SCANNER.nextLine().trim().toLowerCase(Locale.US);
            if (ans.equals("y") || ans.equals("yes")) return true;
            if (ans.equals("n") || ans.equals("no")) return false;
            System.out.println("[Error] Please enter 'y' or 'n'.");
        }
    }

    private static void pause() {
        System.out.print("\nPress Enter to continue...");
        SCANNER.nextLine();
    }

    private static void printBanner(String title, String subtitle) {
        System.out.println();
        printLine('=', 74);
        System.out.println("  " + title);
        System.out.println("  " + subtitle);
        printLine('=', 74);
    }

    private static void printLine(char c, int len) {
        System.out.println(repeatChar(c, len));
    }

    private static String repeatChar(char c, int len) {
        StringBuilder sb = new StringBuilder(Math.max(0, len));
        for (int i = 0; i < len; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 2)) + "..";
    }

    private static double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }

    private static double roundTwo(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private static String formatTwo(double val) {
        return String.format(Locale.US, "%.2f", val);
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        fields.add(current.toString());
        return fields;
    }

    private static String escapeJson(String value) {
        if (value == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"': sb.append("\\\""); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}