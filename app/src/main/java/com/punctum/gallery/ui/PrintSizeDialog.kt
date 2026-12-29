package com.punctum.gallery.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.punctum.gallery.model.MAX_JPEG_EDGE
import com.punctum.gallery.model.PrintGeometry
import com.punctum.gallery.ui.theme.Bone
import com.punctum.gallery.ui.theme.DialogSurface
import com.punctum.gallery.ui.theme.Gold
import com.punctum.gallery.ui.theme.Muted

@Composable
internal fun PrintSizeDialog(page: DetailPage, onDismiss: () -> Unit, onConfirm: (Int?) -> Unit) {
    val resources = LocalContext.current.resources
    val original = remember(page, resources) {
        val photo = page.photo
        if (photo.width > 0 && photo.height > 0) {
            PrintGeometry(photo.width, photo.height, page.printCaption(resources, photo.width).height)
        } else null
    }
    var custom by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    val edge = if (custom && input.all { it in '0'..'9' }) input.toIntOrNull() else null
    val preview = if (custom && edge == null) null else original?.withLongEdge(edge)
    val valid = (!custom || (edge != null && edge in 2..MAX_JPEG_EDGE)) && (original == null || preview != null)
    val error = when {
        valid || (custom && input.isEmpty()) -> null
        !custom -> "原尺寸超出 JPG 限制，请自定义长边"
        edge == null || edge < 2 -> "请输入有效的像素值"
        edge > MAX_JPEG_EDGE -> "JPG 长边最多为 $MAX_JPEG_EDGE px"
        original != null && edge > original.longEdge -> "尺寸过大，请减小长边"
        else -> "尺寸过小，请增大长边"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.punctumDialogChrome(),
        shape = PunctumDialogShape,
        containerColor = DialogSurface,
        tonalElevation = 0.dp,
        title = { PunctumDialogTitle("保存图片") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                val dimensions = preview?.let { "  ·  ${it.width} × ${it.height} px" }.orEmpty()
                Text(
                    error ?: "JPG$dimensions",
                    color = if (error == null) Muted else MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Column(Modifier.selectableGroup()) {
                    SizeOption("原尺寸", !custom, Modifier.fillMaxWidth()) { custom = false }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        SizeOption("自定义长边", custom, Modifier.weight(1f)) { custom = true }
                        if (custom) {
                            val requester = remember { FocusRequester() }
                            val focus = LocalFocusManager.current
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                suffix = { Text("px") },
                                singleLine = true,
                                isError = error != null,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                                modifier = Modifier.width(112.dp).focusRequester(requester)
                                    .semantics { contentDescription = "长边像素" }
                                    .testTag("print-long-edge"),
                            )
                            LaunchedEffect(requester) { requester.requestFocus() }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = Bone) } },
        confirmButton = {
            TextButton(onClick = { if (valid) onConfirm(edge) }, enabled = valid) {
                Text("确定", color = if (valid) Gold else Muted)
            }
        },
    )
}

@Composable
private fun SizeOption(label: String, selected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    Row(
        modifier = modifier.height(48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = Gold, unselectedColor = Muted),
        )
        Spacer(Modifier.width(12.dp))
        Text(label, color = Bone, style = MaterialTheme.typography.bodyMedium)
    }
}
