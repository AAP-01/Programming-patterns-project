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
import java.util.List;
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
    void conferenceQueriesApplyAvailabilityAndRegistrationStatus() {
        LocalDate today = LocalDate.now();
        int availableId = createConference(today.plusDays(10), LocalTime.of(9, 0),
                LocalTime.of(11, 0), 1);
        int draftId = createConference(today.plusDays(10), LocalTime.of(12, 0),
                LocalTime.of(14, 0), 1, ConferenceStatus.DRAFT,
                today.minusDays(1), today.plusDays(1));
        int outsideWindowId = createConference(today.plusDays(10), LocalTime.of(15, 0),
                LocalTime.of(17, 0), 1, ConferenceStatus.OPEN,
                today.plusDays(1), today.plusDays(2));
        int firstUserId = createUser("query-first@example.com");
        int waitingUserId = createUser("query-waiting@example.com");
        registrationService.register(firstUserId, availableId);
        registrationService.register(waitingUserId, availableId);

        List<Conference> available = registrationService.findAvailableConferences(today);
        List<RegistrationService.ConferenceRegistration> confirmed =
                registrationService.findUserConferences(firstUserId, RegistrationStatus.CONFIRMED);
        List<RegistrationService.ConferenceRegistration> waiting =
                registrationService.findUserConferences(waitingUserId, RegistrationStatus.WAITLISTED);

        assertTrue(available.stream().anyMatch(conference ->
                conference.getConferenceId() == availableId));
        assertFalse(available.stream().anyMatch(conference ->
                conference.getConferenceId() == draftId || conference.getConferenceId() == outsideWindowId));
        assertEquals(availableId, confirmed.get(0).conference().getConferenceId());
        assertEquals(RegistrationStatus.CONFIRMED, confirmed.get(0).registration().getStatus());
        assertEquals(availableId, waiting.get(0).conference().getConferenceId());
        assertEquals(RegistrationStatus.WAITLISTED, waiting.get(0).registration().getStatus());
        assertEquals(0, registrationService.availableCapacity(availableId, 1));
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
        return createConference(date, start, end, capacity, ConferenceStatus.OPEN,
                today.minusDays(1), today.plusDays(1));
    }

    private int createConference(LocalDate date, LocalTime start, LocalTime end, int capacity,
                                 ConferenceStatus status, LocalDate registrationOpen,
                                 LocalDate registrationClose) {
        Conference conference = new Conference("Test Conference", "Test description", "Room 1",
                date, start, date, end, registrationOpen, registrationClose, capacity, status);
        return conferenceDao.create(conference).getConferenceId();
    }
}
