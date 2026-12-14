package smartanalytics;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Login + Sign up window shown before the dashboard. */
public class AuthScreen {

    private static final String FIELD =
            "-fx-background-color: #F4F7FC; -fx-background-radius: 8; -fx-border-color: #D5DEEC; "
          + "-fx-border-radius: 8; -fx-padding: 10 12 10 12; -fx-font-size: 13px;";

    private final Stage stage;
    private final UserStore users;
    private final StudentStore studentStore;
    private final Consumer<User> onLogin;

    private final StackPane formHolder = new StackPane();

    public AuthScreen(Stage stage, UserStore users, StudentStore studentStore, Consumer<User> onLogin) {
        this.stage = stage;
        this.users = users;
        this.studentStore = studentStore;
        this.onLogin = onLogin;
    }

    public void show() {
        // ---- left brand panel ----
        Label icon = new Label("S");
        icon.setStyle("-fx-background-color: #2d6fe8; -fx-background-radius: 14; -fx-text-fill: white; "
                + "-fx-font-size: 30px; -fx-font-weight: bold; -fx-padding: 8 24 8 24;");
        Label brand = new Label("SMART\nANALYTICS");
        brand.setStyle("-fx-text-fill: white; -fx-font-size: 28px; -fx-font-weight: 900;");
        Label tag = new Label("Academic intelligence for teachers and students.\n\n"
                + "• Teachers: full class dashboard\n• Students: your own performance\n• Private feedback both ways");
        tag.setStyle("-fx-text-fill: #b9c9e1; -fx-font-size: 14px; -fx-line-spacing: 4px;");
        VBox left = new VBox(22, icon, brand, tag);
        left.setPadding(new Insets(50));
        left.setAlignment(Pos.CENTER_LEFT);
        left.setPrefWidth(380);
        left.setStyle("-fx-background-color: #0f1e36;");

        // ---- right: tabs + form ----
        ToggleGroup tabs = new ToggleGroup();
        ToggleButton loginTab = tab("Log in", tabs);
        ToggleButton signupTab = tab("Sign up", tabs);
        loginTab.setSelected(true);
        // never allow "nothing selected"
        tabs.selectedToggleProperty().addListener((o, old, now) -> { if (now == null) old.setSelected(true); });
        loginTab.setOnAction(e -> formHolder.getChildren().setAll(loginForm()));
        signupTab.setOnAction(e -> formHolder.getChildren().setAll(signupForm()));
        HBox tabRow = new HBox(8, loginTab, signupTab);

        formHolder.getChildren().setAll(loginForm());

        VBox card = new VBox(22, tabRow, formHolder);
        card.setMaxWidth(420);
        card.setPadding(new Insets(34));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 16; "
                + "-fx-effect: dropshadow(gaussian, rgba(15,30,54,0.12), 24, 0, 0, 6);");

        StackPane right = new StackPane(card);
        right.setStyle("-fx-background-color: #F4F7FC;");
        HBox.setHgrow(right, Priority.ALWAYS);

        HBox root = new HBox(left, right);
        Scene scene = new Scene(root, 1000, 680);
        stage.setMinWidth(0);
        stage.setMinHeight(0);
        stage.setTitle("Smart Performance Analytics | Login");
        stage.setScene(scene);
        stage.sizeToScene();
        stage.centerOnScreen();
        stage.show();
    }

    // ---------------- LOGIN ----------------

    private VBox loginForm() {
        TextField user = field("Username (students: your Student ID)");
        PasswordField pass = new PasswordField();
        pass.setPromptText("Password");
        pass.setStyle(FIELD);
        Label error = errorLabel();

        Button go = primary("Log in");
        Runnable doLogin = () -> {
            Optional<User> u = users.authenticate(user.getText(), pass.getText());
            if (u.isPresent()) onLogin.accept(u.get());
            else error.setText("Wrong username or password.");
        };
        go.setOnAction(e -> doLogin.run());
        pass.setOnAction(e -> doLogin.run());

        return new VBox(12, heading("Welcome back"), label("Username"), user,
                label("Password"), pass, error, go);
    }

    // ---------------- SIGN UP ----------------

    private VBox signupForm() {
        ToggleGroup roleGroup = new ToggleGroup();
        ToggleButton student = tab("I'm a student", roleGroup);
        ToggleButton teacher = tab("I'm a teacher", roleGroup);
        student.setSelected(true);
        roleGroup.selectedToggleProperty().addListener((o, old, now) -> { if (now == null) old.setSelected(true); });

        TextField name = field("Full name");
        TextField username = field("Choose a username");
        TextField studentId = field("Student ID, e.g. SPA 107");
        PasswordField pass = new PasswordField();
        pass.setPromptText("Password (min 6 characters)");
        pass.setStyle(FIELD);
        PasswordField code = new PasswordField();
        code.setPromptText("Authorisation code");
        code.setStyle(FIELD);
        Label error = errorLabel();

        VBox fields = new VBox(10);
        Runnable layout = () -> {
            fields.getChildren().clear();
            if (teacher.isSelected()) {
                fields.getChildren().addAll(label("Full name"), name, label("Username"), username,
                        label("Password"), pass, label("Authorisation code"), code);
            } else {
                fields.getChildren().addAll(label("Student ID"), studentId,
                        label("Password"), pass);
            }
            error.setText("");
        };
        student.setOnAction(e -> layout.run());
        teacher.setOnAction(e -> layout.run());
        layout.run();

        Button go = primary("Create account");
        go.setOnAction(e -> {
            String err;
            if (teacher.isSelected()) {
                err = users.registerTeacher(name.getText(), username.getText(), pass.getText(), code.getText());
            } else {
                List<Student> all = studentStore.load();
                err = users.registerStudent(studentId.getText(), pass.getText(), all);
            }
            if (err != null) { error.setStyle("-fx-text-fill: #C0392B;"); error.setText(err); return; }
            // success -> log the new user straight in
            String loginName = teacher.isSelected() ? username.getText() : studentId.getText();
            users.authenticate(loginName, pass.getText()).ifPresent(onLogin);
        });

        return new VBox(12, heading("Create your account"), new HBox(8, student, teacher), fields, error, go);
    }

    // ---------------- small UI helpers ----------------

    private ToggleButton tab(String text, ToggleGroup g) {
        ToggleButton b = new ToggleButton(text);
        b.setToggleGroup(g);
        String off = "-fx-background-color: #EEF2F9; -fx-text-fill: #475569; -fx-background-radius: 8; "
                + "-fx-padding: 8 16 8 16; -fx-font-weight: bold; -fx-cursor: hand;";
        String on = "-fx-background-color: #2d6fe8; -fx-text-fill: white; -fx-background-radius: 8; "
                + "-fx-padding: 8 16 8 16; -fx-font-weight: bold; -fx-cursor: hand;";
        b.setStyle(off);
        b.selectedProperty().addListener((o, was, is) -> b.setStyle(is ? on : off));
        return b;
    }

    private TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.setStyle(FIELD);
        return f;
    }

    private Label heading(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #172B4D;");
        return l;
    }

    private Label label(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px; -fx-font-weight: bold;");
        return l;
    }

    private Label errorLabel() {
        Label l = new Label();
        l.setWrapText(true);
        l.setStyle("-fx-text-fill: #C0392B;");
        return l;
    }

    private Button primary(String t) {
        Button b = new Button(t);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: #2d6fe8; -fx-text-fill: white; -fx-font-weight: bold; "
                + "-fx-background-radius: 8; -fx-padding: 11 16 11 16; -fx-cursor: hand;");
        return b;
    }
}
