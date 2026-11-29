package com.nuvio.app.features.livetv

import com.nuvio.app.features.player.PlayerLaunch

internal fun liveTvPlayerLaunch(
    channel: LiveTvChannel,
    profileId: Int,
): PlayerLaunch = PlayerLaunch(
    profileId = profileId,
    title = channel.name,
    sourceUrl = channel.streamUrl,
    sourceHeaders = channel.headers.ifEmpty { defaultLiveTvStreamHeaders(channel.streamUrl) },
    streamTitle = channel.name,
    streamSubtitle = channel.group,
    logo = channel.logoUrl,
    providerName = "Live TV",
    providerAddonId = "live-tv",
    contentType = "live",
    videoId = channel.id,
    parentMetaId = channel.id,
    parentMetaType = "live",
)
