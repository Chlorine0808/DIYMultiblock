package chlorine.diymultiblock.core.energy;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.intellij.lang.annotations.MagicConstant;

import com.gtnewhorizon.gtnhlib.capability.CapabilityProvider;

import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.energy.capability.EnergyIO;
import chlorine.diymultiblock.core.energy.capability.EnergySink;
import chlorine.diymultiblock.core.energy.capability.EnergySource;
import chlorine.diymultiblock.core.energy.capability.cofh.CoFHEnergyHandler;
import chlorine.diymultiblock.core.energy.capability.cofh.CoFHEnergyProvider;
import chlorine.diymultiblock.core.energy.capability.cofh.CoFHEnergyReceiver;
import chlorine.diymultiblock.core.energy.capability.dmb.DMBEnergySink;
import chlorine.diymultiblock.core.energy.capability.dmb.DMBEnergySource;
import chlorine.diymultiblock.core.energy.capability.ic2.IC2EnergySink;
import chlorine.diymultiblock.core.energy.capability.ic2.IC2EnergySource;
import cofh.api.energy.IEnergyHandler;
import cofh.api.energy.IEnergyProvider;
import cofh.api.energy.IEnergyReceiver;

public class EnergyUtils {

    private static int counter = 0;
    public static final int WRAP_HANDLER = 0b1 << counter++;
    public static final int FOR_INSERTS = 0b1 << counter++;
    public static final int FOR_EXTRACTS = 0b1 << counter++;
    public static final int WRAP_COFH = 0b1 << counter++;
    public static final int WRAP_IC2 = 0b1 << counter++;
    public static final int DEFAULT = WRAP_HANDLER | FOR_INSERTS | FOR_EXTRACTS | WRAP_COFH | WRAP_IC2;

    public static EnergySource getEnergySource(Object obj, ForgeDirection side) {
        return getEnergySource(obj, side, DEFAULT);
    }

    public static EnergySource getEnergySource(Object obj, ForgeDirection side,
        @MagicConstant(flagsFromClass = EnergyUtils.class) int usage) {
        if ((usage & FOR_EXTRACTS) == 0) {
            return null;
        }

        if (obj instanceof EnergySource source) {
            return source;
        }

        if (obj instanceof CapabilityProvider capabilityProvider) {
            EnergySource source = capabilityProvider.getCapability(EnergySource.class, side);

            if (source != null) {
                return source;
            }
        }

        if (obj instanceof IDMBEnergySource provider) {
            EnergySource source = new DMBEnergySource(provider, side);

            if (source != null) {
                return source;
            }
        }

        if ((usage & WRAP_COFH) != 0) {
            EnergyIO cofh = wrapCoFHEnergy(obj, side);
            if (cofh != null) {
                return cofh;
            }
        }

        if ((usage & WRAP_IC2) != 0 && MachineryConfig.ic2Capability) {
            EnergyIO ic2 = wrapIC2Energy(obj, side);
            if (ic2 != null) {
                return ic2;
            }
        }

        return null;
    }

    public static EnergySink getEnergySink(Object obj, ForgeDirection side) {
        return getEnergySink(obj, side, DEFAULT);
    }

    public static EnergySink getEnergySink(Object obj, ForgeDirection side,
        @MagicConstant(flagsFromClass = EnergyUtils.class) int usage) {
        if ((usage & FOR_INSERTS) == 0) {
            return null;
        }

        if (obj instanceof EnergySink sink) {
            return sink;
        }

        if (obj instanceof CapabilityProvider capabilityProvider) {
            EnergySink sink = capabilityProvider.getCapability(EnergySink.class, side);

            if (sink != null) {
                return sink;
            }
        }

        if (obj instanceof IDMBEnergySink receiver) {
            EnergySink source = new DMBEnergySink(receiver, side);

            if (source != null) {
                return source;
            }
        }

        if ((usage & WRAP_COFH) != 0) {
            EnergyIO cofh = wrapCoFHEnergy(obj, side);
            if (cofh != null) {
                return cofh;
            }
        }

        if ((usage & WRAP_IC2) != 0 && MachineryConfig.ic2Capability) {
            EnergyIO ic2 = wrapIC2Energy(obj, side);
            if (ic2 != null) {
                return ic2;
            }
        }

        return null;
    }

    public static EnergyIO wrapCoFHEnergy(Object obj, ForgeDirection side) {

        try {
            // IEnergyHandler
            Class<?> handlerClass = Class.forName("cofh.api.energy.IEnergyHandler");
            if (handlerClass.isInstance(obj)) {
                return new CoFHEnergyHandler((IEnergyHandler) obj, side);
            }
        } catch (ClassNotFoundException ignored) {}

        try {
            // IEnergyProvider
            Class<?> providerClass = Class.forName("cofh.api.energy.IEnergyProvider");
            if (providerClass.isInstance(obj)) {
                return new CoFHEnergyProvider((IEnergyProvider) obj, side);
            }
        } catch (ClassNotFoundException ignored) {}

        try {
            // IEnergyReceiver
            Class<?> receiverClass = Class.forName("cofh.api.energy.IEnergyReceiver");
            if (receiverClass.isInstance(obj)) {
                return new CoFHEnergyReceiver((IEnergyReceiver) obj, side);
            }
        } catch (ClassNotFoundException ignored) {}

        return null;
    }

    public static EnergyIO wrapIC2Energy(Object obj, ForgeDirection side) {
        if (obj == null) {
            return null;
        }

        // IC2 IEnergySink
        try {
            Class<?> sinkClass = Class.forName("ic2.api.energy.tile.IEnergySink");
            if (sinkClass.isInstance(obj)) {
                return new IC2EnergySink((TileEntity) obj, side);
            }
        } catch (ClassNotFoundException ignored) {}

        // IC2 IEnergySource
        try {
            Class<?> sourceClass = Class.forName("ic2.api.energy.tile.IEnergySource");
            if (sourceClass.isInstance(obj)) {
                return new IC2EnergySource((TileEntity) obj, side);
            }
        } catch (ClassNotFoundException ignored) {}

        return null;
    }
}
