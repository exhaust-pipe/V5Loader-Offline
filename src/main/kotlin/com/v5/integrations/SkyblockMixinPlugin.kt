package com.v5.integrations

import org.objectweb.asm.tree.ClassNode
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin
import org.spongepowered.asm.mixin.extensibility.IMixinInfo

internal class SkyblockMixinPlugin : IMixinConfigPlugin {
    // @Pseudo still logs a class-loading warning for every missing feature. Probe without loading the mod.
    override fun shouldApplyMixin(targetClassName: String, mixinClassName: String): Boolean =
        javaClass.classLoader.getResource(targetClassName.replace('.', '/') + ".class") != null

    override fun onLoad(mixinPackage: String) {}
    override fun getRefMapperConfig(): String? = null
    override fun getMixins(): List<String>? = null
    override fun acceptTargets(myTargets: Set<String>, otherTargets: Set<String>) {}
    override fun preApply(targetClassName: String, targetClass: ClassNode, mixinClassName: String, mixinInfo: IMixinInfo) {}
    override fun postApply(targetClassName: String, targetClass: ClassNode, mixinClassName: String, mixinInfo: IMixinInfo) {}
}
