package chlorine.diymultiblock.common.recipe.capture;

import java.util.List;

import chlorine.diymultiblock.api.modular.IModularPort;

/** Reads what one port holds as draft entries, written by the real IO classes. */
@FunctionalInterface
public interface PortCapturer {

    /** @param output true when the port is an output port, so entries are written as outputs */
    List<DraftEntry> capture(IModularPort port, boolean output);
}
