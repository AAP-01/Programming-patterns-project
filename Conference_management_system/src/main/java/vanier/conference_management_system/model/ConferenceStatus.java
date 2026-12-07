package vanier.conference_management_system.model;

/** The lifecycle state used to determine whether a conference accepts registrations. */
public enum ConferenceStatus {
    DRAFT,
    OPEN,
    FULL,
    CLOSED,
    CANCELLED
}