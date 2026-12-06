package chlorine.diymultiblock.common.recipe.capture;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.recipe.io.EnergyInput;

/**
 * A recipe being edited before it is saved. Entries are plain JSON written by the IO classes.
 * Numbers are 1-based: inputs first, then outputs. Energy is not numbered.
 */
public final class RecipeDraft {

    /** Shared by all drafts, so a new draft never reuses the revision of the one it replaces. */
    private static final AtomicInteger REVISIONS = new AtomicInteger();

    private final String group;
    private int duration;
    private final List<DraftEntry> inputs = new ArrayList<>();
    private final List<DraftEntry> outputs = new ArrayList<>();
    private int energy;
    private boolean energyPerTick;
    private int revision = REVISIONS.incrementAndGet();

    public RecipeDraft(String group, int duration) {
        this.group = group;
        setDuration(duration);
    }

    public String getGroup() {
        return group;
    }

    /** Changes whenever entry numbers may shift: on creation, add and remove. */
    public int getRevision() {
        return revision;
    }

    public int getDuration() {
        return duration;
    }

    public void setDuration(int ticks) {
        if (ticks <= 0) throw new IllegalArgumentException("duration must be positive: " + ticks);
        this.duration = ticks;
    }

    public void addInput(JsonObject entry) {
        addInput(DraftEntry.of(entry));
    }

    public void addOutput(JsonObject entry) {
        addOutput(DraftEntry.of(entry));
    }

    public void addInput(DraftEntry entry) {
        merge(inputs, entry);
    }

    public void addOutput(DraftEntry entry) {
        merge(outputs, entry);
    }

    /** Adds an entry typed in by hand. It may shift the output numbers, so the revision changes. */
    public void add(boolean output, JsonObject entry) {
        if (output) addOutput(entry);
        else addInput(entry);
        revision = REVISIONS.incrementAndGet();
    }

    public int size() {
        return inputs.size() + outputs.size();
    }

    public boolean isOutput(int number) {
        check(number);
        return number > inputs.size();
    }

    public JsonObject entry(int number) {
        check(number);
        return at(number).json();
    }

    public void setAmount(int number, int amount) {
        check(number);
        if (amount <= 0) throw new IllegalArgumentException("amount must be positive: " + amount);
        at(number).setAmount(amount);
    }

    /** @param chance in (0, 1]; 1 makes the output certain again */
    public void setChance(int number, double chance) {
        if (!isOutput(number)) throw new IllegalArgumentException("only an output can have a chance");
        if (!(chance > 0 && chance <= 1)) throw new IllegalArgumentException("chance must be in (0, 1]: " + chance);
        at(number).chance = chance;
    }

    /** Switches an input between consumed and catalyst ({@code "consume": false}). */
    public void toggleCatalyst(int number) {
        if (isOutput(number)) throw new IllegalArgumentException("only an input can be a catalyst");
        JsonObject io = at(number).io;
        if (io.has("consume")) io.remove("consume");
        else io.addProperty("consume", false);
    }

    public boolean isCatalyst(int number) {
        check(number);
        return at(number).io.has("consume");
    }

    /**
     * Replaces an item input with an ore name, or goes back to the item. Ore names match no NBT.
     *
     * @param name null to go back to the captured item
     */
    public void setOre(int number, String name) {
        if (isOutput(number)) throw new IllegalArgumentException("an ore name is for inputs only");
        at(number).setOre(name);
    }

    /** @return the ore name, or null when the entry names an item */
    public String getOre(int number) {
        check(number);
        return at(number).ore();
    }

    /** The ore names the captured item belongs to. */
    public List<String> getOreNames(int number) {
        check(number);
        return at(number).oreNames();
    }

    public boolean isItem(int number) {
        check(number);
        return at(number).isItem();
    }

    /** @param mode exact, ignore or none */
    public void setNbtMode(int number, String mode) {
        boolean output = isOutput(number);
        at(number).setNbtMode(mode, output);
    }

    public String getNbtMode(int number) {
        check(number);
        return at(number).nbtMode();
    }

    public boolean hasCapturedNbt(int number) {
        check(number);
        return at(number).hasCapturedNbt();
    }

    /** True when the item had NBT that could not be written, so it was captured without. */
    public boolean isNbtUnwritable(int number) {
        check(number);
        return at(number).nbtUnwritable();
    }

    public double getChance(int number) {
        check(number);
        return at(number).chance;
    }

    public void remove(int number) {
        check(number);
        if (number <= inputs.size()) inputs.remove(number - 1);
        else outputs.remove(number - inputs.size() - 1);
        revision = REVISIONS.incrementAndGet();
    }

    public void setEnergy(int amount, boolean perTick) {
        if (amount < 0) throw new IllegalArgumentException("energy must not be negative: " + amount);
        this.energy = amount;
        this.energyPerTick = amount > 0 && perTick;
    }

    public int getEnergy() {
        return energy;
    }

    public boolean isEnergyPerTick() {
        return energyPerTick;
    }

    /** A recipe needs at least one input or output; energy alone does not count. */
    public boolean hasEntries() {
        return size() > 0;
    }

    public JsonObject toRecipeJson() {
        if (!hasEntries()) throw new IllegalStateException("the draft has nothing to save");
        JsonObject json = new JsonObject();
        json.addProperty("duration", duration);
        JsonArray in = new JsonArray();
        for (DraftEntry e : inputs) in.add(e.json());
        if (energy > 0) {
            JsonObject e = new JsonObject();
            new EnergyInput(energy, energyPerTick).write(e);
            in.add(e);
        }
        json.add("inputs", in);
        JsonArray out = new JsonArray();
        JsonArray decorators = new JsonArray();
        for (DraftEntry e : outputs) {
            if (e.chance >= 1) {
                out.add(e.json());
                continue;
            }
            JsonObject bonus = new JsonObject();
            bonus.addProperty("type", "bonus");
            bonus.addProperty("chance", e.chance);
            JsonArray bonusOutputs = new JsonArray();
            bonusOutputs.add(e.json());
            bonus.add("outputs", bonusOutputs);
            decorators.add(bonus);
        }
        json.add("outputs", out);
        if (decorators.size() > 0) json.add("decorators", decorators);
        return json;
    }

    private void check(int number) {
        if (number < 1 || number > size()) {
            throw new IllegalArgumentException("no entry number " + number + " (1.." + size() + ")");
        }
    }

    private DraftEntry at(int number) {
        return number <= inputs.size() ? inputs.get(number - 1) : outputs.get(number - inputs.size() - 1);
    }

    /** Adds the entry, or adds its amount to an entry that differs only in amount. Throws IAE on int overflow. */
    private static void merge(List<DraftEntry> list, DraftEntry entry) {
        for (DraftEntry existing : list) {
            if (existing.sameExceptAmount(entry)) {
                long sum = (long) existing.amount() + entry.amount();
                if (sum > Integer.MAX_VALUE) throw new IllegalArgumentException("amount overflows int: " + sum);
                existing.setAmount((int) sum);
                return;
            }
        }
        list.add(entry);
    }
}
