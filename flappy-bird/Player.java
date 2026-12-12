public class Player {
  private static final double GRAVITY = 0.8;
  private static final double JUMP_VELOCITY = -9;
  static final int GROUND_Y = 580;


  static final int X = 70;
  static final int WIDTH = 34;
  static final int HEIGHT = 24;
  static final int START_Y = 300;

  private double y = START_Y;
  private double velocity = 0;

  public void update() {
    velocity += GRAVITY;
    y += velocity;

    if (y < 0) {
      y = 0;
      velocity = 0;
    }
    if (y + HEIGHT > GROUND_Y) {
      y = GROUND_Y - HEIGHT;
      velocity = 0;
    }
  }

  public void jump() {
    velocity = JUMP_VELOCITY;
  }

  public void reset() {
    y = START_Y;
    velocity = 0;
  }

  public boolean isOnGround() {
    return (y + HEIGHT) >= GROUND_Y;
  }

  public int getX() {
    return X;
  }
  public int getY() {
    return (int) y;
  }
  public int getWidth() {
    return WIDTH;
  }
  public int getHeight() {
    return HEIGHT;
  }

  Cell getCell() {
    int centerX = X + WIDTH / 2;
    int centerY = (int) y + HEIGHT / 2;
    return new Cell(centerX / GameGrid.CELL_SIZE, centerY / GameGrid.CELL_SIZE);
  }
}
