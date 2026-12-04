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

import static org.junit.jupiter.api.Assertions.*;

class ConferenceManagementServiceTest {

    @TempDir
    Path tempDir;

    private ConferenceDao conferenceDao;
    private RegistrationDao registrationDao;
    private UserDao userDao;
    private ConferenceManagementService managementService;
    private User admin;
    private User participant;

    @BeforeEach
    void setUp() {
        Database.setUrl("jdbc:sqlite:" + tempDir.resolve("conference-management-test.db"));
        Database.initialize();
        conferenceDao = new ConferenceDao();
        registrationDao = new RegistrationDao();
        userDao = new UserDao();
        managementService = new ConferenceManagementService(conferenceDao);
        admin = userDao.findById(1).orElseThrow();
        participant = userDao.findById(2).orElseThrow();
    }

    @AfterEach
    void tearDown() {
        Database.resetUrl();
    }

    @Test
    void administratorCanCreateUpdateAndDeleteConference() {
        Conference created = managementService.create(admin, conference(2));
        created.setTitle("Updated title");

        assertTrue(managementService.update(admin, created));
        assertEquals("Updated title", conferenceDao.findById(created.getConferenceId())
                .orElseThrow().getTitle());
        assertTrue(managementService.delete(admin, created.getConferenceId()));
        assertTrue(conferenceDao.findById(created.getConferenceId()).isEmpty());
    }

    @Test
    void rejectsNonAdministratorConferenceChanges() {
        assertThrows(SecurityException.class,
                () -> managementService.create(participant, conference(2)));
        assertThrows(SecurityException.class,
                () -> managementService.findAll(participant));
    }

    @Test
    void rejectsInvalidDatesAndCapacity() {
        Conference invalidOrder = conference(2);
        invalidOrder.setEndTime(LocalTime.of(8, 0));
        assertThrows(IllegalArgumentException.class,
                () -> managementService.create(admin, invalidOrder));

        Conference invalidCapacity = conference(0);
        assertThrows(IllegalArgumentException.class,
                () -> managementService.create(admin, invalidCapacity));
    }

    @Test
    void cannotReduceCapacityBelowConfirmedRegistrations() {
        Conference created = managementService.create(admin, conference(3));
        registrationDao.create(new Registration(created.getConferenceId(), 2,
                RegistrationStatus.CONFIRMED, null));
        registrationDao.create(new Registration(created.getConferenceId(), 3,
                RegistrationStatus.CONFIRMED, null));
        created.setCapacity(1);

        assertThrows(IllegalStateException.class, () -> managementService.update(admin, created));
        assertEquals(3, conferenceDao.findById(created.getConferenceId()).orElseThrow().getCapacity());
    }

    @Test
    void keepsOpenAndFullStatusInSyncWithCapacity() {
        Conference created = managementService.create(admin, conference(3));
        for (int userId = 1; userId <= 3; userId++) {
            registrationDao.create(new Registration(created.getConferenceId(), userId,
                    RegistrationStatus.CONFIRMED, null));
        }

        assertTrue(managementService.update(admin, created));
        assertEquals(ConferenceStatus.FULL,
                conferenceDao.findById(created.getConferenceId()).orElseThrow().getStatus());

        Conference expanded = conferenceDao.findById(created.getConferenceId()).orElseThrow();
        expanded.setCapacity(4);
        assertTrue(managementService.update(admin, expanded));
        assertEquals(ConferenceStatus.OPEN,
                conferenceDao.findById(created.getConferenceId()).orElseThrow().getStatus());
    }

    @Test
    void cannotDeleteConferenceWithConfirmedOrWaitingParticipants() {
        Conference created = managementService.create(admin, conference(2));
        registrationDao.create(new Registration(created.getConferenceId(), 2,
                RegistrationStatus.WAITLISTED, 1));

        assertThrows(IllegalStateException.class,
                () -> managementService.delete(admin, created.getConferenceId()));
        assertTrue(conferenceDao.findById(created.getConferenceId()).isPresent());
    }

    private Conference conference(int capacity) {
        LocalDate today = LocalDate.now();
        return new Conference("Test Conference", "Description", "Room 1",
                today.plusDays(10), LocalTime.of(9, 0),
                today.plusDays(10), LocalTime.of(17, 0),
                today.minusDays(1), today.plusDays(5),
                capacity, ConferenceStatus.OPEN);
    }
}
