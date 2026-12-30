package chlorine.diymultiblock.common.integration.structurelib;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.IntSupplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentItemName;
import com.gtnewhorizon.structurelib.alignment.constructable.IMultiblockInfoContainer;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;

import chlorine.diymultiblock.api.modular.IMachineController;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.common.tile.TEMachineController;
import chlorine.diymultiblock.structure.BuildSettings;
import chlorine.diymultiblock.structure.ClickChat;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.OpenCells;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.StructurePreviewPlan;
import chlorine.diymultiblock.structure.SurvivalPhases;
import chlorine.diymultiblock.structure.SurvivalSteps;
import chlorine.diymultiblock.util.Logger;

/**
 * StructureLib info container for the modular Machine Controller.
 * Supports both the controller's current structure definition and
 * blueprint-triggered structure display.
 */
public class MachineControllerInfoContainer implements IMultiblockInfoContainer<TEMachineController> {

    @Override
    public void construct(ItemStack triggerStack, boolean hintsOnly, TEMachineController ctx, ExtendedFacing facing) {
        String structureName = getStructureName(triggerStack, ctx);

        IStructureDefinition<IMachineController> def = getStructureDefinition(structureName, ctx);
        if (def == null) {
            notifyStructureNotFound(ctx, structureName);
            return;
        }

        Plan plan = plan(triggerStack, structureName, ctx);
        try {
            def.buildOrHints(
                ctx,
                triggerStack,
                plan.piece,
                ctx.getWorldObj(),
                ctx.getExtendedFacing(),
                ctx.xCoord,
                ctx.yCoord,
                ctx.zCoord,
                plan.offset[0],
                plan.offset[1],
                plan.offset[2],
                hintsOnly);
        } catch (NoSuchElementException e) {
            notifyStructureNotFound(ctx, plan.piece);
            return;
        }
        for (StructurePreviewPlan.Placement side : plan.sides) {
            IStructureDefinition<IMachineController> sideDef = CustomStructureRegistry.getDefinition(side.structure);
            if (sideDef == null) continue;
            sideDef.buildOrHints(
                ctx,
                triggerStack,
                side.piece,
                ctx.getWorldObj(),
                ctx.getExtendedFacing(),
                ctx.xCoord,
                ctx.yCoord,
                ctx.zCoord,
                side.baseOffset[0],
                side.baseOffset[1],
                side.baseOffset[2],
                hintsOnly);
        }
    }

    @Override
    public int survivalConstruct(ItemStack triggerStack, int elementBudget, ISurvivalBuildEnvironment env,
        TEMachineController ctx, ExtendedFacing facing) {
        String structureName = getStructureName(triggerStack, ctx);

        IStructureDefinition<IMachineController> def = getStructureDefinition(structureName, ctx);
        if (def == null) {
            notifyStructureNotFound(ctx, structureName);
            return 0;
        }

        Plan plan = plan(triggerStack, structureName, ctx);
        return ClickChat.during(() -> {
            int machine;
            try {
                machine = SurvivalPhases
                    .run(elementBudget, budget -> build(def, plan.piece, plan.offset, budget, triggerStack, env, ctx));
            } catch (NoSuchElementException e) {
                notifyStructureNotFound(ctx, plan.piece);
                return 0;
            }
            List<IntSupplier> sides = new ArrayList<>();
            for (StructurePreviewPlan.Placement side : plan.sides) {
                IStructureDefinition<IMachineController> sideDef = CustomStructureRegistry
                    .getDefinition(side.structure);
                if (sideDef == null) continue;
                sides.add(
                    () -> SurvivalPhases.run(
                        elementBudget,
                        budget -> build(sideDef, side.piece, side.baseOffset, budget, triggerStack, env, ctx)));
            }
            int result = SurvivalSteps.combine(machine, sides);
            if (result != -1) tellShortfall(def, plan, triggerStack, env, ctx);
            return result;
        });
    }

    private static int build(IStructureDefinition<IMachineController> def, String piece, int[] offset, int budget,
        ItemStack trigger, ISurvivalBuildEnvironment env, TEMachineController ctx) {
        return def.survivalBuild(
            ctx,
            trigger,
            piece,
            ctx.getWorldObj(),
            ctx.getExtendedFacing(),
            ctx.xCoord,
            ctx.yCoord,
            ctx.zCoord,
            offset[0],
            offset[1],
            offset[2],
            budget,
            env,
            false);
    }

    /**
     * Names, once per click, what the cells still open need beyond what the builder carries (SH2). Blocks already
     * standing are not counted again, and a complete machine says nothing.
     */
    private static void tellShortfall(IStructureDefinition<IMachineController> def, Plan plan, ItemStack trigger,
        ISurvivalBuildEnvironment env, TEMachineController ctx) {
        EntityPlayer actor = env.getActor();
        if (actor == null) return;
        List<List<ItemStack>> open = OpenCells.during(() -> {
            build(def, plan.piece, plan.offset, Integer.MAX_VALUE, trigger, env, ctx);
            for (StructurePreviewPlan.Placement side : plan.sides) {
                IStructureDefinition<IMachineController> sideDef = CustomStructureRegistry
                    .getDefinition(side.structure);
                if (sideDef != null) build(sideDef, side.piece, side.baseOffset, Integer.MAX_VALUE, trigger, env, ctx);
            }
        });
        Map<ItemStack, Integer> missing = OpenCells.shortfall(open, env.getSource());
        if (missing.isEmpty()) return;
        actor.addChatComponentMessage(shortfallLine(missing));
    }

    /** Sends each item as a stack, so the client names it in its own language. */
    static IChatComponent shortfallLine(Map<ItemStack, Integer> missing) {
        IChatComponent names = new ChatComponentText("");
        missing.forEach((stack, n) -> {
            if (!names.getSiblings()
                .isEmpty()) names.appendText(", ");
            names.appendSibling(new ChatComponentItemName(stack))
                .appendText(" x" + n);
        });
        IChatComponent line = new ChatComponentTranslation("message.machine_blueprint.missing", names);
        line.getChatStyle()
            .setColor(EnumChatFormatting.YELLOW);
        return line;
    }

    /**
     * A trigger that is not a machine blueprint, such as StructureLib's hologram projector, stands in
     * for the blueprint in the controller's slot, so it shows and builds the form chosen there (C6 P10).
     */
    @Override
    public ISurvivalConstructable toConstructable(TEMachineController te, ExtendedFacing facing) {
        return new ISurvivalConstructable() {

            @Override
            public void construct(ItemStack trigger, boolean hintsOnly) {
                MachineControllerInfoContainer.this.construct(effectiveTrigger(trigger, te), hintsOnly, te, facing);
            }

            @Override
            public int survivalConstruct(ItemStack trigger, int elementBudget, ISurvivalBuildEnvironment env) {
                return MachineControllerInfoContainer.this
                    .survivalConstruct(effectiveTrigger(trigger, te), elementBudget, env, te, facing);
            }

            @Override
            public String[] getStructureDescription(ItemStack trigger) {
                return getDescription(effectiveTrigger(trigger, te));
            }
        };
    }

    static ItemStack effectiveTrigger(ItemStack trigger, TEMachineController te) {
        if (trigger != null && trigger.getItem() instanceof ItemMachineBlueprint) return trigger;
        ItemStack slot = te.getBlueprintStack();
        if (slot != null && slot.getItem() instanceof ItemMachineBlueprint
            && ItemMachineBlueprint.getStructureName(slot) != null) {
            return slot;
        }
        return trigger;
    }

    /** The piece, offset and side structures a trigger builds. */
    private static final class Plan {

        final String piece;
        final int[] offset;
        final List<StructurePreviewPlan.Placement> sides;

        Plan(String piece, int[] offset, List<StructurePreviewPlan.Placement> sides) {
            this.piece = piece;
            this.offset = offset;
            this.sides = sides;
        }
    }

    /** What the blueprint's build settings ask for; the shortest form without sides for other triggers. */
    private Plan plan(ItemStack triggerStack, String structureName, TEMachineController ctx) {
        String name = structureName != null ? structureName : ctx.getStructurePieceName();
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(name);
        if (entry == null) return new Plan(name, getOffset(structureName, ctx), Collections.emptyList());
        Map<String, Integer> values = settingsOf(triggerStack).clampTo(entry)
            .planValues(entry);
        String piece = StructurePreviewPlan.piece(entry, values);
        int[] offset = piece.equals(name) ? getOffset(structureName, ctx)
            : CustomStructureRegistry.getControllerOffset(piece);
        return new Plan(piece, offset, StructurePreviewPlan.sidePlacements(entry, values));
    }

    private static BuildSettings settingsOf(ItemStack trigger) {
        if (trigger == null || !(trigger.getItem() instanceof ItemMachineBlueprint) || !trigger.hasTagCompound()) {
            return BuildSettings.fromNbt(null);
        }
        return BuildSettings.fromNbt(
            trigger.getTagCompound()
                .getCompoundTag(BuildSettings.NBT_KEY));
    }

    /**
     * Notify that a structure was not found.
     * Logs to console and notifies any connected player.
     */
    private void notifyStructureNotFound(TEMachineController ctx, String structureName) {
        String msg = "[Machine] Structure '" + structureName + "' not found!";
        Logger.warn(msg);

        // Try to notify client (if this is being triggered by a player action)
        if (ctx != null && ctx.getWorldObj() != null && !ctx.getWorldObj().isRemote) {
            // This is server-side, we can't directly send chat here
            // The chat message will be sent by other code paths if needed
        }
    }

    @Override
    public String[] getDescription(ItemStack stack) {
        String structureName = null;
        if (stack != null) {
            if (stack.getItem() instanceof ItemMachineBlueprint) {
                structureName = ItemMachineBlueprint.getStructureName(stack);
            } else if (stack.hasTagCompound()) {
                if (stack.getTagCompound()
                    .hasKey("customStructureName")) {
                    structureName = stack.getTagCompound()
                        .getString("customStructureName");
                } else if (stack.getTagCompound()
                    .hasKey("customStructure")) {
                        structureName = stack.getTagCompound()
                            .getString("customStructure");
                    }
            }
        }

        if (structureName != null && !structureName.isEmpty()) {
            return StructurePreviewPlan.description(structureName);
        }
        // StructureLib loops over the lines, so null would crash the projector.
        return new String[0];
    }

    /**
     * Get the structure name from trigger stack (blueprint) or controller.
     */
    private String getStructureName(ItemStack triggerStack, TEMachineController ctx) {
        // Priority 1: Blueprint item
        if (triggerStack != null && triggerStack.getItem() instanceof ItemMachineBlueprint) {
            String name = ItemMachineBlueprint.getStructureName(triggerStack);
            if (name != null && !name.isEmpty()) {
                return name;
            }
        }

        // Priority 2: Controller's stored structure
        String controllerStructure = ctx.getCustomStructureName();
        if (controllerStructure != null && !controllerStructure.isEmpty()) {
            return controllerStructure;
        }

        return null;
    }

    /**
     * Get the structure definition for the given structure name.
     */
    private IStructureDefinition<IMachineController> getStructureDefinition(String structureName,
        TEMachineController ctx) {
        if (structureName != null && !structureName.isEmpty()) {
            IStructureDefinition<IMachineController> def = CustomStructureRegistry.getDefinition(structureName);
            if (def != null) {
                return def;
            }
        }
        return null;
    }

    /**
     * Get the offset for the structure.
     * Custom structures calculate offset from the 'Q' controller position.
     */
    private int[] getOffset(String structureName, TEMachineController ctx) {
        if (structureName != null && !structureName.isEmpty()) {
            // Where Q stands in the registered shape, the same offset the formation check uses.
            IStructureEntry entry = StructureManager.getInstance()
                .getCustomStructure(structureName);
            return CustomStructureRegistry.displayOffset(
                structureName,
                entry != null ? entry.getControllerOffset() : null,
                new int[] { 0, 0, 1 });
        }
        // Use controller's default offset
        int[][] offsets = ctx.getOffSet();
        return offsets[0];
    }
}
