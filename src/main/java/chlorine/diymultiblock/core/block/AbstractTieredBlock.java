package chlorine.diymultiblock.core.block;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.apache.logging.log4j.Level;

import com.gtnewhorizon.gtnhlib.client.model.color.IBlockColor;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.core.tileentity.AbstractTE;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.common.registry.GameRegistry;

public abstract class AbstractTieredBlock<T extends AbstractTE> extends AbstractBlock<T> implements IBlockColor {

    private final Class<? extends TileEntity>[] teClasses;

    @SafeVarargs
    @SuppressWarnings("unchecked")
    protected AbstractTieredBlock(String name, Class<? extends TileEntity>... teClasses) {
        super(name, (Class<T>) teClasses[0]);
        this.teClasses = teClasses;
    }

    @Override
    protected void registerTileEntity() {
        for (int i = 0; i < teClasses.length; i++) {
            GameRegistry.registerTileEntity(teClasses[i], Reference.tileEntityId(i == 0 ? name : name + "_" + i));
        }
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        if (meta >= 0 && meta < teClasses.length) {
            try {
                return teClasses[meta].getDeclaredConstructor()
                    .newInstance();
            } catch (Exception e) {
                Logger.log(Level.ERROR, "Could not create tile entity for block " + name + " for class " + teClass);
            }
        }
        return null;
    }
}
