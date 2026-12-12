package com.devpaul.pagocontrol.analytics

import com.devpaul.pagocontrol.platform.analytics.WalletContextState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WalletDiagnosticsObserverTest {
    @Test fun switchesAccountsAndClearsContextOnSignOut() = runTest {
        val accounts = MutableStateFlow<String?>("first")
        val first = MutableStateFlow(listOf("yape"))
        val second = MutableStateFlow(listOf("bim"))
        val updates = mutableListOf<Pair<List<String>, WalletContextState>>()
        backgroundScope.launch {
            observeWalletDiagnostics(accounts, { if (accounts.value == "first") first else second }) { packages, state ->
                updates += packages to state
            }
        }
        runCurrent()
        assertEquals(listOf("yape") to WalletContextState.LOADED, updates.last())
        first.value = listOf("yape", "bim")
        runCurrent()
        assertEquals(listOf("yape", "bim"), updates.last().first)
        accounts.value = "second"
        runCurrent()
        assertEquals(emptyList<String>() to WalletContextState.LOADING, updates[updates.lastIndex - 1])
        assertEquals(listOf("bim") to WalletContextState.LOADED, updates.last())
        accounts.value = null
        runCurrent()
        assertEquals(emptyList<String>() to WalletContextState.SIGNED_OUT, updates.last())
        first.value = listOf("stale")
        second.value = listOf("stale")
        runCurrent()
        assertEquals(WalletContextState.SIGNED_OUT, updates.last().second)
    }

    @Test fun failedReadClearsContextAndAnotherAccountCanStillLoad() = runTest {
        val accounts = MutableStateFlow<String?>("first")
        val updates = mutableListOf<Pair<List<String>, WalletContextState>>()
        backgroundScope.launch {
            observeWalletDiagnostics(accounts, { flow {
                if (accounts.value == "first") error("read failed")
                emit(listOf("bim"))
            } }) { packages, state -> updates += packages to state }
        }
        runCurrent()
        assertEquals(emptyList<String>() to WalletContextState.UNAVAILABLE, updates.last())
        accounts.value = "second"
        runCurrent()
        assertEquals(listOf("bim") to WalletContextState.LOADED, updates.last())
    }
}
