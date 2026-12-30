/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.display

import android.media.MediaPlayer
import android.net.Uri
import android.os.UserHandle
import android.provider.Settings
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

/**
 * Lightweight native Video Wallpaper Engine.
 * Plays any user-selected video silently in a hardware-accelerated loop and
 * pauses immediately whenever the wallpaper is hidden or screen turns off.
 */
class VideoWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = VideoEngine()

    private inner class VideoEngine : Engine() {
        private var player: MediaPlayer? = null
        private var activeUri: String? = null

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            setupPlayer(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            val current = readVideoUri()
            if (visible) {
                if (current != activeUri || player == null) {
                    setupPlayer(surfaceHolder)
                } else {
                    runCatching { player?.start() }
                }
            } else {
                runCatching { if (player?.isPlaying == true) player?.pause() }
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            releasePlayer()
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            releasePlayer()
            super.onDestroy()
        }

        private fun readVideoUri(): String? =
            Settings.Secure.getStringForUser(
                contentResolver, KEY_VIDEO_WALLPAPER_URI, UserHandle.USER_CURRENT
            )

        private fun setupPlayer(holder: SurfaceHolder) {
            releasePlayer()
            val uriStr = readVideoUri()
            if (uriStr.isNullOrBlank()) return
            activeUri = uriStr
            runCatching {
                val mp = MediaPlayer().apply {
                    setDataSource(this@VideoWallpaperService, Uri.parse(uriStr))
                    setSurface(holder.surface)
                    isLooping = true
                    setVolume(0f, 0f)
                    setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                    setOnPreparedListener { it.start() }
                    prepareAsync()
                }
                player = mp
            }
        }

        private fun releasePlayer() {
            val mp = player ?: return
            player = null
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
    }

    companion object {
        const val KEY_VIDEO_WALLPAPER_URI = "custom_video_wallpaper_uri"
    }
}
