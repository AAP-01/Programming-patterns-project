package vanier.conference_management_system;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ComboBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Locale;
import java.net.URL;
import java.util.ResourceBundle;

public class Controller implements Initializable
{
    @FXML private Label errorLabel;
    @FXML private ComboBox<String> languageComboBox;

    // Localization: remembers which page is open
    private static String currentPage = "log-in.fxml";

    // Localization: runs automatically every time a page loads
    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        if (location != null)
        {
            String path = location.toString();
            String file = path.substring(path.lastIndexOf('/') + 1);
            if (!file.equals("side-bar.fxml"))
            {
                currentPage = file;
            }
        }

        if (languageComboBox != null)
        {
            languageComboBox.getItems().setAll("English", "Français");
            languageComboBox.setValue(I18n.getLocale().getLanguage().equals("fr") ? "Français" : "English");
        }
    }

    // Localization: changes the language and reloads the current page
    @FXML
    protected void onLanguageChange(ActionEvent actionEvent) throws IOException
    {
        Locale chosen = languageComboBox.getValue().equals("Français") ? Locale.FRENCH : Locale.ENGLISH;
        if (chosen.equals(I18n.getLocale()))
        {
            return;
        }
        I18n.setLocale(chosen);

        Parent root = FXMLLoader.load(getClass().getResource(currentPage), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }


    // In log-in.fxml
    @FXML
    protected void onSignUpHyperlinkClick(ActionEvent actionEvent) throws IOException
    {
        Parent root = FXMLLoader.load(getClass().getResource("sign-up.fxml"), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }

    @FXML
    protected void onLogInButtonClick(ActionEvent actionEvent) throws IOException
    {
        if (true)   // REPLACE THIS WITH A CONDITION CHECKING IF THE INFORMATION EXISTS
        {
            Parent root = FXMLLoader.load(getClass().getResource("registered-conferences.fxml"), I18n.getBundle());
            Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        }
        else
        {
            errorLabel.setVisible(true);
        }
    }
    // In sign-up.fxml
    @FXML
    protected void onLogInHyperlinkClick(ActionEvent actionEvent) throws IOException
    {
        Parent root = FXMLLoader.load(getClass().getResource("log-in.fxml"), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }

    @FXML
    protected void onSignUpButtonClick(ActionEvent actionEvent) throws IOException
    {
        if (true)   // REPLACE THIS WITH A CONDITION CHECKING IF THE INFORMATION IS VALID
        {
            Parent root = FXMLLoader.load(getClass().getResource("registered-conferences.fxml"), I18n.getBundle());
            Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        }
        else
        {
            errorLabel.setVisible(true);
        }
    }

    // In registered-conferences.fxml, view-profile.fxml, join-conference.fxml, manage-conferences.fxml, and waiting-conferences.fxml
    @FXML
    protected void onViewProfileButtonClick(ActionEvent actionEvent) throws IOException
    {
        Parent root = FXMLLoader.load(getClass().getResource("view-profile.fxml"), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }

    @FXML
    protected void onJoinConferenceButtonClick(ActionEvent actionEvent) throws IOException
    {
        Parent root = FXMLLoader.load(getClass().getResource("join-conference.fxml"), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }

    @FXML
    protected void onConferencesInWaitingButtonClick(ActionEvent actionEvent) throws IOException
    {
        Parent root = FXMLLoader.load(getClass().getResource("waiting-conferences.fxml"), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }

    @FXML
    protected void onRegisteredConferencesButtonClick(ActionEvent actionEvent) throws IOException
    {
        Parent root = FXMLLoader.load(getClass().getResource("registered-conferences.fxml"), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }

    @FXML
    protected void onManageConferencesButtonClick(ActionEvent actionEvent) throws IOException
    {
        Parent root = FXMLLoader.load(getClass().getResource("manage-conferences.fxml"), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }

    @FXML
    protected void onLogOutButtonClick(ActionEvent actionEvent) throws IOException
    {
        Parent root = FXMLLoader.load(getClass().getResource("log-in.fxml"), I18n.getBundle());
        Stage stage = (Stage) ((Node) actionEvent.getSource()).getScene().getWindow();
        stage.getScene().setRoot(root);
    }

    // In view-profile.fxml
    @FXML
    protected void onSaveChangesButtonClick(ActionEvent actionEvent) throws IOException
    {

    }
}
