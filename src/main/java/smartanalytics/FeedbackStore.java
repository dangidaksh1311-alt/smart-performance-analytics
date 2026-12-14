package smartanalytics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Stores both kinds of feedback.
 *  - data/student_feedback.csv : students rating teachers (PRIVATE - the app never
 *    shows these to teachers; there is deliberately no method that lists them).
 *  - data/teacher_remarks.csv  : teachers' remarks about students.
 */
public class FeedbackStore {

    public record Rating(String studentId, String teacher, int explain, int openness,
                         int focus, String comment, String date) {}

    public record Remark(String studentId, String teacher, String teacherName,
                         String performance, String discipline, String disciplineNote, String date) {}

    private final Path ratingFile = Paths.get("data", "student_feedback.csv");
    private final Path remarkFile = Paths.get("data", "teacher_remarks.csv");

    private static final String RATING_HEADER = "studentId,teacher,explain,openness,focus,comment,date";
    private static final String REMARK_HEADER = "studentId,teacher,teacherName,performance,discipline,disciplineNote,date";

    // ---------- student -> teacher ratings ----------

    public void saveRating(Rating r) {
        List<String[]> rows = read(ratingFile);
        rows.removeIf(a -> a.length == 7 && a[0].equals(r.studentId()) && a[1].equals(r.teacher()));
        rows.add(new String[]{r.studentId(), r.teacher(), "" + r.explain(), "" + r.openness(),
                "" + r.focus(), r.comment(), LocalDate.now().toString()});
        write(ratingFile, RATING_HEADER, rows);
    }

    /** Lets a student see/edit THEIR OWN earlier rating for one teacher. */
    public Optional<Rating> findRating(String studentId, String teacher) {
        for (String[] a : read(ratingFile)) {
            if (a.length == 7 && a[0].equals(studentId) && a[1].equals(teacher)) {
                return Optional.of(new Rating(a[0], a[1], Integer.parseInt(a[2]),
                        Integer.parseInt(a[3]), Integer.parseInt(a[4]), a[5], a[6]));
            }
        }
        return Optional.empty();
    }

    // ---------- teacher -> student remarks ----------

    public void saveRemark(Remark r) {
        List<String[]> rows = read(remarkFile);
        rows.removeIf(a -> a.length == 7 && a[0].equals(r.studentId()) && a[1].equals(r.teacher()));
        rows.add(new String[]{r.studentId(), r.teacher(), r.teacherName(), r.performance(),
                r.discipline(), r.disciplineNote(), LocalDate.now().toString()});
        write(remarkFile, REMARK_HEADER, rows);
    }

    public Optional<Remark> findRemark(String studentId, String teacher) {
        return remarksFor(studentId).stream().filter(r -> r.teacher().equals(teacher)).findFirst();
    }

    public List<Remark> remarksFor(String studentId) {
        List<Remark> out = new ArrayList<>();
        for (String[] a : read(remarkFile)) {
            if (a.length == 7 && a[0].equals(studentId))
                out.add(new Remark(a[0], a[1], a[2], a[3], a[4], a[5], a[6]));
        }
        return out;
    }

    // ---------- file helpers ----------

    private List<String[]> read(Path file) {
        List<String[]> rows = new ArrayList<>();
        if (Files.notExists(file)) return rows;
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++)
                if (!lines.get(i).isBlank()) rows.add(CsvUtil.parse(lines.get(i)));
        } catch (IOException e) {
            throw new RuntimeException("Unable to read feedback: " + e.getMessage(), e);
        }
        return rows;
    }

    private void write(Path file, String header, List<String[]> rows) {
        List<String> lines = new ArrayList<>();
        lines.add(header);
        for (String[] r : rows) lines.add(CsvUtil.row(r));
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Unable to save feedback: " + e.getMessage(), e);
        }
    }
}