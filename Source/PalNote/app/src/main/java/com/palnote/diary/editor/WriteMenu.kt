package com.palnote.diary.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.palnote.diary.R
import com.palnote.diary.media.PhotoSources
import com.palnote.diary.ui.LocalDiaryColors
import com.palnote.diary.ui.RaisedButton

/** The ways to start a memory, or without [onText] the ways to add a photo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WriteMenu(sources: PhotoSources, onDismiss: () -> Unit, onText: (() -> Unit)? = null) {
    val choices = listOfNotNull(
        Triple(R.string.camera, R.drawable.ic_camera, sources.camera),
        Triple(R.string.gallery, R.drawable.ic_gallery, sources.gallery),
        Triple(R.string.file, R.drawable.ic_file, sources.file),
        onText?.let { Triple(R.string.text_only, R.drawable.ic_text, it) },
    )
    ModalBottomSheet(
        onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LocalDiaryColors.current.paper,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, top = 10.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            for ((text, icon, onChoose) in choices) {
                RaisedButton(
                    stringResource(text),
                    onClick = {
                        onDismiss()
                        onChoose()
                    },
                    Modifier.fillMaxWidth(),
                    icon,
                )
            }
        }
    }
}
