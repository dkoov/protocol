package ru.protokol.app.feature.meetingdetails

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import ru.protokol.app.domain.model.LocalFile
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.Task

/** Копирует резюме в буфер. Android 13+ сам показывает подтверждение, на старых — свой тост. */
internal fun copyToClipboard(context: Context, text: String, copiedMessage: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(copiedMessage, text))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
    }
}

/** Отдаёт скачанный файл протокола в системное «Поделиться» (почта, мессенджеры, диск). */
internal fun shareFile(context: Context, file: LocalFile, chooserTitle: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", File(file.path))
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = file.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, file.displayName.substringBeforeLast('.'))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}

/** Отправка протокола текстом через системный шаринг. */
internal fun shareProtocol(context: Context, meeting: Meeting, tasks: List<Task>, headers: ShareHeaders) {
    val text = protocolText(meeting, tasks, headers)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, meeting.title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, headers.chooser))
}
