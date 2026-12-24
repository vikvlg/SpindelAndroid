package ru.vik.spindel

import androidx.navigation.NavController
import ru.vik.spindel.core.navigation.AppNavigator
import ru.vik.spindel.core.navigation.SharedRoutes
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Реализация [AppNavigator] на основе [NavController].
 *
 * [NavController] создаётся в Compose-композиции, поэтому привязывается
 * к навигатору через [attach] при первом composición [SpindelApp].
 * Вызовы навигации до [attach] завершаются [IllegalStateException].
 */
@Singleton
class ComposeAppNavigator @Inject constructor() : AppNavigator {
    private var navController: NavController? = null

    /** Привязывает контроллер навигации; идемпотентен при повторных вызовах. */
    fun attach(navController: NavController) {
        this.navController = navController
    }

    override fun navigateTo(destination: SharedRoutes) {
        requireNavController().navigate(destination)
    }

    override fun navigateBack() {
        requireNavController().popBackStack()
    }

    private fun requireNavController(): NavController =
        checkNotNull(navController) {
            "NavController is not attached yet: call ComposeAppNavigator.attach() " +
                "before using navigation"
        }
}