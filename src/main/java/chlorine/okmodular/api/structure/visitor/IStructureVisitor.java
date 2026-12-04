package chlorine.okmodular.api.structure.visitor;

import chlorine.okmodular.api.structure.core.IStructureEntry;
import chlorine.okmodular.api.structure.io.IStructureRequirement;

/**
 * Visitor interface for navigating structure definitions.
 */
public interface IStructureVisitor {

    void visit(IStructureEntry entry);

    void visit(IStructureRequirement requirement);
}
