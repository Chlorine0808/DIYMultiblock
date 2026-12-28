package chlorine.diymultiblock.client.nei.modular.layout;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Where everything on a horizontal NEI recipe goes (N1): inputs │ arrow │ outputs, then
 * information lines. Pure arithmetic, so it is tested without the game.
 */
public final class RecipePageLayout {

    public static final int WIDTH = 166;
    public static final int SLOT = 18;
    public static final int COLUMNS = 3;
    public static final int PADDING = 4;
    public static final int HEADER_HEIGHT = 12;
    public static final int MACHINE_ICON = 12;
    public static final int BAR_WIDTH = 6;
    public static final int MANA_HEIGHT = 6;
    public static final int ARROW_WIDTH = 22;
    public static final int ARROW_HEIGHT = 15;
    public static final int WORK_HEIGHT = 18;
    public static final int LINE_HEIGHT = 10;
    /** NEI puts its two 12 px buttons at the bottom right: 6 px off the bottom and up to 2 px apart. */
    public static final int NEI_BUTTONS_HEIGHT = 32;

    private static final int GAP = 2;
    /** Extra room above the mana bar: Botania's bar and its amount reached up over the slots (NR-14). */
    private static final int MANA_TEXT_ROOM = 5;
    private static final int MIN_NAME_WIDTH = 60;

    private RecipePageLayout() {}

    /** One thing on a side: a slot, or a 2×2 picture such as a structure IO. */
    public static final class Cell {

        public final int columns;
        public final int rows;
        public Point at;

        private Cell(int columns, int rows) {
            this.columns = columns;
            this.rows = rows;
        }

        public static Cell slot() {
            return new Cell(1, 1);
        }

        public static Cell big() {
            return new Cell(2, 2);
        }

        public Rectangle bounds() {
            return new Rectangle(at.x, at.y, columns * SLOT, rows * SLOT);
        }
    }

    public static final class Side {

        public final List<Cell> cells;
        public boolean energyBar;
        public boolean manaBar;
        public Rectangle energyBarAt;
        public Rectangle manaBarAt;
        public Rectangle bounds;

        public Side(List<Cell> cells) {
            this.cells = cells;
        }
    }

    public static final class Spec {

        public Side inputs = new Side(new ArrayList<>());
        public Side outputs = new Side(new ArrayList<>());
        public int nameWidth;
        public int tierControlsWidth;
        public int machineIcons;
        /** Room above the arrow, kept for the at/perTick timeline (N3/N4); zero until it exists. */
        public int timelineHeight;
        /** The wider of the two work lines ("Work 200", "10 s"); zero for none. */
        public int workTextWidth;
        public List<Integer> infoLines = Collections.emptyList();
        /** Whether NEI adds its favourite and overlay buttons; it does for a recipe with an item output. */
        public boolean neiButtons;
    }

    public static final class Result {

        public Rectangle name;
        public Rectangle tierControls;
        public final List<Rectangle> machines = new ArrayList<>();
        public Side inputs;
        public Side outputs;
        public Rectangle arrow;
        public Rectangle timeline;
        public Rectangle workText;
        public boolean workTextInInfo;
        public final List<Integer> infoLines = new ArrayList<>();
        public int height;
    }

    public static Result layout(Spec spec) {
        Result r = new Result();
        r.inputs = spec.inputs;
        r.outputs = spec.outputs;
        int top = header(spec, r) + GAP;

        int inGrid = pack(spec.inputs.cells);
        int outGrid = pack(spec.outputs.cells);
        int leftEdge = placeSide(spec.inputs, inGrid, top, true);
        int rightEdge = placeSide(spec.outputs, outGrid, top, false);

        int center = (leftEdge + rightEdge) / 2;
        r.arrow = new Rectangle(center - ARROW_WIDTH / 2, top + spec.timelineHeight + GAP, ARROW_WIDTH, ARROW_HEIGHT);
        if (spec.timelineHeight > 0) {
            r.timeline = new Rectangle(
                leftEdge + GAP,
                r.arrow.y - spec.timelineHeight,
                rightEdge - leftEdge - 2 * GAP,
                spec.timelineHeight);
        }
        int middleBottom = r.arrow.y + r.arrow.height;
        if (spec.workTextWidth > 0 && spec.workTextWidth <= rightEdge - leftEdge - GAP) {
            r.workText = new Rectangle(
                center - spec.workTextWidth / 2,
                middleBottom + 1,
                spec.workTextWidth,
                WORK_HEIGHT);
            middleBottom = r.workText.y + r.workText.height;
        }

        int bodyBottom = Math.max(
            middleBottom,
            Math.max(
                spec.inputs.bounds.y + spec.inputs.bounds.height,
                spec.outputs.bounds.y + spec.outputs.bounds.height));
        int y = bodyBottom + PADDING;
        if (spec.workTextWidth > 0 && r.workText == null) {
            r.workTextInInfo = true;
            r.workText = new Rectangle(0, y, spec.workTextWidth, LINE_HEIGHT);
            y += LINE_HEIGHT;
        }
        for (int lineHeight : spec.infoLines) {
            r.infoLines.add(y);
            y += lineHeight;
        }
        r.height = y + PADDING;
        if (spec.neiButtons) {
            int outputsBottom = spec.outputs.bounds.y + spec.outputs.bounds.height;
            r.height = Math.max(r.height, outputsBottom + NEI_BUTTONS_HEIGHT);
        }
        return r;
    }

    /** Lays out the name, tier buttons and machine icons; returns the bottom of the header. */
    private static int header(Spec spec, Result r) {
        int icons = spec.machineIcons;
        int iconsWidth = icons == 0 ? 0 : icons * (MACHINE_ICON + 1) - 1;
        int controlsWidth = spec.tierControlsWidth == 0 ? 0 : spec.tierControlsWidth + GAP;
        int nameRoom = WIDTH - iconsWidth - controlsWidth - PADDING;
        boolean ownRow = icons > 0 && nameRoom < Math.min(spec.nameWidth, MIN_NAME_WIDTH);
        if (ownRow) nameRoom = WIDTH - controlsWidth - PADDING;

        int right = WIDTH;
        int bottom = HEADER_HEIGHT;
        if (ownRow) {
            int perRow = (WIDTH + 1) / (MACHINE_ICON + 1);
            for (int i = 0; i < icons; i++) {
                int row = i / perRow;
                int inRow = Math.min(perRow, icons - row * perRow);
                int x = WIDTH - inRow * (MACHINE_ICON + 1) + 1 + (i % perRow) * (MACHINE_ICON + 1);
                r.machines
                    .add(new Rectangle(x, HEADER_HEIGHT + 1 + row * (MACHINE_ICON + 1), MACHINE_ICON, MACHINE_ICON));
            }
            Rectangle last = r.machines.get(icons - 1);
            bottom = last.y + last.height;
        } else if (icons > 0) {
            right = WIDTH - iconsWidth;
            for (int i = 0; i < icons; i++) {
                r.machines.add(new Rectangle(right + i * (MACHINE_ICON + 1), 0, MACHINE_ICON, MACHINE_ICON));
            }
            right -= GAP;
        }
        if (spec.tierControlsWidth > 0) {
            r.tierControls = new Rectangle(right - spec.tierControlsWidth, 0, spec.tierControlsWidth, HEADER_HEIGHT);
        }
        r.name = new Rectangle(0, 2, Math.max(0, Math.min(spec.nameWidth, nameRoom)), 8);
        return bottom;
    }

    /** Places the cells on a grid of COLUMNS columns; returns the number of rows used. */
    private static int pack(List<Cell> cells) {
        List<boolean[]> taken = new ArrayList<>();
        for (Cell cell : cells) {
            for (int row = 0;; row++) {
                int col = freeColumn(taken, row, cell);
                if (col < 0) continue;
                for (int dy = 0; dy < cell.rows; dy++) {
                    while (taken.size() <= row + dy) taken.add(new boolean[COLUMNS]);
                    for (int dx = 0; dx < cell.columns; dx++) taken.get(row + dy)[col + dx] = true;
                }
                cell.at = new Point(col, row);
                break;
            }
        }
        return taken.size();
    }

    private static int freeColumn(List<boolean[]> taken, int row, Cell cell) {
        for (int col = 0; col + cell.columns <= COLUMNS; col++) {
            boolean free = true;
            for (int dy = 0; dy < cell.rows && free; dy++) {
                if (row + dy >= taken.size()) continue;
                for (int dx = 0; dx < cell.columns; dx++) {
                    if (taken.get(row + dy)[col + dx]) free = false;
                }
            }
            if (free) return col;
        }
        return -1;
    }

    /** Turns grid places into pixels; returns the edge that faces the arrow. */
    private static int placeSide(Side side, int rows, int top, boolean left) {
        int columns = 0;
        for (Cell cell : side.cells) columns = Math.max(columns, cell.at.x + cell.columns);
        int gridWidth = columns * SLOT;
        int gridHeight = rows * SLOT;
        int barRoom = side.energyBar ? BAR_WIDTH + GAP : 0;
        int gridX = left ? barRoom : WIDTH - barRoom - gridWidth;

        for (Cell cell : side.cells) cell.at = new Point(gridX + cell.at.x * SLOT, top + cell.at.y * SLOT);

        int height = gridHeight;
        if (side.energyBar) {
            int barX = left ? 0 : WIDTH - BAR_WIDTH;
            side.energyBarAt = new Rectangle(barX, top, BAR_WIDTH, Math.max(gridHeight, SLOT));
            height = Math.max(height, SLOT);
        }
        if (side.manaBar) {
            int manaWidth = Math.max(gridWidth, 2 * SLOT);
            int manaX = left ? gridX : WIDTH - barRoom - manaWidth;
            side.manaBarAt = new Rectangle(manaX, top + gridHeight + GAP + MANA_TEXT_ROOM, manaWidth, MANA_HEIGHT);
            height = gridHeight + GAP + MANA_TEXT_ROOM + MANA_HEIGHT;
        }
        int width = barRoom + Math.max(gridWidth, side.manaBar ? side.manaBarAt.width : 0);
        side.bounds = left ? new Rectangle(0, top, width, height) : new Rectangle(WIDTH - width, top, width, height);
        return left ? width : WIDTH - width;
    }
}
