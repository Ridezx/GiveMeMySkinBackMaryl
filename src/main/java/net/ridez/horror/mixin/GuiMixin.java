package net.ridez.horror.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.ridez.horror.client.OdieFlash;
import net.ridez.horror.client.ToyGunClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Forge 1.21 has no event for drawing on the HUD (it was removed in 1.20.5). Before the HUD, the Toy Gun's scope
// overlay (under the hotbar, like the spyglass's); after it, Odie's "Careful." flash and Avolition's fade on top. Both draw nothing
// unless they're showing. While Avolition is loading the HUD isn't drawn at all, only its loading screen.
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void horrormod$toyGunScope(GuiGraphics pGuiGraphics, DeltaTracker pDeltaTracker, CallbackInfo ci) {
        if (net.ridez.horror.client.AvolitionRenderer.coverAlpha() > 0) {   // (Avolition loading: no HUD, only its screen)
            net.ridez.horror.client.AvolitionFade.render(pGuiGraphics);
            ci.cancel();
            return;
        }
        ToyGunClient.renderScope(pGuiGraphics);
        net.ridez.horror.client.TarOverlay.render(pGuiGraphics, pDeltaTracker.getGameTimeDeltaPartialTick(false));
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void horrormod$odieFlash(GuiGraphics pGuiGraphics, DeltaTracker pDeltaTracker, CallbackInfo ci) {
        OdieFlash.render(pGuiGraphics);
        net.ridez.horror.client.AvolitionFade.render(pGuiGraphics);
    }
}
