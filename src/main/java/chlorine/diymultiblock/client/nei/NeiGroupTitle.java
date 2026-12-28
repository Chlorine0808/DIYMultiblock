package chlorine.diymultiblock.client.nei;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;

/** The heading of a recipe group's page: the name players see on the machine, not the group's id. */
final class NeiGroupTitle {

    /** Room for a title between NEI's page arrows. */
    static final int WIDTH = 130;

    private NeiGroupTitle() {}

    static String of(String group, Iterable<? extends IStructureEntry> structures) {
        IStructureEntry only = null;
        int running = 0;
        for (IStructureEntry entry : structures) {
            if (entry == null || !entry.runsRecipeGroup(group)) continue;
            if (group.equals(entry.getName())) return shown(entry, group);
            only = entry;
            running++;
        }
        return running == 1 ? shown(only, group) : group;
    }

    private static String shown(IStructureEntry entry, String group) {
        return entry.getDisplayName() != null ? entry.getDisplayName() : group;
    }
}
