import java.util.List;

class Simulation {
    private static final int HAWK_ID = 0;
    private static final Cell HAWK_START = new Cell(0, 2);
    private static final long BUDGET_NANOS = 2_000_000;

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

        Cell birdCell = player.getCell();

        // Vừa chuyển sang trạng thái nguy hiểm: diều hâu xuất hiện ở mép trái, cùng hàng với chim.
        boolean danger = game.getDangerSeconds() > 0;
        if (danger && !wasDanger) {
            hawk.reset(new Cell(0, birdCell.y()));
            scheduler.clear();
            lastBirdCell = null;
        }
        wasDanger = danger;

        boolean birdMoved = lastBirdCell == null || !birdCell.equals(lastBirdCell);
        if (birdMoved || !changed.isEmpty()) {
            scheduler.request(HAWK_ID, hawk.getCell(), birdCell);
            requestCount++;
        }
        lastBirdCell = birdCell;

        lastReport = scheduler.runFrame(gameGrid.grid);
        PathResult result = lastReport.results.get(HAWK_ID);
        if (result != null) {
            hawk.setPath(result);
            lastResult = result;
        }
        hawk.step();
    }

    private void resetHawk() {
        hawk.reset(HAWK_START);
        wasDanger = false;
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
        return hawk.isAt(player.getCell());
    }
}
        
