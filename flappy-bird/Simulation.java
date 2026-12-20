import java.util.List;

class Simulation {
    private static final int HAWK_ID = 0;
    private static final Cell HAWK_START = new Cell(0, 2);
    private static final long BUDGET_NANOS = 2_000_000;
    static int HAWK_STEP_FRAMES = 3;
    static final int HAWK_DISTANCE = 3; 

    private final Player player;
    private final Pipe pipe;
    private final PathFinder finder;
    private final GameManager game;
    private final GameGrid gameGrid;
    private final FrameScheduler scheduler;
    private final Hawk hawk = new Hawk(HAWK_START);

    private Cell lastBirdCell = null;
    private boolean wasPlaying = false;
    private boolean wasDanger = false;
    private boolean hawkActive = false;
    private PathResult lastResult = null;
    private FrameScheduler.FrameReport lastReport = null;
    private int requestCount = 0;
    private int frameCount = 0;

    Simulation(Player player, Pipe pipe, PathFinder finder) {
        this.player = player;
        this.pipe = pipe;
        this.finder = finder;
        this.game = new GameManager(player, pipe);
        this.gameGrid = new GameGrid(Gui.WIDTH_PX, Gui.HEIGHT_PX);
        this.scheduler = new FrameScheduler(finder, BUDGET_NANOS);
        syncGrid();
    }

    private List<Cell> syncGrid() {
        List<Cell> changed = gameGrid.sync(pipe);
        for (Cell c : changed) {
            finder.onCellChanged(gameGrid.grid, c);
        }
        return changed;
    }

    void update() {
        game.update();
        List<Cell> changed = syncGrid();

        boolean playing = game.isPlaying();
        if (playing && !wasPlaying) {
            resetHawk();
        }
        wasPlaying = playing;
        if (!playing) {
            return;
        }
        frameCount++;

        Grid grid = gameGrid.grid;
        Cell birdCell = birdCell();


        boolean danger = game.getDangerSeconds() > 0;
        if (!danger) {
            hawkActive = false;
            if (wasDanger) {
                hawk.reset(HAWK_START);
                scheduler.clear();
                lastResult = null;
                lastBirdCell = null;
            }
            wasDanger = false;
            return;
        }
        wasDanger = true;
        if (!hawkActive) {

            boolean leftSideClear = pipe.x + pipe.width <= 0 || pipe.x > Player.X + Player.WIDTH;
            if (!leftSideClear) {
                return;
            }
            int spawnRow = birdCell.y() > grid.height / 2 ? 1 : (Player.GROUND_Y / GameGrid.CELL_SIZE) - 2;
            hawk.reset(new Cell(0, spawnRow));
            hawk.stepFrames = HAWK_STEP_FRAMES;
            scheduler.clear();
            lastBirdCell = null;
            hawkActive = true;
        }


        Cell hc = hawk.getCell();
        if (grid.isBlocked(hc.x(), hc.y())) {
            if (hc.x() > 0 && !grid.isBlocked(hc.x() - 1, hc.y())) {
                hawk.reset(new Cell(hc.x() - 1, hc.y()));
                hawk.stepFrames = HAWK_STEP_FRAMES;
                lastBirdCell = null;
            } else {
                return;
            }
        }

        Cell target = new Cell(Math.max(0, birdCell.x() - HAWK_DISTANCE), birdCell.y());
        boolean targetMoved = lastBirdCell == null || !target.equals(lastBirdCell);
        if (targetMoved || !changed.isEmpty()) {
            scheduler.request(HAWK_ID, hawk.getCell(), target);
            requestCount++;
        }
        lastBirdCell = target;

        lastReport = scheduler.runFrame(grid);
        PathResult result = lastReport.results.get(HAWK_ID);
        if (result != null) {
            hawk.setPath(result);
            lastResult = result;
        }
        hawk.step();
    }

    private Cell birdCell() {
        return gameGrid.cellAt(Player.X + Player.WIDTH / 2, player.getY() + Player.HEIGHT / 2);
    }

    private void resetHawk() {
        hawk.reset(HAWK_START);
        wasDanger = false;
        hawkActive = false;
        scheduler.clear();
        lastBirdCell = null;
        lastResult = null;
        lastReport = null;
        requestCount = 0;
        frameCount = 0;
    }

    Player getPlayer() {
        return player;
    }

    Pipe getPipe() {
        return pipe;
    }

    GameManager getGame() {
        return game;
    }

    GameGrid getGameGrid() {
        return gameGrid;
    }

    boolean isHawkActive() {
        return hawkActive;
    }

    Hawk getHawk() {
        return hawk;
    }

    PathResult getLastResult() {
        return lastResult;
    }

    FrameScheduler.FrameReport getLastReport() {
        return lastReport;
    }

    int getRequestCount() {
        return requestCount;
    }

    int getFrameCount() {
        return frameCount;
    }

    boolean hawkCaughtBird() {
        return hawk.isAt(birdCell());
    }
}

