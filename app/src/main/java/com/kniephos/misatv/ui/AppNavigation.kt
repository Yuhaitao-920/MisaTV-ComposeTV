package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kniephos.misatv.data.AppRepositories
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
    val libraryType = if (route == "library/{type}") backStack?.arguments?.getString("type") else null
    val currentTab = if (libraryType != null) "library/$libraryType" else route
    val showBottomBar = phone && currentTab in navItemRoutes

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
                "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { backStack ->
                val id = dec(backStack.arguments?.getString("id").orEmpty())
                DetailScreen(
                    id = id,
                    onPlay = { vodId, ep -> nav.navigate("play/${enc(vodId)}/$ep") },
                    onBack = { nav.popBackStack() },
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
                PlayerScreen(
                    url = vod?.episodes?.getOrNull(ep)?.url.orEmpty(),
                    title = vod?.title.orEmpty(),
                    vodId = id,
                    episode = ep,
                    onBack = { nav.popBackStack() },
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
            composable(
                "library/{type}",
                arguments = listOf(navArgument("type") { type = NavType.StringType }),
            ) { backStack ->
                LibraryScreen(backStack.arguments?.getString("type").orEmpty()) { id -> nav.navigate("detail/${enc(id)}") }
            }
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
                SettingsGroupScreen(backStack.arguments?.getString("key").orEmpty()) { nav.popBackStack() }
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

    if (showBottomBar) {
        Scaffold(
            bottomBar = {
                MobileBottomBar(currentRoute = currentTab) { r ->
                    nav.navigate(r) {
                        popUpTo("home") { inclusive = false }
                        launchSingleTop = true
                    }
                }
            },
        ) { inner ->
            androidx.compose.foundation.layout.Box(Modifier.padding(inner)) { content() }
        }
    } else {
        content()
    }
}
