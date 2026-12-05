package com.chattriggers.ctjs.internal.mixins;

import com.chattriggers.ctjs.api.client.Client;
import com.chattriggers.ctjs.api.client.GameState;
import com.chattriggers.ctjs.api.triggers.TriggerType;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if <26.2 {
/*@Mixin(targets = "net.minecraft.client.Minecraft")
*///?} else {
@Mixin(targets = "net.minecraft.client.gui.Gui")
//?}
public abstract class GuiScreenMixin {
    //? if <26.2 {
    /*@Shadow @Nullable public Screen screen;
    *///?} else {
    @Shadow @Nullable public abstract Screen screen();
    //?}

    @Inject(method = "setScreen", at = @At("HEAD"))
    private void injectScreenOpened(Screen newScreen, CallbackInfo ci) {
        if (newScreen instanceof DisconnectedScreen)
            GameState.connectionFailed(((DisconnectedScreenAccessor) newScreen).getDetails().reason());
        //? if <26.2 {
        /*Screen previousScreen = this.screen;
        *///?} else {
        Screen previousScreen = this.screen();
        //?}
        if (previousScreen instanceof ConnectScreen && ((ConnectScreenAccessor) previousScreen).isAborted())
            GameState.cancelConnecting();
        if (newScreen != null) {
            Client.automatedAttackHeld = false;
            TriggerType.GUI_OPENED.triggerAll(newScreen, ci);
        }
    }

    @Inject(method = "setOverlay", at = @At("HEAD"))
    private void injectOverlayOpened(Overlay overlay, CallbackInfo ci) {
        if (overlay != null) {
            Client.unpressKeys();
        }
    }
}
