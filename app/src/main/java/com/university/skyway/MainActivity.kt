package com.university.skyway

import android.Manifest
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.university.skyway.ui.theme.SkyWayTheme
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val skyWayApplication get() = application as SkyWayApplication
    private val ticketRepository get() = skyWayApplication.ticketsRepository
    private val purchasesRepository get() = skyWayApplication.purchasesRepository
    private var localNetworkAllowed by mutableStateOf(false)
    private var localNetworkPermissionDenied by mutableStateOf(false)
    private val requestLocalNetwork = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        localNetworkAllowed = granted
        localNetworkPermissionDenied = !granted
    }

    private val searchViewModel: SearchViewModel by viewModels {
        viewModelFactory {
            initializer { SearchViewModel(ticketRepository, createSavedStateHandle()) }
        }
    }
    private val accountViewModel: AccountViewModel by viewModels {
        viewModelFactory {
            initializer { AccountViewModel(AuthRepository, AppLanguagePreferences(applicationContext)) }
        }
    }
    private val myTicketsViewModel: MyTicketsViewModel by viewModels {
        viewModelFactory {
            initializer { MyTicketsViewModel(AuthRepository, purchasesRepository) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                snapshotFlow { localNetworkAllowed }.collectLatest { allowed ->
                    if (allowed) searchViewModel.syncWhileActive()
                }
            }
        }
        setContent {
            val accountState by accountViewModel.uiState.collectAsStateWithLifecycle()
            val myTicketsState by myTicketsViewModel.uiState.collectAsStateWithLifecycle()
            val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
            val purchasedTickets = (myTicketsState as? MyTicketsUiState.Loaded)?.purchasedTickets.orEmpty()
            val serverConnection = if (localNetworkAllowed) searchState.serverConnection
                else ServerConnection.PERMISSION_REQUIRED
            val networkPermissionPrompt: (@Composable () -> Unit)? = if (localNetworkAllowed) {
                null
            } else {
                {
                    LocalNetworkPermissionPrompt(
                        onRequest = ::requestLocalNetworkAccess,
                        onOpenSettings = if (localNetworkPermissionDenied) ::openAppSettings else null
                    )
                }
            }
            val darkTheme = when (accountState.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SkyWayLanguage(accountState.language) {
                SkyWayTheme(darkTheme = darkTheme) {
                    SkyWayApp(
                        iTicketRepository = ticketRepository,
                        purchasesRepository = purchasesRepository,
                        accountState = accountState,
                        myTicketsState = myTicketsState,
                        catalogResult = searchState.result,
                        serverConnection = serverConnection,
                        networkPermissionPrompt = networkPermissionPrompt,
                        onNetworkPermissionClick = ::handleLocalNetworkPermission,
                        onCheckServer = { localNetworkAllowed && searchViewModel.syncWithServer() },
                        onThemeChange = accountViewModel::changeTheme,
                        onEditName = accountViewModel::editName,
                        onSaveName = accountViewModel::saveName,
                        onLanguageChange = accountViewModel::changeLanguage,
                        onRefreshPurchases = {
                            when {
                                localNetworkAllowed -> myTicketsViewModel.refresh()
                                localNetworkPermissionDenied -> openAppSettings()
                                else -> requestLocalNetworkAccess()
                            }
                        },
                        onSignOut = accountViewModel::signOut
                    ) { onTicketClick ->
                        if (networkPermissionPrompt != null &&
                            (searchState.result == SearchResult.Loading || searchState.result == SearchResult.LoadFailed)
                        ) {
                            networkPermissionPrompt()
                        } else {
                            SearchScreen(
                                state = searchState,
                                onAction = searchViewModel::onAction,
                                onTicketClick = onTicketClick,
                                purchasedTickets = purchasedTickets
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        accountViewModel.refreshLanguage()
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        localNetworkAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN ||
            !isDebuggable ||
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        accountViewModel.refreshLanguage()
    }

    private fun requestLocalNetworkAccess() {
        requestLocalNetwork.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }

    private fun handleLocalNetworkPermission() {
        if (localNetworkPermissionDenied) openAppSettings() else requestLocalNetworkAccess()
    }

    private fun openAppSettings() {
        val appUri = Uri.fromParts("package", packageName, null)
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri))
    }
}

@Composable
private fun SkyWayLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        content()
        return
    }

    val context = LocalContext.current
    val systemConfiguration = LocalConfiguration.current
    val configuration = remember(systemConfiguration, language) {
        Configuration(systemConfiguration).apply {
            language.tag?.let { setLocale(Locale.forLanguageTag(it)) }
        }
    }
    val localizedContext = remember(context, configuration) {
        val localizedResources = context.createConfigurationContext(configuration).resources
        object : ContextWrapper(context) {
            override fun getResources() = localizedResources
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalResources provides localizedContext.resources,
        LocalConfiguration provides configuration,
        content = content
    )
}

@Composable
private fun LocalNetworkPermissionPrompt(onRequest: () -> Unit, onOpenSettings: (() -> Unit)?) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.tickets_local_network_needed))
        Button(onClick = onRequest) {
            Text(stringResource(R.string.tickets_allow_local_network))
        }
        if (onOpenSettings != null) {
            TextButton(onClick = onOpenSettings) {
                Text(stringResource(R.string.tickets_open_app_settings))
            }
        }
    }
}

@Composable
fun SkyWayApp(
    iTicketRepository: ITicketRepository,
    purchasesRepository: IPurchasesRepository,
    serverConnection: ServerConnection,
    onCheckServer: suspend () -> Boolean,
    accountState: AccountUiState = AccountUiState(),
    myTicketsState: MyTicketsUiState = MyTicketsUiState.SignInRequired,
    catalogResult: SearchResult = SearchResult.Idle,
    networkPermissionPrompt: (@Composable () -> Unit)? = null,
    onNetworkPermissionClick: () -> Unit = {},
    onThemeChange: (ThemeMode) -> Unit = {},
    onEditName: (FullName?) -> Unit,
    onSaveName: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onRefreshPurchases: () -> Unit = {},
    onSignOut: () -> Unit = {},
    searchContent: @Composable (onTicketClick: (TicketOption) -> Unit) -> Unit
) {
    val topLevelBackStack = rememberSaveable(saver = TopLevelBackStack.Saver) { TopLevelBackStack(SearchTab) }
    val purchasedTickets = (myTicketsState as? MyTicketsUiState.Loaded)?.purchasedTickets.orEmpty()
    val navigationScope = rememberCoroutineScope()
    var checkingAuthAccess by remember { mutableStateOf(false) }
    val authConnection = if (checkingAuthAccess && serverConnection == ServerConnection.AVAILABLE) {
        ServerConnection.CHECKING
    } else {
        serverConnection
    }

    fun withServerConnection(action: () -> Unit) {
        if (serverConnection != ServerConnection.AVAILABLE || checkingAuthAccess) return
        val source = topLevelBackStack.currentStack.last()
        checkingAuthAccess = true
        navigationScope.launch {
            try {
                if (onCheckServer() && topLevelBackStack.currentStack.last() == source) action()
            } finally {
                checkingAuthAccess = false
            }
        }
    }

    fun openLogin(returnTo: Route? = null) = withServerConnection {
        topLevelBackStack.returnAfterLogin = returnTo
        topLevelBackStack.navigate(AccountTab)
        if (topLevelBackStack.currentStack.last() == AccountTab) topLevelBackStack.navigate(Login)
    }

    fun goBack() {
        val returnTo = topLevelBackStack.returnAfterLogin
        if (returnTo != null && topLevelBackStack.currentStack.last() == Login) {
            topLevelBackStack.returnToTabRoot(AccountTab)
            topLevelBackStack.navigate(returnTo)
            topLevelBackStack.returnAfterLogin = null
        } else {
            topLevelBackStack.goBack()
        }
    }

    LaunchedEffect(accountState.profile?.email) {
        if (accountState.profile != null) {
            topLevelBackStack.returnToTabRoot(AccountTab)
            val returnTo = topLevelBackStack.returnAfterLogin
            if (returnTo != null && topLevelBackStack.currentTopLevel == AccountTab) {
                topLevelBackStack.navigate(returnTo)
            }
            topLevelBackStack.returnAfterLogin = null
        }
    }

    val entryProvider = entryProvider<NavKey> {
        entry<SearchTab> {
            ScreenContainer {
                searchContent { option ->
                    topLevelBackStack.navigate(TicketDetail(option.outbound.id, option.inbound?.id))
                }
            }
        }
        entry<FavouritesTab> {
            val canRefresh = serverConnection == ServerConnection.AVAILABLE
            LaunchedEffect(canRefresh) {
                if (canRefresh) onRefreshPurchases()
            }
            ScreenContainer {
                MyTicketsScreen(
                    state = myTicketsState,
                    connection = authConnection,
                    onLoginClick = { openLogin(FavouritesTab) },
                    onNetworkPermissionClick = onNetworkPermissionClick,
                    onRetry = onRefreshPurchases
                )
            }
        }
        entry<AccountTab> {
            ScreenContainer {
                AccountScreen(
                    state = accountState,
                    connection = authConnection,
                    onLoginClick = { openLogin() },
                    onNetworkPermissionClick = onNetworkPermissionClick,
                    onThemeChange = onThemeChange,
                    onEditName = onEditName,
                    onSaveName = onSaveName,
                    onLanguageChange = onLanguageChange,
                    onSignOut = onSignOut
                )
            }
        }
        entry<Login> {
            val loginViewModel = viewModel { LoginViewModel(AuthRepository) }
            val state by loginViewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(state.status) {
                if (state.status == LoginStatus.REQUEST_FAILED) onCheckServer()
            }
            ScreenContainer(permissionPrompt = networkPermissionPrompt) {
                LoginScreen(
                    state = state,
                    connection = authConnection,
                    onEmailChange = loginViewModel::changeEmail,
                    onPasswordChange = loginViewModel::changePassword,
                    onSubmit = loginViewModel::submit,
                    onRegistrationClick = { withServerConnection { topLevelBackStack.navigate(Registration) } }
                )
            }
        }
        entry<Registration> {
            val registrationViewModel = viewModel { RegistrationViewModel(AuthRepository) }
            val state by registrationViewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(state.status) {
                if (state.status == RegistrationStatus.REQUEST_FAILED) onCheckServer()
            }
            ScreenContainer(permissionPrompt = networkPermissionPrompt) {
                RegistrationScreen(
                    state = state,
                    connection = authConnection,
                    onNameChange = registrationViewModel::changeName,
                    onEmailChange = registrationViewModel::changeEmail,
                    onPasswordChange = registrationViewModel::changePassword,
                    onSubmit = registrationViewModel::submit,
                    onLoginClick = { topLevelBackStack.goBack() }
                )
            }
        }
        entry<TicketDetail> { key ->
            val detailViewModel = viewModel {
                TicketDetailViewModel(iTicketRepository, key.ticketId, key.returnTicketId)
            }
            val option by detailViewModel.option.collectAsStateWithLifecycle()
            ScreenContainer {
                TicketCatalogContent(
                    option = option,
                    catalogResult = catalogResult,
                    networkPermissionPrompt = networkPermissionPrompt
                ) { ticket ->
                    TicketDetailScreen(
                        option = ticket,
                        isPurchased = ticket != null && ticket.selection in purchasedTickets,
                        onBuyClick = {
                            topLevelBackStack.navigate(
                                Checkout(key.ticketId, key.returnTicketId, UUID.randomUUID().toString())
                            )
                        }
                    )
                }
            }
        }
        entry<Checkout> { key ->
            val checkoutViewModel = viewModel(key = accountState.profile?.email.orEmpty()) {
                CheckoutViewModel(
                    ticketsRepository = iTicketRepository,
                    ticketId = key.ticketId,
                    returnTicketId = key.returnTicketId,
                    purchaseId = key.purchaseId,
                    repository = purchasesRepository,
                    authRepository = AuthRepository
                )
            }
            val state by checkoutViewModel.uiState.collectAsStateWithLifecycle()
            val passenger by checkoutViewModel.passenger.collectAsStateWithLifecycle()
            val option by checkoutViewModel.option.collectAsStateWithLifecycle()
            val paid = (state as? CheckoutState.Paid)?.purchase
            val permissionPrompt = networkPermissionPrompt.takeIf { paid == null }
            ScreenContainer(permissionPrompt = permissionPrompt) {
                TicketCatalogContent(paid?.option ?: option, catalogResult, permissionPrompt) { ticket ->
                    CheckoutScreen(
                        option = ticket,
                        state = state,
                        passenger = passenger,
                        onPassengerNameChange = checkoutViewModel::changePassengerName,
                        isSignedIn = accountState.profile != null,
                        connection = authConnection,
                        onPay = checkoutViewModel::pay,
                        onLoginClick = { openLogin(SearchTab) },
                        onMyTicketsClick = {
                            topLevelBackStack.goBack()
                            topLevelBackStack.navigate(FavouritesTab)
                        }
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            SkyWayTopBar(
                showBackButton = topLevelBackStack.currentStack.size > 1,
                onBack = ::goBack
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
            onBack = ::goBack,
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

@Composable
private fun TicketCatalogContent(
    option: TicketOption?,
    catalogResult: SearchResult,
    networkPermissionPrompt: (@Composable () -> Unit)?,
    content: @Composable (TicketOption?) -> Unit
) {
    when {
        option != null -> content(option)
        networkPermissionPrompt != null -> networkPermissionPrompt()
        catalogResult == SearchResult.Loading -> Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator()
            Text(stringResource(R.string.tickets_loading))
        }
        catalogResult == SearchResult.LoadFailed -> Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RequestErrorMessage(R.string.tickets_load_failed)
        }
        else -> content(null)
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
fun ScreenContainer(permissionPrompt: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        content = permissionPrompt ?: content
    )
}
