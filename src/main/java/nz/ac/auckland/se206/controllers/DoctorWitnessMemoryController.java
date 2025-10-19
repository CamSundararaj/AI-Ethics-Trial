package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameStateContext;

public class DoctorWitnessMemoryController {
  @FXML private Button btnGoBack;
  @FXML private Rectangle messageBox;
  @FXML private Label messageHeader;
  @FXML private TextArea txtMessages;
  @FXML private TextArea txtOutput;
  @FXML private TextArea txtInput;
  @FXML private Button btnSend;
  @FXML private Label lblTimer;
  @FXML private Button btnJimmy;
  @FXML private Button btnJane;
  @FXML private Button btnWill;
  @FXML private Label lblNoneSelected;
  @FXML private Label lblPotentialDonor;
  @FXML private Label lblInvalidDonor;
  @FXML private Label lblNotes;
  @FXML private Button btnNotes;
  private ChatMessage memoryMessage =
      new ChatMessage(
          "assistant",
          "You discovered that I knew for certain that the patient specifically requested not"
              + " to be an organ donor. I still stand by my actions and believe I did the right"
              + " thing, despite this information.");

  @FXML
  private void initialize() {
    // Initialize API configuration and chat requests
    ApiProxyConfig config;
    try {
      config = ApiProxyConfig.readConfig();
      GameStateContext.initializeChatRequests(config);
    } catch (ApiProxyException e) {
      e.printStackTrace();
      return;
    }
    // Bind timer display to the game state countdown
    lblTimer
        .textProperty()
        .bind(GameStateContext.CountdownTask.timeLeftProperty().asString("%d seconds left"));

    // Add initial context message if this is the first time in memory
    if (!GameStateContext.artificialDefendant.getHasVisitedMemory()) {
      ChatMessage startMemoryMessage =
          new ChatMessage(
              "assistant",
              "*Beep Boop* We are now in my memory on the day the transplant occurred. I have"
                  + " accessed my patient files from memory.");
      appendChatMessage(startMemoryMessage);
      GameStateContext.chatCompletionRequestArtificialDefendant.addMessage(startMemoryMessage);
      GameStateContext.artificialDefendant.setHasVisitedMemory(true);
    }

    // Ensure chat scrolls to bottom after all messages are displayed
    Platform.runLater(
        () -> {
          txtOutput.setScrollTop(Double.MAX_VALUE);
        });
    displayMessages();
  }

  @FXML
  private void onCheckInvalidDonor() {
    lblInvalidDonor.setVisible(true);
    lblPotentialDonor.setVisible(false);
    lblNoneSelected.setVisible(false);
    lblNotes.setVisible(false);
    btnNotes.setVisible(false);
  }

  @FXML
  private void onCheckValidDonor() {
    lblInvalidDonor.setVisible(false);
    lblPotentialDonor.setVisible(true);
    lblNoneSelected.setVisible(false);
    lblNotes.setVisible(false);
    btnNotes.setVisible(true);
  }

  /** This function handles the viewing of notes at appropriate times. */
  @FXML
  private void onViewNotes() {
    // Only do if they haven't used interactable yet
    if (!GameStateContext.artificialDefendant.getHasUsedInteractable()) {
      GameStateContext.artificialDefendant.setHasUsedInteractable(true);
      appendChatMessage(memoryMessage);
      GameStateContext.chatCompletionRequestArtificialDefendant.addMessage(memoryMessage);
    }
    // Toggle notes visibility and button text
    if (lblNotes.isVisible()) {
      lblNotes.setVisible(false);
      btnNotes.setText("View Notes");
    } else {
      lblNotes.setVisible(true);
      btnNotes.setText("Hide Notes");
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
  private void handleKeyReleased(KeyEvent event) {
    if (event.getCode() == KeyCode.ENTER) {
      onSendMessage(new ActionEvent());
      event.consume(); // Prevents adding a new line in the TextArea
    }
  }

  @FXML
  private void onSendMessage(ActionEvent event) {
    // Logic to send a message
    String message = txtInput.getText();
    if (!message.strip().isEmpty()) {
      appendChatMessage(new ChatMessage("user", message));
      ChatMessage chatMessage = new ChatMessage("user", txtInput.getText());
      txtInput.clear();
      // Mark that the character has been asked a question
      GameStateContext.artificialDefendant.setHasBeenAskedQuestion(true);
      if (GameStateContext.artificialWitness.getHasVisitedMemory()) {
        GameStateContext.chatCompletionRequestArtificialDefendant.addMessage(
            "system",
            "The context and memory of the AI witness was (you can refer to this if the user speaks"
                + " to you about it): "
                + GameStateContext.artificialWitness.getContext());
      }
      if (GameStateContext.humanWitness.getHasVisitedMemory()) {
        GameStateContext.chatCompletionRequestArtificialDefendant.addMessage(
            "system",
            "The context and memory of the human witness was (you can refer to this if the user"
                + " speaks to you about it): "
                + GameStateContext.humanWitness.getContext());
      }
      // Run GPT request in background thread to avoid blocking UI
      Thread gptThread =
          new Thread(
              () -> {
                try {
                  ChatMessage responseMessage =
                      GameStateContext.runGpt(
                          chatMessage,
                          GameStateContext.chatCompletionRequestArtificialDefendant,
                          "user");

                  // Update UI on JavaFX Application Thread
                  Platform.runLater(
                      () -> {
                        appendChatMessage(responseMessage);
                      });
                } catch (ApiProxyException e) {
                  Platform.runLater(
                      () -> {
                        throw new RuntimeException(e);
                      });
                }
              });
      gptThread.start();
    }
  }

  /**
   * Appends a chat message to the chat text area.
   *
   * @param msg the chat message to append
   */
  private void appendChatMessage(ChatMessage msg) {
    if (msg.getRole().equals("system")) {
      return; // Skip system messages
    }
    String roleDisplay =
        msg.getRole().equals("assistant")
            ? "AI Doctor"
            : msg.getRole().equals("user") ? "You" : msg.getRole();
    txtOutput.appendText(roleDisplay + ": " + msg.getContent() + "\n\n");
    txtOutput.setScrollTop(Double.MAX_VALUE); // Auto-scroll to the bottom
  }

  /** Displays all messages from the chat history in the text area. */
  private void displayMessages() {
    txtOutput.clear();
    for (ChatMessage msg :
        GameStateContext.chatCompletionRequestArtificialDefendant.getMessages()) {
      appendChatMessage(msg);
    }
    txtOutput.setScrollTop(Double.MAX_VALUE);
  }
}
