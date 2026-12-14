package chlorine.diymultiblock.api.modular;

import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.core.tileentity.ISidedIO;

/**
 * A modular port that participates in recipe execution. Recipe visitation,
 * sided IO and sided textures are machinery-specific, so they live here
 * rather than on IModularPort.
 */
public interface IVisitablePort extends IModularPort, ISidedIO, ISidedTexture {

    /**
     * Accept a visitor to perform operations on this port.
     */
    void accept(IRecipeVisitor visitor);
}
