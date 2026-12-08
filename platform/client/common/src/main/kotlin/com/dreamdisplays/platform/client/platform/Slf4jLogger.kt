package com.dreamdisplays.platform.client.platform

import com.dreamdisplays.api.platform.capability.PlatformLogger
import org.slf4j.LoggerFactory

/**
 * [PlatformLogger] over `SLF4J`; [child] loggers nest names as `parent/child`.
 */
class Slf4jLogger(private val name: String) : PlatformLogger {
    private val delegate = LoggerFactory.getLogger(name)

    override fun info(message: String) = delegate.info(message)

    override fun warn(message: String) = delegate.warn(message)

    override fun error(message: String, cause: Throwable?) = delegate.error(message, cause)

    override fun debug(message: String) = delegate.debug(message)

    override fun child(name: String): PlatformLogger = Slf4jLogger("${this.name}/$name")
}
