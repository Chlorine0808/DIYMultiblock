package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.IStructureElement.PlaceResult;

/**
 * BG11: a blueprint that grows a standing machine finds the machine's own blocks in cells that now want
 * another block, such as the old cap where the new body's glass goes. StructureLib stops the whole
 * build at such a cell, so the swap of everything after it never happened. The wrapper takes the
 * machine's own block out when the wanted one is carried, as a tier swap does.
 */
class OwnBlockSwapElementTest {

    /** Rejects while the cell is taken, then places. */
    private static final class Cell implements IStructureElement<Object> {

        final List<String> log;
        boolean taken;

        Cell(List<String> log, boolean taken) {
            this.log = log;
            this.taken = taken;
        }

        @Override
        public boolean check(Object t, World world, int x, int y, int z) {
            return false;
        }

        @Override
        public PlaceResult survivalPlaceBlock(Object t, World world, int x, int y, int z, ItemStack trigger,
            AutoPlaceEnvironment env) {
            log.add(taken ? "rejected" : "placed");
            return taken ? PlaceResult.REJECT : PlaceResult.ACCEPT;
        }

        @Override
        public BlocksToPlace getBlocksToPlace(Object t, World world, int x, int y, int z, ItemStack trigger,
            AutoPlaceEnvironment env) {
            return BlocksToPlace.create(stack -> true);
        }

        @Override
        public boolean spawnHint(Object t, World world, int x, int y, int z, ItemStack trigger) {
            return false;
        }

        @Override
        public boolean placeBlock(Object t, World world, int x, int y, int z, ItemStack trigger) {
            return false;
        }
    }

    private static ItemStack blueprint() {
        ItemStack stack = new ItemStack((Item) null, 1, 0);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("customStructure", "Tall");
        stack.setTagCompound(tag);
        return stack;
    }

    private static AutoPlaceEnvironment carrying(boolean hasBlock) {
        IItemSource source = (predicate, simulate, count) -> hasBlock
            ? Collections.singletonMap(new ItemStack((Item) null, 1, 0), count)
            : Collections.emptyMap();
        return AutoPlaceEnvironment.fromLegacy(source, null, chat -> {});
    }

    private static OwnBlockSwapElement<Object> over(Cell cell, boolean ownBlock, boolean wantsAir) {
        return new OwnBlockSwapElement<>(cell, wantsAir, (world, x, y, z) -> ownBlock, (world, x, y, z, actor) -> {
            cell.log.add("remove");
            cell.taken = false;
        });
    }

    @Test
    void theMachinesOwnBlockGivesWayToTheCarriedOne() {
        List<String> log = new ArrayList<>();
        PlaceResult result = over(new Cell(log, true), true, false)
            .survivalPlaceBlock(null, null, 0, 0, 0, blueprint(), carrying(true));
        assertEquals(PlaceResult.ACCEPT, result);
        assertEquals(Arrays.asList("rejected", "remove", "placed"), log);
    }

    /** BG11-2: the phases split a click between swapping and placing. */
    @Test
    void aCellToPlaceIntoWaitsOutTheSwapsPhase() {
        List<String> log = new ArrayList<>();
        PlaceResult result = inPhase(
            SurvivalPhases.Phase.SWAPS_ONLY,
            () -> over(new Cell(log, false), false, false)
                .survivalPlaceBlock(null, null, 0, 0, 0, blueprint(), carrying(true)));
        assertEquals(PlaceResult.REJECT_CONTINUE, result);
        assertEquals(Arrays.asList(), log);
    }

    @Test
    void aSwapWaitsOutThePlacingPhase() {
        List<String> log = new ArrayList<>();
        PlaceResult result = inPhase(
            SurvivalPhases.Phase.NO_SWAPS,
            () -> over(new Cell(log, true), true, false)
                .survivalPlaceBlock(null, null, 0, 0, 0, blueprint(), carrying(true)));
        assertEquals(PlaceResult.REJECT_CONTINUE, result);
        assertEquals(Arrays.asList("rejected"), log);
    }

    @Test
    void aSwapGoesAheadInTheSwapsPhase() {
        List<String> log = new ArrayList<>();
        PlaceResult result = inPhase(
            SurvivalPhases.Phase.SWAPS_ONLY,
            () -> over(new Cell(log, true), true, false)
                .survivalPlaceBlock(null, null, 0, 0, 0, blueprint(), carrying(true)));
        assertEquals(PlaceResult.ACCEPT, result);
        assertEquals(Arrays.asList("rejected", "remove", "placed"), log);
    }

    /** Runs {@code body} inside a phase of a one-step build. */
    private static <R> R inPhase(SurvivalPhases.Phase phase, java.util.function.Supplier<R> body) {
        Object[] out = new Object[1];
        SurvivalPhases.run(1, budget -> {
            if (SurvivalPhases.current() == phase) {
                out[0] = body.get();
                return 1;
            }
            return -1;
        });
        @SuppressWarnings("unchecked")
        R result = (R) out[0];
        return result;
    }

    @Test
    void nothingIsTakenAwayWhenTheWantedBlockIsNotCarried() {
        List<String> log = new ArrayList<>();
        PlaceResult result = over(new Cell(log, true), true, false)
            .survivalPlaceBlock(null, null, 0, 0, 0, blueprint(), carrying(false));
        assertEquals(PlaceResult.REJECT, result);
        assertEquals(Arrays.asList("rejected"), log);
    }

    @Test
    void aBlockThatIsNotTheMachinesStays() {
        List<String> log = new ArrayList<>();
        PlaceResult result = over(new Cell(log, true), false, false)
            .survivalPlaceBlock(null, null, 0, 0, 0, blueprint(), carrying(true));
        assertEquals(PlaceResult.REJECT, result);
        assertEquals(Arrays.asList("rejected"), log);
    }

    @Test
    void otherTriggersKeepStandingBlocks() {
        List<String> log = new ArrayList<>();
        PlaceResult result = over(new Cell(log, true), true, false)
            .survivalPlaceBlock(null, null, 0, 0, 0, new ItemStack((Item) null, 1, 0), carrying(true));
        assertEquals(PlaceResult.REJECT, result);
        assertEquals(Arrays.asList("rejected"), log);
    }

    @Test
    void aCellThatWantsAirIsClearedWithoutCarryingAnything() {
        List<String> log = new ArrayList<>();
        PlaceResult result = over(new Cell(log, true), true, true)
            .survivalPlaceBlock(null, null, 0, 0, 0, blueprint(), carrying(false));
        assertEquals(PlaceResult.ACCEPT, result);
        assertEquals(Arrays.asList("rejected", "remove", "placed"), log);
    }

    @Test
    void aPlacementThatWorksIsLeftAlone() {
        List<String> log = new ArrayList<>();
        PlaceResult result = over(new Cell(log, false), true, false)
            .survivalPlaceBlock(null, null, 0, 0, 0, blueprint(), carrying(true));
        assertEquals(PlaceResult.ACCEPT, result);
        assertEquals(Arrays.asList("placed"), log);
    }
}
