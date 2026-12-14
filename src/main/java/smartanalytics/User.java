package smartanalytics;

/** One login account. Passwords are never stored - only a salted hash. */
public record User(String username, String displayName, String role,
                   String studentId, String salt, String hash) {

    public static final String TEACHER = "TEACHER";
    public static final String STUDENT = "STUDENT";
    public static final String HOD = "HOD";

    public boolean isTeacher() { return TEACHER.equals(role); }
    public boolean isHod() { return HOD.equals(role); }
    public boolean isStudent() { return STUDENT.equals(role); }

    @Override
    public String toString() { return displayName; }
}
