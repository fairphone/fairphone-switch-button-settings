/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.fairphone.settings.switchbutton.R
import com.fairphone.settings.switchbutton.ui.component.appselector.selector.ItemSelectorLayout
import com.fairphone.settings.switchbutton.ui.theme.appSelectorTitleTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSelectorScreen(
    state: AppSelectorState,
    onUiEvent: (UiEvent) -> Unit,
) {
    BackHandler { onUiEvent(UiEvent.AppSelectorClosed) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                title = {
                    Text(
                        text = stringResource(R.string.app_selector_title),
                        style = appSelectorTitleTextStyle,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onUiEvent(UiEvent.AppSelectorClosed) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            ItemSelectorLayout(
                itemList = state.apps,
                selectedItem = state.selectedApp,
                searchBarPlaceholderText = stringResource(R.string.app_selector_search_placeholder),
                confirmButtonText = stringResource(R.string.app_selector_confirm),
                emptyItemSelectedErrorText = stringResource(R.string.app_selector_error_empty),
                showConfirmButton = state.showConfirmButton,
                showEmptyItemSelectedError = state.showEmptyAppSelectedError,
                onItemClick = { onUiEvent(UiEvent.AppSelectorAppClicked(it)) },
                onItemDeselected = { onUiEvent(UiEvent.AppSelectorAppDeselected) },
                onConfirmItemSelection = { onUiEvent(UiEvent.AppSelectorConfirmed) },
            )
        }
    }
}
