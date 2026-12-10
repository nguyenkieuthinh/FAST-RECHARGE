package com.thinhnk.fastapp.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseUser
import com.thinhnk.fastapp.FastApp

private object Routes {
    const val MAIN = "main"
    const val SEARCH = "search"
    const val MY_CONTRIBUTIONS = "my-contributions"
    const val MY_REVIEWS = "my-reviews"
    const val VERIFY_EMAIL = "verify-email"

    const val STATION_LIST = "stations?q={q}"
    fun stationList(query: String) = "stations?q=${Uri.encode(query)}"

    const val SAVED_ADD = "saved/add"
    const val SAVED_LISTS = "saved/lists"
    const val SAVED_EDIT = "saved/edit/{listId}"
    fun savedEdit(listId: String) = "saved/edit/$listId"

    const val CONTRIBUTION = "contribution/{id}"
    fun contribution(id: String) = "contribution/$id"

    const val ADMIN_HOME = "admin/home"
    const val ADMIN = "admin"
    const val ADMIN_STATIONS = "admin/stations"
    const val ADMIN_CONTRIBUTIONS = "admin/contributions"
    const val ADMIN_REPORTS = "admin/reports"
    const val ADMIN_USERS = "admin/users"

    const val ADMIN_STATION_EDIT = "admin/station/{stationId}"
    fun adminStationEdit(stationId: String) = "admin/station/$stationId"

    const val ADMIN_CONTRIBUTION = "admin/contribution/{id}"
    fun adminContribution(id: String) = "admin/contribution/$id"

    const val ADMIN_REPORT = "admin/report/{id}"
    fun adminReport(id: String) = "admin/report/$id"

    const val ADMIN_REPORT_FILTER = "admin/reports/filter"
    const val ADMIN_REPORT_FILTERED = "admin/reports/status/{filter}"
    fun adminReportsFiltered(filter: String) = "admin/reports/status/$filter"

    const val STATION = "station/{id}"
    fun station(id: String) = "station/$id"

    const val WRITE = "write/{stationId}?mode={mode}&reviewId={reviewId}"
    fun write(stationId: String, mode: String, reviewId: String = "") =
        "write/$stationId?mode=$mode&reviewId=$reviewId"
}

@Composable
fun AppNavHost(app: FastApp, user: FirebaseUser) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }

    NavHost(navController = nav, startDestination = Routes.MAIN) {
        composable(Routes.MAIN) {
            MainScaffold(
                app = app,
                user = user,
                onOpenSearch = { nav.navigate(Routes.SEARCH) },
                onOpenStation = { nav.navigate(Routes.station(it)) },
                onOpenStationList = { nav.navigate(Routes.stationList("")) },
                onAddList = { nav.navigate(Routes.SAVED_ADD) },
                onEditList = { nav.navigate(Routes.savedEdit(it.id)) },
                onManageLists = { nav.navigate(Routes.SAVED_LISTS) },
                onMyContributions = { nav.navigate(Routes.MY_CONTRIBUTIONS) },
                onMyReviews = { nav.navigate(Routes.MY_REVIEWS) },
                onVerifyEmail = { nav.navigate(Routes.VERIFY_EMAIL) },
                onAdmin = { nav.navigate(Routes.ADMIN_HOME) },
            )
        }

        composable(Routes.SEARCH) {
            SearchScreen(
                app = app,
                onBack = back,
                onOpenStation = { nav.navigate(Routes.station(it)) },
                onOpenList = { nav.navigate(Routes.stationList(it)) },
            )
        }

        composable(
            route = Routes.STATION_LIST,
            arguments = listOf(navArgument("q") { type = NavType.StringType; defaultValue = "" }),
        ) { entry ->
            StationListScreen(
                app = app,
                initialQuery = entry.arguments?.getString("q").orEmpty(),
                onBack = back,
                onOpenStation = { nav.navigate(Routes.station(it)) },
            )
        }

        composable(
            route = Routes.STATION,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            StationDetailScreen(
                app = app,
                stationId = entry.arguments?.getString("id").orEmpty(),
                onBack = back,
                onWriteReview = { nav.navigate(Routes.write(it, "review")) },
                onReport = { nav.navigate(Routes.write(it, "report")) },
            )
        }

        composable(
            route = Routes.WRITE,
            arguments = listOf(
                navArgument("stationId") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType; defaultValue = "review" },
                navArgument("reviewId") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            WriteReviewScreen(
                app = app,
                stationId = entry.arguments?.getString("stationId").orEmpty(),
                mode = entry.arguments?.getString("mode") ?: "review",
                reviewId = entry.arguments?.getString("reviewId"),
                onDone = back,
                onBack = back,
            )
        }

        composable(Routes.SAVED_ADD) {
            ListEditScreen(
                app = app,
                uid = user.uid,
                listId = "new",
                onBack = back,
                onSaved = back,
            )
        }

        composable(Routes.SAVED_LISTS) {
            SavedListsScreen(
                app = app,
                uid = user.uid,
                onBack = back,
                onAddList = { nav.navigate(Routes.SAVED_ADD) },
                onEditList = { nav.navigate(Routes.savedEdit(it.id)) },
            )
        }

        composable(
            route = Routes.SAVED_EDIT,
            arguments = listOf(navArgument("listId") { type = NavType.StringType }),
        ) { entry ->
            ListEditScreen(
                app = app,
                uid = user.uid,
                listId = entry.arguments?.getString("listId").orEmpty(),
                onBack = back,
                onSaved = back,
            )
        }

        composable(Routes.MY_CONTRIBUTIONS) {
            MyContributionsScreen(
                app = app,
                uid = user.uid,
                onBack = back,
                onOpenContribution = { nav.navigate(Routes.contribution(it)) },
            )
        }

        composable(
            route = Routes.CONTRIBUTION,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            ContributionDetailScreen(
                app = app,
                contributionId = entry.arguments?.getString("id").orEmpty(),
                onBack = back,
            )
        }

        composable(Routes.MY_REVIEWS) {
            MyReviewsScreen(
                app = app,
                uid = user.uid,
                onBack = back,
                onEdit = { stationId, reviewId ->
                    nav.navigate(Routes.write(stationId, "review", reviewId))
                },
            )
        }

        composable(Routes.VERIFY_EMAIL) {
            VerifyEmailScreen(user = user, onBack = back)
        }

        composable(Routes.ADMIN_HOME) {
            AdminHomeScreen(
                onBack = back,
                onDashboard = { nav.navigate(Routes.ADMIN) },
                onStations = { nav.navigate(Routes.ADMIN_STATIONS) },
                onContributions = { nav.navigate(Routes.ADMIN_CONTRIBUTIONS) },
                onReports = { nav.navigate(Routes.ADMIN_REPORTS) },
                onUsers = { nav.navigate(Routes.ADMIN_USERS) },
            )
        }

        composable(Routes.ADMIN) {
            AdminDashboardScreen(
                app = app,
                onBack = back,
                onStations = { nav.navigate(Routes.ADMIN_STATIONS) },
                onContributions = { nav.navigate(Routes.ADMIN_CONTRIBUTIONS) },
                onReports = { nav.navigate(Routes.ADMIN_REPORTS) },
                onUsers = { nav.navigate(Routes.ADMIN_USERS) },
            )
        }

        composable(Routes.ADMIN_STATIONS) {
            AdminStationsScreen(
                app = app,
                onBack = back,
                onEdit = { nav.navigate(Routes.adminStationEdit(it)) },
            )
        }

        composable(
            route = Routes.ADMIN_STATION_EDIT,
            arguments = listOf(navArgument("stationId") { type = NavType.StringType }),
        ) { entry ->
            AdminStationEditScreen(
                app = app,
                stationId = entry.arguments?.getString("stationId").orEmpty(),
                onBack = back,
                onSaved = back,
            )
        }

        composable(Routes.ADMIN_CONTRIBUTIONS) {
            AdminContributionsScreen(
                app = app,
                onBack = back,
                onOpen = { nav.navigate(Routes.adminContribution(it)) },
            )
        }

        composable(
            route = Routes.ADMIN_CONTRIBUTION,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            AdminContributionUpdateScreen(
                app = app,
                contributionId = entry.arguments?.getString("id").orEmpty(),
                onBack = back,
                onSaved = back,
            )
        }

        composable(Routes.ADMIN_REPORTS) {
            AdminReportsScreen(
                app = app,
                onBack = back,
                onFilter = { nav.navigate(Routes.ADMIN_REPORT_FILTER) },
                onOpen = { nav.navigate(Routes.adminReport(it)) },
            )
        }

        composable(Routes.ADMIN_REPORT_FILTER) {
            AdminReportFilterScreen(
                current = "all",
                onBack = back,
                onApply = { nav.navigate(Routes.adminReportsFiltered(it)) },
            )
        }

        composable(
            route = Routes.ADMIN_REPORT_FILTERED,
            arguments = listOf(navArgument("filter") { type = NavType.StringType }),
        ) { entry ->
            AdminReportsScreen(
                app = app,
                onBack = back,
                initialFilter = entry.arguments?.getString("filter") ?: "all",
                onFilter = { nav.navigate(Routes.ADMIN_REPORT_FILTER) },
                onOpen = { nav.navigate(Routes.adminReport(it)) },
            )
        }

        composable(
            route = Routes.ADMIN_REPORT,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            AdminReportUpdateScreen(
                app = app,
                reportId = entry.arguments?.getString("id").orEmpty(),
                onBack = back,
                onSaved = back,
            )
        }

        composable(Routes.ADMIN_USERS) {
            AdminUsersScreen(app = app, currentUid = user.uid, onBack = back)
        }
    }
}
