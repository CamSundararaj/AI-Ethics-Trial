package nz.ac.auckland.se206;

public class GameCharacter {
  private Characters name;
  private String[] imagePaths;
  private boolean hasDoneFlashback = false;
  private boolean hasBeenAskedQuestion = false;
  private boolean hasUsedInteractable = false;
  private boolean hasVisitedMemory = false;
  private String context = "";

  public GameCharacter(Characters name, String[] imagePaths) {
    this.name = name;
    this.imagePaths = imagePaths;
  }

  public Characters getName() {
    return name;
  }

  public String[] getImagePaths() {
    return imagePaths;
  }

  public boolean getHasDoneFlashback() {
    return hasDoneFlashback;
  }

  public void setHasDoneFlashback(boolean value) {
    this.hasDoneFlashback = value;
  }

  public boolean getHasBeenAskedQuestion() {
    return hasBeenAskedQuestion;
  }

  public void setHasBeenAskedQuestion(boolean value) {
    this.hasBeenAskedQuestion = value;
  }

  public boolean getHasUsedInteractable() {
    return hasUsedInteractable;
  }

  public void setHasUsedInteractable(boolean value) {
    this.hasUsedInteractable = value;
  }

  public boolean getHasVisitedMemory() {
    return hasVisitedMemory;
  }

  public void setHasVisitedMemory(boolean value) {
    this.hasVisitedMemory = value;
  }

  // Get the FXML file name for the character's room
  public String getRoomFxml() {
    // Return the room FXML name based on the character's name
    switch (name) {
      case ARTIFICIAL_DEFENDANT:
        return "artificial_defendant";
      case ARTIFICIAL_WITNESS:
        return "artificial_witness";
      case HUMAN_WITNESS:
        return "human_witness";
      default:
        // This should never happen if all characters are handled
        throw new IllegalStateException("Unknown character: " + name);
    }
  }

  // Get the FXML file name for the character's memory
  public String getMemoryFxml() {
    // Return the memory FXML name based on the character's name
    switch (name) {
      case ARTIFICIAL_DEFENDANT:
        return "doctor_witness_memory";
      case ARTIFICIAL_WITNESS:
        return "artificial_witness_memory";
      case HUMAN_WITNESS:
        return "human_witness_memory";
      default:
        // This should never happen if all characters are handled
        throw new IllegalStateException("Unknown character: " + name);
    }
  }

  /**
   * Get the controller name for the character's room.
   *
   * @return The name of the controller for the specific character's room.
   */
  public String getController() {
    // Return the controller name based on the character's name
    switch (name) {
      case ARTIFICIAL_DEFENDANT:
        return "ArtificialDefendantController";
      case ARTIFICIAL_WITNESS:
        return "ArtificialWitnessController";
      case HUMAN_WITNESS:
        return "HumanWitnessController";
      default:
        // This should never happen if all characters are handled
        throw new IllegalStateException("Unknown character: " + name);
    }
  }

  /**
   * Get the controller name for the character's memory.
   *
   * @return The name of the controller assigned to a specific character's memory.
   */
  public String getMemoryController() {
    // Return the memory controller name based on the character's name
    switch (name) {
      case ARTIFICIAL_DEFENDANT:
        return "ArtificialDefendantMemoryController";
      case ARTIFICIAL_WITNESS:
        return "ArtificialWitnessMemoryController";
      case HUMAN_WITNESS:
        return "HumanWitnessMemoryController";
      default:
        // This should never happen if all characters are handled
        throw new IllegalStateException("Unknown character: " + name);
    }
  }

  public String getContext() {
    return this.context;
  }

  public void setContext(String context) {
    this.context = context;
  }
}
