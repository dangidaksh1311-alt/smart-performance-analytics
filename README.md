# Smart Performance Analytics Tool — Premium JavaFX Edition

A polished desktop application for student performance tracking and academic analytics.

## Features
- Premium JavaFX interface with an external CSS theme
- Dashboard cards: total students, class average, top performer and students needing support
- Subject-wise performance bar chart
- Grade distribution pie chart
- Student record management: add, edit, delete and search
- Smart insights: strongest/weakest subject and performance counts
- Export all records to CSV
- Automatic local CSV storage in `data/students.csv`
- First launch creates six sample student records so the dashboard is not empty

## Requirements
- JDK 17 or later
- Apache Maven 3.8+
- Internet connection on first run so Maven can download JavaFX dependencies

## Run in VS Code (Windows PowerShell)
1. Extract the ZIP and open the `SmartPerformanceAnalytics_Premium` folder in VS Code.
2. Install the **Extension Pack for Java** if not already installed.
3. Check Java and Maven:

   ```powershell
   java -version
   mvn -version
   ```

4. From the folder containing `pom.xml`, run:

   ```powershell
   mvn clean javafx:run
   ```

Maven downloads the JavaFX libraries automatically the first time. The app opens in a separate desktop window.

## Run in IntelliJ IDEA
1. Open the folder as a Maven project.
2. Wait for Maven dependencies to finish loading.
3. Open the Maven tool window → Plugins → javafx → `javafx:run`, or use the terminal command above.

## Data
Student records are saved in `data/students.csv`. This project uses CSV file storage, not MySQL, so no database server is required.

## Grade rules
A+ ≥ 90, A ≥ 80, B ≥ 70, C ≥ 60, D ≥ 50, F < 50.
Each of the five subjects is marked out of 100.
