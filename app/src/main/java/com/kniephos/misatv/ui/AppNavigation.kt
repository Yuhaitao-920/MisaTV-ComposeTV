package com.kniephos.misatv.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.player.PlayerScreen

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "splash") {
        composable("splash") { SplashScreen { nav.navigate("home") { popUpTo("splash") { inclusive = true } } } }
        composable("home") {
            HomeScreen(
                onDetail = { id -> nav.navigate("detail/$id") },
                onNavigate = { route -> nav.navigate(route) },
            )
        }
        composable("search") { SearchScreen(onDetail = { id -> nav.navigate("detail/$id") }) }
        composable(
            "detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { backStack ->
            val id = backStack.arguments?.getString("id").orEmpty()
            DetailScreen(
                id = id,
                onPlay = { vodId, ep -> nav.navigate("play/$vodId/$ep") },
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
            val id = backStack.arguments?.getString("id").orEmpty()
            val ep = backStack.arguments?.getInt("episode") ?: 0
            val vod = AppRepositories.detail(id)
            val url = vod?.episodes?.getOrNull(ep)?.url.orEmpty()
            PlayerScreen(url = url, title = vod?.title.orEmpty(), onBack = { nav.popBackStack() })
        }
        composable("live") {
            LiveScreen(onPlay = { url -> nav.navigate("liveplay/${java.net.URLEncoder.encode(url, "UTF-8")}") })
        }
        composable(
            "liveplay/{url}",
            arguments = listOf(navArgument("url") { type = NavType.StringType }),
        ) { backStack ->
            val url = backStack.arguments?.getString("url").orEmpty()
            PlayerScreen(url = java.net.URLDecoder.decode(url, "UTF-8"), title = "直播", onBack = { nav.popBackStack() })
        }
        composable(
            "library/{type}",
            arguments = listOf(navArgument("type") { type = NavType.StringType }),
        ) { backStack ->
            LibraryScreen(backStack.arguments?.getString("type").orEmpty()) { id -> nav.navigate("detail/$id") }
        }
        composable("category/{name}") { backStack ->
            CategoryScreen(
                category = backStack.arguments?.getString("name").orEmpty(),
                onDetail = { id -> nav.navigate("detail/$id") },
                onFilter = { nav.navigate("category/$it") },
            )
        }
        composable("settings") {
            SettingsScreen(
                onGroup = { nav.navigate(it) },
                onBack = { nav.popBackStack() },
            )
        }
        composable("group/{key}") { backStack ->
            SettingsGroupScreen(backStack.arguments?.getString("key").orEmpty()) { nav.popBackStack() }
        }
        composable("drive") { DriveScreen { nav.popBackStack() } }
        composable("spider") { SpiderScreen { nav.popBackStack() } }
        composable("about") { AboutScreen { nav.popBackStack() } }
    }
}
