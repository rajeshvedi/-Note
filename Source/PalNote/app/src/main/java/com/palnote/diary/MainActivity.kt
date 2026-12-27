package com.palnote.diary

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.palnote.diary.book.ContentsScreen
import com.palnote.diary.book.DiaryScreen
import com.palnote.diary.search.SearchScreen
import com.palnote.diary.settings.SettingsScreen
import com.palnote.diary.ui.DiaryTheme
import com.palnote.diary.ui.IndexTab
import com.palnote.diary.ui.IndexTabs
import com.palnote.diary.ui.LocalDiaryColors

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The bars lie over the dark cover in both modes, so their icons are always light.
        val overCover = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(overCover, overCover)
        setContent { DiaryTheme { Book() } }
    }
}

@Composable
fun Book() {
    var open by rememberSaveable { mutableStateOf(IndexTab.Diary) }
    BackHandler(enabled = open != IndexTab.Diary) { open = IndexTab.Diary }

    Column(
        Modifier
            .fillMaxSize()
            .background(LocalDiaryColors.current.cover)
            .safeDrawingPadding()
            .padding(top = 8.dp, end = 10.dp),
    ) {
        val page = Modifier.weight(1f)
        when (open) {
            IndexTab.Diary -> DiaryScreen(page)
            IndexTab.Contents -> ContentsScreen(page)
            IndexTab.Search -> SearchScreen(page)
            IndexTab.Settings -> SettingsScreen(page)
        }
        IndexTabs(open, onOpen = { open = it })
    }
}
