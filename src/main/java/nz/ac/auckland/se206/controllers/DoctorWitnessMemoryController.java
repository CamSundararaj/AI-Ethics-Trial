package nz.ac.auckland.se206.controllers;

import java.io.IOException;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

public class DoctorWitnessMemoryController {
  @FXML
  private Button btnGoBack;
  @FXML
  private Rectangle messageBox;
  @FXML
  private Label messageHeader;
  @FXML
  private TextArea txtMessages;
  @FXML
  private TextArea txtOutput;
  @FXML
  private TextField txtInput;
  @FXML
  private Button btnSend;
  @FXML
  private Label lblTimer;
  @FXML
  private Button btnJimmy;
  @FXML
  private Button btnJane;
  @FXML
  private Button btnWill;
  @FXML
  private Label lblNoneSelected;
  @FXML
  private Label lblPotentialDonor;
  @FXML
  private Label lblInvalidDonor;

  @FXML
  private void initialize() {
    // Initialization logic here
  }
  @FXML
  private void invalidDonor() {
    lblInvalidDonor.setVisible(true);
    lblPotentialDonor.setVisible(false);
    lblNoneSelected.setVisible(false);
  }

  @FXML
  private void validDonor() {
    lblInvalidDonor.setVisible(false);
    lblPotentialDonor.setVisible(true);
    lblNoneSelected.setVisible(false);
  }

    /**
   * Handles the back button click to return to the main room.
   *
   * @param event the action event from the back button
   * @throws IOException if there is an error loading the room view
   */
  @FXML
  private void goBack(ActionEvent event) throws IOException {
    // Load the room scene
    FXMLLoader loader = new FXMLLoader();
    loader.setLocation(getClass().getResource("/fxml/room.fxml"));
    Parent root = loader.load();

    // Get the current stage and set the scene back to room
    Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
    stage.setScene(new Scene(root));
    stage.show();
  }
}
