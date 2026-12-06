package chlorine.diymultiblock.api.structure.io;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;

/**
 * Requirement for redstone output ports ({@code redstoneOutput}) or input ports ({@code redstoneInput}).
 */
public class RedstoneRequirement implements IStructureRequirement {

    private final String type;
    private final int min;
    private final int max;

    public RedstoneRequirement(String type, int min, int max) {
        this.type = type;
        this.min = min;
        this.max = max;
    }

    @Override
    public String getType() {
        return type;
    }

    @Override
    public int getMinCount() {
        return min;
    }

    @Override
    public int getMaxCount() {
        return max;
    }

    @Override
    public boolean matches(World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te == null) return false;

        if (te instanceof IModularPort) {
            IModularPort port = (IModularPort) te;
            IPortType.Direction wanted = type.toLowerCase()
                .contains("input") ? IPortType.Direction.INPUT : IPortType.Direction.OUTPUT;
            return port.getPortType() == IPortType.Type.REDSTONE && port.getPortDirection() == wanted;
        }

        return false;
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        if (min != 0) json.addProperty("min", min);
        if (max != Integer.MAX_VALUE) json.addProperty("max", max);
        return json;
    }

    public static IStructureRequirement fromJson(String type, JsonObject json) {
        int min = json.has("min") ? json.get("min")
            .getAsInt() : 0;
        int max = json.has("max") ? json.get("max")
            .getAsInt() : Integer.MAX_VALUE;
        return new RedstoneRequirement(type, min, max);
    }
}
