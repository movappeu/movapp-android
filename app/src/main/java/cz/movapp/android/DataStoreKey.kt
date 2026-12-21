package cz.movapp.android

import java.lang.reflect.Type

/**
 * @param name
 * @param type Use a Java class or TypeToken.getParameterized for a generic type.
 */
data class DataStoreKey<T>(val name: String, val type: Type? = null) {
}