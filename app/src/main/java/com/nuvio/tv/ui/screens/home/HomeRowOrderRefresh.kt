package com.nuvio.tv.ui.screens.home

// Fork: the home addon returns its rows in a new order on every manifest request. The app
// refreshes manifests while it runs, but the load signature sorts the catalogs, so a new order
// alone never reached the screen and Home kept the order from app start until a restart.
// Home now applies a new order on a return to Home, at most every 12 hours.

import com.nuvio.tv.domain.model.Addon

internal const val HOME_ROW_ORDER_REFRESH_INTERVAL_MS = 12L * 60L * 60L * 1000L

/** The catalogs of every addon in manifest order. Unlike the load signature, it is not sorted. */
internal fun homeRowOrderSignature(addons: List<Addon>): String =
    addons.joinToString(",") { addon ->
        addon.id + "=" + addon.catalogs.joinToString("|") { catalog -> catalog.apiType + ":" + catalog.id }
    }

/**
 * True when the manifests changed order since Home last built its rows, and that build is at
 * least [intervalMs] old. False before the first build, which [appliedSignature] null marks.
 */
internal fun isHomeRowOrderRefreshDue(
    appliedSignature: String?,
    currentSignature: String,
    appliedAtMs: Long,
    nowMs: Long,
    intervalMs: Long = HOME_ROW_ORDER_REFRESH_INTERVAL_MS
): Boolean =
    appliedSignature != null &&
        appliedSignature != currentSignature &&
        nowMs - appliedAtMs >= intervalMs
