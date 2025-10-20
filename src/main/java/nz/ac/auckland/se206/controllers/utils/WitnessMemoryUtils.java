package nz.ac.auckland.se206.controllers.utils;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.se206.GameCharacter;

/**
 * Utility class to eliminate code duplication between witness memory controllers. Contains common
 * functionality for handling user input and message processing.
 */
public class WitnessMemoryUtils {

  /**
   * Common logic for handling key press events in witness memory controllers.
   *
   * @param event the key event
   * @param onSendMessageCallback callback to execute when Enter is pressed
   */
  public static void handleKeyPressed(KeyEvent event, Runnable onSendMessageCallback) {
    event.consume(); // Prevents adding a new line in the TextArea
    if (event.getCode() == KeyCode.ENTER) {
      onSendMessageCallback.run();
    }
  }

  /**
   * Common logic for processing user input in witness memory controllers.
   *
   * @param inputText the user input text
   * @param witness the witness character to update
   * @param appendMessageCallback callback to append the user message to chat
   * @param processAICallback callback to process AI response
   * @return the created ChatMessage or null if input was empty
   */
  public static ChatMessage processUserInput(
      String inputText,
      GameCharacter witness,
      java.util.function.Consumer<ChatMessage> appendMessageCallback,
      java.util.function.Consumer<ChatMessage> processAiCallback) {

    // Don't process empty messages
    if (inputText.strip().isEmpty()) {
      return null;
    }

    // Create and display user message
    ChatMessage userMessage = new ChatMessage("user", inputText);
    appendMessageCallback.accept(userMessage);

    // Mark that the witness has been asked a question
    if (!witness.getHasBeenAskedQuestion()) {
      witness.setHasBeenAskedQuestion(true);
    }
    witness.setHasBeenAskedQuestion(true);

    // Process AI response
    processAiCallback.accept(userMessage);

    return userMessage;
  }
}
