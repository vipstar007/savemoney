package com.savemoney.app.ui.screens.strategy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.savemoney.app.R

@Composable
fun StrategyScreen(onUpgrade: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = stringResource(R.string.strategy_title), style = MaterialTheme.typography.headlineMedium)
            Button(onClick = onUpgrade) { Text(stringResource(R.string.settings_upgrade)) }
        }
    }
}
