# ConCentral – Demo script and Q&A prep (Deliverable 3)

The talk is 15 minutes: about 8 minutes of slides and 6 minutes of live demo, with 1 minute spare. Each member presents their own slice. The speaker notes in the deck say who presents each slide.

| Part | Slides | Presenter | Time |
|---|---|---|---|
| Cover, outline, project, participant features | 1–4 | John | 3 min |
| Admin features, waiting-list story | 5–6 | Credo | 1.5 min |
| Validation and languages | 7 | Giuliano | 1 min |
| **Live demo** | 8 | All three, one driver | 6 min |
| Architecture, Strategy | 9–10 | Credo | 1.5 min |
| Singleton, data structures, streams, testing | 11–13, 15 | Giuliano | 2 min |
| Team, challenges, learning, questions | 14, 16–18 | All three | 1 min |

---

## Before you present (at home, then again in class)

1. Get a clean copy: either a fresh `git clone` or the submission ZIP extracted to a new folder.
2. Check that `java -version` reports JDK 21 or newer.
3. In PowerShell:

   ```powershell
   cd .\Conference_management_system
   Remove-Item .\conference.db -ErrorAction SilentlyContinue   # fresh database
   .\mvnw.cmd clean javafx:run
   ```

4. The first run downloads Maven and its dependencies. Do this once before class so the demo doesn't wait on the network.
5. Optional: run `.\mvnw.cmd clean test` and keep the `Tests run: 54, Failures: 0` line on screen as evidence.

### Accounts in a fresh database

| Role | Email | Password |
|---|---|---|
| Administrator | admin@conference.local | admin123 |
| Participant (Credo) | credo.dotse@example.com | demoPassword1 |
| Participant (John) | john.castroverde@example.com | demoPassword2 |
| Participant (Giuliano) | giuliano.difulvio@example.com | demoPassword3 |

The seeded conferences are Games (1), Business (2) and Sports (3, DRAFT). Conferences you create in the demo get IDs 4 and 5.

---

## Live demo (about 6 minutes)

Every step covers at least one requirement. Use the exact values below: they were checked against the code.

**1. Login validation and language switching (30 s)**
- Sign in as `admin@conference.local` with a wrong password. You'll see *"Email or password is incorrect."*
- Switch the selector to **Français** and back to **English**. All text changes.

**2. Administrator: CRUD and validation (1 min 30 s)**
- Sign in as the admin. You land on **Manage Conferences**.
- Create **Demo Day**:
  - Description: *Live demo*
  - Location: *Room 101*
  - Start: 2027-03-10, 09:00. End: 2027-03-10, 17:00.
  - Registration: opens 2026-12-01, closes 2027-03-01.
  - Capacity: **1**. Status: OPEN.
  - Click **New conference**.
- Create **Afternoon Talk**:
  - Same day, 13:00 to 15:00, capacity 20.
  - Use the same registration dates and status.
- Validation: change Demo Day's start time to 18:00 and click **Save changes**. You'll see *"Conference end must be after its start."* Put 09:00 back.
- Select **Games** and click **Delete conference**. It is refused because Games has participants.
- Log out.

**3. Sign up (45 s)**
- Click *Don't have an account?* and enter Alex / Martin / age 25 / password `password123`.
- First enter the email `credo.dotse@example.com`. You'll see *"An account already uses that email."*
- Change the email to `alex@example.com` and create the account. You land on Registered Conferences, which is empty.

**4. Capacity, waiting list and schedule conflict (1 min 30 s)**
- As Alex, open **Join a Conference** and select **Demo Day**. It shows Capacity: 1 and Available capacity: 1.
- Click **Join conference**. You'll see *"Your place is confirmed."* Re-select the row: Available capacity is now 0.
- Select **Afternoon Talk** and click **Join conference**. You'll see *"This conference conflicts with another confirmed registration."*
- Log out. Sign in as John (`demoPassword2`) and join **Demo Day**. You'll see *"You have been added to the waiting list."*
- Open **Conferences in Waiting** and select Demo Day. It shows *Status: Waitlisted (1)*.
- Log out.

**5. Cancellation and automatic promotion (1 min)**
- Sign in as Alex and open **Registered Conferences**.
- Select Demo Day and click **Leave conference**. You'll see *"Registration cancelled. The next eligible person was promoted."*
- Log out. Sign in as John. Demo Day is now under **Registered Conferences**.
- Open **View Profile**, change the age and click **Save changes**. You'll see *"Your profile has been saved."*
- Switch to **Français** on this screen. The page reloads in French and John stays signed in.

**6. Reports (45 s)**
- Sign in as the admin and click **Conference reports**.
- Run **Conference overview**.
- Run **Waiting list in order** with ID `1`. It shows John and Giuliano in FIFO order. These rows come from the seed data.
- Run **Occupancy**. Demo Day shows 1/1, 100.0%.
- Run **Conferences with no registrations**. It shows Afternoon Talk and Sports.

If something goes wrong, the screenshots in the deck (slides 4–7) show the same flow. Talk over them and move on.

---

## Q&A prep

The instructor questions each member. Know your own slice in depth and the overall flow in outline.

### Everyone

**Walk us through what happens when a participant clicks Join.**
1. `Controller.onRegisterForConferenceClick` reads the signed-in user and the selected row, then calls `RegistrationService.register`.
2. The service checks four rules: the user is a participant, the conference is OPEN or FULL, today is inside the registration window, and the user has no existing registration and no overlap with a confirmed one.
3. `RegistrationDao.register` then runs one transaction. It counts confirmed seats and inserts the registration as either CONFIRMED or WAITLISTED with the next position. On the last seat it sets the conference to FULL, then commits.

**Where are admin-only actions blocked?**
In the services. `ConferenceManagementService` and `ReportService` both call `requireAdministrator` and throw `SecurityException` for anyone who isn't ADMIN. Hiding the Manage button is only cosmetic. A test (`rejectsNonAdministratorConferenceChanges`, `reportsAreAdministratorOnly`) proves it.

### Credo: database, services, reports

**What do your two design patterns solve, and what are their categories?**
- **Strategy (behavioural):** `cancelAndPromote(int, IntPredicate)`. The DAO owns the transaction, and the service supplies the rule `id -> !hasScheduleConflict(id, conference)`.
- **Singleton (creational):** `CurrentSession`, `I18n` and `Database` each hold one shared state behind a private constructor.

**How do you stop two people taking the last seat?**
The seat count, the insert and the FULL update all happen in one JDBC transaction (`setAutoCommit(false)` … `commit()`, with `rollback()` on any error). SQLite allows only one writer at a time. If the conference state changes underneath, the service shows *"The registration changed… try again."*

**What happens to a skipped waitlisted person?**
Nothing. They stay WAITLISTED with the same position, as spec 5.3 requires. They are considered again at the next cancellation.

**Which constraints protect the data?**
- `UNIQUE (conference_id, user_id)`: no double registration.
- `UNIQUE (conference_id, waiting_position)`: no two people share a queue position.
- CHECKs:
  - a WAITLISTED registration must have a position, and the others must not;
  - capacity > 0;
  - the start is not after the end;
  - registration opens on or before it closes.
- Every foreign key uses `ON DELETE CASCADE`.

**Why does the seed show two people waiting for Games when 79 seats are free?**
This is a likely question. That data is inserted straight into SQL as sample rows, to have a waiting list to report on. The app itself never creates that state: it only waitlists when the conference is full. Be honest and say so.

**What if the admin raises the capacity of a conference that has a waiting list?**
`ConferenceDao.updateSafely` changes FULL back to OPEN, but it does **not** promote anyone automatically. Promotion happens on cancellation. This is a known limitation; say it would be a natural next step.

### Giuliano: model, DAOs, localisation, tests

**How is the database URL kept in one place, and are foreign keys on?**
`Database.getConnection()` is the only place that opens connections. It runs `PRAGMA foreign_keys = ON` every time, and `foreignKeysAreOnForEveryConnection` tests it.

**Why `PreparedStatement` everywhere?**
Parameters are never concatenated into SQL, so there is no SQL injection, and types are handled for you. Resources are closed with try-with-resources. SQL errors are logged and wrapped in the unchecked `DataAccessException`.

**Which data structure is the waiting list?**
It is persisted in SQL with a `waiting_position` column. The DAO reads it `ORDER BY waiting_position` into a `List` and scans it front to back, so it behaves as a FIFO queue. Keeping the queue in the database means it survives restarts and is shared by every screen.

**Name your four data structures and why.**
- `ArrayList`: DAO results.
- `HashMap<Integer, Registration>`: O(1) lookup from the selected conference to its registration.
- `ObservableList`: auto-refreshing tables.
- `Optional`: explicit "not found".

Also mention enums and records.

**How does switching language keep the data?**
`I18n.setLocale` swaps the bundle, and the controller reloads the current FXML with that bundle. The signed-in user lives in `CurrentSession`, not in the controller, and nothing is written to the database. Locales are en-CA and fr-CA. Dates use `DateTimeFormatter.ofLocalizedDateTime`, and `I18nTest` checks the formats.

**How are tests isolated?**
Each class uses JUnit's `@TempDir`. `@BeforeEach` points `Database.setUrl` at a new file and runs `schema.sql` and `seed.sql`. `@AfterEach` resets the URL, so tests never touch the real `conference.db`.

### John: views and project setup

**How is the UI organised?**
- One FXML file per screen, styled with `dashboard.css` and `log-in-and-sign-up.css`.
- `side-bar.fxml` is reused on every dashboard screen through `fx:include`.
- All text uses `%key` placeholders that are resolved from the bundle.

**Does the controller contain business rules?**
No. It reads fields, calls a service, and shows the result or the localised error message. It contains no SQL and no rule checks.

**How do you run it from a clean checkout?**
Run `.\mvnw.cmd clean javafx:run`. The wrapper downloads Maven, and the app creates `conference.db` with seed data if the file is missing.

**How are passwords stored?**
`PasswordService` uses PBKDF2WithHmacSHA256 with 210,000 iterations and a random 16-byte salt per user, and compares hashes in constant time. Credentials live in their own table, separate from the profile.

### Known rough edges, in case they come up
- The admin's sidebar also shows the participant links. If the admin tries to join a conference, the service refuses: *"Only participants can register."*
- On the Registered Conferences screen, the long "promoted" message slightly overlaps the title box.
- Conference dates in the admin form are typed as `YYYY-MM-DD` and `HH:MM` text. There is no date picker.
