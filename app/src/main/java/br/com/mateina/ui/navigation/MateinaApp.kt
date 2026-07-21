package br.com.mateina.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.mateina.R
import br.com.mateina.data.model.TipoRotina
import br.com.mateina.ui.ajustes.AjustesScreen
import br.com.mateina.ui.editor.EditorPassosScreen
import br.com.mateina.ui.editor.EditorRotinasScreen
import br.com.mateina.ui.execucao.ExecucaoScreen
import br.com.mateina.ui.historico.HistoricoScreen
import br.com.mateina.ui.hoje.HojeScreen

/**
 * Navegação principal: bottom bar com 3 abas (seção 9 da especificação).
 * A execução de rotina é imersiva: sem barra de navegação, uma decisão por tela.
 */
enum class AbaPrincipal(
    val rota: String,
    @StringRes val titulo: Int,
    val icone: ImageVector,
) {
    HOJE("hoje", R.string.aba_hoje, Icons.Outlined.Home),
    HISTORICO("historico", R.string.aba_historico, Icons.Outlined.DateRange),
    AJUSTES("ajustes", R.string.aba_ajustes, Icons.Outlined.Settings),
}

private const val ROTA_EXECUCAO = "execucao/{tipo}"
private const val ROTA_EDITOR = "editor"
private const val ROTA_EDITOR_PASSOS = "editor/{rotinaId}"

private fun rotaDeExecucao(tipo: TipoRotina) = "execucao/${tipo.name}"

@Composable
fun MateinaApp() {
    val navController = rememberNavController()
    val entradaAtual by navController.currentBackStackEntryAsState()
    val rotaAtual = entradaAtual?.destination?.route
    val telaImersiva = rotaAtual == ROTA_EXECUCAO

    Scaffold(
        bottomBar = { if (!telaImersiva) BarraDeAbas(navController, rotaAtual) },
    ) { recuo ->
        NavHost(
            navController = navController,
            startDestination = AbaPrincipal.HOJE.rota,
            modifier = Modifier.padding(recuo),
        ) {
            composable(AbaPrincipal.HOJE.rota) {
                HojeScreen(
                    aoComecarManha = { navController.navigate(rotaDeExecucao(TipoRotina.MANHA)) },
                    aoPrepararAmanha = { navController.navigate(rotaDeExecucao(TipoRotina.NOITE)) },
                )
            }
            composable(AbaPrincipal.HISTORICO.rota) { HistoricoScreen() }
            composable(AbaPrincipal.AJUSTES.rota) {
                AjustesScreen(aoAbrirEditor = { navController.navigate(ROTA_EDITOR) })
            }
            composable(ROTA_EXECUCAO) {
                ExecucaoScreen(aoVoltar = { navController.popBackStack() })
            }
            composable(ROTA_EDITOR) {
                EditorRotinasScreen(
                    aoAbrirRotina = { id -> navController.navigate("editor/$id") },
                )
            }
            composable(
                route = ROTA_EDITOR_PASSOS,
                arguments = listOf(navArgument("rotinaId") { type = NavType.LongType }),
            ) {
                EditorPassosScreen(aoVoltar = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun BarraDeAbas(navController: NavHostController, rotaAtual: String?) {
    NavigationBar {
        AbaPrincipal.entries.forEach { aba ->
            NavigationBarItem(
                selected = rotaAtual == aba.rota,
                onClick = {
                    navController.navigate(aba.rota) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(aba.icone, contentDescription = null) },
                label = { Text(stringResource(aba.titulo)) },
            )
        }
    }
}
