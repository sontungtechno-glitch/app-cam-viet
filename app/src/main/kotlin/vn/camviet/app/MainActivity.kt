package vn.camviet.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.camviet.content.LessonEntity
import vn.camviet.designsystem.CamVietTheme
import vn.camviet.designsystem.CvType

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as CamVietApp
        setContent {
            CamVietTheme {
                var lessons by remember { mutableStateOf<List<LessonEntity>?>(null) }
                var error by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(Unit) {
                    runCatching { withContext(Dispatchers.IO) { app.contentRepository().allLessons() } }
                        .onSuccess { lessons = it; app.contentInstaller.markBootOk() }
                        .onFailure { error = it.message }
                }
                HomeScreen(lessons, error)
            }
        }
        // Consent form only from Home, after content is shown; never blocks learning.
        app.ads.gatherConsent(this)
    }
}

/** Placeholder Home (T3-01 designs the real one). */
@Composable
private fun HomeScreen(lessons: List<LessonEntity>?, error: String?) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Cam Viet", style = MaterialTheme.typography.titleLarge)
        when {
            error != null -> Text("Nội dung bị lỗi, hãy cập nhật hoặc cài lại từ Google Play. ($error)")
            lessons == null -> Text("…")
            else -> LazyColumn {
                items(lessons, key = { it.lessonId }) { l ->
                    Card(Modifier.padding(vertical = 6.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(l.titleKm, style = CvType.bodyKm)
                            Text(l.titleVi, style = CvType.bodyVi)
                        }
                    }
                }
            }
        }
    }
}
