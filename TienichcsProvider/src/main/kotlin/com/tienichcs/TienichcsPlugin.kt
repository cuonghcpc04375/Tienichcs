package com.tienichcs

import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin

@CloudstreamPlugin
class TienichcsPlugin : BasePlugin() {
    override fun load() {
        // Đăng ký provider chính vào CloudStream
        registerMainAPI(TienichcsProvider())
    }
}
