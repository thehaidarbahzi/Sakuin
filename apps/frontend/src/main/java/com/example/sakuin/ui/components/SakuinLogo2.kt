package com.example.sakuin.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.sakuin.R

@Composable
fun SakuinLogo2(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_sakuin_mascot),
            contentDescription = "Logo Sakuin",
            modifier = Modifier.size(48.dp),
            contentScale = ContentScale.Fit
        )
        Image(
            painter = painterResource(id = R.drawable.ic_sakuin_logo_wordmark),
            contentDescription = "Sakuin",
            modifier = Modifier.height(26.dp),
            contentScale = ContentScale.Fit
        )
    }
}
