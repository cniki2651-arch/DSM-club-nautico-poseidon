package com.dsm.clubnauticoposeidon.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.dsm.clubnauticoposeidon.ui.screens.asistente.AsistenteNauticoScreen
import com.dsm.clubnauticoposeidon.ui.screens.clima.ClimaDetalleScreen
import com.dsm.clubnauticoposeidon.ui.screens.finanzas.FinanzasLiquidacionesScreen
import com.dsm.clubnauticoposeidon.ui.screens.jefatura.ConformidadLiquidacionesScreen
import com.dsm.clubnauticoposeidon.ui.screens.jefatura.GestionUsuariosScreen
import com.dsm.clubnauticoposeidon.ui.screens.seeder.DataSemillaScreen
import com.dsm.clubnauticoposeidon.ui.screens.secretaria.AuditoriaSociosScreen
import com.dsm.clubnauticoposeidon.ui.screens.secretaria.BajasLiquidacionesScreen
import com.dsm.clubnauticoposeidon.ui.screens.secretaria.GestionReclamosScreen
import com.dsm.clubnauticoposeidon.ui.screens.Socios.MisReclamosScreen
import com.dsm.clubnauticoposeidon.ui.screens.historial.HistorialTransitoScreen
import com.dsm.clubnauticoposeidon.ui.screens.home.HomeOperacionesScreen
import com.dsm.clubnauticoposeidon.ui.screens.home.HomeSocioScreen
import com.dsm.clubnauticoposeidon.ui.screens.home.MapaMuellesScreen
import com.dsm.clubnauticoposeidon.ui.screens.initial.InitialScreen
import com.dsm.clubnauticoposeidon.ui.screens.login.LoginScreen
import com.dsm.clubnauticoposeidon.ui.screens.login.validarAcceso
import com.dsm.clubnauticoposeidon.ui.screens.naves.MisNavesScreen
import com.dsm.clubnauticoposeidon.ui.screens.postulante.SeguimientoScreen
import com.dsm.clubnauticoposeidon.ui.screens.profile.ProfileScreen
import com.dsm.clubnauticoposeidon.ui.screens.radas.AsignarRadaScreen
import com.dsm.clubnauticoposeidon.ui.screens.recovery.RecuperarPasswordScreen
import com.dsm.clubnauticoposeidon.ui.screens.signup.SignUpScreen
import com.dsm.clubnauticoposeidon.ui.screens.solicitudes.BandejaSolicitudesRadaScreen
import com.dsm.clubnauticoposeidon.ui.theme.Gold500
import com.dsm.clubnauticoposeidon.ui.theme.Navy900
import com.google.firebase.auth.FirebaseAuth

@Composable
fun NavigationWrapper(
    navHostController: NavHostController,
    auth: FirebaseAuth
) {
    val startDest = if (auth.currentUser != null) "router" else "initial"

    val cerrarSesion: () -> Unit = {
        auth.signOut()
        navHostController.navigate("initial") { popUpTo(0) }
    }

    NavHost(navController = navHostController, startDestination = startDest) {

        // ROUTER
        composable("router") {
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                validarAcceso(
                    auth = auth,
                    onSocio = {
                        navHostController.navigate("home") {
                            popUpTo("router") { inclusive = true }
                        }
                    },
                    onAdmin = {
                        navHostController.navigate("home_operaciones") {
                            popUpTo("router") { inclusive = true }
                        }
                    },
                    onSecretaria = {
                        navHostController.navigate("secretaria") {
                            popUpTo("router") { inclusive = true }
                        }
                    },
                    onJefe = {
                        navHostController.navigate("jefe") {
                            popUpTo("router") { inclusive = true }
                        }
                    },
                    onFinanzas = {
                        navHostController.navigate("home_finanzas") {
                            popUpTo("router") { inclusive = true }
                        }
                    },
                    onMantenimiento = {

                        navHostController.navigate("home_mantenimiento") {
                            popUpTo("router") { inclusive = true }
                        }

                    },
                    onSeguimiento = {
                        navHostController.navigate("seguimiento") {
                            popUpTo("router") { inclusive = true }
                        }
                    },
                    onError = { msg ->
                        auth.signOut()
                        navHostController.navigate("login") {
                            popUpTo("router") { inclusive = true }
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                )
            }

            Scaffold(containerColor = Navy900) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Gold500)
                }
            }
        }

        // INICIO, LOGIN, REGISTRO
        composable("initial") {
            InitialScreen(
                onLogin = { navHostController.navigate("login") },
                onSignUp = { navHostController.navigate("signup") },
                onNavigateToSocio = {
                    navHostController.navigate("home") {
                        popUpTo("initial") { inclusive = true }
                    }
                },
                onNavigateToAdmin = {
                    navHostController.navigate("home_operaciones") {
                        popUpTo("initial") { inclusive = true }
                    }
                },
                onNavigateToSecretaria = {
                    navHostController.navigate("secretaria") {
                        popUpTo("initial") { inclusive = true }
                    }
                },
                onNavigateToJefe = {
                    navHostController.navigate("jefe") {
                        popUpTo("initial") { inclusive = true }
                    }
                },
                onNavigateToSeguimiento = {
                    navHostController.navigate("seguimiento") {
                        popUpTo("initial") { inclusive = true }
                    }
                },
                onNavigateToMantenimiento = {
                    navHostController.navigate("home_mantenimiento") {
                        popUpTo("initial") { inclusive = true }
                    }
                },
                onNavigateToFinanzas = {
                    navHostController.navigate("home_finanzas") {
                        popUpTo("initial") { inclusive = true }
                    }
                },
            )
        }

        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navHostController.navigate("router") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onSignUp = { navHostController.navigate("signup") },
                onBackClick = { navHostController.popBackStack() },
                onForgotPassword = { navHostController.navigate("recuperar_password") },
                onDataSeeder = { navHostController.navigate("data_seeder") }
            )
        }

        composable("data_seeder") {
            DataSemillaScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("signup") {
            SignUpScreen(
                onLogin = { navHostController.navigate("login") },
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("recuperar_password") {
            RecuperarPasswordScreen(
                viewModel = viewModel(),
                onVolver = { navHostController.popBackStack() }
            )
        }

        // SOCIO
        composable("home") {
            HomeSocioScreen(
                onNavigateToProfile = { navHostController.navigate("profile") },
                onNavigateToServicios = { navHostController.navigate("servicios") },
                onNavigateToMisNaves = { navHostController.navigate("mis_naves") },
                onNavigateToClima = { navHostController.navigate("clima_detalle") },
                onNavigateToHistorial = { navHostController.navigate("historial_consumos") },
                onNavigateToAsistente = { navHostController.navigate("asistente_nautico") },
                onNavigateToReportarDanio = { navHostController.navigate("reportar_danio") },
                onNavigateToReclamos = { navHostController.navigate("mis_reclamos") },
                onLogout = cerrarSesion
            )
        }

        composable("reportar_danio") {
            com.dsm.clubnauticoposeidon.ui.screens.Socios.ReportarDanioScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("mis_reclamos") {
            MisReclamosScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("asistente_nautico") {
            AsistenteNauticoScreen(onBackClick = { navHostController.popBackStack() })
        }


        // CLIMA DETALLADO (HU05)
        composable("clima_detalle") {
            ClimaDetalleScreen(onBackClick = { navHostController.popBackStack() })
        }

        composable("mis_naves") {
            MisNavesScreen(
                onBackClick = { navHostController.popBackStack() },
                onSolicitarZarpe = { id, nombre ->
                    navHostController.navigate("solicitud_zarpe/$id/$nombre")
                }
            )
        }

        composable(
            route = "solicitud_zarpe/{embarcacionId}/{embarcacionNombre}",
            arguments = listOf(
                navArgument("embarcacionId") { type = NavType.StringType },
                navArgument("embarcacionNombre") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("embarcacionId") ?: ""
            val nombre = backStackEntry.arguments?.getString("embarcacionNombre") ?: ""
            com.dsm.clubnauticoposeidon.ui.screens.zarpe.SolicitudZarpeScreen(
                embarcacionId = id,
                embarcacionNombre = nombre,
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("profile") {
            ProfileScreen(onBackClick = { navHostController.popBackStack() })
        }
        composable("servicios") {
            com.dsm.clubnauticoposeidon.ui.screens.Socios.ServiciosScreen(
                onBackClick = { navHostController.popBackStack() },
                onNavigateToCatering = { navHostController.navigate("catering") },
                onNavigateToLimpieza = { navHostController.navigate("limpieza") },
                onNavigateToSuministros = { navHostController.navigate("suministros") }
            )
        }
        composable("catering") {
            com.dsm.clubnauticoposeidon.ui.screens.Socios.CateringScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("limpieza") {
            com.dsm.clubnauticoposeidon.ui.screens.Socios.LimpiezaScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("suministros") {
            com.dsm.clubnauticoposeidon.ui.screens.Socios.SuministrosScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("historial_consumos") {
            com.dsm.clubnauticoposeidon.ui.screens.Socios.HistorialConsumosScreen(
                onBackClick = { navHostController.popBackStack() }
            )

        }

        // NAVIERO
        composable("home_operaciones") {
            HomeOperacionesScreen(
                onLogout = cerrarSesion,
                onNavigateToAsignarRada = { navHostController.navigate("asignar_rada") },
                onNavigateToMapa = { navHostController.navigate("mapa_muelles") },
                onNavigateToHistorial = { navHostController.navigate("historial_transito") },
                onNavigateToSolicitudes = { navHostController.navigate("solicitudes_rada") },
                onNavigateToAutorizarZarpes = { navHostController.navigate("bandeja_zarpes") }
            )
        }

        composable("bandeja_zarpes") {
            com.dsm.clubnauticoposeidon.ui.screens.naviero.BandejaZarpesScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }

        // Solicitudes de radar: lista de pendientes, solo lectura
        composable("solicitudes_rada") {
            BandejaSolicitudesRadaScreen(onBackClick = { navHostController.popBackStack() })
        }

        composable("historial_transito") {
            HistorialTransitoScreen(onBackClick = { navHostController.popBackStack() })
        }

        // Asignar nueva rada: lista de pendientes; al tocar una se abre el formulario
        composable("asignar_rada") {
            BandejaSolicitudesRadaScreen(
                titulo = "Asignar Nueva Rada",
                onBackClick = { navHostController.popBackStack() },
                onSolicitudClick = { id -> navHostController.navigate("asignar_rada/$id") }
            )
        }

        // Formulario de asignación para una solicitud concreta
        composable(
            route = "asignar_rada/{solicitudId}",
            arguments = listOf(navArgument("solicitudId") { type = NavType.StringType })
        ) { backStackEntry ->
            val solicitudId = backStackEntry.arguments?.getString("solicitudId") ?: ""
            val radaDelMapa: String =
                backStackEntry.savedStateHandle.get<String>("rada_seleccionada") ?: ""

            AsignarRadaScreen(
                solicitudId = solicitudId,
                radaSeleccionada = radaDelMapa,
                onAbrirMapaClick = { navHostController.navigate("elegir_rada") },
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("mapa_muelles") {
            MapaMuellesScreen(
                modoSeleccion = false,
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("elegir_rada") {
            MapaMuellesScreen(
                modoSeleccion = true,
                onRadaSelected = { radaId ->
                    navHostController.previousBackStackEntry?.savedStateHandle?.set(
                        "rada_seleccionada",
                        radaId
                    )
                    navHostController.popBackStack()
                },
                onBackClick = { navHostController.popBackStack() }
            )
        }

        // POSTULANTE
        composable("seguimiento") {
            SeguimientoScreen(
                onNavigateToHomeSocio = {
                    navHostController.navigate("home") {
                        popUpTo("seguimiento") { inclusive = true }
                    }
                },
                onLogout = cerrarSesion
            )
        }

        // SECRETARIA
        composable("secretaria") {
            com.dsm.clubnauticoposeidon.ui.screens.secretaria.HomeSecretariaScreen(
                onNavigateToSolicitudes = { navHostController.navigate("bandeja_solicitudes") },
                onNavigateToBajasLiquidaciones = { navHostController.navigate("bajas_liquidaciones") },
                onNavigateToAuditoriaSocios = { navHostController.navigate("auditoria_socios") },
                onNavigateToGestionReclamos = { navHostController.navigate("gestion_reclamos") },
                onLogout = cerrarSesion
            )
        }
        composable("bandeja_solicitudes") {
            com.dsm.clubnauticoposeidon.ui.screens.secretaria.BandejaSecretariaScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("bajas_liquidaciones") {
            BajasLiquidacionesScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("auditoria_socios") {
            AuditoriaSociosScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("gestion_reclamos") {
            GestionReclamosScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }


        // JEFE
        composable("jefe") {
            com.dsm.clubnauticoposeidon.ui.screens.jefatura.HomeJefaturaScreen(
                onNavigateToAprobaciones = { navHostController.navigate("bandeja_aprobaciones") },
                onNavigateToDashboard = { navHostController.navigate("dashboard_jefatura") },
                onNavigateToGestionUsuarios = { navHostController.navigate("gestion_usuarios") },
                onNavigateToLiquidaciones = { navHostController.navigate("conformidad_liquidaciones") },
                onLogout = cerrarSesion
            )
        }

        // FINANZAS
        composable("home_finanzas") {
            com.dsm.clubnauticoposeidon.ui.screens.finanzas.HomeFinanzasScreen(
                onNavigateToFacturacion = { navHostController.navigate("consolidacion_facturacion") },
                onNavigateToPagos = { navHostController.navigate("pagos_por_confirmar") },
                onNavigateToLiquidaciones = { navHostController.navigate("finanzas_liquidaciones") },
                onLogout = cerrarSesion
            )
        }

        composable("pagos_por_confirmar") {
            com.dsm.clubnauticoposeidon.ui.screens.finanzas.PagosPorConfirmarScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("finanzas_liquidaciones") {
            FinanzasLiquidacionesScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }

        composable("consolidacion_facturacion") {
            com.dsm.clubnauticoposeidon.ui.screens.facturacion.ConsolidacionFacturacionScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("bandeja_aprobaciones") {
            com.dsm.clubnauticoposeidon.ui.screens.jefatura.BandejaAprobacionesScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("dashboard_jefatura") {
            com.dsm.clubnauticoposeidon.ui.screens.jefatura.DashboardJefaturaScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("gestion_usuarios") {
            GestionUsuariosScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("conformidad_liquidaciones") {
            ConformidadLiquidacionesScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }

        // MANTENIMIENTO
        composable("home_mantenimiento") {
            com.dsm.clubnauticoposeidon.ui.screens.mantenimiento.HomeMantenimientoScreen(
                onNavigateToPedidos = { navHostController.navigate("bandeja_pedidos") },
                onNavigateToEvaluacionAverias = { navHostController.navigate("evaluacion_averias") },
                onLogout = cerrarSesion
            )
        }
        composable("bandeja_pedidos") {
            com.dsm.clubnauticoposeidon.ui.screens.mantenimiento.BandejaPedidosScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
        composable("evaluacion_averias") {
            com.dsm.clubnauticoposeidon.ui.screens.mantenimiento.EvaluacionAveriasScreen(
                onBackClick = { navHostController.popBackStack() }
            )
        }
    }
}