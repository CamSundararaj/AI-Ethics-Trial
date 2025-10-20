package nz.ac.auckland.se206.controllers;

import java.util.HashMap;
import java.util.Map;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionResult;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.chat.openai.Choice;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.prompts.PromptEngineering;

public class VerdictController {

  public static VerdictController verdictControllerInstance;

  @FXML private TextArea txtRationale;
  @FXML private Button btnSubmit;
  @FXML private Label lblTimer;
  @FXML private RadioButton radioGuilty;
  @FXML private RadioButton radioNotGuilty;
  @FXML private Label lblLoading;
  @FXML private Button btnBackToCourtroom;

  @FXML
  private void initialize() {
    // Bind timer display to the game state countdown
    lblTimer
        .textProperty()
        .bind(GameStateContext.CountdownTask.timeLeftProperty().asString("%d seconds left"));

    GameStateContext.gameState = GameStateContext.GameState.GUESSING;
    verdictControllerInstance = this;
  }

  /**
   * Helper method to show warning alerts with time-based messaging.
   *
   * @param title the alert title
   * @param timeUpMessage message to show when time is up
   * @param normalMessage message to show when time is still available.
   */
  private void showWarningAlert(String title, String timeUpMessage, String normalMessage) {
    // Create a warning alert dialog
    javafx.scene.control.Alert alert =
        new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING);
    alert.setTitle(title);
    alert.setHeaderText(null); // No header text needed

    // Check if time has run out
    if (GameStateContext.CountdownTask.timeLeftProperty().get() <= 0) {
      // Show time-up message and restart the game
      alert.setContentText(timeUpMessage);
      alert.showAndWait();
      GameStateContext.CountdownTask.restartGame();
    } else {
      // Show normal warning message and wait for user acknowledgment
      alert.setContentText(normalMessage);
      alert.showAndWait();
    }
  }

  /**
   * FXML event handler for the submit verdict button.
   *
   * @param event the action event from the submit button
   */
  @FXML
  private void onSubmitVerdict(ActionEvent event) {
    submitVerdict();
  }

  /**
   * Public method to submit a verdict. Can be called both from FXML event handler and from external
   * classes like GameStateContext.
   */
  public void submitVerdict() {
    String rationale = txtRationale.getText().trim();
    if (rationale.isEmpty()) {
      // Handle empty rationale (e.g., show an error message)
      showWarningAlert(
          "Missing Rationale",
          "Time is up! You didn't provide a rationale in time.",
          "Please provide a rationale for your verdict.");
      return;
    }

    if (!radioGuilty.isSelected() && !radioNotGuilty.isSelected()) {
      // Handle no verdict selected (e.g., show an error message)
      showWarningAlert(
          "Missing Verdict",
          "Time is up! You didn't select a verdict in time.",
          "Please provide a verdict.");
      return;
    }
    // Disable inputs while processing
    txtRationale.setDisable(true);
    btnSubmit.setDisable(true);
    radioGuilty.setDisable(true);
    radioNotGuilty.setDisable(true);
    lblLoading.setVisible(true);
    btnBackToCourtroom.setDisable(true);
    // Update game state to reflect that a verdict has been given
    GameStateContext.gameState = GameStateContext.GameState.VERDICT_GIVEN;
    // Stop the timer as the game is concluding
    GameStateContext.CountdownTask.setTimerRunning(false);

    String verdict = radioGuilty.isSelected() ? "Guilty" : "Not Guilty";
    ApiProxyConfig config;
    try {
      config = ApiProxyConfig.readConfig();
    } catch (ApiProxyException e) {
      e.printStackTrace();
      return;
    }
    ChatCompletionRequest verdictRequest = new ChatCompletionRequest(config);
    Map<String, String> map = new HashMap<>();
    verdictRequest.addMessage("system", PromptEngineering.getPrompt("verdict_system", map));
    ChatMessage userMessage =
        new ChatMessage(
            "user",
            "The defendant has been found "
                + verdict
                + ". The rationale for this verdict is: "
                + rationale
                + ".");
    verdictRequest.addMessage(userMessage);
    // Process AI response asynchronously to avoid blocking UI
    Task<Void> task =
        new Task<Void>() {
          @Override
          protected Void call() throws Exception {
            try {
              ChatCompletionResult verdictResult = verdictRequest.execute();
              Choice result = verdictResult.getChoices().iterator().next();

              // Update UI on JavaFX Application Thread
              Platform.runLater(
                  () -> {
                    ChatMessage responseMessage = result.getChatMessage();
                    javafx.scene.control.Alert alert =
                        new javafx.scene.control.Alert(
                            javafx.scene.control.Alert.AlertType.INFORMATION);
                    alert.setTitle("Verdict Result");
                    alert.setHeaderText(null);
                    alert.setContentText(responseMessage.getContent());
                    alert.showAndWait();
                    GameStateContext.CountdownTask.restartGame();
                  });
            } catch (ApiProxyException e) {
              e.printStackTrace();
            }
            return null;
          }
        };

    Thread thread = new Thread(task);
    thread.start();
  }

  @FXML
  private void onGoBackToCourtroomClick(ActionEvent event) {
    if (GameStateContext.CountdownTask.timeLeftProperty().get() > GameStateContext.GUESSING_TIME) {
      GameStateContext.moveToRoom("room");
      btnBackToCourtroom.setDisable(true);
    }
  }
}
