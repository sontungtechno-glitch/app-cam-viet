package vn.camviet.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * The only allowed wrapper for ads (DESIGN_SYSTEM.md §4): bilingual label, own lavender-grey
 * colour and near-square corners (never a learning colour or button shape), and a 24dp gap
 * above it. Never place it in lesson / listening / quiz screens, and keep ≥ 24dp below it too.
 */
@Composable
fun AdContainer(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = CvTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth().padding(top = CvSizes.adGapFromLearning),
        shape = CvShapes.ad,
        color = c.adContainer,
        contentColor = c.onAdContainer,
        border = BorderStroke(CvSizes.borderThin, c.adBorder),
    ) {
        Column(Modifier.padding(CvSpacing.xs)) {
            CvText(
                CvLabels.AD,
                Modifier.padding(horizontal = CvSpacing.xs).semantics { heading() },
                role = CvTextRole.Caption,
                color = c.onAdContainer,
            )
            content()
        }
    }
}
