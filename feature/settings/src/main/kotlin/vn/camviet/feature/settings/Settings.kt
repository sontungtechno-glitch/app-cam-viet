package vn.camviet.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.camviet.designsystem.CvType
import vn.camviet.domain.learning.ContextPreference

object SettingsLabels {
    const val title = "ការកំណត់ · Cài đặt"
    const val back = "ថយក្រោយ · Quay lại"
    const val contextTitle = "ឧទាហរណ៍សម្រាប់ · Ví dụ dành cho"
    const val contextHelp = "ជ្រើសរើសឧទាហរណ៍ និងសន្ទនាដែលសមនឹងអ្នក។ មេរៀនដូចគ្នា។ · Chọn ví dụ và hội thoại hợp với bạn. Bài học giống nhau."
    fun label(p: ContextPreference) = when (p) {
        ContextPreference.ALL -> "ទាំងអស់ · Tất cả"
        ContextPreference.STUDENT -> "សិស្ស · Học sinh, sinh viên"
        ContextPreference.WORKER -> "អ្នកធ្វើការ · Người đi làm"
    }
}

/** Learning preferences only (no age question, D-013). Stored locally, offline. */
class SettingsViewModel(
    contextPreference: Flow<ContextPreference>,
    private val save: suspend (ContextPreference) -> Unit,
) : ViewModel() {
    val context: StateFlow<ContextPreference?> = contextPreference.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun select(p: ContextPreference) { viewModelScope.launch { save(p) } }
}

/** [extra]: rows :app adds below (e.g. privacy options for ads, owned by the ads module). */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit, modifier: Modifier = Modifier, extra: @Composable () -> Unit = {}) {
    val selected by viewModel.context.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("← " + SettingsLabels.back) }
        Text(SettingsLabels.title, style = MaterialTheme.typography.headlineSmall)
        Text(SettingsLabels.contextTitle, style = MaterialTheme.typography.titleMedium)
        Text(SettingsLabels.contextHelp, style = CvType.bodyKm)
        Column(Modifier.selectableGroup()) {
            ContextPreference.entries.forEach { p ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected = selected == p, onClick = { viewModel.select(p) }, role = Role.RadioButton),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected == p, onClick = null)
                    Text(SettingsLabels.label(p), style = CvType.bodyKm, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
        extra()
    }
}
