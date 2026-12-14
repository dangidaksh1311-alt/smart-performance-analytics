package smartanalytics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Saves and checks login accounts in data/users.csv. */
public class UserStore {

    // >>> CHANGE THE AUTHORISATION CODES HERE <<<
    public static final String TEACHER_AUTH_CODE = "12345678";   // signs up as Teacher / class mentor
    public static final String HOD_AUTH_CODE = "11111111";       // signs up as HOD

    private static final String HEADER = "username,displayName,role,studentId,salt,hash";
    private final Path file = Paths.get("data", "users.csv");
    private final List<User> users = new ArrayList<>();

    public UserStore() {
        try {
            Files.createDirectories(file.getParent());
            if (Files.notExists(file)) {
                Files.writeString(file, HEADER + "\n", StandardCharsets.UTF_8);
            }
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {
                if (lines.get(i).isBlank()) continue;
                String[] a = CsvUtil.parse(lines.get(i));
                if (a.length == 6) users.add(new User(a[0], a[1], a[2], a[3], a[4], a[5]));
            }
        } catch (IOException e) {
            throw new RuntimeException("Unable to load users: " + e.getMessage(), e);
        }
    }

    /** Lower-case and remove spaces so "SPA 107", "spa107" and "SPA107" all match. */
    public static String normalize(String s) {
        return s == null ? "" : s.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    public Optional<User> authenticate(String username, String password) {
        String key = normalize(username);
        for (User u : users) {
            if (u.username().equals(key)
                    && MessageDigest.isEqual(hash(u.salt(), password).getBytes(StandardCharsets.UTF_8),
                                             u.hash().getBytes(StandardCharsets.UTF_8))) {
                return Optional.of(u);
            }
        }
        return Optional.empty();
    }

    /** Teacher / HOD signup. The authorisation code decides the role. Returns an error or null. */
    public String registerTeacher(String fullName, String username, String password, String code) {
        if (fullName.isBlank() || username.isBlank() || password.isEmpty())
            return "Please fill in all fields.";
        String role;
        if (HOD_AUTH_CODE.equals(code.trim())) role = User.HOD;
        else if (TEACHER_AUTH_CODE.equals(code.trim())) role = User.TEACHER;
        else return "Wrong authorisation code. Only authorised staff can sign up here.";
        if (password.length() < 6) return "Password must be at least 6 characters.";
        String key = normalize(username);
        if (exists(key)) return "That username is already taken.";
        add(new User(key, fullName.trim(), role, "", null, null), password);
        return null;
    }

    /** Student username is their Student ID. Returns an error message, or null on success. */
    public String registerStudent(String studentId, String password, List<Student> allStudents) {
        if (studentId.isBlank() || password.isEmpty()) return "Please fill in all fields.";
        if (password.length() < 6) return "Password must be at least 6 characters.";
        String key = normalize(studentId);
        Student found = allStudents.stream()
                .filter(s -> normalize(s.getId()).equals(key)).findFirst().orElse(null);
        if (found == null) return "No student with this Student ID exists. Ask your teacher.";
        if (exists(key)) return "This Student ID already has an account. Please log in.";
        add(new User(key, found.getName(), User.STUDENT, found.getId(), null, null), password);
        return null;
    }

    public List<User> teachers() {
        return users.stream().filter(User::isTeacher).toList();
    }

    private boolean exists(String key) {
        return users.stream().anyMatch(u -> u.username().equals(key));
    }

    private void add(User draft, String password) {
        byte[] saltBytes = new byte[16];
        new SecureRandom().nextBytes(saltBytes);
        String salt = Base64.getEncoder().encodeToString(saltBytes);
        users.add(new User(draft.username(), draft.displayName(), draft.role(),
                draft.studentId(), salt, hash(salt, password)));
        save();
    }

    private void save() {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (User u : users)
            lines.add(CsvUtil.row(u.username(), u.displayName(), u.role(), u.studentId(), u.salt(), u.hash()));
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Unable to save users: " + e.getMessage(), e);
        }
    }

    private static String hash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(
                    md.digest((salt + password).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
