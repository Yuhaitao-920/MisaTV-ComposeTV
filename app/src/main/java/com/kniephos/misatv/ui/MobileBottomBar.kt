package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.kniephos.misatv.R

data class NavItem(val route: String, val label: String, val icon: Int)

val mainNavItems = listOf(
    NavItem("home", "首页", R.drawable.ic_home),
    NavItem("search", "搜索", R.drawable.ic_search),
    NavItem("live", "直播", R.drawable.ic_live),
    NavItem("chase", "追片", R.drawable.ic_favorite),
    NavItem("features", "功能", R.drawable.ic_widgets),
    NavItem("settings", "设置", R.drawable.ic_settings),
)

/** 手机端底部导航：与上游 AppShell 一致，6 个主入口一键切换。 */
@Composable
fun MobileBottomBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    NavigationBar(modifier = Modifier.fillMaxWidth()) {
        mainNavItems.forEach { item ->
            NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = { onNavigate(item.route) },
                icon = { Icon(painter = painterResource(item.icon), contentDescription = item.label) },
                label = { Text(item.label) },
                alwaysShowLabel = true,
            )
        }
    }
}
