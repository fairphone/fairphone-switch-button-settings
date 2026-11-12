/*
 * Copyright (C) 2025 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2025. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.ui.component.appselector.selector

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fairphone.settings.switchbutton.data.model.AppInfo
import com.fairphone.settings.switchbutton.ui.component.appselector.PrimaryButton
import com.fairphone.settings.switchbutton.ui.component.appselector.search.SearchableItemList
import com.fairphone.settings.switchbutton.ui.theme.appSelectorLabelTextStyle

@Composable
fun ItemSelectorLayout(
    itemList: List<AppInfo>,
    selectedItem: AppInfo?,
    searchBarPlaceholderText: String,
    confirmButtonText: String,
    emptyItemSelectedErrorText: String,
    showConfirmButton: Boolean,
    showEmptyItemSelectedError: Boolean,
    onItemClick: (AppInfo) -> Unit,
    onItemDeselected: (AppInfo) -> Unit,
    onConfirmItemSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(bottom = 20.dp)
        ) {
            SearchableItemList(
                itemList = itemList,
                searchBarPlaceholderText = searchBarPlaceholderText,
                modifier = Modifier.weight(1f),
                headerContent = {
                    SelectedItemRow(selectedItem = selectedItem, onDeletedClick = onItemDeselected)
                }
            ) { item ->
                SelectableListItem(
                    item = item,
                    isSelected = item.id == selectedItem?.id,
                    onClick = { onItemClick(item) })
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        ) {
            if (showEmptyItemSelectedError) {
                ErrorView(errorText = emptyItemSelectedErrorText)
            }

            PrimaryButton(
                text = confirmButtonText,
                onClick = onConfirmItemSelection,
                visible = showConfirmButton,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
fun ErrorView(
    errorText: String,
    modifier: Modifier = Modifier,
) {
    val bgGradientColors = remember {
        listOf(
            Color(0xFFFF4E4E),
            Color(0xFFFF1E1E),
        )
    }
    Box(
        modifier = modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(size = 100.dp)
            )
            .background(
                brush = Brush.horizontalGradient(bgGradientColors),
                shape = RoundedCornerShape(size = 100.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = errorText,
            style = appSelectorLabelTextStyle,
            color = Color.White,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun SelectedItemRow(
    selectedItem: AppInfo?,
    onDeletedClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectedItem != null) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 8.dp),
            modifier = modifier
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(size = 12.dp)
                )
                .width(332.dp)
                .height(93.dp)
                .background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(size = 12.dp)
                )
        ) {
            items(
                items = listOf(selectedItem),
                key = { it.id },
            ) { item ->
                SelectedListItem(
                    item = item,
                    onDeleteClick = { onDeletedClick(item) },
                )
            }
        }
    }
}
