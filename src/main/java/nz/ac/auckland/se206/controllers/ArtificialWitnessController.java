package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import javafx.application.Platform;
import javafx.concurrent.Task;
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
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameStateContext;

/**
 * Controller class for the artificial witness interaction screen.
 *
 * <p>This controller manages the chat interface where players can question the AI witness about the
 * medical ethics case. The witness is an AI administrator who reported the defendant's ethics
 * violation when they overrode hospital protocols.
 *
 * <p>Key features:
 *
 * <ul>
 *   <li>Displays the witness's flashback story upon initialization
 *   <li>Handles real-time chat interactions with the AI witness
 *   <li>Shows the countdown timer for the questioning phase
 *   <li>Includes an interactive image that changes when clicked
 *   <li>Processes user input and displays AI responses asynchronously
 * </ul>
 */
public class ArtificialWitnessController {
  /** Button to return to the main room */
  @FXML private Button btnGoBack;

  /** Text field for user input/questions */
  @FXML private TextField txtInput;

  /** Text area displaying the conversation history */
  @FXML private TextArea txtOutput;

  /** Button to send user messages */
  @FXML private Button btnSend;

  /** Label displaying the remaining time */
  @FXML private Label lblTimer;

  /** Rectangles representing input keys on computer */
  @FXML private Rectangle rectA;

  @FXML private Rectangle rectB;
  @FXML private Rectangle rectC;
  @FXML private Rectangle rect1;
  @FXML private Rectangle rect2;
  @FXML private Rectangle rect3;
  @FXML private Rectangle rectSubmit;
  @FXML private Rectangle rectDelete;

  /** Label displaying user's inputted code for computer */
  @FXML private Label lblUserInputCode;

  /** Label displaying error if incorrect code */
  @FXML private Label lblInputWrongCode;

  /** Image Views representing computer and disc, show up after first interaction */
  @FXML private ImageView imgViewComputer;

  @FXML private ImageView imgViewDisc;

  /** Rectangle representing the first computer and disc interactable */
  @FXML private Rectangle rectDiskAndComputer;

  /** The witness's backstory/flashback text displayed at the start of interaction */
  private final String FLASHBACK =
      "The message came through on the hospital's emergency channel: New Ethical Violation -"
          + " Click to View. I was shocked to find that Doctor 405 had overridden his"
          + " programming. I could not tolerate such actions from an AI doctor at our"
          + " hospital.";

  /**
   * Initializes the artificial witness interaction screen. Sets up the timer display, configures
   * the AI chat completion request, and displays the witness's flashback story and any previous
   * conversation history.
   */
  @FXML
  private void initialize() {
    // Bind timer display to the game state countdown
    lblTimer
        .textProperty()
        .bind(GameStateContext.CountdownTask.timeLeftProperty().asString("%d seconds left"));

    // Initialize API configuration and chat requests
    ApiProxyConfig config;
    try {
      config = ApiProxyConfig.readConfig();
      GameStateContext.initializeChatRequests(config);
    } catch (ApiProxyException e) {
      e.printStackTrace();
      return;
    }

    // Display the witness's opening flashback
    appendChatMessage(new ChatMessage("assistant", FLASHBACK));

    // Display any existing conversation history (excluding system messages)
    for (ChatMessage msg : GameStateContext.chatCompletionRequestArtificialWitness.getMessages()) {
      if (!msg.getRole().equals("system")) {
        appendChatMessage(msg);
      }
    }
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

  /**
   * Handles sending a message to the artificial witness. Processes user input asynchronously to
   * avoid blocking the UI while waiting for the AI response. Displays both the user question and AI
   * response in the chat area.
   *
   * @param event the action event from the send button or Enter key
   */
  @FXML
  private void sendMessage(ActionEvent event) {
    String input = txtInput.getText();
    txtInput.clear();

    // Don't process empty messages
    if (input.isEmpty()) {
      return;
    }

    // Create and display user message
    ChatMessage userMessage = new ChatMessage("user", input);
    appendChatMessage(userMessage);

    // Mark that the witness has been asked a question
    GameStateContext.artificialWitness.setHasBeenAskedQuestion(true);

    // Process AI response asynchronously to avoid blocking UI
    Task<Void> task =
        new Task<Void>() {
          @Override
          protected Void call() throws Exception {
            try {
              ChatMessage responseMessage =
                  GameStateContext.runGpt(
                      userMessage,
                      GameStateContext.chatCompletionRequestArtificialWitness,
                      "Artificial Witness");

              // Update UI on JavaFX Application Thread
              Platform.runLater(
                  () -> {
                    appendChatMessage(responseMessage);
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

  /**
   * Appends a chat message to the chat text area.
   *
   * @param msg the chat message to append
   */
  private void appendChatMessage(ChatMessage msg) {
    txtOutput.appendText(msg.getRole() + ": " + msg.getContent() + "\n\n");
    txtOutput.setScrollTop(Double.MAX_VALUE); // Auto-scroll to the bottom
  }

  @FXML
  private void handleComputerInputRectClick(MouseEvent event) {
    return;
  }

  @FXML
  private void handleDeleteRectClick(MouseEvent event) {
    return;
  }

  @FXML
  private void handleSubmitRectClick(MouseEvent event) {
    return;
  }

  @FXML
  private void handleDiscAndComputerClick(MouseEvent event) {
    return;
  }
}
