package com.dreamdisplays.core.addon

import org.slf4j.Logger
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method

/**
 * A validated, annotated method of an addon. Only the addon's own methods are reflected,
 * so this is safe in remapped jars.
 */
internal class AddonMethod private constructor(
    private val target: Any,
    private val method: Method,
    private val arity: Int,
) {
    val description: String = "${target.javaClass.name}.${method.name}"

    /** Calls the method with the leading [arity] of [args]. */
    fun call(vararg args: Any?) {
        try {
            method.invoke(target, *args.copyOf(arity))
        } catch (e: InvocationTargetException) {
            throw e.targetException
        }
    }

    /** Like [call], but logs and swallows whatever the addon throws. */
    fun callSafely(logger: Logger, vararg args: Any?) {
        try {
            call(*args)
        } catch (t: Throwable) {
            logger.error("Addon handler {} threw.", description, t)
        }
    }

    companion object {
        /** Validates [method] against [available] and returns a callable handle. */
        fun of(target: Any, method: Method, annotation: String, available: List<Class<*>>): AddonMethod {
            val params = method.parameterTypes
            val fits = params.size <= available.size && params.indices.all { params[it].isAssignableFrom(available[it]) }
            require(fits) {
                "${target.javaClass.name}.${method.name} is annotated with @$annotation, so it must take " +
                    "(${available.joinToString { it.simpleName }}) or a leading part of it."
            }
            method.isAccessible = true
            return AddonMethod(target, method, params.size)
        }
    }
}

/** Finds the methods of [addon] (and its superclasses) carrying [annotation], validated against [available]. */
internal fun <A : Annotation> findAnnotated(addon: Any, annotation: Class<A>, vararg available: Class<*>): List<AddonMethod> {
    val found = ArrayList<AddonMethod>()
    var type: Class<*>? = addon.javaClass
    while (type != null && type != Any::class.java) {
        type.declaredMethods
            .filter { it.isAnnotationPresent(annotation) && !it.isSynthetic }
            .forEach { found += AddonMethod.of(addon, it, annotation.simpleName, available.toList()) }
        type = type.superclass
    }
    return found
}
