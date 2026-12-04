//? if <1.19.3 {
package com.dreamdisplays.platform.client.compat.render.view

import com.mojang.math.Quaternion
import org.joml.Quaternionf

/**
 * Converts a `com.mojang.math.Quaternion` into its JOML equivalent.
 */
fun Quaternion.toJoml(): Quaternionf = Quaternionf(i(), j(), k(), r())
//?}
