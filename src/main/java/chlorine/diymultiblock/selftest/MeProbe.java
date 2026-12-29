package chlorine.diymultiblock.selftest;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import appeng.api.networking.storage.IStorageGrid;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.me.GridAccessException;
import appeng.me.helpers.IGridProxyable;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.selftest.judge.Observation;

/**
 * Puts an ME network beside an ME output port of the machine, and reads what arrived in it. Args: {@code port} ("item"
 * or "fluid").
 */
final class MeProbe {

    private MeProbe() {}

    /** A drive holding {@code cells} against the port, and a creative energy cell behind it. */
    static void link(MachineRig rig, JsonObject a) {
        TileEntity port = port(rig, a);
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = port.xCoord + d.offsetX, y = port.yCoord + d.offsetY, z = port.zCoord + d.offsetZ;
            int bx = x + d.offsetX, by = y + d.offsetY, bz = z + d.offsetZ;
            if (!rig.world()
                .isAirBlock(x, y, z)
                || !rig.world()
                    .isAirBlock(bx, by, bz))
                continue;
            rig.world()
                .setBlock(bx, by, bz, MachineRig.block("appliedenergistics2:tile.BlockCreativeEnergyCell"), 0, 3);
            rig.world()
                .setBlock(x, y, z, MachineRig.block("appliedenergistics2:tile.BlockDrive"), 0, 3);
            IInventory drive = (IInventory) rig.world()
                .getTileEntity(x, y, z);
            JsonArray cells = a.getAsJsonArray("cells");
            int slot = 0;
            for (JsonElement cell : cells) {
                drive.setInventorySlotContents(slot++, MachineRig.stack(cell.getAsString(), 1));
            }
            return;
        }
        throw new IllegalStateException("no free side on the ME port");
    }

    /** Records {@code linked}, {@code waiting}, and {@code net.<item id or fluid name>}. */
    static void record(MachineRig rig, JsonObject a, String label, Observation obs) {
        TileEntity port = port(rig, a);
        Map<String, String> out = new LinkedHashMap<>();
        out.put("waiting", Long.toString(waiting(port)));
        try {
            IStorageGrid storage = ((IGridProxyable) port).getProxy()
                .getStorage();
            out.put(
                "linked",
                ((IGridProxyable) port).getProxy()
                    .isActive() ? "1" : "0");
            for (IAEItemStack s : storage.getItemInventory()
                .getStorageList()) {
                out.put("net." + MachineRig.idOf(s.getItemStack()), Long.toString(s.getStackSize()));
            }
            for (IAEFluidStack s : storage.getFluidInventory()
                .getStorageList()) {
                out.put(
                    "net." + s.getFluid()
                        .getName(),
                    Long.toString(s.getStackSize()));
            }
        } catch (GridAccessException e) {
            out.put("linked", "0");
        }
        obs.nbt.put(label, out);
    }

    private static long waiting(TileEntity port) {
        NBTTagCompound nbt = TestSites.nbtOf(port);
        long total = 0;
        for (String key : new String[] { "cachedItems", "cachedFluids" }) {
            NBTTagList list = nbt.getTagList(key, 10);
            for (int i = 0; i < list.tagCount(); i++) {
                total += list.getCompoundTagAt(i)
                    .getLong("count");
            }
        }
        return total;
    }

    private static TileEntity port(MachineRig rig, JsonObject a) {
        IPortType.Type type = IPortType.Type.valueOf(
            a.get("port")
                .getAsString()
                .toUpperCase(Locale.ROOT));
        for (TileEntity t : rig.ports(false, type, TileEntity.class)) {
            if (t instanceof IGridProxyable) return t;
        }
        throw new IllegalStateException("the machine has no ME " + type + " output port");
    }
}
