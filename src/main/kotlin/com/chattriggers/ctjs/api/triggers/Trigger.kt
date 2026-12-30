package com.chattriggers.ctjs.api.triggers

import com.chattriggers.ctjs.CTJS
import com.chattriggers.ctjs.internal.engine.JSLoader
import java.util.concurrent.atomic.AtomicLong

abstract class Trigger protected constructor(
    var method: Any,
    var type: ITriggerType,
) : Comparable<Trigger> {
    private var priority: Priority = Priority.NORMAL

    // Each registration has its own identity, even when a handler restarts during dispatch.
    internal class Registration(val trigger: Trigger) : Comparable<Registration> {
        val type = trigger.type

        fun callMethod(args: Array<out Any?>) {
            if (CTJS.isLoaded) JSLoader.triggerVoid(this, trigger.method, args)
        }

        override fun compareTo(other: Registration) = trigger.compareTo(other.trigger)
    }

    private companion object {
        val nextId = AtomicLong()
    }

    private val id = nextId.getAndIncrement()
    internal val generation = CTJS.scriptGeneration
    @Volatile internal var registration: Registration? = null
    val isRegistered get() = registration != null

    init {
        // See note for register method
        @Suppress("LeakingThis")
        register()
    }

    /**
     * Sets a trigger's priority using [Priority].
     * Highest runs first.
     * @param priority the priority of the trigger
     * @return the trigger for method chaining
     */
    fun setPriority(priority: Priority) = apply {
        synchronized(JSLoader) {
            // Binary search must still see the old sort key when removing this entry.
            if (this.priority != priority) {
                unregister()
                this.priority = priority
            }
            register()
        }
    }

    /**
     * Registers a trigger based on its type.
     * This is done automatically with TriggerRegister.
     * @return the trigger for method chaining
     */
    // NOTE: Class initialization cannot be done in this method. It is called in
    //       the init block above, and thus the child class version will not be
    //       run initially
    open fun register() = apply {
        JSLoader.addTrigger(this)
    }

    /**
     * Unregisters a trigger.
     * @return the trigger for method chaining
     */
    open fun unregister() = apply {
        JSLoader.removeTrigger(this)
    }

    protected fun callMethod(args: Array<out Any?>) {
        registration?.callMethod(args)
    }

    internal fun trigger(args: Array<out Any?>) {
        registration?.let { trigger(args, it) }
    }

    // Keep the original registration across filtering, including packet filters on the network thread.
    internal abstract fun trigger(args: Array<out Any?>, entry: Registration)

    override fun compareTo(other: Trigger): Int {
        val ordCmp = priority.ordinal.compareTo(other.priority.ordinal)
        return if (ordCmp == 0) {
            val hashCmp = hashCode().compareTo(other.hashCode())
            if (hashCmp == 0) id.compareTo(other.id) else hashCmp
        } else ordCmp
    }

    enum class Priority {
        //LOWEST IS RAN LAST
        HIGHEST,
        HIGH,
        NORMAL,
        LOW,
        LOWEST
    }
}
