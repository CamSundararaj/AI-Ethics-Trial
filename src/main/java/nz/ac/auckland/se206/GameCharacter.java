package nz.ac.auckland.se206;

public class GameCharacter {
  private Characters name;
  private String[] imagePaths;
  private boolean hasDoneFlashback = false;
  private boolean hasBeenAskedQuestion = false;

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

  public String getRoomFxml() {
    switch (name) {
      case ARTIFICIAL_DEFENDANT:
        return "artificial_defendant";
      case ARTIFICIAL_WITNESS:
        return "artificial_witness";
      case HUMAN_WITNESS:
        return "human_witness";
      default:
        throw new IllegalStateException("Unknown character: " + name);
    }
  }

  public String getController() {
    switch (name) {
      case ARTIFICIAL_DEFENDANT:
        return "ArtificialDefendantController";
      case ARTIFICIAL_WITNESS:
        return "ArtificialWitnessController";
      case HUMAN_WITNESS:
        return "HumanWitnessController";
      default:
        throw new IllegalStateException("Unknown character: " + name);
    }
  }
}
