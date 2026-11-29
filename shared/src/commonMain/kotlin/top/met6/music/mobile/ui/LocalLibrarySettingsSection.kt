package top.met6.music.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import top.met6.music.mobile.api.LocalLibrarySettings
import top.met6.music.mobile.state.AppState

@Composable
internal fun LocalLibrarySettingsSection() {
    val library = AppState.localLibrary ?: return
    val settings by AppState.localLibrarySettings
    val minTimeout = LocalLibrarySettings.MIN_TIMEOUT_MS
    val maxTimeout = LocalLibrarySettings.MAX_TIMEOUT_MS
    var timeoutInput by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val endpointInvalid = settings.endpoint.isNotBlank() && !library.isValidEndpoint(settings.endpoint)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        errorTextColor = Color.White,
        focusedLabelColor = AppleMusicPink,
        unfocusedLabelColor = Color.LightGray,
        focusedBorderColor = AppleMusicPink,
        unfocusedBorderColor = Color.Gray,
        cursorColor = AppleMusicPink,
        focusedSupportingTextColor = Color.LightGray,
        unfocusedSupportingTextColor = Color.LightGray,
        focusedPlaceholderColor = Color.LightGray,
        unfocusedPlaceholderColor = Color.LightGray,
        focusedSuffixColor = Color.LightGray,
        unfocusedSuffixColor = Color.LightGray,
        errorSuffixColor = Color.LightGray,
        errorBorderColor = AppleMusicPink,
        errorLabelColor = AppleMusicPink,
        errorSupportingTextColor = AppleMusicPink,
        errorCursorColor = AppleMusicPink
    )

    Text(
        "本地曲库",
        color = Color.White,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LocalLibraryToggle(
                "启用本地曲库",
                "在线歌曲取链后查询本地曲库，设置在下次取链时生效。",
                settings.enabled
            ) {
                AppState.saveLocalLibrarySettings(settings.copy(enabled = it))
            }
            OutlinedTextField(
                value = settings.endpoint,
                onValueChange = { AppState.saveLocalLibrarySettings(settings.copy(endpoint = it)) },
                label = { Text("本地曲库 API 地址") },
                placeholder = { Text("http://127.0.0.1:8765/api/library/playback") },
                supportingText = {
                    Text(
                        if (endpointInvalid) "请输入完整的 HTTP 或 HTTPS 接口地址。"
                        else "填写包含接口路径的完整 URL，播放器会以 POST 发送歌曲取链结果。"
                    )
                },
                isError = endpointInvalid,
                singleLine = true,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth()
            )
            LocalLibraryToggle(
                "优先播放本地音质",
                "关闭后，曲库应优先匹配本次请求的音质。",
                settings.preferLocalQuality
            ) {
                AppState.saveLocalLibrarySettings(settings.copy(preferLocalQuality = it))
            }
            OutlinedTextField(
                value = timeoutInput ?: settings.timeoutMs.toString(),
                onValueChange = { input ->
                    if (input.length <= 5 && input.all { it in '0'..'9' }) {
                        val value = input.toIntOrNull()
                        if (value != null && value in minTimeout..maxTimeout) {
                            timeoutInput = null
                            AppState.saveLocalLibrarySettings(settings.copy(timeoutMs = value))
                        } else {
                            timeoutInput = input
                        }
                    }
                },
                label = { Text("本地曲库请求超时") },
                suffix = { Text("ms") },
                supportingText = { Text("范围为 $minTimeout–$maxTimeout ms，超时后继续使用云端音源。") },
                isError = timeoutInput != null,
                singleLine = true,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "收起接入文档" else "接入文档", color = AppleMusicPink)
            }
            if (expanded) {
                Text(
                    "127.0.0.1 指 Android 设备自身。曲库运行在电脑或 NAS 上时，请填写该设备的局域网地址。",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "接口接收 application/json。请求包含 platform（qq 或 netease）、id、level、audio_api、timestamp、" +
                        "QQ 的 codecs、云端返回的完整 data 和 code，以及 prefer_local_quality。请使用可信的接口，data 含云端播放链接。",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    """命中时返回 {"use_local":true,"url":"/audio/example.flac","quality":{"level":"SQ","label":"无损 FLAC","format":"flac"}}。""" +
                        """quality 可省略，相对 URL 以接口地址为基准。未命中时返回 {"use_local":false}。""",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun LocalLibraryToggle(title: String, description: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onToggle),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(description, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = AppleMusicPink)
        )
    }
}
