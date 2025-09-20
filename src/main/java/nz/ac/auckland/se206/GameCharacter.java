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

  public void setHasDoneFlashback() {
    this.hasDoneFlashback = true;
  }

  public boolean getHasBeenAskedQuestion() {
    return hasBeenAskedQuestion;
  }

  public void setHasBeenAskedQuestion() {
    this.hasBeenAskedQuestion = true;
  }
}
