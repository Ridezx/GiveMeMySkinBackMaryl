package net.ridez.horror.client;

import net.minecraft.client.Minecraft;
import net.ridez.horror.entity.custom.TraderEntity;
import net.ridez.horror.network.ModNetwork;

// The player's side of right-clicking a trader: the server has stopped it and turned it to face them, and asks for
// the Talk / Trade choice to be shown (with Quest when the character has a quest for the players now).
public class TraderTalkClient {
    private TraderTalkClient() {
    }

    public static void openChoice(int pEntityId, boolean pTrades, boolean pQuest) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getEntity(pEntityId) instanceof TraderEntity trader) {
            minecraft.setScreen(new TraderChoiceScreen(trader, pTrades, pQuest));
        } else {
            ModNetwork.sendToServer(new ModNetwork.TraderAction(pEntityId, ModNetwork.TraderAction.Choice.LEAVE));
        }
    }

    private static long lastFace;

    // While talking to a character (their buttons or the conversation open): the player's view turns slowly to the
    // middle of them, easing in, never snapping (called every frame by the two screens).
    static void face(TraderEntity pTrader) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        long now = net.minecraft.Util.getMillis();
        float dt = lastFace == 0 || now - lastFace > 200 ? 0.016F : (now - lastFace) / 1000.0F;
        lastFace = now;
        net.minecraft.world.phys.Vec3 eye = minecraft.player.getEyePosition();
        net.minecraft.world.phys.Vec3 middle = pTrader.getBoundingBox().getCenter().add(0, pTrader.getBbHeight() * 0.15, 0);
        double dx = middle.x - eye.x, dy = middle.y - eye.y, dz = middle.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        float k = 1 - (float) Math.exp(-dt * 4.5);                                // (about 90% of the way in half a second)
        float y = minecraft.player.getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - minecraft.player.getYRot()) * k;
        float p = minecraft.player.getXRot() + (pitch - minecraft.player.getXRot()) * k;
        minecraft.player.setYRot(y);
        minecraft.player.setXRot(p);
        minecraft.player.yRotO = y;
        minecraft.player.xRotO = p;
        minecraft.player.setYHeadRot(y);
    }

    // True while the player is still close enough to the trader to keep talking (the screens close otherwise).
    static boolean inReach(TraderEntity pTrader) {
        Minecraft minecraft = Minecraft.getInstance();
        return pTrader.isAlive() && !pTrader.isRemoved() && minecraft.player != null
                && minecraft.player.distanceToSqr(pTrader) <= TraderEntity.MAX_TALK_DISTANCE_SQR;
    }
}
