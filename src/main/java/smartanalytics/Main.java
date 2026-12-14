
package smartanalytics;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import javafx.scene.control.ComboBox;
import javafx.beans.property.SimpleStringProperty;


import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextArea;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.util.StringConverter;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

public class Main extends Application {

    private final StudentStore store = new StudentStore();
    private final FacultyStore facultyStore = new FacultyStore();
    private final UserStore userStore = new UserStore();
    private final FeedbackStore feedbackStore = new FeedbackStore();
    private User currentUser;
    private Stage stage;
    private final ObservableList<Student> students =
            FXCollections.observableArrayList();

    private final FilteredList<Student> filtered =
            new FilteredList<>(students, s -> true);

    private BorderPane content;
    
    private Label pageTitle;
    private Label pageSubtitle;

    private Label totalMetric;
    private Label averageMetric;
    private Label topMetric;
    private Label supportMetric;

    private TableView<Student> table;
    private TableView<Student> classwiseTable;

    private Button activeNavButton;

    private TextField searchField;

    private final String[] subjects = {
            "Java", "DBMS", "DSA", "Maths", "English"
    };

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        showLogin();
    }

    // Shows the login / signup window (also used by the Logout button)
    private void showLogin() {
        currentUser = null;
        new AuthScreen(stage, userStore, store, this::openApp).show();
    }

    // Opens the main app after a successful login
    private void openApp(User user) {

        currentUser = user;
        students.setAll(store.load());

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");

        root.setLeft(buildSidebar());

        VBox main = new VBox(22);
        main.getStyleClass().add("main-area");

        main.getChildren().add(buildTopbar());

        content = new BorderPane();

        VBox.setVgrow(content, Priority.ALWAYS);

        main.getChildren().add(content);

        root.setCenter(main);

        if (currentUser.isHod()) {
            showDashboard();
        } else if (currentUser.isTeacher()) {
            showClasswisePerformance();
        } else {
            showMyPerformance();
        }

        Scene scene = new Scene(root, 1360, 850);

        scene.getStylesheets().add(
                getClass().getResource("/css/style.css").toExternalForm()
        );

        stage.setTitle(
                "Smart Performance Analytics | Academic Intelligence"
        );

        stage.setMinWidth(1120);
        stage.setMinHeight(720);

        stage.setScene(scene);
        stage.sizeToScene();
        stage.centerOnScreen();
        stage.show();
    }

    // ================= SIDEBAR =================

    private VBox buildSidebar() {

        VBox side = new VBox(10);
        side.getStyleClass().add("sidebar");

        Label brandIcon = new Label("S");
        brandIcon.getStyleClass().add("brand-icon");

        Label brand = new Label("SMART\nANALYTICS");
        brand.getStyleClass().add("brand-name");

        HBox brandRow = new HBox(12, brandIcon, brand);
        brandRow.setAlignment(Pos.CENTER_LEFT);

        Label tagline = new Label("ACADEMIC INTELLIGENCE");
        tagline.getStyleClass().add("sidebar-caption");

        Region gap = new Region();
        VBox.setVgrow(gap, Priority.ALWAYS);

        side.getChildren().addAll(brandRow,tagline,spacer(28));

        if (currentUser.isHod()) {
            // HOD: everything
            side.getChildren().addAll(
            navButton("▦","Overview",this::showDashboard,true),
            navButton("♙","Students",this::showStudents,false),
            navButton("▤","Classwise Performance",this::showClasswisePerformance,false),
            navButton("▥","Analytics",this::showAnalytics,false),
            navButton("⇩","Export Reports",this::exportReport,false));
        } else if (currentUser.isTeacher()) {
            // TEACHER / MENTOR: only own section results + feedback for own students
            side.getChildren().addAll(
            navButton("▤","Classwise Performance",this::showClasswisePerformance,true),
            navButton("✎","Student Feedback",this::showTeacherFeedbackForm,false));
        } else {
            // STUDENT: only own performance + rate-my-teacher form
            side.getChildren().addAll(
            navButton("▦","My Performance",this::showMyPerformance,true),
            navButton("★","Faculty Feedback",this::showFacultyFeedback,false));
        }

        side.getChildren().add(gap);

        Label who = new Label("Signed in as\n" + currentUser.displayName()
                + (currentUser.isHod() ? "  (HOD)" : currentUser.isTeacher() ? "  (Teacher)" : "  (Student)"));
        who.getStyleClass().add("sidebar-caption");
        who.setWrapText(true);

        side.getChildren().addAll(who, navButton("⎋","Logout",this::showLogin,false));

        Label footer = new Label(
                "SMART PERFORMANCE\nANALYTICS TOOL  •  v1.0"
        );

        footer.getStyleClass().add("sidebar-footer");

        side.getChildren().add(footer);

        return side;
    }

    private Region spacer(double h) {

        Region r = new Region();
        r.setMinHeight(h);

        return r;
    }

    private Button navButton(
            String icon,
            String text,
            Runnable action,
            boolean active
    ) {

        Label glyph = new Label(icon);
        glyph.getStyleClass().add("nav-icon");

        Label label = new Label(text);
        label.getStyleClass().add("nav-label");

        HBox row = new HBox(14, glyph, label);
        row.setAlignment(Pos.CENTER_LEFT);

        Button b = new Button();
        b.setGraphic(row);
        b.setMaxWidth(Double.MAX_VALUE);

        b.getStyleClass().add("nav-button");

        if (active) {
            b.getStyleClass().add("nav-active");
            activeNavButton = b;
        }

        b.setOnAction(e -> {

            if (activeNavButton != null) {
                activeNavButton.getStyleClass().remove("nav-active");
            }

            b.getStyleClass().add("nav-active");

            activeNavButton = b;

            action.run();
        });

        return b;
    }

    // ================= TOPBAR =================

    private VBox buildTopbar() {

        VBox top = new VBox(5);
        top.getStyleClass().add("topbar");

        HBox line = new HBox();
        line.setAlignment(Pos.CENTER_LEFT);

        VBox heading = new VBox(4);

        pageTitle = new Label("Overview");
        pageTitle.getStyleClass().add("page-title");

        pageSubtitle = new Label(
                "A clear view of student performance and academic progress."
        );

        pageSubtitle.getStyleClass().add("page-subtitle");

        heading.getChildren().addAll(pageTitle, pageSubtitle);

        Region push = new Region();
        HBox.setHgrow(push, Priority.ALWAYS);

        Label date = new Label("●  LIVE OVERVIEW");
        date.getStyleClass().add("live-pill");

        line.getChildren().addAll(heading, push, date);

        top.getChildren().add(line);

        return top;
    }

    // ================= DASHBOARD =================

    private void showDashboard() {

        pageTitle.setText("Overview");

        pageSubtitle.setText(
                "A clear view of student performance and academic progress."
        );

        VBox page = new VBox(22);
        page.getStyleClass().add("page-content");

        HBox cards = new HBox(16);

        totalMetric = metric(
                cards, "TOTAL STUDENTS", "0", "↗", "blue"
        );

        averageMetric = metric(
                cards, "CLASS AVERAGE", "0%", "◉", "purple"
        );

        topMetric = metric(
                cards, "TOP PERFORMER", "—", "★", "green"
        );

        supportMetric = metric(
                cards, "NEED SUPPORT", "0", "!", "orange"
        );

        for (javafx.scene.Node n : cards.getChildren()) {
            HBox.setHgrow(n, Priority.ALWAYS);
        }

        HBox charts = new HBox(16);

        VBox subjectCard = card(
                "SUBJECT PERFORMANCE",
                "Average marks across all five subjects"
        );

        BarChart<String, Number> bar = subjectChart();

        VBox.setVgrow(bar, Priority.ALWAYS);

        subjectCard.getChildren().add(bar);

        VBox gradeCard = card(
                "GRADE DISTRIBUTION",
                "How students are performing overall"
        );

        PieChart pie = gradeChart();

        pie.setLabelsVisible(true);
        pie.setLegendVisible(true);

        VBox.setVgrow(pie, Priority.ALWAYS);

        gradeCard.getChildren().add(pie);

        charts.getChildren().addAll(subjectCard, gradeCard);

        HBox.setHgrow(subjectCard, Priority.ALWAYS);
        HBox.setHgrow(gradeCard, Priority.ALWAYS);

        page.getChildren().addAll(cards, charts);

        // IMPORTANT: Display the dashboard.
        content.setCenter(page);

        // Update dashboard metrics.
        refreshDashboard();
    }

    // ================= METRIC CARDS =================

    private Label metric(
            HBox parent,
            String title,
            String value,
            String icon,
            String color
    ) {

        VBox box = new VBox(12);

        box.getStyleClass().addAll(
                "metric-card",
                "metric-" + color
        );

        HBox top = new HBox();

        Label t = new Label(title);
        t.getStyleClass().add("metric-label");

        Region push = new Region();
        HBox.setHgrow(push, Priority.ALWAYS);

        Label i = new Label(icon);
        i.getStyleClass().add("metric-icon");

        top.getChildren().addAll(t, push, i);

        Label v = new Label(value);
        v.getStyleClass().add("metric-value");

        Label note = new Label("Updated from current records");
        note.getStyleClass().add("metric-note");

        box.getChildren().addAll(top, v, note);

        if (title.equals("TOP PERFORMER")) {

            box.setCursor(Cursor.HAND);

            box.setOnMouseClicked(e ->
                    showTopPerformerResults()
            );
        }

        if (title.equals("NEED SUPPORT")) {

            box.setCursor(Cursor.HAND);

            box.setOnMouseClicked(e ->
                    showSupportStudents()
            );
        }

        parent.getChildren().add(box);

        return v;
    }

    // ================= COMMON CARD =================

    private VBox card(String title, String subtitle) {

        VBox box = new VBox(12);
        box.getStyleClass().add("panel");

        Label h = new Label(title);
        h.getStyleClass().add("panel-title");

        Label s = new Label(subtitle);
        s.getStyleClass().add("panel-subtitle");

        box.getChildren().addAll(h, s);

        return box;
    }

    // ================= SUBJECT CHART =================

    private BarChart<String, Number> subjectChart() {

        CategoryAxis x = new CategoryAxis();
        x.setLabel("Subject");

        NumberAxis y = new NumberAxis(0, 100, 20);
        y.setLabel("Average marks");

        BarChart<String, Number> chart =
                new BarChart<>(x, y);

        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCategoryGap(28);

        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        double[] avgs = subjectAverages();

        for (int i = 0; i < subjects.length; i++) {

            series.getData().add(
                    new XYChart.Data<>(subjects[i], avgs[i])
            );
        }

        chart.getData().add(series);
        chart.setPrefHeight(280);

        return chart;
    }

    // ================= GRADE CHART =================

    private PieChart gradeChart() {

        Map<String, Long> counts = students.stream()
                .collect(Collectors.groupingBy(
                        Student::getGrade,
                        Collectors.counting()
                ));

        ObservableList<PieChart.Data> data =
                FXCollections.observableArrayList();

        for (String grade : new String[]{
                "A+", "A", "B", "C", "D", "F"
        }) {

            if (counts.getOrDefault(grade, 0L) > 0) {

                data.add(
                        new PieChart.Data(
                                grade + "  " + counts.get(grade),
                                counts.get(grade)
                        )
                );
            }
        }

        if (data.isEmpty()) {
            data.add(new PieChart.Data("No records", 1));
        }

        PieChart chart = new PieChart(data);

        chart.setPrefHeight(280);

        return chart;
    }

    // ================= STUDENT RECORDS =================

    private void showStudents() {

        pageTitle.setText("Student Records");

        pageSubtitle.setText(
                "Manage student profiles, marks and academic results."
        );

        VBox page = new VBox(18);
        page.getStyleClass().add("page-content");

        HBox tools = new HBox(10);
        tools.setAlignment(Pos.CENTER_LEFT);

        searchField = new TextField();

        searchField.setPromptText(
                "Search by student ID or name..."
        );

        searchField.getStyleClass().add("search-field");

        HBox.setHgrow(searchField, Priority.ALWAYS);

        searchField.textProperty().addListener(
                (o, a, b) -> applySearch(b)
        );

        Button add = primaryButton("+  Add Student");

        add.setOnAction(e ->
                studentDialog(null)
        );

        Button edit = secondaryButton("Edit Selected");

        edit.setOnAction(e -> {

            Student s = table.getSelectionModel().getSelectedItem();

            if (s != null) {
                studentDialog(s);
            } else {
                alert("Select a student record first.");
            }
        });

        Button delete = dangerButton("Delete");

        delete.setOnAction(e ->
                deleteSelected()
        );

        Button print = secondaryButton("Print Results");

        print.setOnAction(e ->
                printSelectedStudent()
        );

        tools.getChildren().addAll(
                searchField,
                add,
                edit,
                delete,
                print
        );

        VBox panel = card(
                "STUDENT PERFORMANCE REGISTER",
                "Select a record to edit or remove it. Marks are out of 100."
        );

        table = createTable(true);

        table.setItems(filtered);

        VBox.setVgrow(table, Priority.ALWAYS);

        panel.getChildren().add(table);

        VBox.setVgrow(panel, Priority.ALWAYS);

        page.getChildren().addAll(tools, panel);

        content.setCenter(page);
    }




private void showClasswisePerformance() {

    pageTitle.setText("Classwise Performance");
    pageSubtitle.setText("Compare student results and manage faculty assignments section-wise.");

    VBox page = new VBox(18);
    page.getStyleClass().add("page-content");

    HBox controls = new HBox(12);
    controls.setAlignment(Pos.CENTER_LEFT);

    Label sectionLabel = new Label("Select Section:");

    // HOD sees every section; a teacher sees only the section(s) where she is class mentor
    var sections = students.stream()
            .map(Student::getSection)
            .distinct()
            .sorted()
            .filter(sec -> currentUser.isHod() || isMentorOf(currentUser, sec))
            .toList();

    ComboBox<String> sectionPicker =
            new ComboBox<>(FXCollections.observableArrayList(sections));

    sectionPicker.setPromptText("Choose a section");
    sectionPicker.setPrefWidth(180);

    Label mentorLabel = new Label("Class Mentor: Not assigned");
    mentorLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

    VBox tableHolder = new VBox(10);

    Runnable refresh = () -> {

        String section = sectionPicker.getValue();

        if (section == null) {
            return;
        }

        mentorLabel.setText(
                "Class Mentor: " + facultyStore.get(section, "mentor")
        );

        var classStudents = students.stream()
                .filter(s -> s.getSection().equals(section))
                .sorted(
                    Comparator.comparingDouble(Student::getPercentage)
                            .reversed()
                            .thenComparing(Student::getName)
                )
                .toList();

        tableHolder.getChildren().setAll(
                createClasswiseTable(section, classStudents)
        );
    };

    sectionPicker.setOnAction(e -> refresh.run());

    Button editFaculty = secondaryButton("Edit Mentor / Teachers");

    editFaculty.setOnAction(e -> {

        String section = sectionPicker.getValue();

        if (section == null) {
            alert("Please select a section first.");
            return;
        }

        editFacultyDialog(section, refresh);
    });

    Button editStudent = secondaryButton("Edit Selected Student");

    editStudent.setOnAction(e -> {

        Student s = classwiseTable == null
                ? null
                : classwiseTable.getSelectionModel().getSelectedItem();

        if (s == null) {
            alert("Select a student in the table first.");
            return;
        }

        if (!currentUser.isHod() && !isMentorOf(currentUser, s.getSection())) {
            alert("You can only edit students of your own section.");
            return;
        }

        studentDialog(s);
    });

    controls.getChildren().addAll(
            sectionLabel, sectionPicker, editStudent
    );

    // only the HOD can change who the mentor / subject teachers are
    if (currentUser.isHod()) {
        controls.getChildren().add(editFaculty);
    }

    VBox mentorCard = card(
            "SECTION FACULTY",
            "Class mentor assigned to the selected section"
    );

    mentorCard.getChildren().add(mentorLabel);

    VBox resultsCard = card(
            "STUDENT PERFORMANCE REGISTER",
            "Students are automatically ranked by percentage. Subject teacher names appear below subject names."
    );

    resultsCard.getChildren().add(tableHolder);

    page.getChildren().addAll(controls, mentorCard, resultsCard);

    VBox.setVgrow(resultsCard, Priority.ALWAYS);
    VBox.setVgrow(tableHolder, Priority.ALWAYS);

    if (!sections.isEmpty()) {
        sectionPicker.setValue(sections.get(0));
        refresh.run();
    } else {
        tableHolder.getChildren().add(
                new Label(currentUser.isHod()
                        ? "No student records available. Add students first."
                        : "You are not the class mentor of any section yet. "
                          + "Ask the HOD to assign you as mentor.")
        );
    }

    content.setCenter(page);
}


private TableView<Student> createClasswiseTable(
        String section, java.util.List<Student> classStudents) {

    TableView<Student> classTable = new TableView<>();

    classTable.getStyleClass().add("data-table");

    TableColumn<Student, String> rank = new TableColumn<>("Rank");

    rank.setCellValueFactory(data ->
            new SimpleStringProperty(data.getValue().getId())
    );

    rank.setCellFactory(column -> new TableCell<>() {

        @Override
        protected void updateItem(String item, boolean empty) {

            super.updateItem(item, empty);

            if (empty || getTableRow().getItem() == null) {
                setText(null);
            } else {
                int position = getTableView().getItems()
                        .indexOf(getTableRow().getItem());

                setText(position >= 0 ? String.valueOf(position + 1) : "");
            }
        }
    });

    rank.setPrefWidth(60);
    classTable.getColumns().add(rank);

    addCol(classTable, "Student ID", "id", 100);
    addCol(classTable, "Student Name", "name", 150);

    addFacultyColumn(classTable, section, "Java", "java");
    addFacultyColumn(classTable, section, "DBMS", "dbms");
    addFacultyColumn(classTable, section, "DSA", "dsa");
    addFacultyColumn(classTable, section, "Maths", "maths");
    addFacultyColumn(classTable, section, "English", "english");

    addCol(classTable, "Total", "total", 75);
    addCol(classTable, "Percentage", "percentage", 95);
    addCol(classTable, "Grade", "grade", 65);
    addCol(classTable, "Status", "status", 110);

    classTable.setItems(
            FXCollections.observableArrayList(classStudents)
    );

    classTable.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
    );

    classTable.setPrefHeight(500);

    classwiseTable = classTable;

    return classTable;
}


private void addFacultyColumn(
        TableView<Student> table,
        String section,
        String subject,
        String property) {

    TableColumn<Student, Object> column = new TableColumn<>();

    Label subjectName = new Label(subject);
    subjectName.setStyle("-fx-font-weight: bold;");

    Label teacherName = new Label(
            "(" + facultyStore.get(section, subject) + ")"
    );

    teacherName.setStyle("-fx-font-size: 10px; -fx-text-fill: #777777;");

    VBox heading = new VBox(3, subjectName, teacherName);
    heading.setAlignment(Pos.CENTER);

    column.setGraphic(heading);

    column.setCellValueFactory(
            new PropertyValueFactory<>(property)
    );

    column.setPrefWidth(105);

    table.getColumns().add(column);
}




private void editFacultyDialog(String section, Runnable refresh) {

    Dialog<ButtonType> dialog = new Dialog<>();

    dialog.setTitle("Edit Faculty Details");
    dialog.setHeaderText("Update faculty assignments for " + section);

    ButtonType saveType = new ButtonType(
            "Save Changes",
            ButtonBar.ButtonData.OK_DONE
    );

    dialog.getDialogPane().getButtonTypes().addAll(
            saveType, ButtonType.CANCEL
    );

    GridPane grid = new GridPane();

    grid.setHgap(12);
    grid.setVgap(12);
    grid.setPadding(new Insets(15));

    TextField mentor = input("Class mentor name");
    mentor.setText(facultyStore.get(section, "mentor"));

    TextField javaTeacher = input("Java teacher");
    javaTeacher.setText(facultyStore.get(section, "Java"));

    TextField dbmsTeacher = input("DBMS teacher");
    dbmsTeacher.setText(facultyStore.get(section, "DBMS"));

    TextField dsaTeacher = input("DSA teacher");
    dsaTeacher.setText(facultyStore.get(section, "DSA"));

    TextField mathsTeacher = input("Maths teacher");
    mathsTeacher.setText(facultyStore.get(section, "Maths"));

    TextField englishTeacher = input("English teacher");
    englishTeacher.setText(facultyStore.get(section, "English"));

    addField(grid, 0, "Class Mentor", mentor);
    addField(grid, 1, "Java Teacher", javaTeacher);
    addField(grid, 2, "DBMS Teacher", dbmsTeacher);
    addField(grid, 3, "DSA Teacher", dsaTeacher);
    addField(grid, 4, "Maths Teacher", mathsTeacher);
    addField(grid, 5, "English Teacher", englishTeacher);

    dialog.getDialogPane().setContent(grid);

    dialog.setResultConverter(button ->
            button == saveType ? saveType : null
    );

    Optional<ButtonType> result = dialog.showAndWait();

    if (result.isPresent() && result.get() == saveType) {

        if (mentor.getText().isBlank()
                || javaTeacher.getText().isBlank()
                || dbmsTeacher.getText().isBlank()
                || dsaTeacher.getText().isBlank()
                || mathsTeacher.getText().isBlank()
                || englishTeacher.getText().isBlank()) {

            alert("Please enter all faculty names.");
            return;
        }

        Map<String, String> details = new java.util.LinkedHashMap<>();

        details.put("mentor", mentor.getText());
        details.put("Java", javaTeacher.getText());
        details.put("DBMS", dbmsTeacher.getText());
        details.put("DSA", dsaTeacher.getText());
        details.put("Maths", mathsTeacher.getText());
        details.put("English", englishTeacher.getText());

        try {
            facultyStore.saveSection(section, details);
            refresh.run();
            alert("Faculty details saved successfully.");
        } catch (RuntimeException ex) {
            alert("Could not save faculty details: " + ex.getMessage());
        }
    }
}



    // ================= TABLE =================

    private TableView<Student> createTable(boolean full) {

        TableView<Student> t = new TableView<>();

        t.getStyleClass().add("data-table");

        addCol(t, "Student ID", "id", 100);
        addCol(t, "Student Name", "name", 160);
        addCol(t, "Section", "section", 85);

        if (full) {

            addCol(t, "Java", "java", 65);
            addCol(t, "DBMS", "dbms", 65);
            addCol(t, "DSA", "dsa", 65);
            addCol(t, "Maths", "maths", 65);
            addCol(t, "English", "english", 75);
        }

        addCol(t, "Total", "total", 75);
        addCol(t, "Score", "percentage", 85);
        addCol(t, "Grade", "grade", 65);
        addCol(t, "Status", "status", 125);

        t.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        t.setPlaceholder(
                new Label("No student records found.")
        );

        return t;
    }

    private void addCol(
            TableView<Student> t,
            String title,
            String property,
            int width
    ) {

        TableColumn<Student, Object> c =
                new TableColumn<>(title);

        c.setCellValueFactory(
                new PropertyValueFactory<>(property)
        );

        if (property.equals("percentage")) {

            c.setCellFactory(col -> new TableCell<>() {

                @Override
                protected void updateItem(Object item, boolean empty) {

                    super.updateItem(item, empty);

                    Student student = getTableRow().getItem();

                    setText(
                            empty || student == null
                                    ? ""
                                    : String.format(
                                            "%.1f%%",
                                            student.getPercentage()
                                    )
                    );
                }
            });
        }

        c.setPrefWidth(width);

        t.getColumns().add(c);
    }

    // ================= SEARCH =================

    private void applySearch(String q) {

        String term = q == null
                ? ""
                : q.toLowerCase().trim();

        filtered.setPredicate(s ->
                s.getId().toLowerCase().contains(term)
                        || s.getName().toLowerCase().contains(term)
        );
    }

    // ================= ADD / EDIT STUDENT =================

    private void studentDialog(Student existing) {

        Dialog<Student> dialog = new Dialog<>();

        dialog.setTitle(
                existing == null
                        ? "Add Student"
                        : "Edit Student"
        );

        dialog.setHeaderText(
                existing == null
                        ? "Enter the student's academic details"
                        : "Update student information"
        );

        ButtonType saveType = new ButtonType(
                existing == null
                        ? "Save Record"
                        : "Update Record",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveType,
                ButtonType.CANCEL
        );

        GridPane grid = new GridPane();

        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));

        TextField id = input(
                existing == null
                        ? "e.g. SPA107"
                        : existing.getId()
        );

        TextField name = input("Full name");

        TextField section = input("e.g. CSE-A");

        TextField[] marks = {
                input("0–100"),
                input("0–100"),
                input("0–100"),
                input("0–100"),
                input("0–100")
        };

        if (existing != null) {

            id.setText(existing.getId());
            name.setText(existing.getName());
            section.setText(existing.getSection());

            int[] vals = {
                    existing.getJava(),
                    existing.getDbms(),
                    existing.getDsa(),
                    existing.getMaths(),
                    existing.getEnglish()
            };

            for (int i = 0; i < 5; i++) {
                marks[i].setText("" + vals[i]);
            }
        }

        id.setDisable(existing != null);

        // a mentor can fix marks / name but cannot move a student to another section
        section.setDisable(existing != null && !currentUser.isHod());

        addField(grid, 0, "Student ID", id);
        addField(grid, 1, "Full Name", name);
        addField(grid, 2, "Class / Section", section);

        for (int i = 0; i < 5; i++) {

            addField(
                    grid,
                    i + 3,
                    subjects[i] + " Marks",
                    marks[i]
            );
        }

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(bt -> {

            if (bt != saveType) {
                return null;
            }

            try {

                if (id.getText().isBlank()
                        || name.getText().isBlank()
                        || section.getText().isBlank()) {

                    throw new IllegalArgumentException(
                            "Please complete all student details."
                    );
                }

                int[] v = new int[5];

                for (int i = 0; i < 5; i++) {

                    v[i] = Integer.parseInt(
                            marks[i].getText().trim()
                    );

                    if (v[i] < 0 || v[i] > 100) {

                        throw new IllegalArgumentException(
                                subjects[i]
                                        + " marks must be between 0 and 100."
                        );
                    }
                }

                return new Student(
                        id.getText().trim(),
                        name.getText().trim(),
                        section.getText().trim(),
                        v[0],
                        v[1],
                        v[2],
                        v[3],
                        v[4]
                );

            } catch (NumberFormatException ex) {

                alert(
                        "Marks must be whole numbers from 0 to 100."
                );

                return null;

            } catch (IllegalArgumentException ex) {

                alert(ex.getMessage());

                return null;
            }
        });

        Optional<Student> result = dialog.showAndWait();

        result.ifPresent(s -> {

            if (existing == null) {

                if (students.stream().anyMatch(
                        x -> x.getId().equalsIgnoreCase(s.getId())
                )) {

                    alert("That student ID already exists.");
                    return;
                }

                students.add(s);

            } else {

                int index = students.indexOf(existing);

                if (index >= 0) {
                    students.set(index, s);
                }
            }

            saveAndRefresh();
        });
    }

    private TextField input(String prompt) {

        TextField f = new TextField();

        f.setPromptText(prompt);
        f.setPrefWidth(250);

        return f;
    }

    private void addField(
            GridPane g,
            int row,
            String label,
            TextField field
    ) {

        g.add(new Label(label), 0, row);
        g.add(field, 1, row);
    }

    // ================= DELETE STUDENT =================

    private void deleteSelected() {

        Student s = table.getSelectionModel().getSelectedItem();

        if (s == null) {

            alert("Select a student record first.");
            return;
        }

        Alert a = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete " + s.getName() + "'s record?",
                ButtonType.YES,
                ButtonType.NO
        );

        a.setHeaderText("Confirm deletion");

        if (a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {

            students.remove(s);

            saveAndRefresh();
        }
    }

    // ================= ANALYTICS =================

    private void showAnalytics() {

        pageTitle.setText("Performance Analytics");

        pageSubtitle.setText(
                "Subject averages, grade distribution and actionable insights."
        );

        VBox page = new VBox(18);

        page.getStyleClass().add("page-content");

        HBox charts = new HBox(16);

        VBox subject = card(
                "SUBJECT-WISE AVERAGE",
                "Average score for each subject"
        );

        BarChart<String, Number> bar = subjectChart();

        subject.getChildren().add(bar);

        VBox grades = card(
                "GRADE DISTRIBUTION",
                "Student count by grade"
        );

        PieChart pie = gradeChart();

        grades.getChildren().add(pie);

        charts.getChildren().addAll(subject, grades);

        HBox.setHgrow(subject, Priority.ALWAYS);
        HBox.setHgrow(grades, Priority.ALWAYS);

        VBox insights = card(
                "SMART INSIGHTS",
                "Automatically generated observations from current student data"
        );

        double[] av = subjectAverages();

        int weak = 0;
        int strong = 0;

        for (int i = 1; i < av.length; i++) {

            if (av[i] < av[weak]) {
                weak = i;
            }

            if (av[i] > av[strong]) {
                strong = i;
            }
        }

        String message = students.isEmpty()
                ? "Add student records to generate analytics."
                : "• Strongest subject: "
                + subjects[strong]
                + " (" + String.format("%.1f", av[strong]) + "/100)\n\n"

                + "• Subject needing attention: "
                + subjects[weak]
                + " (" + String.format("%.1f", av[weak]) + "/100)\n\n"

                + "• Students below 50%: "
                + students.stream()
                .filter(s -> s.getPercentage() < 50)
                .count()
                + "\n\n"

                + "• Students scoring 80% or above: "
                + students.stream()
                .filter(s -> s.getPercentage() >= 80)
                .count()
                + "\n\n"

                + "• Overall class average: "
                + String.format("%.2f%%", average());

        Label insightText = new Label(message);

        insightText.getStyleClass().add("insight-text");
        insightText.setWrapText(true);

        insights.getChildren().add(insightText);

        page.getChildren().addAll(charts, insights);

        content.setCenter(page);
    }

    // ================= SUBJECT AVERAGES =================

    private double[] subjectAverages() {

        double[] a = new double[5];

        if (students.isEmpty()) {
            return a;
        }

        for (Student s : students) {

            a[0] += s.getJava();
            a[1] += s.getDbms();
            a[2] += s.getDsa();
            a[3] += s.getMaths();
            a[4] += s.getEnglish();
        }

        for (int i = 0; i < 5; i++) {
            a[i] /= students.size();
        }

        return a;
    }

    private double average() {

        return students.stream()
                .mapToDouble(Student::getPercentage)
                .average()
                .orElse(0);
    }

    // ================= REFRESH DASHBOARD =================

    private void refreshDashboard() {

        if (totalMetric == null) {
            return;
        }

        totalMetric.setText("" + students.size());

        averageMetric.setText(
                String.format("%.1f%%", average())
        );

        Student top = students.stream()
                .max(Comparator.comparingDouble(
                        Student::getPercentage
                ))
                .orElse(null);

        topMetric.setText(
                top == null ? "—" : top.getName()
        );

        supportMetric.setText(
                "" + students.stream()
                        .filter(s -> s.getPercentage() < 50)
                        .count()
        );
    }

    // ================= TOP PERFORMER RESULTS =================

    
private void showTopPerformerResults() {

    if (students.isEmpty()) {
        return;
    }

    java.util.List<Student> ranked = students.stream()
        .sorted(java.util.Comparator.comparingDouble(
            Student::getPercentage).reversed())
        .toList();

    Student topper = ranked.get(0);

    VBox page = new VBox(22);
    page.setPadding(new javafx.geometry.Insets(28));
    page.setStyle("-fx-background-color: #F4F7FC;");

    javafx.scene.control.Button back =
        new javafx.scene.control.Button("← Back to Overview");

    back.setOnAction(e -> showDashboard());

    Label heading = new Label("Student Performance");
    heading.setStyle(
        "-fx-font-size: 27px; -fx-font-weight: bold; -fx-text-fill: #172B4D;");

    Label subtitle = new Label(
        "Complete academic results and student ranking");

    subtitle.setStyle("-fx-text-fill: #718096;");

    page.getChildren().addAll(back, heading, subtitle);

    // STUDENT PROFILE CARD

    VBox profile = new VBox(12);
    profile.setPadding(new javafx.geometry.Insets(22));
    profile.setStyle(
        "-fx-background-color: white; -fx-background-radius: 14;");

    Label name = new Label(topper.getName());
    name.setStyle(
        "-fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: #172B4D;");

    Label details = new Label(
        "Roll No: " + topper.getId() +
        "     |     Section: " + topper.getSection());

    details.setStyle("-fx-text-fill: #718096; -fx-font-size: 14px;");

    Label rank = new Label("🏆 TOP PERFORMER");
    rank.setStyle(
        "-fx-text-fill: #B7791F; -fx-font-weight: bold;");

    Label percentage = new Label(
        String.format("%.1f%%", topper.getPercentage()));

    percentage.setStyle(
        "-fx-font-size: 34px; -fx-font-weight: bold; -fx-text-fill: #15966A;");

    profile.getChildren().addAll(rank, name, details, percentage);

    page.getChildren().add(profile);

    // PERFORMANCE SUMMARY

    HBox stats = new HBox(15);

    stats.getChildren().addAll(
        createResultStat("TOTAL MARKS",
            String.valueOf(topper.getTotal()) + "/500"),

        createResultStat("GRADE",
            topper.getGrade()),

        createResultStat("RANK",
            "#1")
    );

    page.getChildren().add(stats);

    // SUBJECT PERFORMANCE

    VBox subjects = new VBox(14);
    subjects.setPadding(new javafx.geometry.Insets(22));
    subjects.setStyle(
        "-fx-background-color: white; -fx-background-radius: 14;");

    Label subjectTitle = new Label("Subject-wise Performance");
    subjectTitle.setStyle(
        "-fx-font-size: 19px; -fx-font-weight: bold;");

    subjects.getChildren().add(subjectTitle);

    addSubjectRow(subjects, "Java", topper.getJava());
    addSubjectRow(subjects, "DBMS", topper.getDbms());
    addSubjectRow(subjects, "DSA", topper.getDsa());
    addSubjectRow(subjects, "Maths", topper.getMaths());
    addSubjectRow(subjects, "English", topper.getEnglish());

    page.getChildren().add(subjects);

    // COMPLETE STUDENT RANKING

    VBox rankingCard = new VBox(12);
    rankingCard.setPadding(new javafx.geometry.Insets(22));
    rankingCard.setStyle(
        "-fx-background-color: white; -fx-background-radius: 14;");

    Label rankingTitle = new Label("Student Ranking");
    rankingTitle.setStyle(
        "-fx-font-size: 19px; -fx-font-weight: bold;");

    rankingCard.getChildren().add(rankingTitle);

    for (int i = 0; i < ranked.size(); i++) {

        Student s = ranked.get(i);

        Label studentRank = new Label(
            (i + 1) + ".  " + s.getName() +
            "     |     " + s.getId() +
            "     |     " + s.getSection() +
            "     |     " +
            String.format("%.1f%%", s.getPercentage())
        );

        studentRank.setStyle(
            "-fx-font-size: 13px; -fx-padding: 10 5 10 5; " +
            "-fx-text-fill: #334155;");

        rankingCard.getChildren().add(studentRank);
    }

    page.getChildren().add(rankingCard);

    javafx.scene.control.ScrollPane scroll =
        new javafx.scene.control.ScrollPane(page);

    scroll.setFitToWidth(true);
    scroll.setStyle("-fx-background: #F4F7FC; -fx-background-color: #F4F7FC;");

    content.setCenter(scroll);
}

    // ================= PRINT STUDENT RESULTS =================

    private void printSelectedStudent() {

        Student s = table.getSelectionModel()
                .getSelectedItem();

        if (s == null) {

            alert("Please select a student before printing.");
            return;
        }

        VBox report = new VBox(12);

        report.setPadding(new Insets(30));
        report.setPrefWidth(550);

        Label heading = new Label(
                "STUDENT ACADEMIC RESULT"
        );

        heading.setStyle(
                "-fx-font-size: 22px; -fx-font-weight: bold;"
        );

        Label name = new Label(
                "Name: " + s.getName()
        );

        Label id = new Label(
                "Student ID: " + s.getId()
        );

        Label section = new Label(
                "Section: " + s.getSection()
        );

        Label marksHeading = new Label(
                "SUBJECT-WISE PERFORMANCE"
        );

        marksHeading.setStyle(
                "-fx-font-weight: bold; -fx-font-size: 15px;"
        );

        Label marks = new Label(

                "Java: " + s.getJava() + "/100\n"
                        + "DBMS: " + s.getDbms() + "/100\n"
                        + "DSA: " + s.getDsa() + "/100\n"
                        + "Maths: " + s.getMaths() + "/100\n"
                        + "English: " + s.getEnglish() + "/100"
        );

        Label summary = new Label(

                "Total: " + s.getTotal() + "/500\n"
                        + "Percentage: "
                        + String.format("%.1f%%", s.getPercentage())
                        + "\n"
                        + "Grade: " + s.getGrade() + "\n"
                        + "Status: " + s.getStatus()
        );

        summary.setStyle(
                "-fx-font-size: 14px; -fx-font-weight: bold;"
        );

        report.getChildren().addAll(
                heading,
                name,
                id,
                section,
                marksHeading,
                marks,
                summary
        );

        PrinterJob job = PrinterJob.createPrinterJob();

        if (job == null) {

            alert("No printer is available.");
            return;
        }

        if (job.showPrintDialog(
                content.getScene().getWindow()
        )) {

            report.applyCss();
            report.layout();

            boolean printed = job.printPage(report);

            if (printed) {

                job.endJob();

                alert(
                        "Student result sent to printer successfully."
                );

            } else {

                job.cancelJob();

                alert("Printing failed.");
            }

        } else {

            job.cancelJob();
        }
    }

    // ================= STUDENTS NEEDING SUPPORT =================

    
private void showSupportStudents() {

    java.util.List<Student> supportList = students.stream()
        .filter(s -> s.getPercentage() < 50)
        .sorted(java.util.Comparator.comparingDouble(
            Student::getPercentage))
        .toList();

    VBox page = new VBox(22);
    page.setPadding(new javafx.geometry.Insets(28));
    page.setStyle("-fx-background-color: #F4F7FC;");

    javafx.scene.control.Button back =
        new javafx.scene.control.Button("← Back to Overview");

    back.setOnAction(e -> showDashboard());

    Label heading = new Label("Students Requiring Support");
    heading.setStyle(
        "-fx-font-size: 27px; -fx-font-weight: bold; -fx-text-fill: #172B4D;");

    Label subtitle = new Label(
        "Identify students who need additional academic attention.");

    subtitle.setStyle("-fx-text-fill: #718096; -fx-font-size: 13px;");

    VBox header = new VBox(8, back, heading, subtitle);
    page.getChildren().add(header);

    VBox summary = new VBox(8);
    summary.setPadding(new javafx.geometry.Insets(20));
    summary.setStyle(
        "-fx-background-color: white; -fx-background-radius: 14;");

    Label count = new Label(String.valueOf(supportList.size()));
    count.setStyle(
        "-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: #E58A22;");

    Label countTitle = new Label("Students requiring academic support");
    countTitle.setStyle("-fx-text-fill: #64748B;");

    summary.getChildren().addAll(count, countTitle);
    page.getChildren().add(summary);

    if (supportList.isEmpty()) {

        Label empty = new Label("No students currently require support.");
        empty.setStyle("-fx-font-size: 16px; -fx-text-fill: #16A36A;");

        page.getChildren().add(empty);

    } else {

        for (Student s : supportList) {

            VBox card = new VBox(12);
            card.setPadding(new javafx.geometry.Insets(20));

            card.setStyle(
                "-fx-background-color: white; " +
                "-fx-background-radius: 14;");

            Label name = new Label(s.getName());
            name.setStyle(
                "-fx-font-size: 19px; -fx-font-weight: bold; " +
                "-fx-text-fill: #172B4D;");

            Label details = new Label(
                "Roll No: " + s.getId() +
                "     |     Section: " + s.getSection());

            details.setStyle("-fx-text-fill: #718096;");

            Label percentage = new Label(
                String.format("Overall Percentage: %.1f%%",
                    s.getPercentage()));

            percentage.setStyle(
                "-fx-font-size: 16px; -fx-font-weight: bold; " +
                "-fx-text-fill: #DC7624;");

            card.getChildren().addAll(name, details, percentage);

            addSubjectRow(card, "Java", s.getJava());
            addSubjectRow(card, "DBMS", s.getDbms());
            addSubjectRow(card, "DSA", s.getDsa());
            addSubjectRow(card, "Maths", s.getMaths());
            addSubjectRow(card, "English", s.getEnglish());

            page.getChildren().add(card);
        }
    }

    javafx.scene.control.ScrollPane scroll =
        new javafx.scene.control.ScrollPane(page);

    scroll.setFitToWidth(true);
    scroll.setStyle("-fx-background: #F4F7FC; -fx-background-color: #F4F7FC;");

    content.setCenter(scroll);
}

    // ================= SAVE AND REFRESH =================

    private void saveAndRefresh() {

    store.saveAll(students);
    refreshDashboard();

    if (pageTitle.getText().equals("Overview")) {
        showDashboard();
    }
    else if (pageTitle.getText().equals("Student Records")) {
        showStudents();
    }
    else if (pageTitle.getText().equals("Classwise Performance")) {
        showClasswisePerformance();
    }
    else {
        showAnalytics();
    }
}




    // ================= BUTTONS =================

    private Button primaryButton(String text) {

        Button b = new Button(text);

        b.getStyleClass().add("primary-button");

        return b;
    }

    private Button secondaryButton(String text) {

        Button b = new Button(text);

        b.getStyleClass().add("secondary-button");

        return b;
    }

    private Button dangerButton(String text) {

        Button b = new Button(text);

        b.getStyleClass().add("danger-button");

        return b;
    }

    // ================= EXPORT CSV REPORT =================

    private void exportReport() {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Export performance report");

        chooser.setInitialFileName(
                "Smart_Performance_Analytics_Report.csv"
        );

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "CSV files",
                        "*.csv"
                )
        );

        File file = chooser.showSaveDialog(
                content.getScene().getWindow()
        );

        if (file == null) {
            return;
        }

        try (
                BufferedWriter w = Files.newBufferedWriter(
                        file.toPath(),
                        StandardCharsets.UTF_8
                )
        ) {

            w.write(
                    "Student ID,Name,Section,Java,DBMS,DSA,Maths,English,Total,Percentage,Grade,Status\n"
            );

            for (Student s : students) {

                w.write(
                        String.join(
                                ",",
                                csv(s.getId()),
                                csv(s.getName()),
                                csv(s.getSection()),
                                "" + s.getJava(),
                                "" + s.getDbms(),
                                "" + s.getDsa(),
                                "" + s.getMaths(),
                                "" + s.getEnglish(),
                                "" + s.getTotal(),
                                String.format(
                                        Locale.US,
                                        "%.2f",
                                        s.getPercentage()
                                ),
                                s.getGrade(),
                                csv(s.getStatus())
                        ) + "\n"
                );
            }

            alert("Report exported successfully.");

        } catch (IOException e) {

            alert("Export failed: " + e.getMessage());
        }
    }

    private String csv(String s) {

        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    // ================= ALERT =================

    private void alert(String message) {

        Alert a = new Alert(
                Alert.AlertType.INFORMATION,
                message,
                ButtonType.OK
        );

        a.setHeaderText(null);

        a.showAndWait();
    }



private void addSubjectRow(VBox parent, String subject, double marks) {

    HBox row = new HBox(12);
    row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

    Label name = new Label(subject);
    name.setPrefWidth(75);
    name.setStyle("-fx-text-fill: #475569; -fx-font-weight: bold;");

    javafx.scene.control.ProgressBar bar =
        new javafx.scene.control.ProgressBar(
            Math.max(0, Math.min(100, marks)) / 100.0);

    bar.setMaxWidth(Double.MAX_VALUE);

    HBox.setHgrow(bar, Priority.ALWAYS);

    Label score = new Label(String.format("%.0f/100", marks));
    score.setPrefWidth(65);
    score.setStyle("-fx-text-fill: #334155;");

    row.getChildren().addAll(name, bar, score);

    parent.getChildren().add(row);
}



private VBox createResultStat(String title, String value) {

    VBox card = new VBox(10);

    card.setPadding(new javafx.geometry.Insets(18));
    card.setMaxWidth(Double.MAX_VALUE);

    card.setStyle(
        "-fx-background-color: white; -fx-background-radius: 12;");

    Label heading = new Label(title);
    heading.setStyle(
        "-fx-font-size: 11px; -fx-text-fill: #718096;");

    Label result = new Label(value);
    result.setStyle(
        "-fx-font-size: 22px; -fx-font-weight: bold; " +
        "-fx-text-fill: #172B4D;");

    card.getChildren().addAll(heading, result);

    HBox.setHgrow(card, Priority.ALWAYS);

    return card;
}


    // =====================================================================
    //  LOGIN FEATURE: STUDENT VIEW  (My Performance + Faculty Feedback)
    // =====================================================================

    private VBox whiteCard() {
        VBox card = new VBox(14);
        card.setPadding(new Insets(22));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 14;");
        return card;
    }

    private Label cardTitle(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #172B4D;");
        return l;
    }

    private Label muted(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.setStyle("-fx-text-fill: #718096;");
        return l;
    }

    private void showPage(VBox page) {
        javafx.scene.control.ScrollPane scroll = new javafx.scene.control.ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #F4F7FC; -fx-background-color: #F4F7FC;");
        content.setCenter(scroll);
    }

    private void showMyPerformance() {

        pageTitle.setText("My Performance");
        pageSubtitle.setText("Your marks, grade and how you compare with the class.");

        VBox page = new VBox(22);
        page.setPadding(new Insets(4, 4, 28, 4));

        String myKey = UserStore.normalize(currentUser.studentId());
        Student me = students.stream()
                .filter(s -> UserStore.normalize(s.getId()).equals(myKey))
                .findFirst().orElse(null);

        if (me == null) {
            VBox card = whiteCard();
            card.getChildren().addAll(cardTitle("No marks found"),
                    muted("Your Student ID is not in the records any more. Please contact your teacher."));
            page.getChildren().add(card);
            showPage(page);
            return;
        }

        // profile
        VBox profile = whiteCard();
        Label name = new Label(me.getName());
        name.setStyle("-fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: #172B4D;");
        Label details = new Label("Roll No: " + me.getId() + "     |     Section: " + me.getSection());
        details.setStyle("-fx-text-fill: #718096; -fx-font-size: 14px;");
        Label pct = new Label(String.format("%.1f%%", me.getPercentage()));
        pct.setStyle("-fx-font-size: 34px; -fx-font-weight: bold; -fx-text-fill: #15966A;");
        profile.getChildren().addAll(name, details, pct);
        page.getChildren().add(profile);

        // stats
        int rank = 1;
        for (Student s : students) {
            if (s.getPercentage() > me.getPercentage()) rank++;
        }
        HBox stats = new HBox(15);
        stats.getChildren().addAll(
                createResultStat("TOTAL MARKS", me.getTotal() + "/500"),
                createResultStat("GRADE", me.getGrade()),
                createResultStat("STATUS", me.getStatus()),
                createResultStat("CLASS RANK", "#" + rank + " of " + students.size()));
        page.getChildren().add(stats);

        // subject bars
        VBox subjectCard = whiteCard();
        subjectCard.getChildren().add(cardTitle("Subject-wise Performance"));
        addSubjectRow(subjectCard, "Java", me.getJava());
        addSubjectRow(subjectCard, "DBMS", me.getDbms());
        addSubjectRow(subjectCard, "DSA", me.getDsa());
        addSubjectRow(subjectCard, "Maths", me.getMaths());
        addSubjectRow(subjectCard, "English", me.getEnglish());
        page.getChildren().add(subjectCard);

        // comparison with class average
        double[] avg = subjectAverages();
        int[] mine = {me.getJava(), me.getDbms(), me.getDsa(), me.getMaths(), me.getEnglish()};
        VBox compare = whiteCard();
        compare.getChildren().add(cardTitle("Compared with the Class Average"));
        for (int i = 0; i < 5; i++) {
            double diff = mine[i] - avg[i];
            Label l = new Label(String.format("%-8s  You: %d     Class average: %.1f     %s",
                    subjects[i], mine[i], avg[i],
                    diff >= 0 ? String.format("▲ %.1f above", diff) : String.format("▼ %.1f below  - focus here", -diff)));
            l.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px; -fx-text-fill: "
                    + (diff >= 0 ? "#15966A" : "#C0392B") + ";");
            compare.getChildren().add(l);
        }
        page.getChildren().add(compare);

        // teacher remarks about me
        VBox remarks = whiteCard();
        remarks.getChildren().add(cardTitle("Teacher's Remarks About You"));
        java.util.List<FeedbackStore.Remark> list = feedbackStore.remarksFor(me.getId());
        if (list.isEmpty()) {
            remarks.getChildren().add(muted("No remarks from your teachers yet."));
        }
        for (FeedbackStore.Remark r : list) {
            Label head = new Label(r.teacherName() + "   •   " + r.date());
            head.setStyle("-fx-font-weight: bold; -fx-text-fill: #334155;");
            Label perf = new Label("Performance: " + r.performance());
            perf.setWrapText(true);
            Label disc = new Label("Discipline: " + r.discipline()
                    + (r.disciplineNote().isBlank() ? "" : " - " + r.disciplineNote()));
            disc.setWrapText(true);
            remarks.getChildren().addAll(head, perf, disc);
        }
        page.getChildren().add(remarks);

        showPage(page);
    }

    // ---------- student -> teacher feedback form ----------

    private HBox ratingRow(ToggleGroup group) {
        HBox box = new HBox(20);
        box.setAlignment(Pos.CENTER_LEFT);
        for (int i = 1; i <= 5; i++) {
            RadioButton rb = new RadioButton(String.valueOf(i));
            rb.setToggleGroup(group);
            rb.setUserData(i);
            box.getChildren().add(rb);
        }
        return box;
    }

    private void selectRating(ToggleGroup group, int value) {
        for (javafx.scene.control.Toggle t : group.getToggles()) {
            if ((int) t.getUserData() == value) group.selectToggle(t);
        }
    }

    private int ratingOf(ToggleGroup group) {
        return group.getSelectedToggle() == null ? 0 : (int) group.getSelectedToggle().getUserData();
    }

    // ---------- mentor helpers ----------

    // "Mr Rahul", "rahul" and "Dr. Rahul" all become "rahul" so names can be compared
    private String nameKey(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (String w : s.toLowerCase(Locale.ROOT).split("[^a-z]+")) {
            if (w.isEmpty()) continue;
            if (w.equals("mr") || w.equals("mrs") || w.equals("ms") || w.equals("miss")
                    || w.equals("dr") || w.equals("prof") || w.equals("sir")
                    || w.equals("madam") || w.equals("mam")) continue;
            b.append(w);
        }
        return b.toString();
    }

    private boolean hasMentor(String section) {
        String key = nameKey(facultyStore.get(section, "mentor"));
        return !key.isEmpty() && !key.equals("notassigned");
    }

    // true when this teacher account is the class mentor of that section
    private boolean isMentorOf(User teacher, String section) {
        if (!hasMentor(section)) return false;
        String mentorKey = nameKey(facultyStore.get(section, "mentor"));
        return mentorKey.equals(nameKey(teacher.displayName()))
                || mentorKey.equals(nameKey(teacher.username()));
    }

    private void showFacultyFeedback() {

        pageTitle.setText("Faculty Feedback");
        pageSubtitle.setText("Rate your class mentor. Your feedback is private - teachers cannot see it.");

        VBox page = new VBox(22);
        page.setPadding(new Insets(4, 4, 28, 4));

        VBox card = whiteCard();
        card.setMaxWidth(760);

        String myKey = UserStore.normalize(currentUser.studentId());
        Student me = students.stream()
                .filter(s -> UserStore.normalize(s.getId()).equals(myKey))
                .findFirst().orElse(null);

        if (me == null || !hasMentor(me.getSection())) {
            card.getChildren().addAll(cardTitle("No class mentor assigned"),
                    muted("Your section has no class mentor yet, so there is nobody to rate. "
                            + "Ask your teacher to assign one under Classwise Performance."));
            page.getChildren().add(card);
            showPage(page);
            return;
        }

        // the ONLY person a student can rate: the class mentor of their own section
        String mentor = facultyStore.get(me.getSection(), "mentor");

        Label mentorLabel = new Label("Class Mentor: " + mentor + "     (Section " + me.getSection() + ")");
        mentorLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #172B4D;");

        ToggleGroup explain = new ToggleGroup();
        ToggleGroup openness = new ToggleGroup();
        ToggleGroup focus = new ToggleGroup();

        TextArea comment = new TextArea();
        comment.setPromptText("Anything else you want to say (optional)");
        comment.setPrefRowCount(3);
        comment.setWrapText(true);

        // show this student's earlier rating (if any) so they can edit it
        feedbackStore.findRating(currentUser.studentId(), mentor).ifPresent(r -> {
            selectRating(explain, r.explain());
            selectRating(openness, r.openness());
            selectRating(focus, r.focus());
            comment.setText(r.comment());
        });

        Button submit = primaryButton("Submit Feedback");
        submit.setOnAction(e -> {
            if (ratingOf(explain) == 0 || ratingOf(openness) == 0 || ratingOf(focus) == 0) {
                alert("Please give a score from 1 to 5 for all three questions.");
                return;
            }
            feedbackStore.saveRating(new FeedbackStore.Rating(
                    currentUser.studentId(), mentor,
                    ratingOf(explain), ratingOf(openness), ratingOf(focus),
                    comment.getText().trim(), ""));
            alert("Thank you! Your feedback was saved privately.");
        });

        card.getChildren().addAll(
                cardTitle("Faculty feedback form"),
                muted("Score each question from 1 (poor) to 5 (excellent)."),
                mentorLabel,
                new Label("1. How well does the mentor explain?"), ratingRow(explain),
                new Label("2. How open are students with the mentor?"), ratingRow(openness),
                new Label("3. How well does the mentor focus on each student?"), ratingRow(focus),
                new Label("Comment"), comment,
                submit);

        page.getChildren().add(card);
        showPage(page);
    }

    // =====================================================================
    //  LOGIN FEATURE: TEACHER VIEW (feedback about students)
    // =====================================================================

    private void showTeacherFeedbackForm() {

        pageTitle.setText("Student Feedback");
        pageSubtitle.setText("Write a summary of a student's performance and discipline.");

        VBox page = new VBox(22);
        page.setPadding(new Insets(4, 4, 28, 4));

        VBox card = whiteCard();
        card.setMaxWidth(760);

        // only students from sections where THIS teacher is the class mentor
        java.util.List<Student> myStudents = students.stream()
                .filter(s -> isMentorOf(currentUser, s.getSection()))
                .toList();

        if (myStudents.isEmpty()) {
            card.getChildren().addAll(cardTitle("No students assigned to you"),
                    muted("You are not the class mentor of any section yet, so you cannot write "
                            + "student feedback. Ask the HOD to assign you as class mentor "
                            + "(the mentor name must match your account name)."));
            page.getChildren().add(card);
            showPage(page);
            return;
        }

        String mySections = myStudents.stream().map(Student::getSection)
                .distinct().sorted().collect(Collectors.joining(", "));

        ComboBox<Student> studentBox = new ComboBox<>(FXCollections.observableArrayList(myStudents));
        studentBox.setPromptText("Choose a student");
        studentBox.setMaxWidth(Double.MAX_VALUE);
        studentBox.setConverter(new StringConverter<>() {
            @Override public String toString(Student s) {
                return s == null ? "" : s.getName() + "  (" + s.getId() + ")  -  " + s.getSection();
            }
            @Override public Student fromString(String s) { return null; }
        });

        TextArea performance = new TextArea();
        performance.setPromptText("Summary of the student's academic performance");
        performance.setPrefRowCount(4);
        performance.setWrapText(true);

        ComboBox<String> discipline = new ComboBox<>(FXCollections.observableArrayList(
                "Excellent", "Good", "Satisfactory", "Needs Improvement", "Poor"));
        discipline.setPromptText("Discipline rating");
        discipline.setMaxWidth(Double.MAX_VALUE);

        TextArea disciplineNote = new TextArea();
        disciplineNote.setPromptText("Notes on discipline (attendance, behaviour, punctuality...)");
        disciplineNote.setPrefRowCount(3);
        disciplineNote.setWrapText(true);

        studentBox.valueProperty().addListener((o, a, s) -> {
            performance.clear();
            disciplineNote.clear();
            discipline.setValue(null);
            if (s == null) return;
            feedbackStore.findRemark(s.getId(), currentUser.username()).ifPresent(r -> {
                performance.setText(r.performance());
                discipline.setValue(r.discipline());
                disciplineNote.setText(r.disciplineNote());
            });
        });

        Button save = primaryButton("Save Feedback");
        save.setOnAction(e -> {
            Student s = studentBox.getValue();
            if (s == null) { alert("Please choose a student."); return; }
            // safety check: only the section's mentor may save feedback
            if (!isMentorOf(currentUser, s.getSection())) {
                alert("You can only give feedback to students of your own section.");
                return;
            }
            if (performance.getText().isBlank() || discipline.getValue() == null) {
                alert("Please write the performance summary and choose a discipline rating.");
                return;
            }
            feedbackStore.saveRemark(new FeedbackStore.Remark(
                    s.getId(), currentUser.username(), currentUser.displayName(),
                    performance.getText().trim(), discipline.getValue(),
                    disciplineNote.getText().trim(), ""));
            alert("Feedback saved for " + s.getName() + ".");
        });

        card.getChildren().addAll(
                cardTitle("Student feedback form"),
                muted("You are class mentor of section " + mySections + ", so you can only give "
                        + "feedback to those students. The student can read your remark on their own "
                        + "page. Student feedback about faculty is private and is never shown here."),
                new Label("Student"), studentBox,
                new Label("Performance summary"), performance,
                new Label("Discipline"), discipline,
                new Label("Discipline notes"), disciplineNote,
                save);

        page.getChildren().add(card);
        showPage(page);
    }

    // ================= MAIN =================

    public static void main(String[] args) {

        launch(args);
    }
}
