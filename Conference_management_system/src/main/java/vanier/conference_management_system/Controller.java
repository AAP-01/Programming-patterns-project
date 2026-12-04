package vanier.conference_management_system;

import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import vanier.conference_management_system.dao.ConferenceDao;
import vanier.conference_management_system.dao.RegistrationDao;
import vanier.conference_management_system.model.Conference;
import vanier.conference_management_system.model.ConferenceStatus;
import vanier.conference_management_system.model.Registration;
import vanier.conference_management_system.model.RegistrationStatus;
import vanier.conference_management_system.model.Role;
import vanier.conference_management_system.model.User;
import vanier.conference_management_system.service.AuthenticationService;
import vanier.conference_management_system.service.CurrentSession;
import vanier.conference_management_system.service.RegistrationService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public class Controller
{
    @FXML private Label errorLabel;
    @FXML private ComboBox<String> languageComboBox;
    @FXML private TextField emailLogInTextField;
    @FXML private PasswordField passwordLogInFieldText;
    @FXML private TextField firstNameSignUpFieldText;
    @FXML private TextField lastNameSignUpFieldText;
    @FXML private TextField ageSignUpFieldText;
    @FXML private TextField emailSignUpFieldText;
    @FXML private PasswordField passwordSignUpFieldText;
    @FXML private Button manageConferencesButton;
    @FXML private Button leaveConferenceLabel;
    @FXML private Button cancelRegistrationButton;
    @FXML private Button joinConferenceButton;
    @FXML private TableView<Conference> availableConferencesTableView;
    @FXML private TableView<Conference> registeredConferencesTableView;
    @FXML private TableView<Conference> waitingConferencesTableView;
    @FXML private TableColumn<Conference, String> availableTitleColumn;
    @FXML private TableColumn<Conference, String> availableDescriptionColumn;
    @FXML private TableColumn<Conference, String> registeredTitleColumn;
    @FXML private TableColumn<Conference, String> registeredDescriptionColumn;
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
    @FXML private Label messageLabel;

    private final AuthenticationService authenticationService = new AuthenticationService();
    private final RegistrationService registrationService = new RegistrationService();
    private final ConferenceDao conferenceDao = new ConferenceDao();
    private final RegistrationDao registrationDao = new RegistrationDao();
    private final Map<Integer, Registration> registeredRows = new HashMap<>();
    private final Map<Integer, Registration> waitingRows = new HashMap<>();
    private static String currentPage = "log-in.fxml";

    @FXML
    private void initialize() {
        if (languageComboBox != null) {
            languageComboBox.getItems().setAll("English", "Français");
            languageComboBox.setValue(I18n.getLocale().getLanguage().equals("fr")
                    ? "Français" : "English");
        }
        boolean isAdmin = CurrentSession.getUser()
                .map(user -> user.getRole() == Role.ADMIN).orElse(false);
        if (manageConferencesButton != null) {
            manageConferencesButton.setVisible(isAdmin);
            manageConferencesButton.setManaged(isAdmin);
        }

        configureTable(availableConferencesTableView, availableTitleColumn, availableDescriptionColumn);
        configureTable(registeredConferencesTableView, registeredTitleColumn, registeredDescriptionColumn);
        configureTable(waitingConferencesTableView, waitingTitleColumn, waitingDescriptionColumn);

        if (availableConferencesTableView != null) {
            availableConferencesTableView.getSelectionModel().selectedItemProperty()
                    .addListener((observable, oldValue, selected) -> showConferenceDetails(selected, null));
            loadAvailableConferences();
        }
        if (registeredConferencesTableView != null) {
            registeredConferencesTableView.getSelectionModel().selectedItemProperty()
                    .addListener((observable, oldValue, selected) ->
                            showConferenceDetails(selected, registeredRows.get(
                                    selected == null ? -1 : selected.getConferenceId())));
            loadUserConferences(RegistrationStatus.CONFIRMED, registeredConferencesTableView, registeredRows);
        }
        if (waitingConferencesTableView != null) {
            waitingConferencesTableView.getSelectionModel().selectedItemProperty()
                    .addListener((observable, oldValue, selected) ->
                            showConferenceDetails(selected, waitingRows.get(
                                    selected == null ? -1 : selected.getConferenceId())));
            loadUserConferences(RegistrationStatus.WAITLISTED, waitingConferencesTableView, waitingRows);
        }
    }

    @FXML
    protected void onLanguageChange(ActionEvent actionEvent) throws IOException {
        if (languageComboBox == null || languageComboBox.getValue() == null) {
            return;
        }
        Locale chosenLocale = languageComboBox.getValue().equals("Français")
                ? Locale.FRENCH : Locale.ENGLISH;
        if (!chosenLocale.equals(I18n.getLocale())) {
            I18n.setLocale(chosenLocale);
            showScreen(actionEvent, currentPage);
        }
    }

    private void configureTable(TableView<Conference> table, TableColumn<Conference, String> title,
                                TableColumn<Conference, String> description) {
        if (table != null && title != null && description != null) {
            title.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTitle()));
            description.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDescription()));
        }
    }

    private void loadAvailableConferences() {
        LocalDate today = LocalDate.now();
        List<Conference> available = conferenceDao.findAll().stream()
                .filter(conference -> conference.getStatus() == ConferenceStatus.OPEN
                        || conference.getStatus() == ConferenceStatus.FULL)
                .filter(conference -> !today.isBefore(conference.getRegistrationOpenDate())
                        && !today.isAfter(conference.getRegistrationCloseDate()))
                .toList();
        availableConferencesTableView.setItems(FXCollections.observableArrayList(available));
    }

    private void loadUserConferences(RegistrationStatus status, TableView<Conference> table,
                                     Map<Integer, Registration> rows) {
        Optional<User> signedInUser = CurrentSession.getUser();
        if (signedInUser.isEmpty()) {
            table.setItems(FXCollections.observableArrayList());
            rows.clear();
            return;
        }

        List<Registration> registrations = registrationDao.findByUser(signedInUser.get().getUserId()).stream()
                .filter(registration -> registration.getStatus() == status)
                .toList();
        Map<Integer, Registration> registrationsByConference = registrations.stream()
                .collect(Collectors.toMap(Registration::getConferenceId, Function.identity()));
        List<Conference> conferences = registrations.stream()
                .map(registration -> conferenceDao.findById(registration.getConferenceId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
        rows.clear();
        rows.putAll(registrationsByConference);
        table.setItems(FXCollections.observableArrayList(conferences));
    }

    private void showConferenceDetails(Conference conference, Registration registration) {
        if (conference == null) {
            return;
        }
        DateTimeFormatter dateTimeFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm",
                I18n.getLocale());
        if (idLabel != null) {
            idLabel.setText(I18n.get("conf.id", conference.getConferenceId()));
        }
        if (capacityLabel != null) {
            capacityLabel.setText(I18n.get("conf.capacity", conference.getCapacity()));
        }
        if (availableCapacityLabel != null) {
            int remaining = Math.max(0, conference.getCapacity()
                    - registrationDao.countConfirmed(conference.getConferenceId()));
            availableCapacityLabel.setText(I18n.get("conf.available", remaining));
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

    @FXML
    protected void onRegisterForConferenceClick(ActionEvent actionEvent) {
        Conference selected = availableConferencesTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setMessage("Select a conference first.");
            return;
        }
        try {
            Registration registration = registrationService.register(
                    CurrentSession.requireUser().getUserId(), selected.getConferenceId());
            setMessage(registration.getStatus() == RegistrationStatus.CONFIRMED
                    ? "Your place is confirmed." : "You have been added to the waiting list.");
            loadAvailableConferences();
        } catch (IllegalArgumentException | IllegalStateException e) {
            setMessage(e.getMessage());
        }
    }

    @FXML
    protected void onLeaveConferenceButtonClick(ActionEvent actionEvent) {
        cancelSelectedRegistration(registeredConferencesTableView, registeredRows);
        loadUserConferences(RegistrationStatus.CONFIRMED, registeredConferencesTableView, registeredRows);
    }

    @FXML
    protected void onCancelWaitingRegistrationButtonClick(ActionEvent actionEvent) {
        cancelSelectedRegistration(waitingConferencesTableView, waitingRows);
        loadUserConferences(RegistrationStatus.WAITLISTED, waitingConferencesTableView, waitingRows);
    }

    private void cancelSelectedRegistration(TableView<Conference> table,
                                            Map<Integer, Registration> rows) {
        Conference selected = table.getSelectionModel().getSelectedItem();
        Registration registration = selected == null ? null : rows.get(selected.getConferenceId());
        if (registration == null) {
            setMessage("Select a registration first.");
            return;
        }
        try {
            Optional<Registration> promoted = registrationService.cancel(
                    registration.getRegistrationId(), CurrentSession.requireUser().getUserId());
            setMessage(promoted.isPresent()
                    ? "Registration cancelled. The next eligible person was promoted."
                    : "Registration cancelled.");
            loadAvailableConferencesIfVisible();
        } catch (IllegalArgumentException | IllegalStateException e) {
            setMessage(e.getMessage());
        }
    }

    private void loadAvailableConferencesIfVisible() {
        if (availableConferencesTableView != null) {
            loadAvailableConferences();
        }
    }

    private void setMessage(String message) {
        if (messageLabel != null) {
            messageLabel.setText(message);
        }
    }

    // In log-in.fxml
    @FXML
    protected void onSignUpHyperlinkClick(ActionEvent actionEvent) throws IOException
    {
        showScreen(actionEvent, "sign-up.fxml");
    }

    @FXML
    protected void onLogInButtonClick(ActionEvent actionEvent) throws IOException
    {
        try {
            User user = authenticationService.signIn(
                    emailLogInTextField.getText(), passwordLogInFieldText.getText());
            CurrentSession.signIn(user);
            String nextScreen = user.getRole() == Role.ADMIN
                    ? "manage-conferences.fxml" : "registered-conferences.fxml";
            showScreen(actionEvent, nextScreen);
        } catch (IllegalArgumentException e) {
            errorLabel.setText(e.getMessage());
            errorLabel.setVisible(true);
        }
    }
    // In sign-up.fxml
    @FXML
    protected void onLogInHyperlinkClick(ActionEvent actionEvent) throws IOException
    {
        showScreen(actionEvent, "log-in.fxml");
    }

    @FXML
    protected void onSignUpButtonClick(ActionEvent actionEvent) throws IOException
    {
        try {
            int age = Integer.parseInt(ageSignUpFieldText.getText().trim());
            User user = authenticationService.createParticipant(
                    firstNameSignUpFieldText.getText(),
                    lastNameSignUpFieldText.getText(),
                    emailSignUpFieldText.getText(),
                    age,
                    passwordSignUpFieldText.getText());
            CurrentSession.signIn(user);
            showScreen(actionEvent, "registered-conferences.fxml");
        } catch (IllegalArgumentException e) {
            errorLabel.setText(e instanceof NumberFormatException
                    ? "Enter a valid age." : e.getMessage());
            errorLabel.setVisible(true);
        }
    }

    // In registered-conferences.fxml, view-profile.fxml, join-conference.fxml, manage-conferences.fxml, and waiting-conferences.fxml
    @FXML
    protected void onViewProfileButtonClick(ActionEvent actionEvent) throws IOException
    {
        showScreen(actionEvent, "view-profile.fxml");
    }

    @FXML
    protected void onJoinConferenceButtonClick(ActionEvent actionEvent) throws IOException
    {
        showScreen(actionEvent, "join-conference.fxml");
    }

    @FXML
    protected void onConferencesInWaitingButtonClick(ActionEvent actionEvent) throws IOException
    {
        showScreen(actionEvent, "waiting-conferences.fxml");
    }

    @FXML
    protected void onRegisteredConferencesButtonClick(ActionEvent actionEvent) throws IOException
    {
        showScreen(actionEvent, "registered-conferences.fxml");
    }

    @FXML
    protected void onManageConferencesButtonClick(ActionEvent actionEvent) throws IOException
    {
        showScreen(actionEvent, "manage-conferences.fxml");
    }

    @FXML
    protected void onLogOutButtonClick(ActionEvent actionEvent) throws IOException
    {
        CurrentSession.signOut();
        showScreen(actionEvent, "log-in.fxml");
    }

    // In view-profile.fxml
    @FXML
    protected void onSaveChangesButtonClick(ActionEvent actionEvent) throws IOException
    {

    }

    private void showScreen(ActionEvent actionEvent, String resource) throws IOException {
        currentPage = resource;
        Parent root = FXMLLoader.load(getClass().getResource(resource), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }
}
