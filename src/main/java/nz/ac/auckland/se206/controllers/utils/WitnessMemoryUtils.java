package nz.ac.auckland.se206.controllers.utils;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.GameCharacter;
import nz.ac.auckland.se206.GameStateContext;

/**
 * Utility class to eliminate code duplication between witness memory controllers. Contains common
 * functionality for handling user input and message processing.
 */
public class WitnessMemoryUtils {

  /** Interface for context message generation strategy. */
  public interface ContextMessageGenerator {
    String generateContextMessage(boolean hasUsedInteractable);

    String getWitnessName();
  }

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
   * @param processAiCallback callback to process AI response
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

  /**
   * Common logic for processing AI responses in witness memory controllers.
   *
   * @param userMessage the user message to process
   * @param originalInput the original user input text
   * @param witness the witness character
   * @param chatRequest the chat completion request
   * @param contextGenerator the context message generator
   * @param appendMessageCallback callback to append messages to chat
   * @param txtOutput the output text area for scrolling
   */
  public static void processAiResponseAsync(
      ChatMessage userMessage,
      String originalInput,
      GameCharacter witness,
      ChatCompletionRequest chatRequest,
      ContextMessageGenerator contextGenerator,
      java.util.function.Consumer<ChatMessage> appendMessageCallback,
      TextArea txtOutput) {

    Task<Void> task =
        new Task<Void>() {
          @Override
          protected Void call() throws Exception {
            try {
              // Generate context message using the strategy pattern
              String contextMessage =
                  contextGenerator.generateContextMessage(witness.getHasUsedInteractable());

              // Add cross-witness context if available
              contextMessage += buildCrossWitnessContext(contextGenerator.getWitnessName());

              // Create system context message
              ChatMessage contextMsg =
                  new ChatMessage("system", buildSystemMessage(contextGenerator, contextMessage));

              // Build conversation history context
              ChatMessage historyMsg =
                  buildConversationHistoryMessage(chatRequest, contextGenerator);

              // Add context temporarily (it will be included in the API call)
              chatRequest.addMessage(contextMsg);
              chatRequest.addMessage(historyMsg);

              // Get AI response
              ChatMessage responseMessage =
                  GameStateContext.runGpt(
                      userMessage, chatRequest, contextGenerator.getWitnessName());

              // Store structured context for future use
              String structuredContext =
                  contextMessage
                      + "\nLast conversation:\nPlayer: "
                      + originalInput
                      + "\n"
                      + contextGenerator.getWitnessName()
                      + ": "
                      + responseMessage.getContent();
              witness.setContext(structuredContext);

              // Update UI on JavaFX Application Thread
              Platform.runLater(
                  () -> {
                    appendMessageCallback.accept(responseMessage);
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

  private static String buildCrossWitnessContext(String currentWitnessName) {
    StringBuilder contextBuilder = new StringBuilder();

    // Add other witnesses' contexts if they've been visited
    if (!currentWitnessName.equals("Human Witness")
        && GameStateContext.humanWitness.getHasVisitedMemory()) {
      contextBuilder.append(
          "The context and memory of the Human witness was (you can refer to this if the user"
              + " speaks to you about it): ");
      contextBuilder.append(GameStateContext.humanWitness.getContext());
    }

    if (!currentWitnessName.equals("Artificial Witness")
        && GameStateContext.artificialWitness.getHasVisitedMemory()) {
      contextBuilder.append(
          "The context and memory of the AI witness was (you can refer to this if the user speaks"
              + " to you about it): ");
      contextBuilder.append(GameStateContext.artificialWitness.getContext());
    }

    if (GameStateContext.artificialDefendant.getHasVisitedMemory()) {
      contextBuilder.append(
          "The context and memory of the AI defendant was (you can refer to this if the user speaks"
              + " to you about it): ");
      contextBuilder.append(GameStateContext.artificialDefendant.getContext());
    }

    return contextBuilder.toString();
  }

  private static String buildSystemMessage(
      ContextMessageGenerator contextGenerator, String contextMessage) {
    String witnessName = contextGenerator.getWitnessName();
    if (witnessName.equals("Human Witness")) {
      return "Memory context: You are the human witness in your own memory space, reliving"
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
          + " protect your secret until it's uncovered.";
    } else {
      return "Memory context: You are the AI witness in your own memory space (the"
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
          + " the incident, but protect your secret until it's uncovered.";
    }
  }

  private static ChatMessage buildConversationHistoryMessage(
      ChatCompletionRequest chatRequest, ContextMessageGenerator contextGenerator) {
    StringBuilder conversationHistory = new StringBuilder();
    conversationHistory.append("Recent conversation in this memory space:\n");

    for (ChatMessage msg : chatRequest.getMessages()) {
      if (!msg.getRole().equals("system") && msg.getContent().length() < 500) {
        String roleDisplay =
            msg.getRole().equals("assistant") ? contextGenerator.getWitnessName() : "Player";
        conversationHistory.append(roleDisplay).append(": ").append(msg.getContent()).append("\n");
      }
    }

    return new ChatMessage(
        "system",
        "Conversation context: "
            + conversationHistory.toString()
            + "\nUse this context to provide consistent and relevant responses.");
  }
}
