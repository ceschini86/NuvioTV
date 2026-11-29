package com.nuvio.tv.domain.model

// Fork: the videos of the Library's Jiu Jitsu tab (LibraryJiuJitsu.kt). The video-translation addon
// gives them ids like "vt:PE" (a collection) and "vt:PE:1:3" (its volume 3).

private const val JIU_JITSU_ID_PREFIX = "vt:"

/** Whether [id] is a Jiu Jitsu collection or volume, served by the video-translation addon. */
fun isJiuJitsuContentId(id: String?): Boolean =
    id?.startsWith(JIU_JITSU_ID_PREFIX) == true
