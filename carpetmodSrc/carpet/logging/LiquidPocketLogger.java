package carpet.logging;

import net.minecraft.server.MinecraftServer;

//AqCM option is [water|lava|all][:<minY>-<maxY>] or just <minY>-<maxY>, anything else is refused
public class LiquidPocketLogger extends Logger
{
    public LiquidPocketLogger(MinecraftServer server)
    {
        super(server, "liquidPocket", null, null, LogHandler.CHAT);
    }

    @Override
    public String getAcceptedOption(String arg)
    {
        return carpet.logging.logHelpers.LiquidPocketHelper.isValidOption(arg) ? arg : null;
    }
}
