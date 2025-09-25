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
 *   <li>Submit their final verdict (Guilty/Not Guilty) during the guessing phase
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

  /** Button for submitting a "Guilty" verdict */
  @FXML private Button btnGuilty;

  /** Button for submitting a "Not Guilty" verdict */
  @FXML private Button btnNotGuilty;

  /** Label displaying the main countdown timer */
  @FXML private Label lblTimer;

  /** Label displaying phase-specific instructions during verdict selection */
  @FXML private Label lblGuessTime;

  /** Static reference to current instance for external state updates */
  private static RoomController currentInstance;

  /**
   * Initializes the room controller when the FXML is loaded. Sets up the current instance
   * reference, starts the game timer if needed, and binds the timer display to the game state.
   */
  @FXML
  private void initialize() {
    // Set this as the current instance for external updates
    currentInstance = this;

    // Start the game timer if it's not already running
    if (!GameStateContext.timerRunning) {
      GameStateContext.timerRunning = true;
      GameStateContext.CountdownTask.main(new String[0]);
    }

    // Configure UI label bindings
    updateLabelBindings();
    lblTimer
        .textProperty()
        .bind(GameStateContext.CountdownTask.timeLeftProperty().asString("%d seconds left"));
  }

  /**
   * Updates the label bindings based on the current game state. Configures different display text
   * for questioning vs verdict phases.
   */
  private void updateLabelBindings() {
    if (GameStateContext.gameState.equals(GameStateContext.GameState.GUESSING)) {
      // During verdict phase: show urgent countdown message
      lblGuessTime.textProperty().unbind();
      lblGuessTime
          .textProperty()
          .bind(
              GameStateContext.CountdownTask.timeLeftProperty()
                  .asString("%d seconds left to choose a verdict!"));
    } else {
      // During questioning phase: hide verdict instructions
      lblGuessTime.textProperty().unbind();
      lblGuessTime.setText("");
    }
  }

  /**
   * Static method to update label bindings from external classes. Used by GameStateContext to
   * update UI when state changes occur.
   */
  public static void updateCurrentInstanceLabels() {
    if (currentInstance != null) {
      javafx.application.Platform.runLater(
          () -> {
            currentInstance.updateLabelBindings();
          });
    }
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
        openNewScene(GameStateContext.artificialDefendant, event);
        break;
      case "rectArtificialWitness":
        openNewScene(GameStateContext.artificialWitness, event);
        break;
      case "rectHumanWitness":
        openNewScene(GameStateContext.humanWitness, event);
        break;
    }
  }

  private void openNewScene(GameCharacter character, MouseEvent e) throws IOException {
    if (!character.getHasDoneFlashback()) {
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
      // For human witness: go to memory space first time after flashback, then regular room
      FXMLLoader loader = new FXMLLoader();
      if (character.getName() == nz.ac.auckland.se206.Characters.HUMAN_WITNESS
          && !character.getHasVisitedMemory()) {
        // First visit after flashback - go to memory
        loader.setLocation(getClass().getResource("/fxml/" + character.getMemoryFxml() + ".fxml"));
      } else {
        // All other characters OR human witness after visiting memory - go to regular room
        loader.setLocation(getClass().getResource("/fxml/" + character.getRoomFxml() + ".fxml"));
      }
      Parent root = loader.load();
      Stage stage = (Stage) ((Node) e.getSource()).getScene().getWindow();
      stage.setScene(new Scene(root));
      stage.show();
    }
  }

  /**
   * Handles verdict button clicks (Guilty/Not Guilty). Stops the timer, resets game state, and
   * displays the appropriate result message based on whether the player chose correctly.
   *
   * @param event the action event from clicking a verdict button
   */
  @FXML
  private void onVerdictButtonClick(ActionEvent event) {
    // Send warning to ask everyone a question if there is still time remaining
    if (!GameStateContext.everyoneWasAskedQuestion()) {
      notSpokenToEveryoneWarning();
      return;
    }

    // Clear verdict instructions and stop timer
    lblGuessTime.textProperty().unbind();
    lblGuessTime.setText("");

    // Stop the current timer before resetting game state
    GameStateContext.CountdownTask.resetTimer();
    GameStateContext.resetGameState();

    // Check if the selected verdict matches the correct answer
    if ((event.getSource() == btnGuilty && GameStateContext.correctVerdict.equals("Guilty"))
        || (event.getSource() == btnNotGuilty
            && GameStateContext.correctVerdict.equals("Not Guilty"))) {
      onCorrectVerdict();
    } else {
      onIncorrectVerdict();
    }
  }

  private void notSpokenToEveryoneWarning() {
    javafx.scene.control.Alert alert =
        new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
    alert.setTitle("Talk to Everyone");
    alert.setHeaderText(null);
    alert.setContentText("Please make sure to talk to everyone before making your final decision.");
    alert.showAndWait();
    return;
  }

  /**
   * Handles the case where the player selected the correct verdict. Shows a success message and
   * restarts the game.
   */
  private void onCorrectVerdict() {
    javafx.scene.control.Alert alert =
        new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
    alert.setTitle("Correct Verdict");
    alert.setHeaderText(null);
    alert.setContentText("Congratulations! You chose the correct verdict. Click OK to play again.");
    alert.showAndWait();

    restartGame();
  }

  /**
   * Handles the case where the player selected the incorrect verdict. Shows a failure message and
   * restarts the game.
   */
  private void onIncorrectVerdict() {
    javafx.scene.control.Alert alert =
        new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
    alert.setTitle("Incorrect Verdict");
    alert.setHeaderText(null);
    alert.setContentText("Sorry, you chose the wrong verdict. Click OK to play again.");
    alert.showAndWait();

    restartGame();
  }

  /**
   * Restarts the game by resetting timer state and reinitializing the controller. Called after
   * verdict result dialogs are dismissed.
   */
  private void restartGame() {
    // Reset timer state to allow reinitialization
    GameStateContext.timerRunning = false;

    // Reinitialize the controller on the next JavaFX application thread cycle
    javafx.application.Platform.runLater(
        () -> {
          initialize();
        });
  }
}
