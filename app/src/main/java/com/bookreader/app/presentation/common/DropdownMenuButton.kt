package com.bookreader.app.presentation.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookreader.app.presentation.theme.BookColors
import com.bookreader.app.presentation.theme.BookTheme
import com.bookreader.app.presentation.theme.BookTypography

@Composable
fun DropdownMenuButton(
    text: String,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
    items: List<String>,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedState by remember { mutableStateOf(expanded) }
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(
            text = text,
            style = BookTypography.bodyMedium,
            color = BookTheme.bookColors.gold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        
        DropdownMenu(
            expanded = expandedState,
            onDismissRequest = { expandedState = false; onExpandToggle() },
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item, style = BookTypography.bodyMedium) },
                    onClick = { 
                        onItemClick(item)
                        expandedState = false
                    },
                )
            }
        }
    }
}