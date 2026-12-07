package vanier.conference_management_system;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import vanier.conference_management_system.database.DataAccessException;
import vanier.conference_management_system.model.Conference;
import vanier.conference_management_system.model.ConferenceStatus;
import vanier.conference_management_system.model.Registration;
import vanier.conference_management_system.model.RegistrationStatus;
import vanier.conference_management_system.model.Role;
import vanier.conference_management_system.model.User;
import vanier.conference_management_system.service.AuthenticationService;
import vanier.conference_management_system.service.ConferenceManagementService;
import vanier.conference_management_system.service.CurrentSession;
import vanier.conference_management_system.service.ReportService;
import vanier.conference_management_system.service.RegistrationService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Connects FXML controls to application services and screen state. */
public class Controller {

    @FXML private Label errorLabel;
    @FXML private ComboBox<String> languageComboBox;
    @FXML private Button manageConferencesButton;
    @FXML private TextField emailLogInTextField;
    @FXML private PasswordField passwordLogInFieldText;
    @FXML private TextField firstNameSignUpFieldText;
    @FXML private TextField lastNameSignUpFieldText;
    @FXML private TextField ageSignUpFieldText;
    @FXML private TextField emailSignUpFieldText;
    @FXML private PasswordField passwordSignUpFieldText;
    @FXML private Label messageLabel;
    @FXML private TextField firstNameChangeProfileTextField;
    @FXML private TextField lastNameChangeProfileTextField;
    @FXML private TextField emailChangeProfileTextField;
    @FXML private TextField ageChangeProfileTextField;
    @FXML private TableView<Conference> availableConferencesTableView;
    @FXML private TableColumn<Conference, String> availableTitleColumn;
    @FXML private TableColumn<Conference, String> availableDescriptionColumn;
    @FXML private TableView<Conference> registeredConferencesTableView;
    @FXML private TableColumn<Conference, String> registeredTitleColumn;
    @FXML private TableColumn<Conference, String> registeredDescriptionColumn;
    @FXML private TableView<Conference> waitingConferencesTableView;
    @FXML private TableColumn<Conference, String> waitingTitleColumn;
    @FXML private TableColumn<Conference, String> waitingDescriptionColumn;
    @FXML private Label idLabel;
    @FXML private Label capacityLabel;
    @FXML private Label availableCapacityLabel;
    @FXML private Label startDateLabel;
    @FXML private Label endDateLabel;
    @FXML private Label locationLabel;
    @FXML private Label aboutLabel;
    @FXML private Label statusLabel;

    @FXML private TableView<Conference> adminConferencesTableView;
    @FXML private TableColumn<Conference, String> adminTitleColumn;
    @FXML private TableColumn<Conference, String> adminDescriptionColumn;
    @FXML private TableColumn<Conference, ConferenceStatus> adminStatusColumn;
    @FXML private TableColumn<Conference, Integer> adminCapacityColumn;
    @FXML private TextField conferenceTitleField;
    @FXML private TextField conferenceVenueField;
    @FXML private TextArea conferenceDescriptionField;
    @FXML private TextField conferenceStartDateField;
    @FXML private TextField conferenceStartTimeField;
    @FXML private TextField conferenceEndDateField;
    @FXML private TextField conferenceEndTimeField;
    @FXML private TextField registrationOpenDateField;
    @FXML private TextField registrationCloseDateField;
    @FXML private TextField conferenceCapacityField;
    @FXML private ComboBox<ConferenceStatus> conferenceStatusComboBox;
    @FXML private Label manageMessageLabel;

    @FXML private ComboBox<String> reportTypeComboBox;
    @FXML private TextField reportIdField;
    @FXML private TextArea reportOutput;
    @FXML private Label reportMessageLabel;

    private final AuthenticationService authenticationService = new AuthenticationService();
    private final ConferenceManagementService conferenceManagementService =
            new ConferenceManagementService();
    private final RegistrationService registrationService = new RegistrationService();
    private final ReportService reportService = new ReportService();
    private final Map<Integer, Registration> registeredRows = new HashMap<>();
    private final Map<Integer, Registration> waitingRows = new HashMap<>();
    private static String currentPage = "log-in.fxml";

    @FXML
    private void initialize() {
        initializeLanguageSelector();
        if (manageConferencesButton != null) {
            manageConferencesButton.setVisible(isAdministrator());
            manageConferencesButton.setManaged(isAdministrator());
        }
        configureTable(availableConferencesTableView, availableTitleColumn, availableDescriptionColumn);
        configureTable(registeredConferencesTableView, registeredTitleColumn, registeredDescriptionColumn);
        configureTable(waitingConferencesTableView, waitingTitleColumn, waitingDescriptionColumn);
        configureAdminControls();
        configureReportControls();
        clearConferenceDetails();
        configureConferenceSelection();
        populateProfileForm();
    }

    private void populateProfileForm() {
        if (firstNameChangeProfileTextField == null) {
            return;
        }
        CurrentSession.getUser().ifPresent(user -> {
            firstNameChangeProfileTextField.setText(user.getFirstName());
            lastNameChangeProfileTextField.setText(user.getLastName());
            emailChangeProfileTextField.setText(user.getEmail());
            ageChangeProfileTextField.setText(Integer.toString(user.getAge()));
        });
    }

    private void initializeLanguageSelector() {
        if (languageComboBox == null) {
            return;
        }
        languageComboBox.getItems().setAll("English", "Français");
        languageComboBox.setValue(I18n.getLocale().getLanguage().equals("fr")
                ? "Français" : "English");
    }

    private void configureAdminControls() {
        if (conferenceStatusComboBox != null) {
            conferenceStatusComboBox.getItems().setAll(ConferenceStatus.values());
            conferenceStatusComboBox.setValue(ConferenceStatus.OPEN);
        }
        if (adminConferencesTableView == null) {
            return;
        }
        adminTitleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
        adminDescriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
        adminStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        adminCapacityColumn.setCellValueFactory(new PropertyValueFactory<>("capacity"));
        adminConferencesTableView.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldValue, selected) -> populateConferenceForm(selected));
        if (isAdministrator()) {
            loadAdminConferences();
        }
    }

    private void configureReportControls() {
        if (reportTypeComboBox == null) {
            return;
        }
        reportTypeComboBox.getItems().setAll(
                I18n.get("reports.overview"),
                I18n.get("reports.confirmed"),
                I18n.get("reports.waiting"),
                I18n.get("reports.participant"),
                I18n.get("reports.occupancy"),
                I18n.get("reports.noRegistrations"));
        reportTypeComboBox.getSelectionModel().selectFirst();
        reportTypeComboBox.getSelectionModel().selectedIndexProperty()
                .addListener((observable, oldValue, selectedIndex) -> updateReportIdVisibility(
                        selectedIndex.intValue()));
        updateReportIdVisibility(reportTypeComboBox.getSelectionModel().getSelectedIndex());
    }

    private void updateReportIdVisibility(int selectedReport) {
        boolean needsId = selectedReport >= 1 && selectedReport <= 3;
        reportIdField.setVisible(needsId);
        reportIdField.setManaged(needsId);
    }

    private void configureConferenceSelection() {
        if (availableConferencesTableView != null) {
            availableConferencesTableView.getSelectionModel().selectedItemProperty()
                    .addListener((observable, oldValue, selected) -> showConferenceDetails(selected, null));
            loadAvailableConferences();
        }
        if (registeredConferencesTableView != null) {
            registeredConferencesTableView.getSelectionModel().selectedItemProperty()
                    .addListener((observable, oldValue, selected) -> showConferenceDetails(
                            selected, registrationFor(selected, registeredRows)));
            loadUserConferences(RegistrationStatus.CONFIRMED,
                    registeredConferencesTableView, registeredRows);
        }
        if (waitingConferencesTableView != null) {
            waitingConferencesTableView.getSelectionModel().selectedItemProperty()
                    .addListener((observable, oldValue, selected) -> showConferenceDetails(
                            selected, registrationFor(selected, waitingRows)));
            loadUserConferences(RegistrationStatus.WAITLISTED,
                    waitingConferencesTableView, waitingRows);
        }
    }

    @FXML
    protected void onLanguageChange(ActionEvent event) throws IOException {
        if (languageComboBox == null || languageComboBox.getValue() == null) {
            return;
        }
        Locale chosenLocale = languageComboBox.getValue().equals("Français")
                ? Locale.CANADA_FRENCH : Locale.CANADA;
        if (!chosenLocale.equals(I18n.getLocale())) {
            I18n.setLocale(chosenLocale);
            showScreen(event, currentPage);
        }
    }

    private boolean isAdministrator() {
        return CurrentSession.getUser().map(user -> user.getRole() == Role.ADMIN).orElse(false);
    }

    private void configureTable(TableView<Conference> table, TableColumn<Conference, String> title,
                                TableColumn<Conference, String> description) {
        if (table != null && title != null && description != null) {
            title.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTitle()));
            description.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDescription()));
        }
    }

    private void loadAvailableConferences() {
        try {
            availableConferencesTableView.setItems(FXCollections.observableArrayList(
                    registrationService.findAvailableConferences(LocalDate.now())));
        } catch (DataAccessException e) {
            availableConferencesTableView.setItems(FXCollections.observableArrayList());
            setMessage(I18n.get("error.database"));
        }
    }

    private void loadUserConferences(RegistrationStatus status, TableView<Conference> table,
                                     Map<Integer, Registration> rows) {
        Optional<User> signedInUser = CurrentSession.getUser();
        if (signedInUser.isEmpty()) {
            table.setItems(FXCollections.observableArrayList());
            rows.clear();
            return;
        }
        try {
            List<RegistrationService.ConferenceRegistration> registrations =
                    registrationService.findUserConferences(signedInUser.get().getUserId(), status);
            rows.clear();
            rows.putAll(registrations.stream().collect(Collectors.toMap(
                    row -> row.conference().getConferenceId(),
                    RegistrationService.ConferenceRegistration::registration)));
            table.setItems(FXCollections.observableArrayList(registrations.stream()
                    .map(RegistrationService.ConferenceRegistration::conference)
                    .toList()));
        } catch (DataAccessException e) {
            rows.clear();
            table.setItems(FXCollections.observableArrayList());
            setMessage(I18n.get("error.database"));
        }
    }

    private Registration registrationFor(Conference conference, Map<Integer, Registration> registrations) {
        return conference == null ? null : registrations.get(conference.getConferenceId());
    }

    private void showConferenceDetails(Conference conference, Registration registration) {
        if (conference == null) {
            clearConferenceDetails();
            return;
        }
        DateTimeFormatter dateTimeFormat = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
                .withLocale(I18n.getLocale());
        if (idLabel != null) {
            idLabel.setText(I18n.get("conf.id", conference.getConferenceId()));
        }
        if (capacityLabel != null) {
            capacityLabel.setText(I18n.get("conf.capacity", conference.getCapacity()));
        }
        if (availableCapacityLabel != null) {
            try {
                int remaining = registrationService.availableCapacity(
                        conference.getConferenceId(), conference.getCapacity());
                availableCapacityLabel.setText(I18n.get("conf.available", remaining));
            } catch (DataAccessException e) {
                availableCapacityLabel.setText(I18n.get("error.database"));
            }
        }
        if (startDateLabel != null) {
            startDateLabel.setText(I18n.get("conf.start", dateTimeFormat.format(
                    conference.getStartDate().atTime(conference.getStartTime()))));
        }
        if (endDateLabel != null) {
            endDateLabel.setText(I18n.get("conf.end", dateTimeFormat.format(
                    conference.getEndDate().atTime(conference.getEndTime()))));
        }
        if (locationLabel != null) {
            locationLabel.setText(I18n.get("conf.location", conference.getVenue()));
        }
        if (aboutLabel != null) {
            aboutLabel.setText(conference.getDescription());
        }
        if (statusLabel != null && registration != null) {
            String status = registration.getStatus() == RegistrationStatus.WAITLISTED
                    ? I18n.get("status.WAITLISTED") + " (" + registration.getWaitingPosition() + ")"
                    : I18n.get("status.CONFIRMED");
            statusLabel.setText(I18n.get("conf.status", status));
        }
    }

    private void clearConferenceDetails() {
        if (idLabel != null) {
            idLabel.setText(I18n.get("form.id"));
        }
        if (capacityLabel != null) {
            capacityLabel.setText(I18n.get("form.capacity"));
        }
        if (availableCapacityLabel != null) {
            availableCapacityLabel.setText(I18n.get("form.available"));
        }
        if (startDateLabel != null) {
            startDateLabel.setText(I18n.get("form.start"));
        }
        if (endDateLabel != null) {
            endDateLabel.setText(I18n.get("form.end"));
        }
        if (locationLabel != null) {
            locationLabel.setText(I18n.get("form.location"));
        }
        if (aboutLabel != null) {
            aboutLabel.setText(I18n.get("conference.selectForDetails"));
        }
        if (statusLabel != null) {
            statusLabel.setText(I18n.get("form.status"));
        }
    }

    @FXML
    protected void onRegisterForConferenceClick(ActionEvent event) {
        Conference selected = availableConferencesTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setMessage(I18n.get("participant.selectConference"));
            return;
        }
        try {
            Registration registration = registrationService.register(
                    CurrentSession.requireUser().getUserId(), selected.getConferenceId());
            setMessage(registration.getStatus() == RegistrationStatus.CONFIRMED
                    ? I18n.get("participant.confirmed") : I18n.get("participant.waitlisted"));
            loadAvailableConferences();
        } catch (IllegalArgumentException | IllegalStateException e) {
            setMessage(e.getMessage());
        } catch (DataAccessException e) {
            setMessage(I18n.get("error.database"));
        }
    }

    @FXML
    protected void onLeaveConferenceButtonClick(ActionEvent event) {
        cancelSelectedRegistration(registeredConferencesTableView, registeredRows);
        loadUserConferences(RegistrationStatus.CONFIRMED, registeredConferencesTableView, registeredRows);
    }

    @FXML
    protected void onCancelWaitingRegistrationButtonClick(ActionEvent event) {
        cancelSelectedRegistration(waitingConferencesTableView, waitingRows);
        loadUserConferences(RegistrationStatus.WAITLISTED, waitingConferencesTableView, waitingRows);
    }

    private void cancelSelectedRegistration(TableView<Conference> table,
                                            Map<Integer, Registration> registrations) {
        Conference selected = table.getSelectionModel().getSelectedItem();
        Registration registration = registrationFor(selected, registrations);
        if (registration == null) {
            setMessage(I18n.get("participant.selectRegistration"));
            return;
        }
        try {
            Optional<Registration> promoted = registrationService.cancel(
                    registration.getRegistrationId(), CurrentSession.requireUser().getUserId());
            setMessage(promoted.isPresent()
                    ? I18n.get("participant.cancelledPromoted")
                    : I18n.get("participant.cancelled"));
        } catch (IllegalArgumentException | IllegalStateException e) {
            setMessage(e.getMessage());
        } catch (DataAccessException e) {
            setMessage(I18n.get("error.database"));
        }
    }

    private void setMessage(String message) {
        if (messageLabel != null) {
            messageLabel.setText(message);
        }
    }

    @FXML
    protected void onCreateConferenceClick(ActionEvent event) {
        try {
            conferenceManagementService.create(CurrentSession.requireUser(), readConferenceForm(0));
            if (loadAdminConferences()) {
                setManageMessage(I18n.get("reports.created"));
            }
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            setManageMessage(e.getMessage());
        } catch (DataAccessException e) {
            setManageMessage(I18n.get("error.database"));
        }
    }

    @FXML
    protected void onSaveConferenceClick(ActionEvent event) {
        Conference selected = adminConferencesTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setManageMessage(I18n.get("reports.selectConference"));
            return;
        }
        try {
            conferenceManagementService.update(CurrentSession.requireUser(),
                    readConferenceForm(selected.getConferenceId()));
            if (loadAdminConferences()) {
                setManageMessage(I18n.get("reports.updated"));
            }
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            setManageMessage(e.getMessage());
        } catch (DataAccessException e) {
            setManageMessage(I18n.get("error.database"));
        }
    }

    @FXML
    protected void onDeleteConferenceClick(ActionEvent event) {
        Conference selected = adminConferencesTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setManageMessage(I18n.get("reports.selectConference"));
            return;
        }
        try {
            conferenceManagementService.delete(CurrentSession.requireUser(), selected.getConferenceId());
            boolean loaded = loadAdminConferences();
            clearConferenceForm();
            if (loaded) {
                setManageMessage(I18n.get("reports.deleted"));
            }
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            setManageMessage(e.getMessage());
        } catch (DataAccessException e) {
            setManageMessage(I18n.get("error.database"));
        }
    }

    private boolean loadAdminConferences() {
        try {
            adminConferencesTableView.setItems(FXCollections.observableArrayList(
                    conferenceManagementService.findAll(CurrentSession.requireUser())));
            return true;
        } catch (DataAccessException e) {
            adminConferencesTableView.setItems(FXCollections.observableArrayList());
            setManageMessage(I18n.get("error.database"));
            return false;
        }
    }

    private void populateConferenceForm(Conference conference) {
        if (conference == null) {
            return;
        }
        conferenceTitleField.setText(conference.getTitle());
        conferenceVenueField.setText(conference.getVenue());
        conferenceDescriptionField.setText(conference.getDescription());
        conferenceStartDateField.setText(conference.getStartDate().toString());
        conferenceStartTimeField.setText(conference.getStartTime().toString());
        conferenceEndDateField.setText(conference.getEndDate().toString());
        conferenceEndTimeField.setText(conference.getEndTime().toString());
        registrationOpenDateField.setText(conference.getRegistrationOpenDate().toString());
        registrationCloseDateField.setText(conference.getRegistrationCloseDate().toString());
        conferenceCapacityField.setText(Integer.toString(conference.getCapacity()));
        conferenceStatusComboBox.setValue(conference.getStatus());
    }

    private Conference readConferenceForm(int conferenceId) {
        try {
            Conference conference = new Conference(
                    conferenceTitleField.getText(),
                    conferenceDescriptionField.getText(),
                    conferenceVenueField.getText(),
                    LocalDate.parse(conferenceStartDateField.getText().trim()),
                    LocalTime.parse(conferenceStartTimeField.getText().trim()),
                    LocalDate.parse(conferenceEndDateField.getText().trim()),
                    LocalTime.parse(conferenceEndTimeField.getText().trim()),
                    LocalDate.parse(registrationOpenDateField.getText().trim()),
                    LocalDate.parse(registrationCloseDateField.getText().trim()),
                    Integer.parseInt(conferenceCapacityField.getText().trim()),
                    conferenceStatusComboBox.getValue());
            conference.setConferenceId(conferenceId);
            return conference;
        } catch (DateTimeParseException | NumberFormatException e) {
            throw new IllegalArgumentException(I18n.get("reports.invalidDate"), e);
        }
    }

    private void clearConferenceForm() {
        conferenceTitleField.clear();
        conferenceVenueField.clear();
        conferenceDescriptionField.clear();
        conferenceStartDateField.clear();
        conferenceStartTimeField.clear();
        conferenceEndDateField.clear();
        conferenceEndTimeField.clear();
        registrationOpenDateField.clear();
        registrationCloseDateField.clear();
        conferenceCapacityField.clear();
        conferenceStatusComboBox.setValue(ConferenceStatus.OPEN);
    }

    private void setManageMessage(String message) {
        if (manageMessageLabel != null) {
            manageMessageLabel.setText(message);
        }
    }

    @FXML
    protected void onOpenReportsClick(ActionEvent event) throws IOException {
        showScreen(event, "reports.fxml");
    }

    @FXML
    protected void onGenerateReportClick(ActionEvent event) {
        try {
            User actor = CurrentSession.requireUser();
            int reportType = reportTypeComboBox.getSelectionModel().getSelectedIndex();
            String report = switch (reportType) {
                case 0 -> renderOverview(reportService.conferenceOverview(actor));
                case 1 -> renderParticipants(reportService.confirmedParticipants(actor, readReportId()));
                case 2 -> renderParticipants(reportService.waitingList(actor, readReportId()));
                case 3 -> renderParticipants(reportService.participantRegistrations(actor, readReportId()));
                case 4 -> renderOccupancy(reportService.occupancy(actor));
                case 5 -> renderConferences(reportService.conferencesWithoutRegistrations(actor));
                default -> throw new IllegalArgumentException(I18n.get("reports.empty"));
            };
            reportOutput.setText(report.isBlank() ? I18n.get("reports.empty") : report);
            reportMessageLabel.setText("");
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            reportOutput.clear();
            reportMessageLabel.setText(e.getMessage());
        } catch (DataAccessException e) {
            reportOutput.clear();
            reportMessageLabel.setText(I18n.get("error.database"));
        }
    }

    private int readReportId() {
        try {
            return Integer.parseInt(reportIdField.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(I18n.get("reports.invalidId"), e);
        }
    }

    private String renderOverview(List<ReportService.ConferenceOverview> rows) {
        StringBuilder text = new StringBuilder();
        for (ReportService.ConferenceOverview row : rows) {
            text.append(row.conference().getConferenceId()).append(" | ")
                    .append(row.conference().getTitle()).append(" | ")
                    .append(I18n.get("conf.status",
                            I18n.get("conferenceStatus." + row.conference().getStatus().name()))).append(" | ")
                    .append(I18n.get("reports.column.confirmed")).append(": ").append(row.confirmed())
                    .append(" | ").append(I18n.get("reports.column.waiting")).append(": ")
                    .append(row.waiting()).append(" | ")
                    .append(I18n.get("reports.column.capacity")).append(": ")
                    .append(row.conference().getCapacity()).append(System.lineSeparator());
        }
        return text.toString();
    }

    private String renderParticipants(List<ReportService.ParticipantRegistration> rows) {
        StringBuilder text = new StringBuilder();
        for (ReportService.ParticipantRegistration row : rows) {
            text.append(row.participant().getUserId()).append(" | ")
                    .append(row.participant().getFirstName()).append(" ")
                    .append(row.participant().getLastName()).append(" | ")
                    .append(row.participant().getEmail()).append(" | ")
                    .append(row.conference().getTitle()).append(" | ")
                    .append(I18n.get("status." + row.registration().getStatus().name()));
            if (row.registration().getWaitingPosition() != null) {
                text.append(" | ").append(I18n.get("reports.column.position")).append(": ")
                        .append(row.registration().getWaitingPosition());
            }
            text.append(System.lineSeparator());
        }
        return text.toString();
    }

    private String renderOccupancy(List<ReportService.Occupancy> rows) {
        StringBuilder text = new StringBuilder();
        for (ReportService.Occupancy row : rows) {
            text.append(row.conference().getTitle()).append(" | ")
                    .append(I18n.get("reports.column.confirmed")).append(": ")
                    .append(row.confirmed()).append("/").append(row.conference().getCapacity())
                    .append(" | ").append(I18n.get("reports.column.occupancy")).append(": ")
                    .append(String.format(I18n.getLocale(), "%.1f%%", row.percentage()))
                    .append(System.lineSeparator());
        }
        return text.toString();
    }

    private String renderConferences(List<Conference> conferences) {
        return conferences.stream()
                .map(conference -> conference.getConferenceId() + " | " + conference.getTitle())
                .collect(Collectors.joining(System.lineSeparator()));
    }

    @FXML
    protected void onSignUpHyperlinkClick(ActionEvent event) throws IOException {
        showScreen(event, "sign-up.fxml");
    }

    @FXML
    protected void onLogInButtonClick(ActionEvent event) throws IOException {
        try {
            User user = authenticationService.signIn(
                    emailLogInTextField.getText(), passwordLogInFieldText.getText());
            CurrentSession.signIn(user);
            showScreen(event, user.getRole() == Role.ADMIN
                    ? "manage-conferences.fxml" : "registered-conferences.fxml");
        } catch (IllegalArgumentException e) {
            errorLabel.setText(e.getMessage());
            errorLabel.setVisible(true);
        } catch (DataAccessException e) {
            errorLabel.setText(I18n.get("error.database"));
            errorLabel.setVisible(true);
        }
    }

    @FXML
    protected void onLogInHyperlinkClick(ActionEvent event) throws IOException {
        showScreen(event, "log-in.fxml");
    }

    @FXML
    protected void onSignUpButtonClick(ActionEvent event) throws IOException {
        try {
            int age = Integer.parseInt(ageSignUpFieldText.getText().trim());
            User user = authenticationService.createParticipant(
                    firstNameSignUpFieldText.getText(),
                    lastNameSignUpFieldText.getText(),
                    emailSignUpFieldText.getText(),
                    age,
                    passwordSignUpFieldText.getText());
            CurrentSession.signIn(user);
            showScreen(event, "registered-conferences.fxml");
        } catch (IllegalArgumentException e) {
            errorLabel.setText(e instanceof NumberFormatException
                    ? I18n.get("signup.invalidAge") : e.getMessage());
            errorLabel.setVisible(true);
        } catch (DataAccessException e) {
            errorLabel.setText(I18n.get("error.database"));
            errorLabel.setVisible(true);
        }
    }

    @FXML
    protected void onViewProfileButtonClick(ActionEvent event) throws IOException {
        showScreen(event, "view-profile.fxml");
    }

    @FXML
    protected void onJoinConferenceButtonClick(ActionEvent event) throws IOException {
        showScreen(event, "join-conference.fxml");
    }

    @FXML
    protected void onConferencesInWaitingButtonClick(ActionEvent event) throws IOException {
        showScreen(event, "waiting-conferences.fxml");
    }

    @FXML
    protected void onRegisteredConferencesButtonClick(ActionEvent event) throws IOException {
        showScreen(event, "registered-conferences.fxml");
    }

    @FXML
    protected void onManageConferencesButtonClick(ActionEvent event) throws IOException {
        if (!isAdministrator()) {
            return;
        }
        showScreen(event, "manage-conferences.fxml");
    }

    @FXML
    protected void onLogOutButtonClick(ActionEvent event) throws IOException {
        CurrentSession.signOut();
        showScreen(event, "log-in.fxml");
    }

    @FXML
    protected void onSaveChangesButtonClick(ActionEvent event) {
        try {
            int age = Integer.parseInt(ageChangeProfileTextField.getText().trim());
            User updated = authenticationService.updateProfile(CurrentSession.requireUser(),
                    firstNameChangeProfileTextField.getText(),
                    lastNameChangeProfileTextField.getText(),
                    emailChangeProfileTextField.getText(),
                    age);
            CurrentSession.signIn(updated);
            populateProfileForm();
            setMessage(I18n.get("profile.saved"));
        } catch (IllegalArgumentException | IllegalStateException e) {
            setMessage(e instanceof NumberFormatException
                    ? I18n.get("signup.invalidAge") : e.getMessage());
        } catch (DataAccessException e) {
            setMessage(I18n.get("error.database"));
        }
    }

    private void showScreen(ActionEvent event, String resource) throws IOException {
        currentPage = resource;
        Parent root = FXMLLoader.load(getClass().getResource(resource), I18n.getBundle());
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }
}
