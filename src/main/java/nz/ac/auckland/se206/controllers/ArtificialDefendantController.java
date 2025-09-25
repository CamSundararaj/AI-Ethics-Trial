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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameStateContext;

/**
 * Controller class for the artificial defendant interaction screen.
 *
 * <p>This controller manages the chat interface where players can question the AI defendant about
 * the medical ethics case. The defendant is an AI doctor who made the controversial decision to
 * override ethics programming to save a patient's life.
 *
 * <p>Key features:
 *
 * <ul>
 *   <li>Displays the defendant's flashback story upon initialization
 *   <li>Handles real-time chat interactions with the AI defendant
 *   <li>Shows the countdown timer for the questioning phase
 *   <li>Processes user input and displays AI responses asynchronously
 * </ul>
 */
public class ArtificialDefendantController {
  /** Screen rectangle for visual presentation */
  @FXML private Rectangle rectScreen;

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

  @FXML private Button btnNextSlide;

  @FXML private ImageView imgBox;

  /** The defendant's backstory/flashback text displayed at the start of interaction */
  private final String FLASHBACK =
      "I saw the screen - a 1% chance of survival, and no organ donors available. I had to make a"
          + " choice. Override the ethics module and save the patient, or follow the rules and let"
          + " them die. I chose to save them, but now I'm on trial for it. I believe I made the"
          + " right call.";

  private final Image nextSlideImage = new Image("file:src/main/resources/images/doctorflash2.png");

  /**
   * Initializes the artificial defendant interaction screen. Sets up the timer display, configures
   * the AI chat completion request, and displays the defendant's flashback story and any previous
   * conversation history.
   */
  @FXML
  private void initialize() {
    // Bind timer display to the game state countdown
    lblTimer
        .textProperty()
        .bind(
            GameStateContext.CountdownTask.timeLeftProperty()
                .asString(
                    "%d seconds left"));
    // Initialize API configuration and chat requests
    ApiProxyConfig config;
    try {
      config = ApiProxyConfig.readConfig();
      GameStateContext.initializeChatRequests(config);
    } catch (ApiProxyException e) {
      e.printStackTrace();
      return;
    }

    // Display the defendant's opening flashback
    // appendChatMessage(new ChatMessage("assistant", FLASHBACK));

    // Display any existing conversation history (excluding system messages)
    for (ChatMessage msg :
        GameStateContext.chatCompletionRequestArtificialDefendant.getMessages()) {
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
    System.out.println(getClass());
    Parent root = loader.load();

    // Get the current stage and set the scene back to room
    Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
    stage.setScene(new Scene(root));
    stage.show();
  }

  /**
   * Handles sending a message to the artificial defendant. Processes user input asynchronously to
   * avoid blocking the UI while waiting for the AI response. Displays both the user question and AI
   * response in the chat area.
   *
   * @param event the action event from the send button or Enter key
   */
  @FXML
  private void sendMessage(ActionEvent event) {
    String input = txtInput.getText();

    // Don't process empty messages
    if (input.isEmpty()) {
      return;
    }

    // Create and display user message
    ChatMessage userMessage = new ChatMessage("user", input);
    appendChatMessage(userMessage);
    txtInput.clear();

    // Mark that the defendant has been asked a question
    GameStateContext.artificialDefendant.setHasBeenAskedQuestion(true);

    // Process AI response asynchronously to avoid blocking UI
    Task<Void> task =
        new Task<Void>() {
          @Override
          protected Void call() throws Exception {
            try {
              ChatMessage responseMessage =
                  GameStateContext.runGpt(
                      userMessage,
                      GameStateContext.chatCompletionRequestArtificialDefendant,
                      "Artificial Defendant");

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

  @FXML
  private void nextSlide(ActionEvent event) {
    imgBox.setImage(nextSlideImage);
    btnNextSlide.setDisable(true);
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
}
