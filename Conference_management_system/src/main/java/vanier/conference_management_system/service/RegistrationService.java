package vanier.conference_management_system.service;

import vanier.conference_management_system.dao.ConferenceDao;
import vanier.conference_management_system.dao.RegistrationDao;
import vanier.conference_management_system.dao.UserDao;
import vanier.conference_management_system.model.Conference;
import vanier.conference_management_system.model.ConferenceStatus;
import vanier.conference_management_system.model.Registration;
import vanier.conference_management_system.model.RegistrationStatus;
import vanier.conference_management_system.model.Role;
import vanier.conference_management_system.model.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

/** Applies participant, schedule, and registration-window rules before persistence. */
public class RegistrationService {

    private final RegistrationDao registrationDao;
    private final ConferenceDao conferenceDao;
    private final UserDao userDao;

    public RegistrationService() {
        this(new RegistrationDao(), new ConferenceDao(), new UserDao());
    }

    public RegistrationService(RegistrationDao registrationDao, ConferenceDao conferenceDao,
                               UserDao userDao) {
        this.registrationDao = registrationDao;
        this.conferenceDao = conferenceDao;
        this.userDao = userDao;
    }

    public Registration register(int userId, int conferenceId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Account does not exist."));
        if (user.getRole() != Role.PARTICIPANT) {
            throw new IllegalStateException("Only participants can register for conferences.");
        }

        Conference conference = conferenceDao.findById(conferenceId)
                .orElseThrow(() -> new IllegalArgumentException("Conference does not exist."));
        if (conference.getStatus() != ConferenceStatus.OPEN
                && conference.getStatus() != ConferenceStatus.FULL) {
            throw new IllegalStateException("This conference is not accepting registrations.");
        }
        LocalDate today = LocalDate.now();
        if (today.isBefore(conference.getRegistrationOpenDate())
                || today.isAfter(conference.getRegistrationCloseDate())) {
            throw new IllegalStateException("Registration is not open for this conference today.");
        }
        Optional<Registration> existing =
                registrationDao.findByConferenceAndUser(conferenceId, userId);
        if (existing.isPresent()) {
            if (existing.get().getStatus() != RegistrationStatus.CANCELLED) {
                throw new IllegalStateException("You already have a registration for this conference.");
            }
            registrationDao.delete(existing.get().getRegistrationId());
        }
        if (hasScheduleConflict(userId, conference)) {
            throw new IllegalStateException("This conference conflicts with another confirmed registration.");
        }
        return registrationDao.register(conferenceId, userId);
    }

    public Optional<Registration> cancel(int registrationId, int userId) {
        Registration registration = registrationDao.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Registration does not exist."));
        if (registration.getUserId() != userId) {
            throw new IllegalStateException("You can only cancel your own registration.");
        }
        if (registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new IllegalStateException("This registration has already been cancelled.");
        }
        Conference conference = conferenceDao.findById(registration.getConferenceId())
                .orElseThrow(() -> new IllegalArgumentException("Conference does not exist."));
        return registrationDao.cancelAndPromote(registrationId,
                candidateUserId -> !hasScheduleConflict(candidateUserId, conference));
    }

    private boolean hasScheduleConflict(int userId, Conference target) {
        LocalDateTime targetStart = LocalDateTime.of(target.getStartDate(), target.getStartTime());
        LocalDateTime targetEnd = LocalDateTime.of(target.getEndDate(), target.getEndTime());

        for (Registration existing : registrationDao.findByUser(userId)) {
            if (existing.getStatus() != RegistrationStatus.CONFIRMED
                    || existing.getConferenceId() == target.getConferenceId()) {
                continue;
            }
            Optional<Conference> existingConference = conferenceDao.findById(existing.getConferenceId());
            if (existingConference.isEmpty()) {
                continue;
            }
            Conference other = existingConference.get();
            if (other.getStatus() == ConferenceStatus.CANCELLED) {
                continue;
            }
            LocalDateTime otherStart = LocalDateTime.of(other.getStartDate(), other.getStartTime());
            LocalDateTime otherEnd = LocalDateTime.of(other.getEndDate(), other.getEndTime());
            if (targetStart.isBefore(otherEnd) && otherStart.isBefore(targetEnd)) {
                return true;
            }
        }
        return false;
    }
}
