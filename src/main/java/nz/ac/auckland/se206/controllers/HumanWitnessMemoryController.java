package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameStateContext;

/**
 * Controller class for the human witness memory interaction screen.
 *
 * <p>This controller manages the memory space where players can explore the human witness's memory
 * of the medical ethics case. This memory represents a physical/virtual space where the player can
 * discover hidden text messages that reveal the deceased patient actually wanted to be an organ
 * donor, contradicting the witness's public stance.
 *
 * <p>Key features:
 *
 * <ul>
 *   <li>Provides an interactive memory environment with a text message interactable
 *   <li>Handles real-time chat interactions with the AI-powered human witness
 *   <li>Shows the countdown timer for the questioning phase
 *   <li>Tracks whether the player has interacted with the hidden messages
 *   <li>The witness AI is contextually aware of player interactions with the interactable
 * </ul>
 */
public class HumanWitnessMemoryController {

  /** Button to return to the main room. */
  @FXML private Button btnGoBack;

  /** Text field for user input/questions. */
  @FXML private TextArea txtInput;

  /** Text area displaying the conversation history. */
  @FXML private TextArea txtOutput;

  /** Button to send user messages. */
  @FXML private Button btnSend;

  /** Label displaying the remaining time. */
  @FXML private Label lblTimer;

  /** Phone unlock interface elements. */
  @FXML private TextField txtPhoneCode;

  @FXML private Button btnUnlock;
  @FXML private Label lblPhonePrompt;
  @FXML private Label lblPhoneError;

  /** Text area to display the revealed text messages. */
  @FXML private TextArea txtMessages;

  /** Header label for the message box. */
  @FXML private Label messageHeader;

  /** Rectangle background for the message box. */
  @FXML private javafx.scene.shape.Rectangle messageBox;

  /**
   * Initializes the human witness memory interaction screen. Sets up the timer display, configures
   * the AI chat completion request, displays any previous conversation history, and sets up the
   * memory environment.
   */
  @FXML
  private void initialize() {
    // Mark that we've visited the memory space
    if (!GameStateContext.humanWitness.getHasUsedInteractable()) {
      showPhoneInterface();
      hideMessages();
    } else {
      hidePhoneInterface();
      showMessages();
    }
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

    // Display any existing conversation history (excluding system messages)
    for (ChatMessage msg : GameStateContext.chatCompletionRequestHumanWitness.getMessages()) {
      if (!msg.getRole().equals("system")) {
        appendChatMessage(msg);
      }
    }

    // Add initial context message if this is the first time in memory
    if (!GameStateContext.humanWitness.getHasVisitedMemory()) {
      ChatMessage startMemoryMessage =
          new ChatMessage(
              "assistant",
              "You are now in my memory... this is where it all happened. I remember that day so"
                  + " clearly - the day I lost someone so dear to me. There might be things here"
                  + " that could help you understand what really occurred, but... some memories are"
                  + " too painful to share easily. I still can't believe that the accident happened"
                  + " on their birthday, 13/08.");
      appendChatMessage(startMemoryMessage);
      GameStateContext.chatCompletionRequestHumanWitness.addMessage(startMemoryMessage);
      GameStateContext.humanWitness.setHasVisitedMemory(true);
    }

    // Ensure chat scrolls to bottom after all messages are displayed
    Platform.runLater(
        () -> {
          txtOutput.setScrollTop(Double.MAX_VALUE);
        });

    // Set focus to phone code input if it's visible
    if (txtPhoneCode.isVisible()) {
      txtPhoneCode.requestFocus();

      // Add input filter to only allow digits and limit to 4 characters
      txtPhoneCode
          .textProperty()
          .addListener(
              (observable, oldValue, newValue) -> {
                if (!newValue.matches("\\d*")) {
                  txtPhoneCode.setText(newValue.replaceAll("[^\\d]", ""));
                }
                if (newValue.length() > 4) {
                  txtPhoneCode.setText(newValue.substring(0, 4));
                }
                // Clear error message when user starts typing
                if (lblPhoneError.isVisible() && !newValue.isEmpty()) {
                  lblPhoneError.setVisible(false);
                }
              });
    }
  }

  /** Shows the phone unlock interface elements. */
  private void showPhoneInterface() {
    txtPhoneCode.setVisible(true);
    btnUnlock.setVisible(true);
    lblPhonePrompt.setVisible(true);
    lblPhoneError.setVisible(false);
    txtPhoneCode.clear();
    txtPhoneCode.requestFocus();
  }

  /** Hides the phone unlock interface elements. */
  private void hidePhoneInterface() {
    txtPhoneCode.setVisible(false);
    btnUnlock.setVisible(false);
    lblPhonePrompt.setVisible(false);
    lblPhoneError.setVisible(false);
  }

  /** Shows the text messages and message container. */
  private void showMessages() {
    // Show the message container and text area
    txtMessages.setVisible(true);
    messageBox.setVisible(true);
    messageHeader.setVisible(true);
    // Populate with the hidden messages
    txtMessages.setText(
        "Message to Dr. Smith: \"I've been thinking about what we discussed. I want to register"
            + " as an organ donor.\"\n\n"
            + "Message to Family: \"If anything happens to me, I want to help others. Please"
            + " don't let my organs go to waste.\"\n\n"
            + "Draft Message (Unsent): \"I know I told you all I didn't want to donate, but I've"
            + " changed my mind. These organs could save lives.\"");
  }

  /** Hides the text messages and message container. */
  private void hideMessages() {
    txtMessages.setVisible(false);
    messageBox.setVisible(false);
    messageHeader.setVisible(false);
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
    GameStateContext.moveToRoom("room");
  }

  /**
   * Handles phone unlock attempt. Accepts any 4-digit code to unlock the phone and reveal hidden
   * messages that show the deceased patient actually wanted to be an organ donor, providing crucial
   * evidence for the trial.
   *
   * @param event the action event from the unlock button or Enter key
   */
  @FXML
  private void onUnlockPhone(ActionEvent event) {
    if (!GameStateContext.humanWitness.getHasUsedInteractable()) {
      String code = txtPhoneCode.getText().trim();

      // Check if code is 4 digits
      if (code.length() != 4 || !code.matches("\\d{4}")) {
        lblPhoneError.setText("Please enter a 4-digit code");
        lblPhoneError.setVisible(true);
        txtPhoneCode.clear();
        txtPhoneCode.requestFocus();
        return;
      }

      // Check if the code is correct (must be 1308 - the birthday date 13th of August)
      if (!code.equals("1308")) {
        lblPhoneError.setText("Incorrect code. Try again.");
        lblPhoneError.setVisible(true);
        txtPhoneCode.clear();
        txtPhoneCode.requestFocus();
        return;
      }

      // Correct code entered - phone unlocked!
      GameStateContext.humanWitness.setHasUsedInteractable(true);

      // Hide phone interface and show messages
      hidePhoneInterface();
      showMessages();

      ChatMessage unlockMessageOne =
          new ChatMessage(
              "system",
              "You successfully unlocked the phone with code "
                  + code
                  + " and discovered hidden text messages revealing the patient wanted to become an"
                  + " organ donor.");
      // Add a system message about the discovery
      appendChatMessage(unlockMessageOne);
      GameStateContext.chatCompletionRequestHumanWitness.addMessage(unlockMessageOne);
      // The witness reacts to the discovery
      ChatMessage unlockMessageTwo =
          new ChatMessage(
              "assistant",
              "Oh no... you found those messages on his phone. I... I didn't want anyone to see"
                  + " them. He changed his mind about organ donation at the last minute, but I"
                  + " couldn't bear the thought of losing him completely. I hid this from everyone"
                  + " because I thought it would dishonor his original wishes.");

      appendChatMessage(unlockMessageTwo);
      GameStateContext.chatCompletionRequestHumanWitness.addMessage(unlockMessageTwo);
    }
  }

  /**
   * Handles sending a message to the human witness. Processes user input asynchronously to avoid
   * blocking the UI while waiting for the AI response. The witness is aware of whether the player
   * has discovered the hidden messages and will respond accordingly.
   *
   * @param event the action event from the send button or Enter key
   */
  @FXML
  private void onSendMessage(ActionEvent event) {
    String input = txtInput.getText();
    txtInput.clear();

    // Don't process empty messages
    if (input.strip().isEmpty()) {
      return;
    }

    // Create and display user message
    ChatMessage userMessage = new ChatMessage("user", input);
    appendChatMessage(userMessage);

    // Mark that the witness has been asked a question
    if (!GameStateContext.humanWitness.getHasBeenAskedQuestion()) {
      GameStateContext.humanWitness.setHasBeenAskedQuestion(true);
    }
    GameStateContext.humanWitness.setHasBeenAskedQuestion(true);

    // Process AI response asynchronously to avoid blocking UI
    Task<Void> task =
        new Task<Void>() {
          @Override
          protected Void call() throws Exception {
            try {
              // Add context about interactable state and content for the AI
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
              if (GameStateContext.artificialWitness.getHasVisitedMemory()) {
                contextMessage +=
                    "The context and memory of the AI witness was (you can refer to this if the"
                        + " user speaks to you about it): "
                        + GameStateContext.artificialWitness.getContext();
              }
              if (GameStateContext.artificialDefendant.getHasVisitedMemory()) {
                contextMessage +=
                    "The context and memory of the AI defendant was (you can refer to this if the"
                        + " user speaks to you about it): "
                        + GameStateContext.artificialDefendant.getContext();
              }
              ChatMessage contextMsg =
                  new ChatMessage(
                      "system",
                      "Memory context: You are the human witness in your own memory space, reliving"
                          + " the day of the incident. IMPORTANT: You are a family member (spouse,"
                          + " parent, child, or sibling) of the deceased patient whose organs were"
                          + " taken. "
                          + contextMessage
                          + " As their family member, your emotions are complex - you're grieving"
                          + " their loss while grappling with this secret about their final wishes."
                          + " You feel protective of their memory and conflicted about what"
                          + " happened. If the evidence hasn't been discovered yet, you must be"
                          + " careful not to reveal specifics about what you're hiding - be"
                          + " evasive, defensive, and show guilt without giving away the details."
                          + " Only after the evidence is found can you discuss the specific"
                          + " contents. Answer questions about the memory and the incident, but"
                          + " protect your secret until it's uncovered.");

              // Add conversation history context
              StringBuilder conversationHistory = new StringBuilder();
              conversationHistory.append("Recent conversation in this memory space:\n");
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

              // Store structured context for future use (consistent with regular controller)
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
                    txtOutput.setScrollTop(Double.MAX_VALUE); // Auto-scroll to the bottom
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
  private void handleKeyReleased(KeyEvent event) {
    if (event.getCode() == KeyCode.ENTER) {
      onSendMessage(new ActionEvent());
      event.consume(); // Prevents adding a new line in the TextArea
    }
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
