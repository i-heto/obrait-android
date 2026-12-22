package com.heto.obrait.ui

import androidx.compose.runtime.*
import com.heto.obrait.net.friendly
import kotlinx.coroutines.CancellationException

/** Three states every screen handles explicitly: loading, loaded, failed-with-retry. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val value: T) : Load<T>
    data class Err(val message: String) : Load<Nothing>
}

/**
 * Runs [block] whenever [key] changes and folds every outcome into a Load.
 * Cancellation is rethrown so a screen that leaves does not report a fake error.
 */
@Composable
fun <T> rememberLoad(vararg key: Any?, block: suspend () -> T): Pair<Load<T>, () -> Unit> {
    var state by remember(*key) { mutableStateOf<Load<T>>(Load.Loading) }
    var nonce by remember(*key) { mutableIntStateOf(0) }
    LaunchedEffect(nonce, *key) {
        state = Load.Loading
        state = try {
            Load.Ok(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Load.Err(e.friendly())
        }
    }
    return state to { nonce++ }
}
