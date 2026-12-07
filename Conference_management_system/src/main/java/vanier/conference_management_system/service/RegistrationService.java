package vanier.conference_management_system.service;

import vanier.conference_management_system.I18n;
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
import java.util.List;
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

    public List<Conference> findAvailableConferences(LocalDate today) {
        return conferenceDao.findAll().stream()
                .filter(conference -> conference.getStatus() == ConferenceStatus.OPEN
                        || conference.getStatus() == ConferenceStatus.FULL)
                .filter(conference -> !today.isBefore(conference.getRegistrationOpenDate())
                        && !today.isAfter(conference.getRegistrationCloseDate()))
                .toList();
    }

    public List<ConferenceRegistration> findUserConferences(int userId, RegistrationStatus status) {
        return registrationDao.findByUser(userId).stream()
                .filter(registration -> registration.getStatus() == status)
                .map(registration -> conferenceDao.findById(registration.getConferenceId())
                        .map(conference -> new ConferenceRegistration(conference, registration)))
                .flatMap(Optional::stream)
                .toList();
    }

    public int availableCapacity(int conferenceId, int capacity) {
        return Math.max(0, capacity - registrationDao.countConfirmed(conferenceId));
    }

    public Registration register(int userId, int conferenceId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(I18n.get("registration.accountMissing")));
        if (user.getRole() != Role.PARTICIPANT) {
            throw new IllegalStateException(I18n.get("registration.participantsOnly"));
        }

        Conference conference = conferenceDao.findById(conferenceId)
                .orElseThrow(() -> new IllegalArgumentException(I18n.get("conference.notFound")));
        if (conference.getStatus() != ConferenceStatus.OPEN
                && conference.getStatus() != ConferenceStatus.FULL) {
            throw new IllegalStateException(I18n.get("registration.notAccepting"));
        }
        LocalDate today = LocalDate.now();
        if (today.isBefore(conference.getRegistrationOpenDate())
                || today.isAfter(conference.getRegistrationCloseDate())) {
            throw new IllegalStateException(I18n.get("registration.closedToday"));
        }
        Optional<Registration> existing =
                registrationDao.findByConferenceAndUser(conferenceId, userId);
        if (existing.isPresent()) {
            if (existing.get().getStatus() != RegistrationStatus.CANCELLED) {
                throw new IllegalStateException(I18n.get("registration.exists"));
            }
            registrationDao.delete(existing.get().getRegistrationId());
        }
        if (hasScheduleConflict(userId, conference)) {
            throw new IllegalStateException(I18n.get("registration.scheduleConflict"));
        }
        try {
            return registrationDao.register(conferenceId, userId);
        } catch (IllegalStateException e) {
            throw new IllegalStateException(I18n.get("registration.changedTryAgain"), e);
        }
    }

    public Optional<Registration> cancel(int registrationId, int userId) {
        Registration registration = registrationDao.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException(I18n.get("registration.notFound")));
        if (registration.getUserId() != userId) {
            throw new IllegalStateException(I18n.get("registration.ownOnly"));
        }
        if (registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new IllegalStateException(I18n.get("registration.alreadyCancelled"));
        }
        Conference conference = conferenceDao.findById(registration.getConferenceId())
                .orElseThrow(() -> new IllegalArgumentException(I18n.get("conference.notFound")));
        try {
            return registrationDao.cancelAndPromote(registrationId,
                    candidateUserId -> !hasScheduleConflict(candidateUserId, conference));
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new IllegalStateException(I18n.get("registration.changedTryAgain"), e);
        }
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

    public record ConferenceRegistration(Conference conference, Registration registration) {
    }
}
