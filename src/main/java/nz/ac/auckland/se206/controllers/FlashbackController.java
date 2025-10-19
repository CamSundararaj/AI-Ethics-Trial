package nz.ac.auckland.se206.controllers;

import java.io.File;
import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import nz.ac.auckland.se206.GameCharacter;
import nz.ac.auckland.se206.GameStateContext;

public class FlashbackController {
  @FXML private Button btnNextSlide;
  @FXML private Button btnGoBack;
  @FXML private Button btnMemory;
  @FXML private ImageView imgBox;
  @FXML private Label lblTimer;
  private GameCharacter character;
  private MediaPlayer player;

  @FXML
  private void initialize() {
    // Bind timer display to the game state countdown
    lblTimer
        .textProperty()
        .bind(GameStateContext.CountdownTask.timeLeftProperty().asString("%d seconds left"));
  }

  public void setCharacter(GameCharacter character) {
    this.character = character;
    // Set initial image
    imgBox.setImage(new Image(character.getImagePaths()[0]));
    if (character.equals(GameStateContext.humanWitness)) {
      String path = "src/main/resources/sounds/humantts1.mp3";

      Media media = new Media(new File(path).toURI().toString());
      player = new MediaPlayer(media);

      player.play();
    }
  }

  @FXML
  private void onGoNextSlide(ActionEvent event) {
    // When going to next slide load new image for it
    imgBox.setImage(new Image(character.getImagePaths()[1]));
    btnNextSlide.setDisable(true);
    btnMemory.setDisable(false);
    character.setHasDoneFlashback(true);

    // If human witness play tts behind new slide
    if (character.equals(GameStateContext.humanWitness)) {
      String path = "src/main/resources/sounds/humantts2.mp3";

      Media media = new Media(new File(path).toURI().toString());
      MediaPlayer player = new MediaPlayer(media);

      player.play();
    }
  }

  /**
   * Handles the back button click to return to the main room.
   *
   * @param event the action event from the back button
   * @throws IOException if there is an error loading the room view
   */
  @FXML
  private void onGoBack(ActionEvent event) throws IOException {
    GameStateContext.moveToRoom("room");
  }

  @FXML
  private void onVisitMemory(ActionEvent event) throws IOException {
    GameStateContext.moveToRoom(character.getMemoryFxml());
  }
}
