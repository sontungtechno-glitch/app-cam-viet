package vn.camviet.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The only allowed wrapper for ads (DESIGN_SYSTEM §4): bilingual label, own border
 * and colour, 24dp away from learning buttons. Never used in lesson/listening/quiz screens.
 */
@Composable
fun AdContainer(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(top = 24.dp),
        color = CvColors.adContainer,
        border = BorderStroke(1.dp, Color(0xFFB0BEC5)),
    ) {
        Column(Modifier.padding(4.dp)) {
            Text("Quảng cáo · ការផ្សាយពាណិជ្ជកម្ម", style = MaterialTheme.typography.labelSmall)
            content()
        }
    }
}
