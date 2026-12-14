// Adapted from OKCore 26.10.31.1 (https://github.com/Shigure-Ruiseki/OKCore),
// licensed under LGPL-3.0. Modified for DIY Multiblock! on 2026-12-06.
package chlorine.diymultiblock.client.nei.base;

import codechicken.nei.recipe.ICraftingHandler;
import codechicken.nei.recipe.IUsageHandler;

public interface IRecipeHandlerBase extends ICraftingHandler, IUsageHandler {

    void prepare();
}
