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
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import nz.ac.auckland.se206.GameCharacter;
import nz.ac.auckland.se206.GameStateContext;

/**
 * Controller class for the main room view of the trial simulation.
 *
 * <p>This controller manages the central hub where players can:
 *
 * <ul>
 *   <li>Interact with different characters (witnesses and defendant) by clicking their rectangles
 *   <li>Monitor the countdown timer for both questioning and verdict phases
 * </ul>
 *
 * <p>The controller handles state transitions between questioning and verdict phases, manages timer
 * display updates, and coordinates game reset functionality.
 */
public class RoomController {

  /** Rectangle representing the artificial defendant character */
  @FXML private Rectangle rectArtificialDefendant;

  /** Rectangle representing the human witness character */
  @FXML private Rectangle rectHumanWitness;

  /** Rectangle representing the artificial witness character */
  @FXML private Rectangle rectArtificialWitness;

  /** Label displaying the main countdown timer */
  @FXML private Label lblTimer;

  @FXML private Button btnVerdict;

  /**
   * Initializes the room controller when the FXML is loaded. Sets up the current instance
   * reference, starts the game timer if needed, and binds the timer display to the game state.
   */
  @FXML
  private void initialize() {
    // Start the game timer if it's not already running
    if (!GameStateContext.timerRunning) {
      GameStateContext.CountdownTask.setTimerRunning(true);
      GameStateContext.CountdownTask.main(new String[0]);
    }

    lblTimer
        .textProperty()
        .bind(GameStateContext.CountdownTask.timeLeftProperty().asString("%d seconds left"));
  }

  /**
   * Handles mouse clicks on rectangles representing characters in the room. Routes the player to
   * the appropriate character interaction screen based on which rectangle was clicked. Only allows
   * navigation during the questioning phase.
   *
   * @param event the mouse event triggered by clicking a character rectangle
   * @throws IOException if there is an error loading the target FXML view
   */
  @FXML
  private void handleRectangleClick(MouseEvent event) throws IOException {
    // Prevent navigation during verdict phase
    if (GameStateContext.gameState.equals(GameStateContext.GameState.GUESSING)) {
      return;
    }

    Rectangle clickedRectangle = (Rectangle) event.getSource();
    String rectangleId = clickedRectangle.getId();

    // Navigate to the appropriate character interaction screen
    switch (rectangleId) {
      case "rectArtificialDefendant":
        openCharacterScene(GameStateContext.artificialDefendant, event);
        break;
      case "rectArtificialWitness":
        openCharacterScene(GameStateContext.artificialWitness, event);
        break;
      case "rectHumanWitness":
        openCharacterScene(GameStateContext.humanWitness, event);
        break;
    }
  }

  private void openCharacterScene(GameCharacter character, MouseEvent e) throws IOException {
    if (!character.getHasDoneFlashback()) {
      // Load flashback scene using custom logic
      FXMLLoader loader = new FXMLLoader();
      loader.setLocation(getClass().getResource("/fxml/flashback.fxml"));
      Parent root = loader.load();

      // Get controller and pass image path
      FlashbackController controller = loader.getController();
      controller.setCharacter(character);

      Stage stage = (Stage) ((Node) e.getSource()).getScene().getWindow();
      stage.setScene(new Scene(root));
      stage.show();
    } else {

      GameStateContext.moveToRoom(character.getMemoryFxml());
    }
  }

  @FXML
  private void handleGoToVerdict(ActionEvent e) throws IOException {
    if (!GameStateContext.everyoneWasAskedQuestion()) {
      notSpokenToEveryoneWarning();
      return;
    }
    GameStateContext.moveToRoom("verdict");
  }

  // Displays a warning alert if the player tries to proceed to verdict without talking to all
  // characters
  private void notSpokenToEveryoneWarning() {
    // Show an alert dialog to inform the player
    javafx.scene.control.Alert alert =
        new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
    alert.setTitle("Talk to Everyone");
    alert.setHeaderText(null);
    alert.setContentText("Please make sure to talk to everyone before making your final decision.");
    alert.showAndWait();
  }
}
