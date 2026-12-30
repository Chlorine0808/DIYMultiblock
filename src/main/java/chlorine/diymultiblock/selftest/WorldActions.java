package chlorine.diymultiblock.selftest;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.WorldInfo;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.modular.PortColor;
import chlorine.diymultiblock.common.command.ResourceNames;
import chlorine.diymultiblock.common.recipe.capture.RecipeCapture;
import chlorine.diymultiblock.common.recipe.capture.RecipeDraft;
import chlorine.diymultiblock.common.recipe.capture.RecipeDraftManager;
import chlorine.diymultiblock.common.recipe.capture.ResourceEntries;
import chlorine.diymultiblock.common.tile.energy.AbstractEnergyIOPortTE;
import chlorine.diymultiblock.selftest.judge.Observation;
import chlorine.diymultiblock.selftest.scenario.Region;
import chlorine.diymultiblock.selftest.scenario.ScenarioParser;
import chlorine.diymultiblock.selftest.scenario.Step;

/** Carries out one scenario Step on the live world; positions are relative to the site origin. */
final class WorldActions {

    /** Long enough that the weather never changes by itself during a run. */
    private static final int WEATHER_HOLD_TICKS = 1_000_000;
    /** The draft owner for recipe capture steps; no player stands at the controller. */
    static final UUID CAPTURE_OWNER = UUID.fromString("00000000-0000-0000-0000-00000000c0de");

    private WorldActions() {}

    static void apply(Step step, TestSites.Site site, MachineRig rig, Observation obs) {
        JsonObject a = step.args;
        switch (step.action) {
            case "setBlock": {
                int[] p = triple(a, "pos");
                setBlock(site, p[0], p[1], p[2], str(a, "block"));
                break;
            }
            case "fill": {
                int[] from = triple(a, "from"), to = triple(a, "to");
                BlockId id = BlockId.parse(str(a, "block"));
                Block block = MachineRig.block(id.name);
                for (int x = Math.min(from[0], to[0]); x <= Math.max(from[0], to[0]); x++) {
                    for (int y = Math.min(from[1], to[1]); y <= Math.max(from[1], to[1]); y++) {
                        for (int z = Math.min(from[2], to[2]); z <= Math.max(from[2], to[2]); z++) {
                            site.world.setBlock(site.x + x, site.y + y, site.z + z, block, id.meta, 3);
                        }
                    }
                }
                break;
            }
            case "useCanister":
                obs.nbt.put(str(a, "label"), useCanister(site, triple(a, "pos")));
                break;
            case "weather":
                weather(site.world, a.has("value") ? str(a, "value") : str(a, "weather"));
                break;
            case "time":
                // Every scenario starts at noon (LiveDriver); this moves the clock for the rest of the run.
                site.world.setWorldTime(
                    a.get("value")
                        .getAsLong());
                break;
            case "biome":
                biome(site, triple(a, "from"), triple(a, "to"), str(a, "biome"));
                break;
            case "insert":
                machine(rig, step).insert(ScenarioParser.inputs(a));
                break;
            case "clearOutputs":
                machine(rig, step).clearOutputs();
                break;
            case "clearInputs":
                machine(rig, step).clearInputs();
                break;
            case "fillOutputs":
                machine(rig, step).fillOutputs(
                    str(a, "item"),
                    a.has("leave") ? a.get("leave")
                        .getAsInt() : 0);
                break;
            case "putOutput":
                machine(rig, step).putOutput(
                    str(a, "item"),
                    a.has("amount") ? a.get("amount")
                        .getAsInt() : 1);
                break;
            case "recipeCapture":
                recipeCapture(machine(rig, step), a);
                break;
            case "recipeAmountOf":
                recipeAmountOf(a);
                break;
            case "recipeEdit":
                recipeEdit(a);
                break;
            case "recipeAdd":
                recipeAdd(a);
                break;
            case "recipeSave":
                recipeSave();
                break;
            case "command":
                obs.chatLines.addAll(command(site.world, str(a, "line")));
                break;
            case "redstoneMode":
                machine(rig, step).controller()
                    .setRedstoneMode(ScenarioParser.redstoneMode(a));
                break;
            case "unloadReload":
                site.owner.unloadReload(site, obs);
                if (rig != null) rig.reattach();
                break;
            case "recordNbt":
                Observer.recordNbt(machine(rig, step), str(a, "label"), obs);
                break;
            case "putContainer":
                PortProbe.putContainer(machine(rig, step), a);
                break;
            case "clickTank":
                PortProbe.clickTank(machine(rig, step), a);
                break;
            case "selectTank":
                PortProbe.selectTank(machine(rig, step), a);
                break;
            case "recordPort":
                PortProbe.record(machine(rig, step), a, str(a, "label"), obs);
                break;
            case "linkMe":
                MeProbe.link(machine(rig, step), a);
                break;
            case "recordMe":
                MeProbe.record(machine(rig, step), a, str(a, "label"), obs);
                break;
            case "openSide": {
                // A port set without a player has every side closed; a player opens one by placing or with the wrench.
                AbstractEnergyIOPortTE port = energyPort(site, triple(a, "pos"));
                port.setSideIO(ForgeDirection.valueOf(str(a, "side")), port.getIOLimit());
                break;
            }
            case "recordEnergy":
                obs.nbt.put(
                    str(a, "label"),
                    Collections.singletonMap(
                        "energy",
                        Integer.toString(energyPort(site, triple(a, "pos")).getEnergyStored())));
                break;
            case "recordOutputNbt":
                obs.nbt.put(str(a, "label"), machine(rig, step).firstOutputNbt());
                break;
            case "recordRedstone":
                if (a.has("pos")) {
                    int[] p = triple(a, "pos");
                    Observer
                        .recordRedstone(site.world, site.x + p[0], site.y + p[1], site.z + p[2], str(a, "label"), obs);
                } else {
                    Observer.recordRedstone(machine(rig, step), str(a, "label"), obs);
                }
                break;
            case "paint": {
                int[] p = triple(a, "pos");
                paint(site, p[0], p[1], p[2], str(a, "color"));
                break;
            }
            case "snapshot": {
                String name = str(a, "name");
                Region r = a.has("from") ? new Region(triple(a, "from"), triple(a, "to"))
                    : site.scenario.snapshots.get(name);
                if (r == null) throw new IllegalArgumentException("snapshot \"" + name + "\" has no region");
                obs.snapshots.put(name, Observer.snapshot(site, r, rig));
                break;
            }
            default:
                throw new IllegalArgumentException("unknown action " + step.action);
        }
    }

    /** Right-clicks an empty canister straight down at the block; returns what the canister then holds. */
    private static Map<String, String> useCanister(TestSites.Site site, int[] p) {
        BuilderPlayer player = new BuilderPlayer(site.world);
        player.setPositionAndRotation(site.x + p[0] + 0.5, site.y + p[1] + 1, site.z + p[2] + 0.5, 0, 90);
        ItemStack canister = MachineRig.stack("diymultiblock:fluid_canister", 1);
        player.inventory.setInventorySlotContents(0, canister);
        ItemStack held = canister.getItem()
            .onItemRightClick(canister, site.world, player);
        FluidStack fluid = ((IFluidContainerItem) held.getItem()).getFluid(held);
        Map<String, String> out = new HashMap<>();
        out.put(
            "fluid",
            fluid == null ? "none"
                : fluid.getFluid()
                    .getName());
        out.put("amount", Integer.toString(fluid == null ? 0 : fluid.amount));
        out.put("air", site.world.isAirBlock(site.x + p[0], site.y + p[1], site.z + p[2]) ? "1" : "0");
        return out;
    }

    private static void recipeCapture(MachineRig rig, JsonObject a) {
        String group = a.has("group") ? str(a, "group") : null;
        RecipeDraft draft = RecipeCapture.capture(
            rig.controller(),
            a.get("duration")
                .getAsInt(),
            group);
        if (draft == null) throw new IllegalStateException("recipeCapture found every port empty");
        RecipeDraftManager.getInstance()
            .put(CAPTURE_OWNER, draft);
    }

    /** Sets the amount of the first draft entry naming the given item or fluid, or of the first mana entry. */
    private static void recipeAmountOf(JsonObject a) {
        RecipeDraft draft = captured();
        String key = a.has("fluid") ? "fluid" : a.has("mana") ? "mana" : "item";
        String name = key.equals("mana") ? null : str(a, key);
        for (int n = 1; n <= draft.size(); n++) {
            JsonObject entry = draft.entry(n);
            if (entry.has(key) && (name == null || entry.get(key)
                .getAsString()
                .equals(name))) {
                draft.setAmount(
                    n,
                    a.get("amount")
                        .getAsInt());
                return;
            }
        }
        throw new IllegalStateException("the draft has no entry for " + key + " " + name);
    }

    /** Applies one edit (ore, catalyst or chance) to the first draft entry naming the item. */
    private static void recipeEdit(JsonObject a) {
        RecipeDraft draft = captured();
        int n = entryNaming(draft, str(a, "item"));
        switch (str(a, "op")) {
            case "ore":
                draft.setOre(n, str(a, "name"));
                break;
            case "catalyst":
                draft.toggleCatalyst(n);
                break;
            case "chance":
                draft.setChance(
                    n,
                    a.get("chance")
                        .getAsDouble());
                break;
            default:
                throw new IllegalArgumentException("unknown recipeEdit op " + str(a, "op"));
        }
    }

    /**
     * Adds mana, a gas, an essentia or a vis entry by hand, as the add command does. With "refused"
     * the step expects the check to turn the entry down with a message containing that text.
     */
    private static void recipeAdd(JsonObject a) {
        RecipeDraft draft = captured();
        String kind = str(a, "kind");
        String name = a.has("name") ? str(a, "name") : null;
        String refused = a.has("refused") ? str(a, "refused") : null;
        try {
            ResourceNames.check(kind, name);
        } catch (IllegalArgumentException e) {
            if (refused != null && e.getMessage()
                .contains(refused)) return;
            throw new IllegalStateException("recipeAdd " + kind + " was refused: " + e.getMessage(), e);
        }
        if (refused != null) {
            throw new IllegalStateException(
                "recipeAdd " + kind + " " + name + " was accepted; expected a refusal containing \"" + refused + "\"");
        }
        boolean output = str(a, "side").equals("out");
        boolean perTick = a.has("perTick") && a.get("perTick")
            .getAsBoolean();
        draft.add(
            output,
            ResourceEntries.json(
                kind,
                name,
                a.get("amount")
                    .getAsInt(),
                perTick,
                output));
    }

    /** Matches the id with or without its meta, as in "minecraft:log" or "minecraft:log:0". */
    private static int entryNaming(RecipeDraft draft, String item) {
        for (int n = 1; n <= draft.size(); n++) {
            JsonObject entry = draft.entry(n);
            if (!entry.has("item")) continue;
            String id = entry.get("item")
                .getAsString();
            String withMeta = id + ":"
                + (entry.has("meta") ? entry.get("meta")
                    .getAsInt() : 0);
            if (item.equals(id) || item.equals(withMeta)) return n;
        }
        throw new IllegalStateException("the draft has no entry for item " + item);
    }

    private static void recipeSave() {
        RecipeDraft draft = captured();
        RealTimeHold.untilAutoReload();
        try {
            RecipeCapture.save(draft);
            RecipeCapture.reloadRecipes();
        } catch (Exception e) {
            throw new IllegalStateException("recipeSave failed: " + e.getMessage(), e);
        }
        RecipeDraftManager.getInstance()
            .clear(CAPTURE_OWNER);
    }

    /** Paints a port as a dye or a painting tool would, through Block#recolourBlock; "none" strips it. */
    private static void paint(TestSites.Site site, int x, int y, int z, String colorName) {
        PortColor color = PortColor.fromName(colorName.toUpperCase(Locale.ROOT));
        if (color == PortColor.NONE && !colorName.equalsIgnoreCase("none")) {
            throw new IllegalArgumentException("unknown color \"" + colorName + "\"");
        }
        int wx = site.x + x, wy = site.y + y, wz = site.z + z;
        // PortColor declares the dyes in wool order, so the position is the colour index.
        int index = color == PortColor.NONE ? 16 : color.ordinal();
        if (!site.world.getBlock(wx, wy, wz)
            .recolourBlock(site.world, wx, wy, wz, ForgeDirection.UP, index)) {
            throw new IllegalStateException("the block at " + x + "," + y + "," + z + " did not take " + colorName);
        }
    }

    /** Types a command as the draft owner; {revision} stands for the draft's current revision. */
    private static List<String> command(WorldServer world, String line) {
        if (line.contains("{revision}")) line = line.replace("{revision}", Integer.toString(captured().getRevision()));
        if (line.endsWith(" recipe save")) RealTimeHold.untilAutoReload();
        return CommandRunner.run(world, CAPTURE_OWNER, line);
    }

    private static RecipeDraft captured() {
        RecipeDraft draft = RecipeDraftManager.getInstance()
            .get(CAPTURE_OWNER);
        if (draft == null) throw new IllegalStateException("no recipe draft; run recipeCapture first");
        return draft;
    }

    /** Sets raining and thundering, their timers, and the strengths the world reads, all at once. */
    static void weather(WorldServer w, String kind) {
        if (!kind.equals("clear") && !kind.equals("rain") && !kind.equals("thunder")) {
            throw new IllegalArgumentException("weather must be clear, rain or thunder, not \"" + kind + "\"");
        }
        boolean rain = !kind.equals("clear"), thunder = kind.equals("thunder");
        WorldInfo info = w.getWorldInfo();
        info.setRaining(rain);
        info.setThundering(thunder);
        info.setRainTime(WEATHER_HOLD_TICKS);
        info.setThunderTime(WEATHER_HOLD_TICKS);
        // The flags alone only steer the strengths by 0.01 per tick; isRaining() reads the strengths.
        w.prevRainingStrength = w.rainingStrength = rain ? 1f : 0f;
        w.prevThunderingStrength = w.thunderingStrength = thunder ? 1f : 0f;
    }

    private static void setBlock(TestSites.Site site, int dx, int dy, int dz, String blockId) {
        BlockId id = BlockId.parse(blockId);
        site.world.setBlock(site.x + dx, site.y + dy, site.z + dz, MachineRig.block(id.name), id.meta, 3);
    }

    /** Rewrites the chunks' biome arrays over the columns from..to (y is ignored). */
    private static void biome(TestSites.Site site, int[] from, int[] to, String name) {
        BiomeGenBase biome = biomeNamed(name);
        for (int dx = Math.min(from[0], to[0]); dx <= Math.max(from[0], to[0]); dx++) {
            for (int dz = Math.min(from[2], to[2]); dz <= Math.max(from[2], to[2]); dz++) {
                int x = site.x + dx, z = site.z + dz;
                Chunk chunk = site.world.getChunkFromBlockCoords(x, z);
                byte[] biomes = chunk.getBiomeArray();
                biomes[(z & 15) << 4 | (x & 15)] = (byte) biome.biomeID;
                chunk.setBiomeArray(biomes);
                chunk.setChunkModified();
            }
        }
    }

    /** By id, or by name ignoring case and spaces ("desert", "ExtremeHills"). */
    private static BiomeGenBase biomeNamed(String name) {
        String want = name.replace(" ", "")
            .toLowerCase();
        for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray()) {
            if (b == null) continue;
            if (Integer.toString(b.biomeID)
                .equals(name)
                || b.biomeName.replace(" ", "")
                    .toLowerCase()
                    .equals(want)) {
                return b;
            }
        }
        throw new IllegalArgumentException("unknown biome \"" + name + "\"");
    }

    private static AbstractEnergyIOPortTE energyPort(TestSites.Site site, int[] p) {
        TileEntity te = site.world.getTileEntity(site.x + p[0], site.y + p[1], site.z + p[2]);
        if (te instanceof AbstractEnergyIOPortTE port) return port;
        throw new IllegalStateException("no energy port at " + Arrays.toString(p));
    }

    private static MachineRig machine(MachineRig rig, Step step) {
        if (rig == null) throw new IllegalStateException("step " + step.action + " needs a machine");
        return rig;
    }

    private static String str(JsonObject a, String key) {
        JsonElement e = a.get(key);
        if (e == null || e.isJsonNull()) throw new IllegalArgumentException("missing argument \"" + key + "\"");
        return e.getAsString();
    }

    private static int[] triple(JsonObject a, String key) {
        JsonElement e = a.get(key);
        if (e == null || !e.isJsonArray()
            || e.getAsJsonArray()
                .size() != 3)
            throw new IllegalArgumentException("\"" + key + "\" needs 3 numbers");
        JsonArray arr = e.getAsJsonArray();
        return new int[] { arr.get(0)
            .getAsInt(),
            arr.get(1)
                .getAsInt(),
            arr.get(2)
                .getAsInt() };
    }
}
