package com.chattriggers.ctjs.internal.mixins;

import com.chattriggers.ctjs.api.client.Client;
import com.chattriggers.ctjs.api.client.GameState;
import com.chattriggers.ctjs.api.world.Scoreboard;
import com.chattriggers.ctjs.api.world.TabList;
import com.chattriggers.ctjs.api.triggers.TriggerType;
import com.chattriggers.ctjs.internal.engine.CTEvents;
import com.chattriggers.ctjs.internal.engine.module.ModuleManager;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow @Nullable public ClientLevel level;
    @Shadow @Final public Options options;
    @Shadow public abstract ServerData getCurrentServer();
    @Shadow public abstract boolean hasSingleplayerServer();

    @ModifyExpressionValue(method = "pauseIfInactive", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;pauseOnLostFocus:Z", opcode = Opcodes.GETFIELD))
    private boolean v5$pauseIfInactive(boolean original) { return false; }

    @ModifyExpressionValue(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;isMouseGrabbed()Z"))
    private boolean v5$allowAttackWhileUngrabbed(boolean original) {
        return original || Client.isUngrabbed() || Client.automatedAttackHeld;
    }

    @Inject(method = "handleKeybinds()V", at = @At("HEAD"))
    private void v5$handleInputEvents(CallbackInfo ci) {
        if (!Client.isInputLocked()) return;
        for (KeyMapping key : options.keyHotbarSlots) {
            if (key.consumeClick()) key.setDown(false);
        }
    }

    @ModifyExpressionValue(method = "renderFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/FramerateLimitTracker;getFramerateLimit()I"))
    private int v5$limitMacroFps(int original) {
        return Client.isMacroEnabled() && Client.getLimitFps() ? Math.min(original, 30) : original;
    }

    @Inject(method = {"stop", "exitWorldAndClose"}, at = @At("HEAD"))
    private void v5$releaseMacroSettings(CallbackInfo ci) {
        Client.setMacroEnabled(false);
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void injectWorldUnload(ClientLevel world, CallbackInfo ci) {
        if (this.level != null && this.level != world) GameState.worldChanging();
        if (world == null) Client.unpressKeys();
        if (this.level == null && world != null) TriggerType.SERVER_CONNECT.triggerAll();
        else if (this.level != null && world == null) TriggerType.SERVER_DISCONNECT.triggerAll();
        if (this.level != null) {
            TriggerType.WORLD_UNLOAD.triggerAll();
            Scoreboard.INSTANCE.clearCustom$ctjs();
            TabList.INSTANCE.clearCustom$ctjs();
        }
    }

    @Inject(method = "setLevel", at = @At("TAIL"))
    private void injectWorldLoad(ClientLevel world, CallbackInfo ci) {
        if (world != null) {
            GameState.worldLoaded();
            TriggerType.WORLD_LOAD.triggerAll();
        }
    }

    @Inject(method = "disconnectFromWorld", at = @At("HEAD"), require = 0)
    private void injectManualDisconnect(Component reason, CallbackInfo ci) {
        Client.setMacroEnabled(false);
        boolean script = GameState.isScriptCall();
        GameState.markActive(script ? "script" : "manual", script ? "unattributed" : "user");
    }

    @Inject(method = "clearClientLevel", at = @At("HEAD"), require = 0)
    private void injectReconfiguration(Screen screen, CallbackInfo ci) {
        if (this.level == null) return;
        GameState.worldChanging();
        Client.unpressKeys();
        TriggerType.WORLD_UNLOAD.triggerAll();
        Scoreboard.INSTANCE.clearCustom$ctjs();
        TabList.INSTANCE.clearCustom$ctjs();
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"), require = 0)
    private void injectDisconnect2(Screen disconnectionScreen, boolean transferring, CallbackInfo ci) {
        offline$disconnect(transferring);
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"), require = 0)
    private void injectDisconnect3(Screen disconnectionScreen, boolean transferring, boolean clearChat, CallbackInfo ci) {
        offline$disconnect(transferring);
    }

    private void offline$disconnect(boolean transferring) {
        // ConnectScreen also disconnects an already unloaded world during a server transfer.
        if (this.level != null && !transferring) Client.setMacroEnabled(false);
        GameState.disconnecting(transferring);
        if (this.level != null) {
            Client.unpressKeys();
            TriggerType.WORLD_UNLOAD.triggerAll();
            TriggerType.SERVER_DISCONNECT.triggerAll();
            Scoreboard.INSTANCE.clearCustom$ctjs();
            TabList.INSTANCE.clearCustom$ctjs();
        }
    }

    @Inject(method = "run", at = @At("HEAD"))
    private void injectRun(CallbackInfo ci) {
        // Script entry registers KeyMappings. Finish before the first screen releases keys and saves options.
        ModuleManager.INSTANCE.entryPass();
        TriggerType.GAME_LOAD.triggerAll();
    }

    @Inject(method = "runTick", at = @At("HEAD"))
    private void injectRender(boolean tick, CallbackInfo ci) {
        CTEvents.RENDER_GAME.invoker().run();
    }
}
