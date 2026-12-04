package vanier.conference_management_system.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vanier.conference_management_system.dao.ConferenceDao;
import vanier.conference_management_system.dao.RegistrationDao;
import vanier.conference_management_system.dao.UserDao;
import vanier.conference_management_system.database.Database;
import vanier.conference_management_system.model.Conference;
import vanier.conference_management_system.model.ConferenceStatus;
import vanier.conference_management_system.model.Registration;
import vanier.conference_management_system.model.RegistrationStatus;
import vanier.conference_management_system.model.Role;
import vanier.conference_management_system.model.User;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationServiceTest {

    @TempDir
    Path tempDir;

    private RegistrationDao registrationDao;
    private ConferenceDao conferenceDao;
    private UserDao userDao;
    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        Database.setUrl("jdbc:sqlite:" + tempDir.resolve("registration-test.db"));
        Database.initialize();
        registrationDao = new RegistrationDao();
        conferenceDao = new ConferenceDao();
        userDao = new UserDao();
        registrationService = new RegistrationService(registrationDao, conferenceDao, userDao);
    }

    @AfterEach
    void tearDown() {
        Database.resetUrl();
    }

    @Test
    void rejectsOverlappingConfirmedRegistration() {
        LocalDate date = LocalDate.of(2030, 6, 1);
        int firstConference = createConference(date, LocalTime.of(9, 0), LocalTime.of(11, 0), 2);
        int overlappingConference = createConference(date, LocalTime.of(10, 0), LocalTime.of(12, 0), 2);
        int userId = createUser("conflict@example.com");

        registrationService.register(userId, firstConference);

        assertThrows(IllegalStateException.class,
                () -> registrationService.register(userId, overlappingConference));
    }

    @Test
    void allowsConferencesWhoseIntervalsTouch() {
        LocalDate date = LocalDate.of(2030, 6, 1);
        int firstConference = createConference(date, LocalTime.of(9, 0), LocalTime.of(10, 0), 2);
        int nextConference = createConference(date, LocalTime.of(10, 0), LocalTime.of(11, 0), 2);
        int userId = createUser("touching@example.com");

        registrationService.register(userId, firstConference);
        Registration next = registrationService.register(userId, nextConference);

        assertEquals(RegistrationStatus.CONFIRMED, next.getStatus());
    }

    @Test
    void skipsConflictedWaitlistEntryAndPromotesNextEligibleParticipant() {
        LocalDate date = LocalDate.of(2030, 6, 1);
        int conferenceId = createConference(date, LocalTime.of(9, 0), LocalTime.of(11, 0), 1);
        int conflictingConference = createConference(date, LocalTime.of(10, 0), LocalTime.of(12, 0), 1);
        int firstUserId = createUser("first@example.com");
        int nextUserId = createUser("next@example.com");
        int confirmedUserId = createUser("confirmed@example.com");
        Registration confirmed = registrationService.register(confirmedUserId, conferenceId);
        Registration firstWaiting = registrationService.register(firstUserId, conferenceId);
        Registration nextWaiting = registrationService.register(nextUserId, conferenceId);

        registrationService.register(firstUserId, conflictingConference);

        Optional<Registration> promoted = registrationService.cancel(
                confirmed.getRegistrationId(), confirmedUserId);

        assertEquals(nextWaiting.getRegistrationId(), promoted.orElseThrow().getRegistrationId());
        assertEquals(RegistrationStatus.WAITLISTED,
                registrationDao.findById(firstWaiting.getRegistrationId()).orElseThrow().getStatus());
        assertEquals(RegistrationStatus.CONFIRMED,
                registrationDao.findById(nextWaiting.getRegistrationId()).orElseThrow().getStatus());
    }

    @Test
    void leavesConflictedWaitlistCandidateWaitingWhenNoOneCanBePromoted() {
        LocalDate date = LocalDate.of(2030, 6, 1);
        int conferenceId = createConference(date, LocalTime.of(9, 0), LocalTime.of(11, 0), 1);
        int conflictingConference = createConference(date, LocalTime.of(10, 0), LocalTime.of(12, 0), 1);
        int waitingUserId = createUser("still-waiting@example.com");
        int confirmedUserId = createUser("leaving@example.com");
        Registration confirmed = registrationService.register(confirmedUserId, conferenceId);
        Registration waiting = registrationService.register(waitingUserId, conferenceId);
        registrationService.register(waitingUserId, conflictingConference);

        Optional<Registration> promoted = registrationService.cancel(
                confirmed.getRegistrationId(), confirmedUserId);

        assertTrue(promoted.isEmpty());
        assertEquals(RegistrationStatus.WAITLISTED,
                registrationDao.findById(waiting.getRegistrationId()).orElseThrow().getStatus());
        assertEquals(ConferenceStatus.OPEN, conferenceDao.findById(conferenceId).orElseThrow().getStatus());
    }

    @Test
    void canRegisterAgainAfterCancelling() {
        int conferenceId = createConference(LocalDate.of(2030, 6, 1),
                LocalTime.of(9, 0), LocalTime.of(11, 0), 2);
        int userId = createUser("rejoin@example.com");
        Registration first = registrationService.register(userId, conferenceId);

        registrationService.cancel(first.getRegistrationId(), userId);
        Registration second = registrationService.register(userId, conferenceId);

        assertNotEquals(first.getRegistrationId(), second.getRegistrationId());
        assertEquals(RegistrationStatus.CONFIRMED, second.getStatus());
        assertEquals(second.getRegistrationId(), registrationDao
                .findByConferenceAndUser(conferenceId, userId).orElseThrow().getRegistrationId());
    }

    @Test
    void participantCanOnlyCancelTheirOwnRegistration() {
        int conferenceId = createConference(LocalDate.of(2030, 6, 1),
                LocalTime.of(9, 0), LocalTime.of(11, 0), 2);
        int ownerId = createUser("owner@example.com");
        int otherUserId = createUser("other@example.com");
        Registration registration = registrationService.register(ownerId, conferenceId);

        assertThrows(IllegalStateException.class,
                () -> registrationService.cancel(registration.getRegistrationId(), otherUserId));
        assertEquals(RegistrationStatus.CONFIRMED,
                registrationDao.findById(registration.getRegistrationId()).orElseThrow().getStatus());
    }

    private int createUser(String email) {
        return userDao.create(new User("Test", "User", email, null, null, Role.PARTICIPANT))
                .getUserId();
    }

    private int createConference(LocalDate date, LocalTime start, LocalTime end, int capacity) {
        LocalDate today = LocalDate.now();
        Conference conference = new Conference("Test Conference", "Test description", "Room 1",
                date, start, date, end, today.minusDays(1), today.plusDays(1),
                capacity, ConferenceStatus.OPEN);
        return conferenceDao.create(conference).getConferenceId();
    }
}
