package com.university.skyway

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.university.skyway.ui.theme.SkyWayTheme

class MainActivity : ComponentActivity() {
    private val ticketRepository = TicketsRepository
    private val searchViewModel: SearchViewModel by viewModels {
        viewModelFactory {
            initializer { SearchViewModel(ticketRepository, createSavedStateHandle()) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkyWayTheme {
                SkyWayApp(ticketRepository) { onTicketClick ->
                    val state by searchViewModel.uiState.collectAsStateWithLifecycle()
                    SearchScreen(
                        state = state,
                        onAction = searchViewModel::onAction,
                        onTicketClick = onTicketClick
                    )
                }
            }
        }
    }
}
@Composable
fun SkyWayApp(
    iTicketRepository: ITicketRepository,
    searchContent: @Composable (onTicketClick: (TicketOption) -> Unit) -> Unit
) {
    val topLevelBackStack = remember { TopLevelBackStack(SearchTab) }

    val entryProvider = entryProvider<NavKey> {
        entry<SearchTab> {
            ScreenContainer {
                searchContent { option ->
                    topLevelBackStack.navigate(TicketDetail(option.outbound.id, option.inbound?.id))
                }
            }
        }
        entry<FavouritesTab> {
            ScreenContainer {
                FavoritesScreen()
            }
        }
        entry<AccountTab> {
            ScreenContainer {
                AccountScreen(
                    onSettingsClick = { topLevelBackStack.navigate(AccountSettings) }
                )
            }
        }
        entry<TicketDetail> { key ->
            val detailViewModel = viewModel {
                TicketDetailViewModel(iTicketRepository, key.ticketId, key.returnTicketId)
            }
            ScreenContainer {
                TicketDetailScreen(option = detailViewModel.option)
            }
        }
        entry<AccountSettings> {
            ScreenContainer {
                AccountSettingsScreen()
            }
        }
    }

    Scaffold(
        topBar = {
            SkyWayTopBar(
                showBackButton = topLevelBackStack.currentStack.size > 1,
                onBack = { topLevelBackStack.goBack() }
            )
        },
        bottomBar = {
            NavigationBar {
                listOf(
                    Triple(SearchTab, Icons.Filled.Search, stringResource(R.string.tab_search)),
                    Triple(FavouritesTab, Icons.Filled.ConfirmationNumber, stringResource(R.string.tab_my_tickets)),
                    Triple(AccountTab, Icons.Filled.Person, stringResource(R.string.tab_account))
                ).forEach { (tab, icon, label) ->
                    NavigationBarItem(
                        selected = topLevelBackStack.currentTopLevel == tab,
                        onClick = { topLevelBackStack.addTopLevel(tab) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        NavDisplay(
            backStack = topLevelBackStack.displayStack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            onBack = { topLevelBackStack.goBack() },
            modifier = Modifier.padding(padding),
            transitionSpec = {
                slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 4 }
            },
            popTransitionSpec = {
                slideInHorizontally { -it / 4 } togetherWith slideOutHorizontally { it }
            },
            entryProvider = entryProvider
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkyWayTopBar(showBackButton: Boolean, onBack: () -> Unit) {
    CenterAlignedTopAppBar(
        navigationIcon = {
            if (showBackButton) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back)
                    )
                }
            }
        },
        title = {
            Box(
                modifier = Modifier
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun ScreenContainer(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        content = content
    )
}
