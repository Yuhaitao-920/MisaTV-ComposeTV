package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.player.PlayerScreen

private fun enc(value: String) = java.net.URLEncoder.encode(value, "UTF-8")
private fun dec(value: String) = runCatching { java.net.URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val phone = isPhone()
    val navItemRoutes = mainNavItems.map { it.route }
    val showBottomBar = phone && route in navItemRoutes
    var eulaVisible by remember { mutableStateOf(!SettingsStore.bool("eula_accepted", false)) }

    @Composable
    fun content() {
        NavHost(navController = nav, startDestination = "splash") {
            composable("splash") { SplashScreen { nav.navigate("home") { popUpTo("splash") { inclusive = true } } } }
            composable("home") {
                HomeScreen(
                    onDetail = { id -> nav.navigate("detail/${enc(id)}") },
                    onNavigate = { r -> nav.navigate(r) },
                )
            }
            composable("search") { SearchScreen(onDetail = { id -> nav.navigate("detail/${enc(id)}") }) }
            composable(
                "search/{query}",
                arguments = listOf(navArgument("query") { type = NavType.StringType }),
            ) { backStack ->
                SearchScreen(
                    onDetail = { id -> nav.navigate("detail/${enc(id)}") },
                    initialQuery = dec(backStack.arguments?.getString("query").orEmpty()),
                )
            }
            composable(
                "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { backStack ->
                val id = dec(backStack.arguments?.getString("id").orEmpty())
                DetailScreen(
                    id = id,
                    onPlay = { vodId, ep -> nav.navigate("play/${enc(vodId)}/$ep") },
                    onBack = { nav.popBackStack() },
                    onSearch = { keyword -> nav.navigate("search/${enc(keyword)}") },
                    onFolder = { vodId -> nav.navigate("dav/${enc(vodId)}") },
                )
            }
            composable(
                "play/{id}/{episode}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("episode") { type = NavType.IntType },
                ),
            ) { backStack ->
                val id = dec(backStack.arguments?.getString("id").orEmpty())
                val ep = backStack.arguments?.getInt("episode") ?: 0
                val vod = AppRepositories.detail(id)
                val title = vod?.title.orEmpty()
                PlayerScreen(
                    url = vod?.episodes?.getOrNull(ep)?.url.orEmpty(),
                    title = title,
                    vodId = id,
                    episode = ep,
                    onBack = { nav.popBackStack() },
                    onPrevious = {
                        if (ep > 0) nav.navigate("play/${enc(id)}/${ep - 1}") {
                            popUpTo("play/${enc(id)}/$ep") { inclusive = true }
                        }
                    },
                    onNext = {
                        if (ep < (vod?.episodes?.size ?: 1) - 1) nav.navigate("play/${enc(id)}/${ep + 1}") {
                            popUpTo("play/${enc(id)}/$ep") { inclusive = true }
                        }
                    },
                    onEpisodes = { nav.navigate("detail/${enc(id)}") },
                    onSource = { nav.navigate("search/${enc(title)}") },
                    onDownloads = { nav.navigate("videodownloads") },
                    onDetail = { nav.navigate("detail/${enc(id)}") },
                    onCast = { nav.navigate("features") },
                )
            }
            composable("live") {
                LiveScreen(
                    onPlay = { url -> nav.navigate("liveplay/${enc(url)}") },
                    onConfig = { nav.navigate("liveconfig") },
                )
            }
            composable("liveconfig") { LiveSourceConfigScreen { nav.popBackStack() } }
            composable(
                "liveplay/{url}",
                arguments = listOf(navArgument("url") { type = NavType.StringType }),
            ) { backStack ->
                PlayerScreen(
                    url = dec(backStack.arguments?.getString("url").orEmpty()),
                    title = "直播",
                    onBack = { nav.popBackStack() },
                )
            }
            composable("chase") {
                ChaseScreen { id -> nav.navigate("detail/${enc(id)}") }
            }
            composable(
                "library/{type}",
                arguments = listOf(navArgument("type") { type = NavType.StringType }),
            ) { backStack ->
                LibraryScreen(backStack.arguments?.getString("type").orEmpty()) { id -> nav.navigate("detail/${enc(id)}") }
            }
            composable("features") {
                FeaturesScreen(onBack = { nav.popBackStack() }, onSync = { nav.navigate("sync") })
            }
            composable("media") {
                MediaLibraryScreen(
                    onBack = { nav.popBackStack() },
                    onPlay = { name -> nav.navigate("play/${enc(name)}/0") },
                )
            }
            composable(
                "folder/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { backStack ->
                FolderScreen(
                    title = dec(backStack.arguments?.getString("id").orEmpty()),
                    onBack = { nav.popBackStack() },
                    onPlay = { id, ep -> nav.navigate("play/${enc(id)}/$ep") },
                )
            }
            composable(
                "dav/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { backStack ->
                DavBrowseScreen(
                    title = dec(backStack.arguments?.getString("id").orEmpty()),
                    onBack = { nav.popBackStack() },
                    onPlay = { name -> nav.navigate("play/${enc(name)}/0") },
                )
            }
            composable("downloads") { DownloadsScreen { nav.popBackStack() } }
            composable("videodownloads") {
                VideoDownloadsScreen(onBack = { nav.popBackStack() }, onDetail = { id -> nav.navigate("detail/${enc(id)}") })
            }
            composable("sync") { SyncScreen { nav.popBackStack() } }
            composable("category/{name}") { backStack ->
                CategoryScreen(
                    category = backStack.arguments?.getString("name").orEmpty(),
                    onDetail = { id -> nav.navigate("detail/${enc(id)}") },
                    onFilter = { nav.navigate("category/$it") },
                )
            }
            composable("settings") {
                SettingsScreen(onGroup = { nav.navigate(it) }, onBack = { nav.popBackStack() })
            }
            composable("group/{key}") { backStack ->
                SettingsGroupScreen(
                    group = backStack.arguments?.getString("key").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onNavigate = { r -> nav.navigate(r) },
                )
            }
            composable("logs") { LogScreen { nav.popBackStack() } }
            composable("site") { SiteManagerScreen { nav.popBackStack() } }
            composable("drive") {
                DriveScreen(onBack = { nav.popBackStack() }, onLogin = { nav.navigate("drivelogin/$it") })
            }
            composable("drivelogin/{id}") { backStack ->
                DriveLoginScreen(backStack.arguments?.getString("id").orEmpty()) { nav.popBackStack() }
            }
            composable("spider") {
                SpiderScreen(onBack = { nav.popBackStack() }, onManage = { nav.navigate("spidermanage") })
            }
            composable("spidermanage") { SpiderManagerScreen { nav.popBackStack() } }
            composable("about") { AboutScreen { nav.popBackStack() } }
        }
    }

    if (eulaVisible) {
        EulaDialog { eulaVisible = false }
    }

    if (showBottomBar) {
        Scaffold(
            bottomBar = {
                MobileBottomBar(currentRoute = route) { r ->
                    nav.navigate(r) {
                        popUpTo("home") { inclusive = false }
                        launchSingleTop = true
                    }
                }
            },
        ) { inner ->
            Box(Modifier.padding(inner)) { content() }
        }
    } else {
        content()
    }
}
