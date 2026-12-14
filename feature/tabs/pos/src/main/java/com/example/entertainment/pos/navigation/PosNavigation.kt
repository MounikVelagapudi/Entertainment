package com.example.entertainment.pos.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.example.entertainment.pos.presentation.ActivityScreen
import com.example.entertainment.pos.presentation.CheckoutScreen
import com.example.entertainment.pos.presentation.PosUiState
import com.example.entertainment.pos.presentation.PosViewModel
import com.example.entertainment.pos.presentation.ScannerScreen
import com.example.entertainment.pos.presentation.SyncLabScreen
import com.example.entertainment.pos.presentation.TransactionDetailRoute
import com.paymentsdk.api.PaymentRequest
import com.paymentsdk.api.rememberPaymentSDKCheckout
import kotlinx.serialization.Serializable

/** POS tab's nested graph. Navigate here to open the tab. */
@Serializable
data object PosGraph

@Serializable
internal data object PosScannerRoute

@Serializable
internal data object PosCheckoutRoute

@Serializable
internal data object PosActivityRoute

@Serializable
internal data object PosSyncLabRoute

/* Property name must match TransactionDetailViewModel.ARG_ID: the VM reads it from SavedStateHandle. */
@Serializable
internal data class PosReceiptRoute(val transactionId: String)

@Serializable
internal data class PosTransactionDetailRoute(val transactionId: String)

/**
 * POS tab: scanner -> checkout -> receipt, plus Activity / detail / Sync Lab for
 * watching sales move through sync. Scanner + checkout share one [PosViewModel] for the cart.
 */
fun NavGraphBuilder.posGraph(navController: NavController, modifier: Modifier = Modifier) {
    navigation<PosGraph>(startDestination = PosScannerRoute) {
        composable<PosScannerRoute> { entry ->
            val viewModel = navController.posViewModel(entry)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            ScannerScreen(
                state = state,
                onScanClick = viewModel::onScanClick,
                onManualEntry = viewModel::onManualEntry,
                onIncrement = viewModel::onIncrement,
                onDecrement = viewModel::onDecrement,
                onCheckoutClick = { navController.navigate(PosCheckoutRoute) },
                onActivityClick = { navController.navigate(PosActivityRoute) },
                onSyncLabClick = { navController.navigate(PosSyncLabRoute) },
                modifier = modifier,
            )
        }
        composable<PosCheckoutRoute> { entry ->
            val viewModel = navController.posViewModel(entry)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            CheckoutEffects(state = state, viewModel = viewModel, navController = navController)
            CheckoutScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onPaymentMethodSelected = viewModel::onPaymentMethodSelected,
                onTestCardSelected = viewModel::onTestCardSelected,
                onPayClick = viewModel::onPayClick,
                onPayPalApproved = viewModel::onPayPalApproved,
                onPayPalCancelled = viewModel::onPayPalCancelled,
                modifier = modifier,
            )
        }
        composable<PosReceiptRoute> {
            Box(modifier) {
                TransactionDetailRoute(
                    isReceipt = true,
                    onBack = { navController.popBackStack() },
                    onNewSale = { navController.popBackStack(PosScannerRoute, inclusive = false) },
                )
            }
        }
        composable<PosActivityRoute> {
            ActivityScreen(
                onBack = { navController.popBackStack() },
                onTransactionClick = { id -> navController.navigate(PosTransactionDetailRoute(id)) },
                modifier = modifier,
            )
        }
        composable<PosTransactionDetailRoute> {
            Box(modifier) {
                TransactionDetailRoute(isReceipt = false, onBack = { navController.popBackStack() }, onNewSale = {})
            }
        }
        composable<PosSyncLabRoute> {
            SyncLabScreen(onBack = { navController.popBackStack() }, modifier = modifier)
        }
    }
}

/* Scoped to the graph entry so scanner and checkout share one cart. */
@Composable
private fun NavController.posViewModel(entry: NavBackStackEntry): PosViewModel {
    val graphEntry = remember(entry) { getBackStackEntry<PosGraph>() }
    return hiltViewModel(graphEntry)
}

/* Payments start and finish on checkout, so the receipt hop and the SDK launcher live here only. */
@Composable
private fun CheckoutEffects(state: PosUiState, viewModel: PosViewModel, navController: NavController) {
    LaunchedEffect(state.navigateToReceipt) {
        val id = state.navigateToReceipt ?: return@LaunchedEffect
        navController.navigate(PosReceiptRoute(id)) {
            /* Back from the receipt shouldn't land on an emptied checkout. */
            popUpTo(PosScannerRoute)
        }
        viewModel.onReceiptNavigated()
    }

    val sdkCheckout = rememberPaymentSDKCheckout(onResult = viewModel::onPaymentSdkResult)
    LaunchedEffect(state.sdkCheckout) {
        state.sdkCheckout?.let { request ->
            sdkCheckout.launch(PaymentRequest.forPaymentIntent(request.clientSecret))
            viewModel.onSdkCheckoutLaunched()
        }
    }
}
