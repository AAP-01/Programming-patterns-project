package vanier.conference_management_system.service;

import vanier.conference_management_system.I18n;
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
        try {
            if (!conferenceDao.updateSafely(conference)) {
                throw new IllegalArgumentException(I18n.get("conference.notFound"));
            }
        } catch (IllegalStateException e) {
            throw new IllegalStateException(I18n.get("reports.noCapacityReduction"), e);
        }
        return true;
    }

    public boolean delete(User actor, int conferenceId) {
        requireAdministrator(actor);
        try {
            if (!conferenceDao.deleteIfNoActiveRegistrations(conferenceId)) {
                throw new IllegalArgumentException(I18n.get("conference.notFound"));
            }
        } catch (IllegalStateException e) {
            throw new IllegalStateException(I18n.get("reports.cannotDelete"), e);
        }
        return true;
    }

    private void validate(Conference conference) {
        if (conference == null) {
            throw new IllegalArgumentException(I18n.get("conference.detailsRequired"));
        }
        if (conference.getTitle() == null || conference.getTitle().isBlank()) {
            throw new IllegalArgumentException(I18n.get("conference.nameRequired"));
        }
        if (conference.getDescription() == null || conference.getDescription().isBlank()) {
            throw new IllegalArgumentException(I18n.get("conference.descriptionRequired"));
        }
        if (conference.getVenue() == null) {
            conference.setVenue("");
        }
        if (conference.getStartDate() == null || conference.getStartTime() == null
                || conference.getEndDate() == null || conference.getEndTime() == null
                || conference.getRegistrationOpenDate() == null
                || conference.getRegistrationCloseDate() == null) {
            throw new IllegalArgumentException(I18n.get("conference.datesRequired"));
        }
        LocalDateTime start = LocalDateTime.of(conference.getStartDate(), conference.getStartTime());
        LocalDateTime end = LocalDateTime.of(conference.getEndDate(), conference.getEndTime());
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException(I18n.get("conference.endAfterStart"));
        }
        if (conference.getRegistrationOpenDate().isAfter(conference.getRegistrationCloseDate())) {
            throw new IllegalArgumentException(I18n.get("conference.registrationDateOrder"));
        }
        if (conference.getCapacity() <= 0) {
            throw new IllegalArgumentException(I18n.get("conference.capacityPositive"));
        }
        if (conference.getStatus() == null) {
            throw new IllegalArgumentException(I18n.get("conference.statusRequired"));
        }
        conference.setTitle(conference.getTitle().trim());
        conference.setDescription(conference.getDescription().trim());
        conference.setVenue(conference.getVenue().trim());
    }

    private void requireAdministrator(User actor) {
        if (actor == null || actor.getRole() != Role.ADMIN) {
            throw new SecurityException(I18n.get("reports.accessDenied"));
        }
    }
}
