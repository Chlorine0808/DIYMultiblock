package chlorine.diymultiblock.common.command;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/** Gives an operator who logs in the load error notice. */
public final class LoadErrorLoginNotice {

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new LoadErrorLoginNotice());
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player.worldObj.isRemote) return;
        LoadErrorReport.notice(event.player);
    }
}
