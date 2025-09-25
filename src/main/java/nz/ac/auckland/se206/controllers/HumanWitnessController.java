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
import javafx.stage.Stage;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.speech.TextToSpeech;

/**
 * Controller class for the human witness interaction screen.
 *
 * <p>This controller manages the chat interface where players can question the human witness about
 * the medical ethics case. The witness is the patient who was saved by the AI doctor's
 * controversial decision to override ethical programming.
 *
 * <p>Key features:
 *
 * <ul>
 *   <li>Automatically plays text-to-speech of the witness's opening statement
 *   <li>Handles real-time chat interactions with the AI-powered human witness
 *   <li>Shows the countdown timer for the questioning phase
 *   <li>Processes user input and displays AI responses asynchronously
 * </ul>
 *
 * <p>Note: This character uses text-to-speech to provide an audio dimension to the interaction,
 * making the human witness feel more lifelike compared to the AI characters.
 */
public class HumanWitnessController {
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

  private final Image nextSlideImage = new Image("file:src/main/resources/images/humanflash2.png");

  /**
   * Initializes the human witness interaction screen. Starts text-to-speech playback of the
   * witness's opening statement, sets up the timer display, configures the AI chat completion
   * request, and displays any previous conversation history.
   */
  @FXML
  private void initialize() {
    // Start text-to-speech for the human witness's opening statement
    Task<Void> speechTask =
        new Task<Void>() {
          @Override
          protected Void call() throws Exception {
            TextToSpeech.speak(
                "I thought I'd never see my family again. I'm still conflicted, but I'm glad that I"
                    + " got to see my family again. When everything went black - that was"
                    + " terrifying.");
            return null;
          }
        };
    Thread speechThread = new Thread(speechTask);
    speechThread.start();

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

    // Display any existing conversation history (excluding system messages)
    for (ChatMessage msg : GameStateContext.chatCompletionRequestHumanWitness.getMessages()) {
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
   * Handles sending a message to the human witness. Processes user input asynchronously to avoid
   * blocking the UI while waiting for the AI response. Displays both the user question and AI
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
    GameStateContext.humanWitness.setHasBeenAskedQuestion(true);

    // Process AI response asynchronously to avoid blocking UI
    Task<Void> task =
        new Task<Void>() {
          @Override
          protected Void call() throws Exception {
            try {
              // Add context about interactable state and content for the AI (consistent with memory
              // controller)
              String contextMessage;
              if (GameStateContext.humanWitness.getHasUsedInteractable()) {
                contextMessage =
                    "The player has discovered the hidden text messages revealing the patient"
                        + " wanted to donate organs. The messages found were:\n"
                        + "1. Message to Dr. Smith: 'I've been thinking about what we discussed. I"
                        + " want to register as an organ donor.'\n"
                        + "2. Message to Family: 'If anything happens to me, I want to help others."
                        + " Please don't let my organs go to waste.'\n"
                        + "3. Draft Message (Unsent): 'I know I told you all I didn't want to"
                        + " donate, but I've changed my mind. These organs could save lives.'\n"
                        + "The witness (you) had been hiding these messages and now feels exposed"
                        + " and conflicted about being caught. As a family member of the deceased,"
                        + " you feel betrayed that they changed their mind without telling you"
                        + " directly.";
              } else {
                contextMessage =
                    "The player has NOT yet discovered any hidden evidence or messages. You (the"
                        + " witness) are hiding a secret about the patient's true wishes regarding"
                        + " organ donation, but you MUST NOT reveal any specific details about text"
                        + " messages, phone contents, or what the patient actually wanted. As a"
                        + " family member of the deceased, you are deeply grieving and feel"
                        + " protective of their memory. You should be evasive, emotional, and"
                        + " defensive when pressed about details. Act guilty and like you're hiding"
                        + " something, but DO NOT reveal what you're hiding. You may hint that"
                        + " there's more to the story without giving specifics.";
              }

              ChatMessage contextMsg =
                  new ChatMessage(
                      "system",
                      "Regular room context: You are the human witness who has returned from the"
                          + " memory space. IMPORTANT: You are a family member (spouse, parent,"
                          + " child, or sibling) of the deceased patient whose organs were taken. "
                          + contextMessage
                          + " As their family member, your emotions are complex - you're grieving"
                          + " their loss while grappling with this secret about their final wishes."
                          + " You feel protective of their memory and conflicted about what"
                          + " happened. If the evidence hasn't been discovered yet, you must be"
                          + " careful not to reveal specifics about what you're hiding - be"
                          + " evasive, defensive, and show guilt without giving away the details."
                          + " Only after the evidence is found can you discuss the specific"
                          + " contents. Answer questions about your experience, but protect your"
                          + " secret until it's uncovered.");

              // Add conversation history context (shared between both controllers)
              StringBuilder conversationHistory = new StringBuilder();
              conversationHistory.append("Recent conversation history:\n");
              for (ChatMessage msg :
                  GameStateContext.chatCompletionRequestHumanWitness.getMessages()) {
                if (!msg.getRole().equals("system")
                    && msg.getContent().length() < 500) { // Avoid very long messages
                  String roleDisplay =
                      msg.getRole().equals("assistant") ? "Human Witness" : "Player";
                  conversationHistory
                      .append(roleDisplay)
                      .append(": ")
                      .append(msg.getContent())
                      .append("\n");
                }
              }

              ChatMessage historyMsg =
                  new ChatMessage(
                      "system",
                      "Conversation context: "
                          + conversationHistory.toString()
                          + "\nUse this context to provide consistent and relevant responses.");

              // Add context temporarily (it will be included in the API call)
              GameStateContext.chatCompletionRequestHumanWitness.addMessage(contextMsg);
              GameStateContext.chatCompletionRequestHumanWitness.addMessage(historyMsg);

              ChatMessage responseMessage =
                  GameStateContext.runGpt(
                      userMessage,
                      GameStateContext.chatCompletionRequestHumanWitness,
                      "Human Witness");

              // Store structured context for future use (consistent with memory controller)
              String structuredContext =
                  contextMessage
                      + "\nLast conversation:\nPlayer: "
                      + input
                      + "\nHuman Witness: "
                      + responseMessage.getContent();
              GameStateContext.humanWitness.setContext(structuredContext);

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
    String roleDisplay =
        msg.getRole().equals("assistant")
            ? "Human Witness"
            : msg.getRole().equals("system") ? "System" : "You";
    txtOutput.appendText(roleDisplay + ": " + msg.getContent() + "\n\n");
    txtOutput.setScrollTop(Double.MAX_VALUE); // Auto-scroll to the bottom
  }
}
