package top.met6.music.mobile

import android.os.Build
import top.met6.music.mobile.api.AndroidLocalLibrary
import top.met6.music.mobile.api.LocalLibrary

class AndroidPlatform : Platform {
    override val localLibrary: LocalLibrary = AndroidLocalLibrary
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()