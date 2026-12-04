package vanier.conference_management_system.service;

import vanier.conference_management_system.dao.ConferenceDao;
import vanier.conference_management_system.model.Conference;
import vanier.conference_management_system.model.Role;
import vanier.conference_management_system.model.User;

import java.time.LocalDateTime;
import java.util.List;

/** Provides administrator-only conference management with domain validation. */
public class ConferenceManagementService {

    private final ConferenceDao conferenceDao;

    public ConferenceManagementService() {
        this(new ConferenceDao());
    }

    public ConferenceManagementService(ConferenceDao conferenceDao) {
        this.conferenceDao = conferenceDao;
    }

    public List<Conference> findAll(User actor) {
        requireAdministrator(actor);
        return conferenceDao.findAll();
    }

    public Conference create(User actor, Conference conference) {
        requireAdministrator(actor);
        validate(conference);
        return conferenceDao.create(conference);
    }

    public boolean update(User actor, Conference conference) {
        requireAdministrator(actor);
        validate(conference);
        if (!conferenceDao.updateSafely(conference)) {
            throw new IllegalArgumentException("Conference does not exist.");
        }
        return true;
    }

    public boolean delete(User actor, int conferenceId) {
        requireAdministrator(actor);
        if (!conferenceDao.deleteIfNoActiveRegistrations(conferenceId)) {
            throw new IllegalArgumentException("Conference does not exist.");
        }
        return true;
    }

    private void validate(Conference conference) {
        if (conference == null) {
            throw new IllegalArgumentException("Conference details are required.");
        }
        if (conference.getTitle() == null || conference.getTitle().isBlank()) {
            throw new IllegalArgumentException("Enter a conference name.");
        }
        if (conference.getDescription() == null || conference.getDescription().isBlank()) {
            throw new IllegalArgumentException("Enter a conference description.");
        }
        if (conference.getVenue() == null) {
            conference.setVenue("");
        }
        if (conference.getStartDate() == null || conference.getStartTime() == null
                || conference.getEndDate() == null || conference.getEndTime() == null
                || conference.getRegistrationOpenDate() == null
                || conference.getRegistrationCloseDate() == null) {
            throw new IllegalArgumentException("Enter all required dates and times.");
        }
        LocalDateTime start = LocalDateTime.of(conference.getStartDate(), conference.getStartTime());
        LocalDateTime end = LocalDateTime.of(conference.getEndDate(), conference.getEndTime());
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Conference end must be after its start.");
        }
        if (conference.getRegistrationOpenDate().isAfter(conference.getRegistrationCloseDate())) {
            throw new IllegalArgumentException("Registration opening date must be on or before its closing date.");
        }
        if (conference.getCapacity() <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero.");
        }
        if (conference.getStatus() == null) {
            throw new IllegalArgumentException("Choose a conference status.");
        }
        conference.setTitle(conference.getTitle().trim());
        conference.setDescription(conference.getDescription().trim());
        conference.setVenue(conference.getVenue().trim());
    }

    private void requireAdministrator(User actor) {
        if (actor == null || actor.getRole() != Role.ADMIN) {
            throw new SecurityException("Administrator access is required.");
        }
    }
}
