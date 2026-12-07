package vanier.conference_management_system.service;

import vanier.conference_management_system.I18n;
import vanier.conference_management_system.dao.ConferenceDao;
import vanier.conference_management_system.dao.RegistrationDao;
import vanier.conference_management_system.dao.UserDao;
import vanier.conference_management_system.model.Conference;
import vanier.conference_management_system.model.Registration;
import vanier.conference_management_system.model.RegistrationStatus;
import vanier.conference_management_system.model.Role;
import vanier.conference_management_system.model.User;

import java.util.List;
import java.util.Optional;

/** Builds the administrator's conference and participant reports. */
public class ReportService {

    private final ConferenceDao conferenceDao;
    private final RegistrationDao registrationDao;
    private final UserDao userDao;

    public ReportService() {
        this(new ConferenceDao(), new RegistrationDao(), new UserDao());
    }

    public ReportService(ConferenceDao conferenceDao, RegistrationDao registrationDao,
                         UserDao userDao) {
        this.conferenceDao = conferenceDao;
        this.registrationDao = registrationDao;
        this.userDao = userDao;
    }

    public List<ConferenceOverview> conferenceOverview(User actor) {
        requireAdministrator(actor);
        return conferenceDao.findAll().stream()
                .map(conference -> new ConferenceOverview(
                        conference,
                        registrationDao.findByConference(conference.getConferenceId()).stream()
                                .filter(registration -> registration.getStatus()
                                        == RegistrationStatus.CONFIRMED).count(),
                        registrationDao.findByConference(conference.getConferenceId()).stream()
                                .filter(registration -> registration.getStatus()
                                        == RegistrationStatus.WAITLISTED).count()))
                .toList();
    }

    public List<ParticipantRegistration> confirmedParticipants(User actor, int conferenceId) {
        requireAdministrator(actor);
        requireConference(conferenceId);
        return registrationsForConference(conferenceId, RegistrationStatus.CONFIRMED);
    }

    public List<ParticipantRegistration> waitingList(User actor, int conferenceId) {
        requireAdministrator(actor);
        requireConference(conferenceId);
        return registrationsForConference(conferenceId, RegistrationStatus.WAITLISTED);
    }

    public List<ParticipantRegistration> participantRegistrations(User actor, int userId) {
        requireAdministrator(actor);
        User user = userDao.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(I18n.get("reports.noParticipant")));
        if (user.getRole() != Role.PARTICIPANT) {
            throw new IllegalArgumentException(I18n.get("reports.notParticipant"));
        }
        return registrationDao.findByUser(userId).stream()
                .filter(registration -> registration.getStatus() != RegistrationStatus.CANCELLED)
                .map(this::toParticipantRegistration)
                .toList();
    }

    public List<Occupancy> occupancy(User actor) {
        requireAdministrator(actor);
        return conferenceDao.findAll().stream()
                .map(conference -> {
                    int confirmed = registrationDao.countConfirmed(conference.getConferenceId());
                    double percentage = 100.0 * confirmed / conference.getCapacity();
                    return new Occupancy(conference, confirmed, percentage);
                })
                .toList();
    }

    public List<Conference> conferencesWithoutRegistrations(User actor) {
        requireAdministrator(actor);
        return conferenceDao.findAll().stream()
                .filter(conference -> registrationDao.findByConference(conference.getConferenceId()).stream()
                        .noneMatch(registration -> registration.getStatus()
                                == RegistrationStatus.CONFIRMED
                                || registration.getStatus() == RegistrationStatus.WAITLISTED))
                .toList();
    }

    private List<ParticipantRegistration> registrationsForConference(
            int conferenceId, RegistrationStatus status) {
        return registrationDao.findByConference(conferenceId).stream()
                .filter(registration -> registration.getStatus() == status)
                .sorted((first, second) -> {
                    if (status == RegistrationStatus.WAITLISTED) {
                        return Integer.compare(first.getWaitingPosition(), second.getWaitingPosition());
                    }
                    return Integer.compare(first.getRegistrationId(), second.getRegistrationId());
                })
                .map(this::toParticipantRegistration)
                .toList();
    }

    private ParticipantRegistration toParticipantRegistration(Registration registration) {
        User user = userDao.findById(registration.getUserId())
                .orElseThrow(() -> new IllegalStateException(I18n.get("reports.invalidRegistration")));
        Conference conference = requireConference(registration.getConferenceId());
        return new ParticipantRegistration(registration, user, conference);
    }

    private Conference requireConference(int conferenceId) {
        Optional<Conference> conference = conferenceDao.findById(conferenceId);
        return conference.orElseThrow(() -> new IllegalArgumentException(I18n.get("reports.noConference")));
    }

    private void requireAdministrator(User actor) {
        if (actor == null || actor.getRole() != Role.ADMIN) {
            throw new SecurityException(I18n.get("reports.accessDenied"));
        }
    }

    /** Summary counts for one conference. */
    public record ConferenceOverview(Conference conference, long confirmed, long waiting) {
    }

    /** A registration joined with its participant and conference details. */
    public record ParticipantRegistration(Registration registration, User participant,
                                          Conference conference) {
    }

    /** Confirmed registration count and percentage of capacity used. */
    public record Occupancy(Conference conference, int confirmed, double percentage) {
    }
}
