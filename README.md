# Campus Placement Management System

Single-class Java 21 console project using JDBC and MySQL. The application code is in `Main.java`; all application logic is inside `main`. The schema is in `schema.sql`.

The project presentation and its speaking guide are included as `Campus_Placement_Management_System_Presentation.pptx` and `Presentation_Speaking_Guide.md`.

## Setup

1. Install JDK 21 and MySQL 8.x.
2. Run `schema.sql` in MySQL (for example, `mysql -u root -p < schema.sql`). It creates and selects the `campus_placement` database and its tables.
3. Add MySQL Connector/J to the classpath. Set database settings with environment variables if needed:
   - `CPMS_DB_URL` (default `jdbc:mysql://localhost:3306/campus_placement`)
   - `CPMS_DB_USER` (default `root`)
   - `CPMS_DB_PASSWORD` (default empty)
4. Save `Main.java` under `com/codegnan/app/cpms/Main.java` in your source directory, then compile and run with Connector/J on the classpath. Example on Windows:

```powershell
javac -cp ".;mysql-connector-j-26.10.0.jar" -d out src\com\codegnan\app\cpms\Main.java
java -cp "out;mysql-connector-j-26.10.0.jar" com.codegnan.app.cpms.Main
```

On macOS/Linux, replace the classpath semicolon (`;`) with a colon (`:`).

The classroom admin role is selected from the main menu and uses ID 0 / name College Admin. Student access uses the generated student ID; password authentication is outside the specified scope. Registration stores six marks and normalized, unique skills in one transaction. Data remains in MySQL between runs.

## Repository contents

- `Main.java` — Java console application
- `schema.sql` — MySQL database and table setup
- `Presentation_Speaking_Guide.md` — code walkthrough, sample output, and demo order
- `Campus_Placement_Management_System_Presentation.pptx` — 10-slide project presentation

Do not commit local database passwords. The program reads them from environment variables, and `.gitignore` excludes `.env` files.
