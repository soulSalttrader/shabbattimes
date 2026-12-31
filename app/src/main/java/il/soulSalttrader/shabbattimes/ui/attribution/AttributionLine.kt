package il.soulSalttrader.shabbattimes.ui.attribution

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink

@Composable
fun AttributionLine(attributions: List<Attribution>, modifier: Modifier = Modifier) {
    val styles = TextLinkStyles(
        SpanStyle(color = MaterialTheme.colorScheme.secondary),
    )

    Text(
        text = buildAnnotatedString {
            attributions.forEachIndexed { index, attribution ->
                if (index > 0) append(" · ")
                withLink(LinkAnnotation.Url(attribution.url, styles)) {
                    attribution.prefix?.let { append(it) }
                    append(attribution.text)
                }
            }
        },
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
