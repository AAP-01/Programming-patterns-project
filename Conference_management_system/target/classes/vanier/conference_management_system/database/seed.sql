PRAGMA foreign_keys = ON;

INSERT INTO users (user_id, first_name, last_name, email, phone, organization, age, role) VALUES
    (1, 'System', 'Administrator', 'admin@conference.local', '+1-222-0001', 'Conference Main', 40, 'ADMIN'),
    (2, 'Credo', 'Dotse', 'credo.dotse@example.com', '+1-222-0102', 'Vanier', 22, 'PARTICIPANT'),
    (3, 'John Benedict', 'Castroverde', 'john.castroverde@example.com', '+1-222-0101', 'Vanier', 21, 'PARTICIPANT'),
    (4, 'Giuliano', 'Di Fulvio', 'giuliano.difulvio@example.com', '+1-555-0103', 'Vanier', 23, 'PARTICIPANT');

INSERT INTO credentials (user_id, username, password_hash) VALUES
    (1, 'admin', 'pbkdf2_sha256$210000$ABEiM0RVZneImaq7zN3u/w==$VKtLcPLs6zqgAjpie4nnGBS4fSVahutyGlkIO0cEJdg='),
    (2, 'credo', 'pbkdf2_sha256$210000$ECEyQ1RldoeYqbrL3O3+Dw==$7sPTsHWTuPfk5OnkABX4o8FIHsqzn9lR9MuZ/Yt1gBs='),
    (3, 'john', 'pbkdf2_sha256$210000$IDFCU2R1hpeoucrb7P0OHw==$FBHiBXywmHA3EMd3fkWEKuciyZZgWoqLcZN/WNq7ldU='),
    (4, 'giuliano', 'pbkdf2_sha256$210000$MEFSY3SFlqe4ydrr/A0eLw==$sebMSkSJ3w1CjjQaNo2GAo2CFQ2COyo/4wkgwv9+nEY=');

INSERT INTO conferences (conference_id, title, description, venue, start_date, end_date, registration_open_date, registration_close_date, capacity, status) VALUES
    (1, 'Games', 'Learn about making games.', 'Building A', '2027-05-15', '2027-05-17', '2026-11-01', '2027-05-10', 80, 'OPEN'),
    (2, 'Business', 'Talk about business.', 'Building B', '2027-06-10', '2027-06-11', '2026-11-01', '2027-06-05', 50, 'OPEN'),
    (3, 'Sports', 'Talk about sports', 'Auditorium', '2027-07-02', '2027-07-04', '2027-05-20', '2027-06-25', 90, 'DRAFT');

INSERT INTO registrations (conference_id, user_id, status, waiting_position) VALUES
    (1, 2, 'CONFIRMED', NULL),
    (1, 3, 'WAITLISTED', 1),
    (1, 4, 'WAITLISTED', 2),
    (2, 2, 'CONFIRMED', NULL),
    (2, 4, 'CONFIRMED', NULL);
