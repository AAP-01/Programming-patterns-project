# ConCentral - Conference Management System

This project is a JavaFX app for managing conferences. Participants can sign up, browse conferences, register or join a waitlist, cancel a registration, and edit their profile. Admins can add, edit, and delete conferences, and view reports.

## Requirements

- Java Development Kit (JDK) 21
- Windows PowerShell for the commands below

The Maven Wrapper is included, so you don't need to install Maven separately.

## Run the application

In PowerShell, go to the repository folder and run:

```powershell
cd .\Conference_management_system
.\mvnw.cmd clean javafx:run
```

The first run can take a little longer while Maven downloads the project dependencies.

## Run from IntelliJ IDEA

1. Open the `Conference_management_system` folder as a project. It contains the `pom.xml` file.
2. Make sure the project uses JDK 21. In IntelliJ, check **File > Project Structure > Project SDK**.
3. Wait for IntelliJ to finish loading the Maven project.
4. Open the Maven tool window, choose **Execute Maven Goal**, enter `clean javafx:run`, and run it.

## Run the tests

From the `Conference_management_system` folder:

```powershell
.\mvnw.cmd test
```

The tests use temporary SQLite databases, so they won't change the app's `conference.db`.
In IntelliJ, you can also open the Maven tool window and run **Lifecycle > test**.

## Administrator login

For a new database, use the seeded admin account:

- Email: `admin@conference.local`
- Password: `admin123`

Sign in with the email address, not the username. If you've already run the app before, your database may have different accounts.

A new database also has three sample participants:

| Email | Password |
|---|---|
| `credo.dotse@example.com` | `demoPassword1` |
| `john.castroverde@example.com` | `demoPassword2` |
| `giuliano.difulvio@example.com` | `demoPassword3` |

## Database and reset

The app creates `conference.db` in its working directory and sets up the tables automatically. When you use the run command above, the file should be at `Conference_management_system\conference.db`. A new database is filled with sample data.

To start with a fresh database and keep the old one as a backup:

1. Close the application.
2. In PowerShell, go to the `Conference_management_system` folder.
3. Rename the database file:

   ```powershell
   Rename-Item .\conference.db .\conference.db.backup
   ```

4. Start the app again. It will create a new database with the sample data.

If `conference.db.backup` already exists, use a different name. The backup has your old registrations and conference data.

## Languages

The app supports English (Canada) and French (Canada). Use the language selector at the bottom of the sidebar, or on the sign-in screen, to switch while the app is running. You stay signed in, and dates and numbers follow the selected language.

## Conference visibility

The Join a Conference screen only shows conferences that are `OPEN` or `FULL` and currently within their registration dates. A `DRAFT` conference, or one outside its registration period, won't show up there.

## Project layout

- `Conference_management_system\src\main\java` - application, model, DAO, and service code
- `Conference_management_system\src\main\resources` - FXML screens, stylesheets, translations, and database scripts
- `Conference_management_system\src\test\java` - automated tests
- `Database designs` - database design materials
