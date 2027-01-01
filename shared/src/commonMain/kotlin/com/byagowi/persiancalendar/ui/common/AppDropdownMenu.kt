package com.byagowi.persiancalendar.ui.common

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = 200.dp,
    grouped: Boolean = false,
    content: @Composable ColumnScope.(closeMenu: () -> Unit) -> Unit,
) {
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.defaultMinSize(minWidth = minWidth).verticalScroll(rememberScrollState()),
    ) {
        if (grouped)
            content(onDismissRequest)
        else
            DropdownMenuGroup(MenuDefaults.groupShapes()) { content(onDismissRequest) }
    }
}

@Composable
fun AppDropdownMenuGroup(index: Int, count: Int, content: @Composable ColumnScope.() -> Unit) {
    if (index > 0) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
    DropdownMenuGroup(MenuDefaults.groupShape(index, count), content = content)
}

@Composable
fun AppDropdownMenuItem(
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = text,
        onClick = onClick,
        shape = MenuDefaults.middleItemShape,
        trailingContent = trailingIcon,
        enabled = enabled,
        modifier = modifier,
    )
}

@Composable
private fun menuSelectionColors() =
    with(WideNavigationRailItemDefaults.colors()) {
        MenuDefaults.selectableItemColors(
            selectedContainerColor = selectedIndicatorColor,
            selectedTextColor = selectedTextColorStartIconPosition,
            selectedTrailingContentColor = selectedIconColor,
        )
    }

@Suppress("ComposableLambdaParameterNaming,ComposableLambdaParameterPosition")
@Composable
fun AppDropdownMenuRadioItem(
    text: @Composable () -> Unit,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    setSelected: () -> Unit,
) {
    SelectableDropdownMenuItem(
        selected = isSelected,
        onClick = setSelected,
        text = text,
        colors = menuSelectionColors(),
        shapes = MenuDefaults.itemShapes(),
        modifier = modifier,
    )
}

@Suppress("ComposableLambdaParameterNaming,ComposableLambdaParameterPosition")
@Composable
fun AppDropdownMenuCheckableItem(
    text: @Composable () -> Unit,
    isChecked: Boolean,
    modifier: Modifier = Modifier,
    onValueChange: (Boolean) -> Unit,
) {
    CheckableDropdownMenuItem(
        checked = isChecked,
        onCheckedChange = onValueChange,
        text = text,
        colors = menuSelectionColors(),
        shapes = MenuDefaults.itemShapes(),
        modifier = modifier.semantics { toggleableState = ToggleableState(isChecked) },
        trailingContent = { Checkbox(checked = isChecked, onCheckedChange = null) },
    )
}

@Suppress("ComposableLambdaParameterNaming,ComposableLambdaParameterPosition")
@Composable
fun AppDropdownMenuExpandableItem(
    text: @Composable () -> Unit,
    isExpanded: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    AppDropdownMenuItem(
        modifier = modifier,
        text = text,
        trailingIcon = { ExpandArrow(isExpanded = isExpanded) },
        onClick = onClick,
    )
}
