package com.nuvio.app.features.livetv

import com.nuvio.app.features.player.PlayerLaunch

internal fun liveTvVodPlayerLaunch(
    vod: LiveTvVodPlayback,
    profileId: Int,
): PlayerLaunch = PlayerLaunch(
    profileId = profileId,
    title = vod.title,
    sourceUrl = vod.streamUrl,
    sourceHeaders = vod.headers.ifEmpty { defaultLiveTvStreamHeaders(vod.streamUrl) },
    streamType = vod.streamType,
    poster = vod.posterUrl,
    background = vod.episodeThumbnail ?: vod.posterUrl,
    seasonNumber = vod.seasonNumber,
    episodeNumber = vod.episodeNumber,
    episodeTitle = vod.episodeTitle,
    episodeThumbnail = vod.episodeThumbnail,
    streamTitle = vod.episodeTitle ?: vod.title,
    providerName = "Live TV",
    providerAddonId = "live-tv",
    contentType = "vod",
    videoId = null,
    parentMetaId = vod.id,
    parentMetaType = "live",
)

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
