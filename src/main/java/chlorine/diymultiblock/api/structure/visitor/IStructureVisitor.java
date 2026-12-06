package chlorine.diymultiblock.api.structure.visitor;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.io.IStructureRequirement;

/**
 * Visitor interface for navigating structure definitions.
 */
public interface IStructureVisitor {

    void visit(IStructureEntry entry);

    void visit(IStructureRequirement requirement);
}
