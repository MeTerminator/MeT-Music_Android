package top.met6.music.mobile

import top.met6.music.mobile.api.LocalLibrary

interface Platform {
    val name: String
    val localLibrary: LocalLibrary? get() = null
}

expect fun getPlatform(): Platform