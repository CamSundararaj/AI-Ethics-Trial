package nz.ac.auckland.se206;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionRequest.Model;
import nz.ac.auckland.apiproxy.chat.openai.ChatCompletionResult;
import nz.ac.auckland.apiproxy.chat.openai.ChatMessage;
import nz.ac.auckland.apiproxy.chat.openai.Choice;
import nz.ac.auckland.apiproxy.config.ApiProxyConfig;
import nz.ac.auckland.apiproxy.exceptions.ApiProxyException;
import nz.ac.auckland.se206.prompts.PromptEngineering;

/**
 * Context class for managing the state of the game. This class serves as the central game state
 * manager for the trial simulation application, handling timer operations, game state transitions,
 * and AI chat completions for different witnesses and defendants.
 *
 * <p>The game has two main states:
 *
 * <ul>
 *   <li>GAME_STARTED: Initial questioning phase where players can interact with witnesses
 *   <li>GUESSING: Final phase where players must choose a verdict
 * </ul>
 *
 * <p>This class also manages the countdown timer that controls game progression and maintains
 * separate chat completion requests for each AI character in the trial.
 */
public class GameStateContext {

  /** Duration of the questioning phase in seconds */
  private static final Integer QUESTION_TIME = 300;

  /** Duration of the verdict selection phase in seconds */
  private static final Integer GUESSING_TIME = 60;

  /** Observable property tracking remaining time in current phase */
  private static IntegerProperty timeLeft =
      new SimpleIntegerProperty(QUESTION_TIME + GUESSING_TIME);

  /** Flag indicating whether the countdown timer is currently active */
  public static boolean timerRunning = false;

  /** The correct verdict for the current trial scenario */
  public static String correctVerdict = "Guilty";

  /** Chat completion request for the human witness character */
  public static ChatCompletionRequest chatCompletionRequestHumanWitness;

  /** Chat completion request for the artificial witness character */
  public static ChatCompletionRequest chatCompletionRequestArtificialWitness;

  /** Chat completion request for the artificial defendant character */
  public static ChatCompletionRequest chatCompletionRequestArtificialDefendant;

  /** Enumeration defining the possible states of the game. */
  public enum GameState {
    /** Initial state where players can question witnesses and gather evidence */
    GAME_STARTED,
    /** Final state where players must choose a verdict within the time limit */
    GUESSING,
    /** State indicating that a verdict has been given */
    VERDICT_GIVEN
  }

  public static GameCharacter artificialDefendant =
      new GameCharacter(
          Characters.ARTIFICIAL_DEFENDANT,
          new String[] {
            "file:src/main/resources/images/doctorflash1.png",
            "file:src/main/resources/images/doctorflash2.png"
          });
  public static GameCharacter artificialWitness =
      new GameCharacter(
          Characters.ARTIFICIAL_WITNESS,
          new String[] {
            "file:src/main/resources/images/aiflash1.png",
            "file:src/main/resources/images/aiflash2.png"
          });
  public static GameCharacter humanWitness =
      new GameCharacter(
          Characters.HUMAN_WITNESS,
          new String[] {
            "file:src/main/resources/images/humanflash1.png",
            "file:src/main/resources/images/humanflash2.png"
          });

  /** Current state of the game */
  public static GameState gameState = GameState.GAME_STARTED;

  /** Flashback text for the artificial witness character */
  private static final String ARTIFICIAL_WITNESS_FLASHBACK =
      "The message came through on the hospital's emergency channel: New Ethical Violation -"
          + " Click to View. I was shocked to find that Doctor 405 had overridden his"
          + " programming. I could not tolerate such actions from an AI doctor at our"
          + " hospital.";

  /** Flashback text for the artificial defendant character */
  private static final String ARTIFICIAL_DEFENDANT_FLASHBACK =
      "I saw the screen - a 1% chance of survival, and no organ donors available. I had to make a"
          + " choice. Override the ethics module and save the patient, or follow the rules and let"
          + " them die. I chose to save them, but now I'm on trial for it. I believe I made the"
          + " right call.";

  /** Flashback text for the human witness character */
  private static final String HUMAN_FLASHBACK =
      "I thought I'd never see my family again. I'm still conflicted about what the AI doctor"
          + " did, but I sure am glad that I got to see my family again. That moment when"
          + " everything went black - that was terrifying.";

  /**
   * Inner class responsible for managing the countdown timer functionality. Handles timer
   * scheduling, state transitions, and UI updates throughout the game.
   */
  public static class CountdownTask {
    /** Scheduler service for running the countdown timer */
    private static ScheduledExecutorService scheduler;

    /**
     * Starts the countdown timer for the current game phase. Creates a new scheduler if needed and
     * runs the timer task that updates the remaining time and handles state transitions.
     *
     * @param args command line arguments (not used)
     */
    public static void main(String[] args) {
      // Create a new scheduler if the old one is shutdown
      if (scheduler == null || scheduler.isShutdown()) {
        scheduler =
            Executors.newSingleThreadScheduledExecutor(
                r -> {
                  Thread t = new Thread(r);
                  t.setDaemon(true); // Make it a daemon thread
                  return t;
                });
      }

      Runnable task =
          () -> {
            Platform.runLater(
                () -> {
                  // Update UI on the JavaFX Application Thread
                  if (timeLeft.get() > 0 && timerRunning) {
                    timeLeft.set(timeLeft.get() - 1);
                  }
                  if (timeLeft.get() == GUESSING_TIME) {
                    if (gameState == GameState.GAME_STARTED) {
                      // Transition to guessing phase
                      GameStateContext.setState(GameState.GUESSING);
                      timeLeft.set(GUESSING_TIME); // Reset countdown time for guessing phase

                      // Update the UI labels for the new state would be done here if method existed
                      // RoomController.updateCurrentInstanceLabels();
                    } else if (gameState == GameState.GUESSING) {
                      // Time's up - end the game and show result

                      // Shutdown the scheduler first to prevent further executions
                      if (scheduler != null && !scheduler.isShutdown()) {
                        scheduler.shutdown();
                      }

                      // Reset game state after shutting down timer
                      gameState = GameState.GAME_STARTED;
                      timerRunning = false;
                      correctVerdict = "Guilty";
                      chatCompletionRequestArtificialDefendant = null;
                      chatCompletionRequestHumanWitness = null;
                      chatCompletionRequestArtificialWitness = null;

                      // Reset character states
                      artificialDefendant =
                          new GameCharacter(
                              Characters.ARTIFICIAL_DEFENDANT,
                              new String[] {
                                "file:src/main/resources/images/doctorflash1.png",
                                "file:src/main/resources/images/doctorflash2.png"
                              });
                      artificialWitness =
                          new GameCharacter(
                              Characters.ARTIFICIAL_WITNESS,
                              new String[] {
                                "file:src/main/resources/images/aiflash1.png",
                                "file:src/main/resources/images/aiflash2.png"
                              });
                      humanWitness =
                          new GameCharacter(
                              Characters.HUMAN_WITNESS,
                              new String[] {
                                "file:src/main/resources/images/humanflash1.png",
                                "file:src/main/resources/images/humanflash2.png"
                              });

                      Alert alert = new Alert(Alert.AlertType.INFORMATION);
                      alert.setTitle("Time's Up!");
                      alert.setHeaderText(null);
                      if (everyoneWasAskedQuestion()) {
                        alert.setContentText(
                            "You ran out of time to give a verdict. The correct verdict was: "
                                + correctVerdict
                                + "\n Click OK to continue.");
                      } else {
                        alert.setContentText(
                            "You ran out of time, and did not interrogate everyone. You must talk"
                                + " with both witnesses and the defendant to have chosen a verdict."
                                + " The correct verdict was: "
                                + correctVerdict
                                + "\n Click OK to continue.");
                        alert.showAndWait();
                        restartGame();
                        return;
                      }
                    }
                    // Switch to verdict screen if not already there - but only if everyone was
                    // asked
                    String currentRootId = App.primaryStage.getScene().getRoot().getId();
                    if (everyoneWasAskedQuestion() && !"verdict".equals(currentRootId)) {
                      kickToRoom("verdict");
                    }
                  }

                  if (timeLeft.get() <= 0) {
                    // Shutdown the scheduler first to prevent further executions
                    if (scheduler != null && !scheduler.isShutdown()) {
                      scheduler.shutdown();
                    }
                    if (gameState == GameState.GUESSING) {

                      Alert alert = new Alert(Alert.AlertType.INFORMATION);
                      alert.setTitle("Time's Up!");
                      alert.setHeaderText(null);

                      alert.setContentText(
                          "You ran out of time to give a verdict. The correct verdict was: "
                              + correctVerdict
                              + "\n Click OK to continue.");

                      alert.showAndWait();

                      kickToRoom("room");
                      // Restart the game after user dismisses the alert
                      restartGame();
                    }
                  }
                });
          };
      scheduler.scheduleAtFixedRate(task, 0, 1, TimeUnit.SECONDS);
    }

    public static void resetGameState() {
      gameState = GameState.GAME_STARTED;
      correctVerdict = "Guilty";
      timerRunning = false;
      timeLeft.set(QUESTION_TIME + GUESSING_TIME);
      chatCompletionRequestArtificialDefendant = null;
      chatCompletionRequestHumanWitness = null;
      chatCompletionRequestArtificialWitness = null;
      if (scheduler != null && !scheduler.isShutdown()) {
        scheduler.shutdown();
      }

      for (GameCharacter character :
          new GameCharacter[] {artificialDefendant, artificialWitness, humanWitness}) {
        character.setHasBeenAskedQuestion(false);
        character.setHasDoneFlashback(false);
        character.setHasVisitedMemory(false);
        character.setHasUsedInteractable(false);
      }
    }

    public static void kickToRoom(String roomFxml) {
      FXMLLoader loader = new FXMLLoader();
      loader.setLocation(App.class.getResource("/fxml/" + roomFxml + ".fxml"));
      try {
        Parent root = loader.load();
        App.primaryStage.setScene(new Scene(root));
      } catch (IOException e) {
        e.printStackTrace();
      }
    }

    public static void setTimerRunning(boolean value) {
      timerRunning = value;
    }

    public static void restartGame() {
      resetGameState();
      kickToRoom("room");
      if (!timerRunning) {
        startTimer();
      }
    }

    public static void startTimer() {
      timerRunning = true;
    }

    /**
     * Manually resets the timer and stops the current scheduler. This method is called when the
     * game needs to be reset or restarted.
     */
    public static void resetTimer() {
      if (scheduler != null && !scheduler.isShutdown()) {
        scheduler.shutdownNow();
      }
      // Reset timer state immediately for boolean, Platform.runLater for property
      timerRunning = false;
      Platform.runLater(
          () -> {
            timeLeft.set(QUESTION_TIME + GUESSING_TIME);
          });
    }

    /**
     * Gets the observable property for the remaining time. Used for binding to UI components that
     * display the countdown.
     *
     * @return the IntegerProperty representing time left in seconds
     */
    public static IntegerProperty timeLeftProperty() {
      return GameStateContext.timeLeft;
    }
  }

  /**
   * Checks if all characters have been asked at least one question.
   *
   * @return
   */
  public static boolean everyoneWasAskedQuestion() {
    return artificialDefendant.getHasBeenAskedQuestion()
        && artificialWitness.getHasBeenAskedQuestion()
        && humanWitness.getHasBeenAskedQuestion();
  }

  /**
   * Sets the current state of the game.
   *
   * @param state the new state to set
   */
  public static void setState(GameState state) {
    gameState = state;
  }

  /**
   * Resets the game state to its initial values. This includes resetting the game state, verdict,
   * and clearing all chat requests. Note: Timer reset is handled separately.
   */
  public static void resetGameState() {
    gameState = GameState.GAME_STARTED;
    correctVerdict = "Guilty";
    chatCompletionRequestArtificialDefendant = null;
    chatCompletionRequestHumanWitness = null;
    chatCompletionRequestArtificialWitness = null;

    // Reset character states
    artificialDefendant =
        new GameCharacter(
            Characters.ARTIFICIAL_DEFENDANT,
            new String[] {
              "file:src/main/resources/images/doctorflash1.png",
              "file:src/main/resources/images/doctorflash2.png"
            });
    artificialWitness =
        new GameCharacter(
            Characters.ARTIFICIAL_WITNESS,
            new String[] {
              "file:src/main/resources/images/aiflash1.png",
              "file:src/main/resources/images/aiflash2.png"
            });
    humanWitness =
        new GameCharacter(
            Characters.HUMAN_WITNESS,
            new String[] {
              "file:src/main/resources/images/humanflash1.png",
              "file:src/main/resources/images/humanflash2.png"
            });

    // Update the UI labels for the reset state would be done here if method existed
    // RoomController.updateCurrentInstanceLabels();
  }

  /**
   * Initializes chat completion requests for all game characters. Sets up the AI chat contexts with
   * system prompts, flashbacks, and conversation history.
   *
   * @param config the API proxy configuration for OpenAI chat completions
   */
  public static void initializeChatRequests(ApiProxyConfig config) {
    // Create a map to organize chat requests by character role
    Map<String, ChatCompletionRequest> chatRequests = new HashMap<>();
    chatRequests.put("Human Witness", chatCompletionRequestHumanWitness);
    chatRequests.put("Artificial Witness", chatCompletionRequestArtificialWitness);
    chatRequests.put("Artificial Defendant", chatCompletionRequestArtificialDefendant);

    // Initialize any null chat requests with base configuration
    for (Map.Entry<String, ChatCompletionRequest> entry : chatRequests.entrySet()) {
      String role = entry.getKey();
      ChatCompletionRequest request = entry.getValue();
      if (request == null) {
        request =
            new ChatCompletionRequest(config)
                .setN(1)
                .setTemperature(0.2)
                .setTopP(0.5)
                .setModel(Model.GPT_4_1_MINI)
                .setMaxTokens(100);
        request.addMessage(new ChatMessage("system", getSystemPrompt(role)));
        request.addMessage(new ChatMessage("system", getFlashbackPrompt(role)));

        entry.setValue(request);
      }
    }

    // Add conversation history from other characters to provide context
    for (Map.Entry<String, ChatCompletionRequest> entry : chatRequests.entrySet()) {
      String role = entry.getKey();
      ChatCompletionRequest request = entry.getValue();

      // Build a summary of conversations with other characters
      String otherRolesMessages = "";
      for (Map.Entry<String, ChatCompletionRequest> otherEntry : chatRequests.entrySet()) {
        if (otherEntry != null && !otherEntry.getKey().equals(role)) {
          otherRolesMessages += "Messages with " + otherEntry.getKey() + ":\n";
          for (ChatMessage msg : otherEntry.getValue().getMessages()) {
            if (!msg.getRole().equals("system")) {
              otherRolesMessages += msg.getRole() + ": " + msg.getContent() + "\n";
            }
          }
        }
      }

      // Add the conversation context to the character's chat request
      Map<String, String> otherMap = new HashMap<>();
      otherMap.put("contents", otherRolesMessages);
      request.addMessage(
          new ChatMessage("system", PromptEngineering.getPrompt("other_chats", otherMap)));

      // Update the static variables with the configured requests
      if (role.equals("Human Witness")) {
        chatCompletionRequestHumanWitness = request;
      } else if (role.equals("Artificial Witness")) {
        chatCompletionRequestArtificialWitness = request;
      } else if (role.equals("Artificial Defendant")) {
        chatCompletionRequestArtificialDefendant = request;
      }
    }
  }

  /**
   * Generates the system prompt for a specific character role.
   *
   * @param role the character role (e.g., "Human Witness", "Artificial Defendant")
   * @return the formatted system prompt string
   */
  private static String getSystemPrompt(String role) {
    Map<String, String> map = new HashMap<>();
    map.put("role", role);
    return PromptEngineering.getPrompt("system", map) + "\n\n";
  }

  /**
   * Generates the reminder prompt for a specific character role.
   *
   * @param role the character role (e.g., "Human Witness", "Artificial Defendant")
   * @return the formatted reminder prompt string
   */
  private static String getReminderPrompt(String role) {
    Map<String, String> map = new HashMap<>();
    map.put("role", role);
    return PromptEngineering.getPrompt("reminder", map) + "\n\n";
  }

  /**
   * Generates the flashback prompt for a specific character role. Each character has a unique
   * backstory that provides context for their responses.
   *
   * @param role the character role (e.g., "Human Witness", "Artificial Defendant")
   * @return the formatted flashback prompt string with character-specific backstory
   */
  private static String getFlashbackPrompt(String role) {
    Map<String, String> map = new HashMap<>();
    map.put("Artificial Defendant", ARTIFICIAL_DEFENDANT_FLASHBACK);
    map.put("Human Witness", HUMAN_FLASHBACK);
    map.put("Artificial Witness", ARTIFICIAL_WITNESS_FLASHBACK);
    String flashback = map.get(role);
    map.put("flashback", flashback);
    return PromptEngineering.getPrompt("flashback", map);
  }

  /**
   * Runs the GPT model with a given chat message. Adds the user message and reminder prompt to the
   * chat request, executes it, and returns the AI response.
   *
   * @param msg the chat message to process
   * @param chatCompletionRequest the chat completion request to use
   * @param role the character role for generating appropriate reminder prompts
   * @return the response chat message from the AI, or null if an error occurs
   * @throws ApiProxyException if there is an error communicating with the API proxy
   */
  public static ChatMessage runGpt(
      ChatMessage msg, ChatCompletionRequest chatCompletionRequest, String role)
      throws ApiProxyException {
    // Add user message and reminder to the conversation
    chatCompletionRequest.addMessage(msg);
    chatCompletionRequest.addMessage(new ChatMessage("system", getReminderPrompt(role)));

    try {
      // Execute the chat completion request
      ChatCompletionResult chatCompletionResult = chatCompletionRequest.execute();
      Choice result = chatCompletionResult.getChoices().iterator().next();

      // Add the AI response to the conversation history
      chatCompletionRequest.addMessage(result.getChatMessage());

      for (ChatMessage m : chatCompletionRequest.getMessages()) {
        System.out.println(m.getRole() + ": " + m.getContent());
      }

      // TextToSpeech.speak(result.getChatMessage().getContent());

      return result.getChatMessage();
    } catch (ApiProxyException e) {
      e.printStackTrace();
      return null;
    }
  }
}
