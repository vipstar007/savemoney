package com.savemoney.app.ui.screens.transaction

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.savemoney.app.R

@Composable
fun TransactionsScreen(
    onAddTransaction: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = stringResource(R.string.nav_transactions), style = MaterialTheme.typography.headlineMedium)
            Button(onClick = onAddTransaction) { Text(stringResource(R.string.transaction_add)) }
            TextButton(onClick = onBack) { Text(stringResource(R.string.general_cancel)) }
        }
    }
}

@Composable
fun AddEditTransactionScreen(
    transactionId: Long?,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (transactionId == null) stringResource(R.string.transaction_add)
                       else stringResource(R.string.transaction_edit),
                style = MaterialTheme.typography.headlineMedium
            )
            Button(onClick = onSaved) { Text(stringResource(R.string.general_save)) }
            TextButton(onClick = onBack) { Text(stringResource(R.string.general_cancel)) }
        }
    }
}
