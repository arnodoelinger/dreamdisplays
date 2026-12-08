package com.dreamdisplays.platform.client.compat.minecraft.resource

/**
 * A namespaced resource ID; `ResourceLocation` before 1.21.11.
 */
//? if >=1.21.11 {
typealias Identifier = net.minecraft.resources.Identifier
//?} else
/*typealias Identifier = net.minecraft.resources.ResourceLocation*/

fun identifier(namespace: String, path: String): Identifier =
    //? if >=1.21.1 {
    Identifier.fromNamespaceAndPath(namespace, path)
    //?} else
    /*Identifier(namespace, path)*/

fun vanillaIdentifier(path: String): Identifier = identifier("minecraft", path)
