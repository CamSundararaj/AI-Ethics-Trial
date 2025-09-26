package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import nz.ac.auckland.se206.GameCharacter;

public class FlashbackController {
  @FXML private Button btnNextSlide;
  @FXML private Button btnGoBack;
  @FXML private ImageView imgBox;
  @FXML private Button btnMemory;
  private GameCharacter character;

  public void setCharacter(GameCharacter character) {
    this.character = character;
    // Set initial image
    imgBox.setImage(new Image(character.getImagePaths()[0]));
  }

  @FXML
  private void handleNextSlide(ActionEvent event) {
    imgBox.setImage(new Image(character.getImagePaths()[1]));
    btnNextSlide.setDisable(true);
    character.setHasDoneFlashback(true);
    btnMemory.setDisable(false);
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

  @FXML
  private void goToMemory(ActionEvent event) throws IOException {
    // Load the character's memory scene
    FXMLLoader loader = new FXMLLoader();
    loader.setLocation(
        getClass().getResource("/fxml/" + character.getMemoryFxml() + ".fxml"));
    Parent root = loader.load();

    // Get the current stage and set the scene to the character's memory
    Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
    stage.setScene(new Scene(root));
    stage.show();
  }
}
