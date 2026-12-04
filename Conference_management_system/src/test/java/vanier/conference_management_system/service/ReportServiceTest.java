package vanier.conference_management_system.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vanier.conference_management_system.dao.ConferenceDao;
import vanier.conference_management_system.dao.RegistrationDao;
import vanier.conference_management_system.dao.UserDao;
import vanier.conference_management_system.database.Database;
import vanier.conference_management_system.model.RegistrationStatus;
import vanier.conference_management_system.model.User;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    @TempDir
    Path tempDir;

    private ReportService reportService;
    private UserDao userDao;
    private User admin;
    private User participant;

    @BeforeEach
    void setUp() {
        Database.setUrl("jdbc:sqlite:" + tempDir.resolve("reports-test.db"));
        Database.initialize();
        userDao = new UserDao();
        admin = userDao.findById(1).orElseThrow();
        participant = userDao.findById(2).orElseThrow();
        reportService = new ReportService(new ConferenceDao(), new RegistrationDao(), userDao);
    }

    @AfterEach
    void tearDown() {
        Database.resetUrl();
    }

    @Test
    void providesAllSixAdministratorReports() {
        assertEquals(3, reportService.conferenceOverview(admin).size());
        assertEquals(1, reportService.confirmedParticipants(admin, 1).size());
        assertEquals(2, reportService.waitingList(admin, 1).size());
        assertEquals(2, reportService.participantRegistrations(admin, 2).size());
        assertEquals(3, reportService.occupancy(admin).size());
        assertEquals(1, reportService.conferencesWithoutRegistrations(admin).size());
    }

    @Test
    void waitingListReportKeepsFifoOrder() {
        var waiting = reportService.waitingList(admin, 1);

        assertEquals(1, waiting.get(0).registration().getWaitingPosition());
        assertEquals(3, waiting.get(0).participant().getUserId());
        assertEquals(2, waiting.get(1).registration().getWaitingPosition());
    }

    @Test
    void reportsAreAdministratorOnly() {
        assertThrows(SecurityException.class, () -> reportService.conferenceOverview(participant));
        assertThrows(SecurityException.class, () -> reportService.occupancy(participant));
    }

    @Test
    void participantReportDoesNotIncludeCancelledRegistrations() {
        var existing = reportService.participantRegistrations(admin, 2);
        assertTrue(existing.stream().noneMatch(row ->
                row.registration().getStatus() == RegistrationStatus.CANCELLED));
    }
}
