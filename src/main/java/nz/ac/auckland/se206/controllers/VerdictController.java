package nz.ac.auckland.se206.controllers;

import java.util.HashMap;
import java.util.Map;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionResult;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.chat.openai.Choice;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.prompts.PromptEngineering;

public class VerdictController {
  @FXML private TextField txtRationale;
  @FXML private Button btnSubmit;
  // @FXML private Label lblTimer;
  @FXML private RadioButton radioGuilty;
  @FXML private RadioButton radioNotGuilty;

  @FXML
  private void initialize() {
    // Bind timer display to the game state countdown
    // lblTimer
    //     .textProperty()
    //     .bind(GameStateContext.CountdownTask.timeLeftProperty().asString("%d seconds left"));
  }

  @FXML
  private void submitVerdict(ActionEvent event) {
    String rationale = txtRationale.getText().trim();
    if (rationale.isEmpty()) {
      // Handle empty rationale (e.g., show an error message)
      // Show error message for empty rationale
      javafx.scene.control.Alert alert =
          new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING);
      alert.setTitle("Missing Rationale");
      alert.setHeaderText(null);
      alert.setContentText("Please provide a rationale for your verdict.");
      alert.showAndWait();
      return;
    }

    if (!radioGuilty.isSelected() && !radioNotGuilty.isSelected()) {
      // Handle no verdict selected (e.g., show an error message)
      javafx.scene.control.Alert alert =
          new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING);
      alert.setTitle("Missing Rationale");
      alert.setHeaderText(null);
      alert.setContentText("Please provide a verdict.");
      alert.showAndWait();
      return;
    }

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
    try {
      ChatCompletionResult verdictResult = verdictRequest.execute();
      Choice result = verdictResult.getChoices().iterator().next();

      ChatMessage responseMessage = result.getChatMessage();
      javafx.scene.control.Alert alert =
          new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
      alert.setTitle("Verdict Result");
      alert.setHeaderText(null);
      alert.setContentText(responseMessage.getContent());
      alert.showAndWait();
    } catch (ApiProxyException e) {
      e.printStackTrace();
      return;
    }
  }
}
