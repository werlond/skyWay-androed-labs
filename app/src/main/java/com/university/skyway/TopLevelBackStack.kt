package com.university.skyway

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class TopLevelBackStack(startKey: Route) {
    private val backStacks = mutableMapOf<Route, SnapshotStateList<Route>>()

    init {
        listOf(SearchTab, FavouritesTab, AccountTab).forEach { tab ->
            backStacks[tab] = mutableStateListOf(tab)
        }
    }

    var currentTopLevel: Route by mutableStateOf(startKey)
        private set
    var returnAfterLogin: Route? by mutableStateOf(null)

    val currentStack: SnapshotStateList<Route>
        get() = backStacks.getValue(currentTopLevel)

    val displayStack: List<Route>
        get() = if (currentTopLevel == SearchTab) currentStack
        else backStacks.getValue(SearchTab) + currentStack

    fun addTopLevel(key: Route) {
        if (key in backStacks) {
            currentTopLevel = key
        }
    }

    fun navigate(route: Route) {
        if (route in backStacks.keys) {
            currentTopLevel = route
        } else {
            currentStack.add(route)
        }
    }

    fun returnToTabRoot(tab: Route) {
        val stack = backStacks.getValue(tab)
        while (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        }
    }

    fun goBack(): Boolean {
        return when {
            currentStack.size > 1 -> {
                currentStack.removeAt(currentStack.lastIndex)
                true
            }
            currentTopLevel != SearchTab -> {
                currentTopLevel = SearchTab
                true
            }
            else -> false
        }
    }

    companion object {
        val Saver = Saver<TopLevelBackStack, String>(
            save = { stack ->
                Json.encodeToString(
                    SavedNavigation(
                        currentTab = stack.currentTopLevel,
                        tabStacks = stack.backStacks.values.map { it.toList() },
                        returnAfterLogin = stack.returnAfterLogin
                    )
                )
            },
            restore = { encoded ->
                val saved = Json.decodeFromString<SavedNavigation>(encoded)
                TopLevelBackStack(saved.currentTab).apply {
                    for (routes in saved.tabStacks) {
                        val stack = backStacks.getValue(routes.first())
                        stack.clear()
                        stack.addAll(routes)
                    }
                    returnAfterLogin = saved.returnAfterLogin
                }
            }
        )
    }
}

@Serializable
private data class SavedNavigation(
    val currentTab: Route,
    val tabStacks: List<List<Route>>,
    val returnAfterLogin: Route?
)
