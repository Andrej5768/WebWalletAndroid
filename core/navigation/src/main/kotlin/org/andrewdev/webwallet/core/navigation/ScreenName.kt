package org.andrewdev.webwallet.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * The name of a screen for the usage statistics: the type of its key and nothing else. A key carries tokens, ids
 * and filters in its arguments, so everything from the first bracket on is dropped. The name comes from the text a
 * data class prints, which survives code shrinking; a key that prints anything else has no name.
 */
fun NavKey.screenName(): String? =
    toString().substringBefore('(').removeSuffix("Key").takeIf { name ->
        name.isNotEmpty() && name.all(Char::isLetterOrDigit)
    }
