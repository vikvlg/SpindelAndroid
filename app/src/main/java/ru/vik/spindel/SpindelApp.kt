package ru.vik.spindel

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.vik.spindel.core.navigation.BottomTab
import ru.vik.spindel.core.navigation.SharedRoutes
import ru.vik.spindel.core.navigation.isPartOf
import ru.vik.spindel.feature.brewing.brewingGraph
import ru.vik.spindel.feature.devices.DeviceListScreen
import ru.vik.spindel.feature.rawdata.RawDataRoute

@Composable
fun SpindelApp(
    navigator: ComposeAppNavigator,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    // Привязка NavController к навигатору для ViewModel, инжектирующих AppNavigator
    navigator.attach(navController)

    // Список вкладок, которые мы хотим показать в меню
    val tabs = listOf(
        BottomTab.BrewingTab,
        BottomTab.DevicesTab,
        BottomTab.RawDataTab,
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                // Отслеживаем текущий экран для подсветки активной вкладки
                val navBackStackEntry by navController.currentBackStackEntryAsState()

                tabs.forEach { tab ->
                    // Сравнение type-safe маршрута с текущим навигационным пунктом,
                    // включая вложенные графы фич (например, BrewingRoot)
                    val selected = navBackStackEntry?.destination?.isPartOf(tab.route) == true
                    NavigationBarItem(
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) },
                        selected = selected,
                        onClick = {
                            if (!selected) {
                                navController.navigate(tab.route) {
                                    // Очищаем стек до стартового экрана, чтобы избежать накопления вкладок
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    // Избегаем повторного создания одного и того же экрана при множественном клике
                                    launchSingleTop = true
                                    // Восстанавливаем состояние экрана (скролл, ввод данных) при возврате на вкладку
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        // Наш NavHost управляет переключением фич внутри области контента
        NavHost(
            navController = navController,
            startDestination = SharedRoutes.BrewingRoot,
            modifier = Modifier.padding(innerPadding)
        ) {
            brewingGraph(navController)
            composable<SharedRoutes.DeviceRoot> {
                DeviceListScreen( onSubItemClick = {
                    // TODO.
                })
            }
            composable<SharedRoutes.RawDataRoot> {
                RawDataRoute()
            }
        }
    }
}