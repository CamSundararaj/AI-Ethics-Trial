package nz.ac.auckland.se206.controllers;

import java.io.IOException;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Rectangle;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameStateContext;
import nz.ac.auckland.se206.controllers.utils.WitnessMemoryUtils;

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
public class ArtificialWitnessMemoryController {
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

  /** Rectangles representing input keys on computer. */
  @FXML private Rectangle rectA;

  @FXML private Rectangle rectB;
  @FXML private Rectangle rectC;
  @FXML private Rectangle rect1;
  @FXML private Rectangle rect2;
  @FXML private Rectangle rect3;
  @FXML private Rectangle rectSubmit;
  @FXML private Rectangle rectDelete;

  /** Label displaying user's inputted code for computer. */
  @FXML private Label lblUserInputCode;

  /** Label displaying error if incorrect code. */
  @FXML private Label lblInputWrongCode;

  /** Label identifying the module disk. * */
  @FXML private Label lblModuleDisc;

  /** Image Views representing computer and disc, show up after first interaction. */
  @FXML private ImageView imgViewComputer;

  @FXML private ImageView imgViewDisc;

  /** Rectangle representing the first computer and disc interactable. */
  @FXML private Rectangle rectDiskAndComputer;

  // Image for pre finding code
  private Image inputCodeComputerImg =
      new Image(
          getClass().getResource("/images/aiwitnessmemoryinputcomputer.png").toExternalForm());

  // Image for after finding code
  private Image finishedComputerImg =
      new Image(
          getClass().getResource("/images/aiwitnessmemoryfinishedcomputer.png").toExternalForm());

  /**
   * Initializes the ai witness memory interaction screen. Sets up the timer display, configures the
   * AI chat completion request, displays any previous conversation history, and sets up the memory
   * environment.
   */
  @FXML
  private void initialize() {
    // Mark that we've visited the memory space
    if (!GameStateContext.artificialWitness.getHasUsedInteractable()) {
      hideDiscAndComputer();
    } else {
      showFinalComputer();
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
    // Ensure chat scrolls to bottom after all messages are displayed
    Platform.runLater(
        () -> {
          txtOutput.setScrollTop(Double.MAX_VALUE);
        });
    // Display any existing conversation history (excluding system messages)
    for (ChatMessage msg : GameStateContext.chatCompletionRequestArtificialWitness.getMessages()) {
      if (!msg.getRole().equals("system")) {
        appendChatMessage(msg);
      }
    }

    // Add initial context message if this is the first time in memory
    if (!GameStateContext.artificialWitness.getHasVisitedMemory()) {
      ChatMessage startMemoryMessage =
          new ChatMessage(
              "assistant",
              "*beep boop* We are now viewing my (The AI Witness's) long-term memory files... This"
                  + " is the operating theatre where the organs were transplanted. The room has"
                  + " been mostly cleared up after the surgery and few items remain. This event was"
                  + " placed in my long-term storage files, and many parts I cannot recollect"
                  + " exactly from subconscious storage.");
      appendChatMessage(startMemoryMessage);
      GameStateContext.chatCompletionRequestArtificialWitness.addMessage(startMemoryMessage);
      GameStateContext.artificialWitness.setHasVisitedMemory(true);
    }
  }

  /** Shows the phone unlock interface elements. */
  private void hideDiscAndComputer() {
    hideAllComputerSearchElements();

    // Do not show computer search pictures
    imgViewComputer.setImage(inputCodeComputerImg);
    imgViewComputer.setVisible(false);
    imgViewDisc.setVisible(false);

    // Show the initial interactable photo
    rectDiskAndComputer.setVisible(true);
    lblUserInputCode.setVisible(true);
    lblModuleDisc.setVisible(false);
  }

  /** Hides the phone unlock interface elements. */
  private void showFinalComputer() {
    // Hide all computer search elements
    hideAllComputerSearchElements();

    // Show computer search pictures
    imgViewComputer.setImage(finishedComputerImg);
    imgViewComputer.setVisible(true);
    imgViewDisc.setVisible(true);

    // Hide the initial interactable rect
    rectDiskAndComputer.setVisible(false);
    lblUserInputCode.setVisible(false);
    lblModuleDisc.setVisible(true);
  }

  /** Hide all computer search interactable elements. */
  private void hideAllComputerSearchElements() {
    // Hide the computer search elements
    rectA.setVisible(false);
    rectB.setVisible(false);
    rectC.setVisible(false);
    rect1.setVisible(false);
    rect2.setVisible(false);
    rect3.setVisible(false);

    // Hide the submit and delete elements
    rectSubmit.setVisible(false);
    rectDelete.setVisible(false);

    // Hide the module disc label
    lblInputWrongCode.setVisible(false);
  }

  /**
   * Handles mouse clicks on rectangles representing computer input keys. Updates the user input
   * code label accordingly, limiting input to 4 characters.
   *
   * @param event the mouse event triggered by clicking a computer input rectangle
   * @throws IOException if there is an error loading the target FXML view
   */
  @FXML
  private void handleComputerInputRectClick(MouseEvent event) {
    Rectangle clickedRectangle = (Rectangle) event.getSource();
    String rectangleId = clickedRectangle.getId();
    String inputDigit = rectangleId.substring(rectangleId.length() - 1); // Get last character

    if (lblUserInputCode.getText().length() >= 4) {
      return; // Limit to 4 characters
    }

    lblUserInputCode.setText(lblUserInputCode.getText() + inputDigit);
    lblInputWrongCode.setVisible(false);
  }

  /**
   * Handles mouse clicks on the delete rectangle to remove the last character from the user input
   * code label.
   *
   * @param event the mouse event triggered by clicking the delete rectangle
   */
  @FXML
  private void handleDeleteRectClick(MouseEvent event) {
    String userInputCode = lblUserInputCode.getText();
    if (userInputCode != null && userInputCode.length() > 0) {
      lblUserInputCode.setText(userInputCode.substring(0, userInputCode.length() - 1));
    }
    lblInputWrongCode.setVisible(false);
  }

  /**
   * Handles mouse clicks on the submit rectangle to check the entered code. If the code is correct,
   * updates the game state to reflect that the interactable has been used and displays the final
   * computer interface.
   *
   * @param event the mouse event triggered by clicking the submit rectangle
   */
  @FXML
  private void handleSubmitRectClick(MouseEvent event) {
    if (lblUserInputCode.getText().equals("C3B2")) {
      GameStateContext.artificialWitness.setHasUsedInteractable(true);
      showFinalComputer();

      ChatMessage lastInteractableMessage =
          new ChatMessage(
              "assistant",
              "*beep boop* That’s right! I found Dr. 405’s ethics module had been removed. After"
                  + " moving this memory to long-term storage, I forgot I had found this.");
      appendChatMessage(lastInteractableMessage);
      GameStateContext.chatCompletionRequestArtificialWitness.addMessage(lastInteractableMessage);

      lblInputWrongCode.setVisible(false);
    } else {
      lblInputWrongCode.setVisible(true); // Show user input was incorrect
      lblUserInputCode.setText(""); // Clear input for retry
    }
  }

  /**
   * Handles mouse clicks on the disc and computer rectangle to reveal the computer interface.
   *
   * @param event The mouse clicking the area event in java fx triggering this method.
   */
  @FXML
  private void handleDiscAndComputerClick(MouseEvent event) {
    // Show the computer and disc interface
    rectDiskAndComputer.setVisible(false);

    // Show the computer search pictures
    imgViewComputer.setVisible(true);
    imgViewComputer.setImage(inputCodeComputerImg);
    imgViewDisc.setVisible(true);
    // Show the computer search elements
    rectA.setVisible(true);
    rectB.setVisible(true);
    rectC.setVisible(true);
    rect1.setVisible(true);
    rect2.setVisible(true);
    rect3.setVisible(true);
    // Show the submit and delete elements
    rectSubmit.setVisible(true);
    rectDelete.setVisible(true);
    lblModuleDisc.setVisible(true);

    // Show the message container and text area
    ChatMessage startComputerSearchMessage =
        new ChatMessage(
            "assistant",
            "*beep boop* Why would any AI remove their module discs? Without it, they could be"
                + " missing a key function. We would have to use a hospital computer to search more"
                + " detail about this.");
    appendChatMessage(startComputerSearchMessage);
    GameStateContext.chatCompletionRequestArtificialWitness.addMessage(startComputerSearchMessage);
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
  private void handleKeyPressed(KeyEvent event) {
    WitnessMemoryUtils.handleKeyPressed(event, () -> onSendMessage(new ActionEvent()));
  }

  /**
   * Handles sending a message to the human witness. Processes user input asynchronously to avoid
   * blocking the UI while waiting for the AI response. The witness is aware of whether the player
   * has discovered the hidden messages and will respond accordingly.
   *
   * @param event the action event from the send button or Enter key.
   */
  @FXML
  private void onSendMessage(ActionEvent event) {
    // Get the user's input text from the input field
    String input = txtInput.getText();
    // Clear the input field for the next message
    txtInput.clear();

    // Process the user input through the witness memory utility system
    // Pass the input, artificial witness context, chat display callback, and AI response handler
    WitnessMemoryUtils.processUserInput(
        input,
        GameStateContext.artificialWitness,
        this::appendChatMessage, // Callback to display messages in the chat
        (msg) -> processAiResponse(msg, input)); // Lambda to handle AI response processing
  }

  private void processAiResponse(ChatMessage userMessage, String originalInput) {
    // Process AI response asynchronously to avoid blocking UI
    Task<Void> task =
        new Task<Void>() {
          @Override
          protected Void call() throws Exception {
            try {
              // Add context about interactable state and content for the AI
              String contextMessage;
              if (GameStateContext.artificialWitness.getHasUsedInteractable()) {
                contextMessage =
                    "The player has discovered the hidden missing ethics module disc from the"
                        + " doctor (Dr. 405). Inside your memory you had this information and the"
                        + " player discovered it by searching your long term storage. The doctor"
                        + " must have removed his own ethical and moral subroutines before"
                        + " performing the surgery! This disc is proof the doctor was not thinking"
                        + " morally when he took the organs.";
              } else {
                contextMessage =
                    "The player has NOT yet discovered any hidden module discs. You (the hospital"
                        + " ethics chairperson) have more information in your long term storage"
                        + " that could prove useful in determining if the doctor acted ethically or"
                        + " not, but you MUST NOT reveal any specific details about this extra"
                        + " memory you can't quite access because it's in long-term storage."
                        + " Anything about evidence, ethical module disks, or what the doctor did"
                        + " with his ethical module disc is not relevant until the player finds the"
                        + " disc themselves. As the hospital ethics chairperson, you are ensuring"
                        + " that all decisions within the hospital are made with the utmost care"
                        + " and consideration for ethical implications. You should try to be"
                        + " helpful, when pressed about details. Act unknowing and like you really"
                        + " cannot remember every detail in long term storage because it's like a"
                        + " subconscious, but DO NOT reveal what you're hiding. Emphasise that"
                        + " long-term storage memories are not readily available and it takes time"
                        + " to access all the particulars";
              }
              if (GameStateContext.humanWitness.getHasVisitedMemory()) {
                contextMessage +=
                    "The context and memory of the Human witness was (you can refer to this if the"
                        + " user speaks to you about it):"
                        + GameStateContext.humanWitness.getContext();
              }
              if (GameStateContext.artificialDefendant.getHasVisitedMemory()) {
                contextMessage +=
                    "The context and memory of the AI defendant was (you can refer to this if the"
                        + " user speaks to you about it): user speaks to you about it:: "
                        + GameStateContext.artificialDefendant.getContext();
              }

              ChatMessage contextMsg =
                  new ChatMessage(
                      "system",
                      "Memory context: You are the AI witness in your own memory space (the"
                          + " long-term memory storage of your AI brain), reliving the day of the"
                          + " incident after the transplant had occured. IMPORTANT: You are the"
                          + " hospital ethics chairperson and care that all decisions from doctors"
                          + " within the hospital were ethical and moral. "
                          + contextMessage
                          + " As the AI witness hospital ethics member, your emotions are robotic -"
                          + " you're suspicious the doctor did not follow ethical protocol. If the"
                          + " evidence hasn't been discovered yet, you must be careful not to"
                          + " reveal specifics about what may be in your long-term memory - don't"
                          + " give away details but your long-term memory might have more"
                          + " information stored. Only after the evidence is found can you"
                          + " discuss the specific contents. Answer questions about the memory and"
                          + " the incident, but protect your secret until it's uncovered.");

              // Add conversation history context
              StringBuilder conversationHistory = new StringBuilder();
              conversationHistory.append("Recent conversation in this memory space:\n");
              // Load through all previous messages to give context
              for (ChatMessage msg :
                  GameStateContext.chatCompletionRequestArtificialWitness.getMessages()) {
                if (!msg.getRole().equals("system")
                    && msg.getContent().length() < 500) { // Avoid very long messages
                  String roleDisplay =
                      msg.getRole().equals("assistant") ? "Artificial Witness" : "Player";
                  conversationHistory
                      .append(roleDisplay)
                      .append(": ")
                      .append(msg.getContent())
                      .append("\n");
                }
              }

              // Pass history context through
              ChatMessage historyMsg =
                  new ChatMessage(
                      "system",
                      "Conversation context: "
                          + conversationHistory.toString()
                          + "\nUse this context to provide consistent and relevant responses.");

              // Add context temporarily (it will be included in the API call)
              GameStateContext.chatCompletionRequestArtificialWitness.addMessage(contextMsg);
              GameStateContext.chatCompletionRequestArtificialWitness.addMessage(historyMsg);

              ChatMessage responseMessage =
                  GameStateContext.runGpt(
                      userMessage,
                      GameStateContext.chatCompletionRequestArtificialWitness,
                      "Artificial Witness");

              // Store structured context for future use (consistent with regular controller)
              String structuredContext =
                  contextMessage
                      + "\nLast conversation:\nPlayer: "
                      + originalInput
                      + "\nArtificial Witness: "
                      + responseMessage.getContent();
              GameStateContext.artificialWitness.setContext(structuredContext);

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

  /**
   * Appends a chat message to the chat text area.
   *
   * @param msg the chat message to append
   */
  private void appendChatMessage(ChatMessage msg) {
    String roleDisplay =
        msg.getRole().equals("assistant")
            ? "Artificial Witness"
            : msg.getRole().equals("system") ? "System" : "You";
    txtOutput.appendText(roleDisplay + ": " + msg.getContent() + "\n\n");
    txtOutput.setScrollTop(Double.MAX_VALUE); // Auto-scroll to the bottom
  }
}
