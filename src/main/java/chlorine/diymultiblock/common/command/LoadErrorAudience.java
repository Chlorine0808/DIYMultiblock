package chlorine.diymultiblock.common.command;

/** Who may get load errors and run /dmb reload: operators on a dedicated server, the owner alone otherwise. */
public final class LoadErrorAudience {

    private LoadErrorAudience() {}

    /** Errors: the owner of a world with one, whatever cheats say; operators of a dedicated server. */
    public static boolean mayRead(boolean dedicated, String owner, String name, boolean operator) {
        return dedicated ? operator : owner != null && owner.equals(name);
    }

    /** Reload: {@link #mayRead} and operator rights, so an owner without cheats is refused as before. */
    public static boolean mayReload(boolean dedicated, String owner, String name, boolean operator) {
        return operator && mayRead(dedicated, owner, name, operator);
    }

    /** A console, RCON or command block: operator rights on a dedicated server, else only the server itself. */
    public static boolean mayReadFromNonPlayer(boolean dedicated, boolean isServer, boolean operator) {
        return dedicated ? operator : isServer;
    }

    /** {@link #mayReadFromNonPlayer} that also needs operator rights. */
    public static boolean mayReloadFromNonPlayer(boolean dedicated, boolean isServer, boolean operator) {
        return operator && mayReadFromNonPlayer(dedicated, isServer, operator);
    }
}
