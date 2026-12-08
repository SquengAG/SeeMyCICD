package com.squeng.seemycicd

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
