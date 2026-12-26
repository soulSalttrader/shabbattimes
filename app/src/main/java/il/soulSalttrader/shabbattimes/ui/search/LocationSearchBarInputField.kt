package il.soulSalttrader.shabbattimes.ui.search

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import il.soulSalttrader.shabbattimes.R
import il.soulSalttrader.shabbattimes.TestTags
import il.soulSalttrader.shabbattimes.ui.uiIcon.UiIcon
import il.soulSalttrader.shabbattimes.ui.uiIcon.UiIconImage
import il.soulSalttrader.shabbattimes.useCase.GetLocationSuggestionsUseCase

@Composable
fun LocationSearchBarInputField(
    state: TextFieldState,
    hasQuery: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    expanded: Boolean,
    onSearch: (String) -> Unit,
    onClear: () -> Unit,

    placeholder: @Composable (() -> Unit)? = {
        Text(stringResource(R.string.search_placeholder))
    },

    leadingIcon: @Composable (() -> Unit)? = {
        LeadingSearchIcon()
    },

    trailingIcon: @Composable (() -> Unit)? = {
        TrailingSearchIconButton(
            onClick = onTrailingIconClick(hasQuery, onClear, onExpandedChange, expanded),
        )
    },
) {
    SearchBarInputField(
        state = state,
        expanded = expanded,
        onSearch = onSearch,
        onExpandedChange = onExpandedChange,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
    )
}

private fun onTrailingIconClick(
    hasQuery: Boolean,
    onClear: () -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    expanded: Boolean,
) = {
    when {
        hasQuery -> onClear()
        else -> onExpandedChange(expanded)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SearchBarInputField(
    state: TextFieldState,
    expanded: Boolean,
    onSearch: (String) -> Unit,
    onExpandedChange: (Boolean) -> Unit,

    modifier: Modifier = Modifier,
    placeholder: @Composable (() -> Unit)?,
    leadingIcon: @Composable (() -> Unit)?,
    trailingIcon: @Composable (() -> Unit)?,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    SearchBarDefaults.InputField(
        state = state,
        expanded = expanded,
        onSearch = { onSearch(state.text.toString()) },
        onExpandedChange = { onExpandedChange(!expanded) },
        modifier = modifier.fillMaxWidth().testTag(TestTags.SEARCH_INPUT),
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = shape,
        inputTransformation = InputTransformation.maxLengthReject(
            GetLocationSuggestionsUseCase.MAX_QUERY_LENGTH
        ),
    )
}

@Composable
private fun TrailingSearchIconButton(
    onClick: () -> Unit,
    resId: Int = R.drawable.cancel_24px,
    contentDescription: String? = "search_trailing",
) {
    IconButton(onClick = onClick) {
        UiIconImage(
            icon = UiIcon.Resource(resId = resId),
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun LeadingSearchIcon(
    resId: Int = R.drawable.search_24px,
    contentDescription: String? = "search_leading",
) {
    UiIconImage(
        icon = UiIcon.Resource(resId = resId),
        contentDescription = contentDescription,
    )
}
