package com.chattriggers.ctjs.api.triggers

class RegularTrigger(method: Any, triggerType: ITriggerType) : Trigger(method, triggerType) {
    override fun trigger(args: Array<out Any?>, entry: Registration) = entry.callMethod(args)
}
