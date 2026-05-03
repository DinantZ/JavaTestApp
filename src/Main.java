import java.util.*;
import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;
import javafx.stage.Stage;
import javafx.scene.paint.Color;

// ===================== ABSTRACT QUESTION =====================
abstract class Question {
    private final String text;
    private final int difficulty;
    private final int points;

    public Question(String text, int difficulty, int points) {
        if (difficulty < 3 || difficulty > 6)
            throw new IllegalArgumentException("Difficulty must be between 3 and 6.");
        this.text = text;
        this.difficulty = difficulty;
        this.points = points;
    }

    public String getText() { return text; }
    public int getDifficulty() { return difficulty; }
    public int getPoints() { return points; }

    public abstract String format();
    public abstract boolean checkAnswer(String answer);
}

// ===================== MULTIPLE CHOICE =====================
class MCQuestion extends Question {
    private final List<String> options;
    private final int correctIndex;

    public MCQuestion(String text, int difficulty, int points,
                      List<String> options, int correctIndex) {
        super(text, difficulty, points);
        if (options == null || options.size() < 2)
            throw new IllegalArgumentException("At least 2 options required.");
        if (correctIndex < 0 || correctIndex >= options.size())
            throw new IllegalArgumentException("Invalid correct index.");
        this.options = options;
        this.correctIndex = correctIndex;
    }

    @Override
    public String format() {
        StringBuilder sb = new StringBuilder();
        sb.append(getText()).append("\n");
        for (int i = 0; i < options.size(); i++)
            sb.append(i + 1).append(". ").append(options.get(i)).append("\n");
        return sb.toString();
    }

    public List<String> getOptions() { return options; }

    @Override
    public boolean checkAnswer(String answer) {
        try {
            int chosen = Integer.parseInt(answer.trim());
            if (chosen < 1 || chosen > options.size()) return false;
            return (chosen - 1) == correctIndex;
        } catch (Exception e) {
            return false;
        }
    }
}

// ===================== FREE FORM =====================
class FFQuestion extends Question {
    private final String correctAnswer;

    public FFQuestion(String text, int difficulty, int points, String correctAnswer) {
        super(text, difficulty, points);
        this.correctAnswer = correctAnswer;
    }

    @Override
    public String format() { return getText(); }

    @Override
    public boolean checkAnswer(String answer) {
        return correctAnswer.equalsIgnoreCase(answer.trim());
    }
}

// ===================== STUDENT =====================
class Student {
    private final String facultyNumber;

    public Student(String facultyNumber) {
        if (facultyNumber == null || facultyNumber.trim().isEmpty())
            throw new IllegalArgumentException("Faculty number cannot be empty.");
        this.facultyNumber = facultyNumber.trim();
    }

    public String getFacultyNumber() { return facultyNumber; }
}

// ===================== TEST RESULT =====================
class TestResult {
    private final String facultyNumber;
    private final String topic;
    private final double earned;
    private final double total;
    private final double percent;
    private final String grade;

    public TestResult(String facultyNumber, String topic,
                      double earned, double total, double percent, String grade) {
        this.facultyNumber = facultyNumber;
        this.topic = topic;
        this.earned = earned;
        this.total = total;
        this.percent = percent;
        this.grade = grade;
    }

    public String getFacultyNumber() { return facultyNumber; }
    public String getTopic()         { return topic; }
    public double getEarned()        { return earned; }
    public double getTotal()         { return total; }
    public double getPercent()       { return percent; }
    public String getGrade()         { return grade; }
}

// ===================== TEST =====================
class Test {
    private final String topic;
    private final List<Question> questions;
    private double earnedPoints;
    private double totalPoints;
    private boolean conducted;

    public Test(String topic) {
        this.topic = topic;
        this.questions = new ArrayList<>();
        this.conducted = false;
    }

    public String getTopic() { return topic; }
    public List<Question> getQuestions() { return questions; }
    public boolean isConducted() { return conducted; }

    public void addQuestion(Question q) {
        if (questions.size() >= 20) return;
        questions.add(q);
    }

    private double computeTotal() {
        double total = 0;
        for (Question q : questions)
            total += q.getPoints() * (q.getDifficulty() / 3.0);
        return total;
    }

    public TestResult finalize(Student student, double earned) {
        earnedPoints = earned;
        totalPoints = computeTotal();
        conducted = true;
        return new TestResult(
                student.getFacultyNumber(), topic,
                earnedPoints, totalPoints,
                calculatePercent(), getGrade()
        );
    }

    public double computeTotalPublic() { return computeTotal(); }

    public double calculatePercent() {
        if (totalPoints == 0) return 0;
        return (earnedPoints * 100.0) / totalPoints;
    }

    public String getGrade() {
        double p = calculatePercent();
        if (p <= 50) return "Average";
        else if (p <= 70) return "Good";
        else if (p <= 90) return "Very Good";
        else return "Excellent";
    }
}

// ===================== MAIN =====================
public class Main extends Application {

    private Stage primaryStage;
    private Test currentTest;
    private Student currentStudent;
    private List<TestResult> results = new ArrayList<>();

    // Test-taking state
    private List<Question> questionList;
    private int questionIndex;
    private double earnedSoFar;
    private ToggleGroup toggleGroup;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.setTitle("Quiz App");
        stage.setMinWidth(600);
        stage.setMinHeight(450);
        showMenu();
        stage.show();
    }

    // --------------------- MENU ---------------------
    private void showMenu() {
        VBox root = styledRoot();

        Label title = bigLabel("Quiz App");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Button btnGenerate = wideButton("1. Generate Test");
        Button btnConduct  = wideButton("2. Conduct Test");
        Button btnResults  = wideButton("3. View Results");

        btnGenerate.setOnAction(e -> showTestPicker());
        btnConduct.setOnAction(e -> {
            if (currentTest == null) { alert("Generate a test first."); return; }
            showFacultyInput();
        });
        btnResults.setOnAction(e -> showResults());

        root.getChildren().addAll(title, spacer(20), btnGenerate, btnConduct, btnResults);
        setScene(root);
    }

    // --------------------- TEST PICKER ---------------------
    private void showTestPicker() {
        VBox root = styledRoot();
        root.getChildren().add(bigLabel("Select a Test"));

        Button b1 = wideButton("Programming Basics");
        Button b2 = wideButton("Geography");
        Button back = backButton();

        b1.setOnAction(e -> { currentTest = buildProgrammingTest(); showMenu(); });
        b2.setOnAction(e -> { currentTest = buildGeographyTest();   showMenu(); });
        back.setOnAction(e -> showMenu());

        root.getChildren().addAll(spacer(10), b1, b2, spacer(20), back);
        setScene(root);
    }

    // --------------------- FACULTY INPUT ---------------------
    private void showFacultyInput() {
        VBox root = styledRoot();
        root.getChildren().add(bigLabel("Enter Faculty Number"));

        TextField field = new TextField();
        field.setPromptText("e.g. F12345");
        field.setMaxWidth(300);
        field.setStyle("-fx-font-size: 14px; -fx-padding: 8px;");

        Button start = wideButton("Start Test");
        Button back  = backButton();

        start.setOnAction(e -> {
            try {
                currentStudent = new Student(field.getText());
                startTest();
            } catch (IllegalArgumentException ex) {
                alert(ex.getMessage());
            }
        });
        back.setOnAction(e -> showMenu());

        root.getChildren().addAll(spacer(10), field, spacer(10), start, spacer(20), back);
        setScene(root);
    }

    // --------------------- QUESTION SCREEN ---------------------
    private void startTest() {
        questionList = currentTest.getQuestions();
        questionIndex = 0;
        earnedSoFar   = 0;
        showQuestion();
    }

    private void showQuestion() {
        if (questionIndex >= questionList.size()) {
            TestResult result = currentTest.finalize(currentStudent, earnedSoFar);
            results.add(result);
            showResultScreen(result);
            return;
        }

        Question q = questionList.get(questionIndex);

        VBox root = styledRoot();
        root.setSpacing(14);

        // Progress
        Label progress = new Label("Question " + (questionIndex + 1) + " of " + questionList.size());
        progress.setStyle("-fx-font-size: 13px; -fx-text-fill: #888;");

        // Points info
        double qPoints = q.getPoints() * (q.getDifficulty() / 3.0);
        Label pts = new Label(String.format("Worth: %.1f pts  |  Difficulty: %d", qPoints, q.getDifficulty()));
        pts.setStyle("-fx-font-size: 12px; -fx-text-fill: #aaa;");

        // Question text
        Label qText = new Label(q.getText());
        qText.setWrapText(true);
        qText.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        root.getChildren().addAll(progress, pts, spacer(4), qText);

        // Answer area
        if (q instanceof MCQuestion) {
            MCQuestion mc = (MCQuestion) q;
            toggleGroup = new ToggleGroup();
            for (int i = 0; i < mc.getOptions().size(); i++) {
                RadioButton rb = new RadioButton((i + 1) + ". " + mc.getOptions().get(i));
                rb.setToggleGroup(toggleGroup);
                rb.setUserData(String.valueOf(i + 1));
                rb.setStyle("-fx-font-size: 14px;");
                root.getChildren().add(rb);
            }

            Button next = wideButton(questionIndex + 1 < questionList.size() ? "Next →" : "Finish");
            next.setOnAction(e -> {
                if (toggleGroup.getSelectedToggle() == null) { alert("Please select an answer."); return; }
                String ans = (String) toggleGroup.getSelectedToggle().getUserData();
                if (q.checkAnswer(ans)) earnedSoFar += qPoints;
                questionIndex++;
                showQuestion();
            });
            root.getChildren().addAll(spacer(6), next);

        } else {
            TextField field = new TextField();
            field.setPromptText("Type your answer...");
            field.setMaxWidth(350);
            field.setStyle("-fx-font-size: 14px; -fx-padding: 8px;");

            Button next = wideButton(questionIndex + 1 < questionList.size() ? "Next →" : "Finish");
            next.setOnAction(e -> {
                if (field.getText().trim().isEmpty()) { alert("Please enter an answer."); return; }
                if (q.checkAnswer(field.getText())) earnedSoFar += qPoints;
                questionIndex++;
                showQuestion();
            });
            root.getChildren().addAll(field, spacer(6), next);
        }

        setScene(root);
    }

    // --------------------- RESULT SCREEN ---------------------
    private void showResultScreen(TestResult r) {
        VBox root = styledRoot();

        Label title = bigLabel("Result");
        Label grade = new Label(r.getGrade());
        grade.setStyle("-fx-font-size: 36px; -fx-font-weight: bold; -fx-text-fill: " + gradeColor(r.getGrade()) + ";");

        Label details = new Label(String.format(
                "Faculty No : %s%nTopic      : %s%nScore      : %.2f / %.2f%nPercent    : %.2f%%",
                r.getFacultyNumber(), r.getTopic(), r.getEarned(), r.getTotal(), r.getPercent()
        ));
        details.setStyle("-fx-font-size: 14px; -fx-text-fill: #444; -fx-font-family: monospace;");

        Button menu = wideButton("Back to Menu");
        menu.setOnAction(e -> showMenu());

        root.getChildren().addAll(title, spacer(10), grade, spacer(10), details, spacer(20), menu);
        setScene(root);
    }

    // --------------------- RESULTS LIST ---------------------
    private void showResults() {
        VBox root = styledRoot();
        root.getChildren().add(bigLabel("All Results"));

        ScrollPane scroll = new ScrollPane();
        VBox list = new VBox(10);
        list.setPadding(new Insets(10));

        if (results.isEmpty()) {
            list.getChildren().add(new Label("No results yet."));
        } else {
            // Optional: filter by faculty number
            TextField filterField = new TextField();
            filterField.setPromptText("Filter by faculty number (leave empty for all)");
            filterField.setMaxWidth(350);
            filterField.setStyle("-fx-font-size: 13px; -fx-padding: 6px;");

            Button apply = new Button("Apply Filter");
            apply.setOnAction(e -> {
                list.getChildren().clear();
                String filter = filterField.getText().trim();
                int count = 0;
                for (TestResult r : results) {
                    if (filter.isEmpty() || r.getFacultyNumber().equalsIgnoreCase(filter)) {
                        list.getChildren().add(resultCard(r));
                        count++;
                    }
                }
                if (count == 0) list.getChildren().add(new Label("No results found."));
            });

            // Show all initially
            for (TestResult r : results) list.getChildren().add(resultCard(r));

            root.getChildren().addAll(filterField, apply);
        }

        scroll.setContent(list);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(300);

        Button back = backButton();
        back.setOnAction(e -> showMenu());

        root.getChildren().addAll(spacer(6), scroll, spacer(10), back);
        setScene(root);
    }

    private VBox resultCard(TestResult r) {
        VBox card = new VBox(4);
        card.setPadding(new Insets(10));
        card.setStyle("-fx-background-color: #f0f4f8; -fx-border-color: #ccd; " +
                "-fx-border-radius: 6; -fx-background-radius: 6;");

        Label grade = new Label(r.getGrade());
        grade.setStyle("-fx-font-weight: bold; -fx-font-size: 15px; -fx-text-fill: " + gradeColor(r.getGrade()) + ";");

        Label info = new Label(String.format("%s  |  %s  |  %.2f/%.2f (%.1f%%)",
                r.getFacultyNumber(), r.getTopic(), r.getEarned(), r.getTotal(), r.getPercent()));
        info.setStyle("-fx-font-size: 13px; -fx-text-fill: #555;");

        card.getChildren().addAll(grade, info);
        return card;
    }

    // --------------------- HELPERS ---------------------
    private VBox styledRoot() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(40, 60, 40, 60));
        box.setAlignment(Pos.TOP_CENTER);
        box.setStyle("-fx-background-color: #ffffff;");
        return box;
    }

    private Label bigLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        return l;
    }

    private Button wideButton(String text) {
        Button b = new Button(text);
        b.setMaxWidth(300);
        b.setPrefWidth(300);
        b.setPadding(new Insets(10, 20, 10, 20));
        b.setStyle("-fx-font-size: 14px; -fx-background-color: #3498db; " +
                "-fx-text-fill: white; -fx-background-radius: 6; -fx-cursor: hand;");
        b.setOnMouseEntered(e -> b.setStyle(b.getStyle().replace("#3498db", "#2980b9")));
        b.setOnMouseExited (e -> b.setStyle(b.getStyle().replace("#2980b9", "#3498db")));
        return b;
    }

    private Button backButton() {
        Button b = new Button("← Back");
        b.setStyle("-fx-font-size: 13px; -fx-background-color: transparent; " +
                "-fx-text-fill: #888; -fx-cursor: hand;");
        return b;
    }

    private Region spacer(double h) {
        Region r = new Region();
        r.setPrefHeight(h);
        return r;
    }

    private String gradeColor(String grade) {
        switch (grade) {
            case "Excellent": return "#27ae60";
            case "Very Good": return "#2980b9";
            case "Good":      return "#f39c12";
            default:          return "#e74c3c";
        }
    }

    private void alert(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    private void setScene(Parent root) {
        if (primaryStage.getScene() == null)
            primaryStage.setScene(new Scene(root, 640, 500));
        else
            primaryStage.getScene().setRoot(root);
    }

    // --------------------- TEST BUILD ---------------------
    private Test buildProgrammingTest() {
        Test t = new Test("Programming Basics");
        t.addQuestion(new MCQuestion("What is 2 + 2?", 3, 5,
                Arrays.asList("3", "4", "5"), 1));
        t.addQuestion(new MCQuestion("Which keyword creates a class in Java?", 4, 5,
                Arrays.asList("class", "struct", "define"), 0));
        t.addQuestion(new FFQuestion("What does OOP stand for?", 4, 5,
                "Object Oriented Programming"));
        t.addQuestion(new MCQuestion("Which data structure uses LIFO order?", 5, 5,
                Arrays.asList("Queue", "Stack", "List"), 1));
        t.addQuestion(new FFQuestion("What keyword is used to inherit a class in Java?", 5, 5,
                "extends"));
        return t;
    }

    private Test buildGeographyTest() {
        Test t = new Test("Geography");
        t.addQuestion(new FFQuestion("Capital of France?", 3, 5, "Paris"));
        t.addQuestion(new FFQuestion("Capital of Japan?", 3, 5, "Tokyo"));
        t.addQuestion(new MCQuestion("Which is the largest continent?", 4, 5,
                Arrays.asList("Africa", "Asia", "Europe"), 1));
        t.addQuestion(new MCQuestion("Which country has the most natural lakes?", 5, 5,
                Arrays.asList("USA", "Russia", "Canada"), 2));
        t.addQuestion(new FFQuestion("What is the longest river in the world?", 5, 5, "Nile"));
        return t;
    }

    public static void main(String[] args) {
        launch(args);
    }
}