package com.savemoney.app.ui.screens.community

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.savemoney.app.R

@Composable
fun CommunityScreen(
    onCreatePost: () -> Unit,
    onPostDetail: (Long) -> Unit,
    onUpgrade: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(R.string.community_title), style = MaterialTheme.typography.headlineMedium)
            Button(onClick = onCreatePost) { Text(stringResource(R.string.community_post_new)) }
            OutlinedButton(onClick = onUpgrade) { Text(stringResource(R.string.settings_upgrade)) }
        }
    }
}

@Composable
fun CreatePostScreen(onPosted: () -> Unit, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(R.string.community_post_new), style = MaterialTheme.typography.headlineMedium)
            Button(onClick = onPosted) { Text(stringResource(R.string.community_post_submit)) }
            TextButton(onClick = onBack) { Text(stringResource(R.string.general_cancel)) }
        }
    }
}
