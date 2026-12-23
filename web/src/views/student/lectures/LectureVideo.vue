<template>
  <div class="video-page" :class="{ 'fullscreen-page': isFullscreen }">
    <div class="video-container">
      <div class="video-wrapper" :class="{ 'fullscreen-wrapper': isFullscreen }">
        <div class="video-overlay" v-if="!isFullscreen">
          <el-button :icon="ArrowLeft" circle size="large" @click="router.back()" class="back-btn" title="返回" />
          <div class="header-info">
            <h1 class="lecture-title">{{ lectureTitle }}</h1>
            <div class="lecture-meta">
              <el-tag v-if="instructor" type="info" size="small" effect="plain">{{ instructor }}</el-tag>
              <el-tag v-if="videos.length > 0" type="success" size="small" effect="plain">{{ videos.length }} 个视频</el-tag>
            </div>
          </div>
          <el-button :icon="FullScreen" circle size="large" @click="toggleFullscreen" class="fullscreen-btn" title="全屏" />
        </div>

        <video 
          v-if="getCurrentVideoUrl()" 
          ref="videoRef" 
          class="video-player" 
          controls
          :src="getCurrentVideoUrl()" 
          @loadedmetadata="onVideoLoaded" 
          @error="onVideoError" 
        />
        <div v-else class="no-video-placeholder">
          <div class="placeholder-icon">
            <el-icon :size="100"><VideoCamera /></el-icon>
          </div>
          <p class="placeholder-text">暂无可播放的视频</p>
        </div>

        <div class="float-controls" v-if="isFullscreen">
          <el-button :icon="ArrowLeft" circle size="large" @click="router.back()" class="float-btn" title="返回" />
          <el-button :icon="Close" circle size="large" @click="toggleFullscreen" class="float-btn" title="退出全屏" />
        </div>
      </div>

      <div class="video-info-section" v-if="!isFullscreen">
        <div class="video-info-main">
          <div class="video-title-row">
            <el-icon><VideoPlay /></el-icon>
            <span class="video-name">{{ videos[currentVideoIndex]?.originalFilename || `视频 ${currentVideoIndex + 1}` }}</span>
          </div>
          <el-button :icon="ArrowLeft" @click="router.back()" class="back-text-btn">
            返回讲义列表
          </el-button>
        </div>
      </div>
    </div>

    <div class="playlist-container" v-if="videos.length > 1 && !isFullscreen">
      <h3 class="playlist-title">
        <el-icon><List /></el-icon>
        视频列表
      </h3>
      <div class="playlist">
        <div 
          v-for="(video, index) in videos" 
          :key="index"
          class="playlist-item"
          :class="{ active: currentVideoIndex === index }"
          @click="selectVideo(index)"
        >
          <div class="item-index">{{ index + 1 }}</div>
          <div class="item-info">
            <span class="item-name">{{ video.originalFilename || `视频 ${index + 1}` }}</span>
          </div>
          <el-icon class="item-play-icon"><VideoPlay /></el-icon>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import * as LectureAPI from '@/api/lecture'
import { ArrowLeft, VideoCamera, VideoPlay, List, FullScreen, Close } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const lectureId = route.params.id as string

const lectureTitle = ref('加载中...')
const instructor = ref('')
const videoRef = ref<HTMLVideoElement>()

const videos = ref<{ videoUrl?: string; videoType?: string; originalFilename?: string }[]>([])
const currentVideoIndex = ref(0)
const isFullscreen = ref(false)

function getCurrentVideoUrl(): string {
  if (videos.value && videos.value.length > 0) {
    return videos.value[currentVideoIndex.value]?.videoUrl || ''
  }
  return ''
}

function selectVideo(index: number) {
  currentVideoIndex.value = index
  if (videoRef.value) {
    const video = videoRef.value
    const newSrc = getCurrentVideoUrl()
    video.src = newSrc
    video.load()
    video.play().catch(err => {
      console.log('[VideoPage] Play interrupted:', err)
    })
  }
}

function toggleFullscreen() {
  isFullscreen.value = !isFullscreen.value
}

function onVideoLoaded() {
  console.log('[VideoPage] Video loaded successfully')
}

function onVideoError(e: Event) {
  console.error('[VideoPage] Video error:', e)
}

onMounted(async () => {
  try {
    const res = await LectureAPI.getLectureById(Number(lectureId)) as any
    const data = res?.data || res || {}
    lectureTitle.value = data.title || data.name || '未知讲义'
    instructor.value = data.teacherName || ''
    videos.value = data.videos || []
    console.log('[VideoPage] Videos:', videos.value)
  } catch (error) {
    console.error('Error loading video:', error)
  }
})
</script>

<style scoped>
.video-page {
  min-height: 100vh;
  background: #0d0d0d;
  display: flex;
  flex-direction: column;
  padding: 16px 24px 24px;
}

.video-page.fullscreen-page {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 9999;
  padding: 0;
}

.video-container {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.video-wrapper {
  width: 100%;
  position: relative;
  background: #000;
  border-radius: 12px;
  overflow: hidden;
}

.video-wrapper.fullscreen-wrapper {
  height: 100vh;
  border-radius: 0;
}

.video-player {
  width: 100%;
  aspect-ratio: 16/9;
  display: block;
}

.video-wrapper.fullscreen-wrapper .video-player {
  aspect-ratio: auto;
  height: 100%;
}

.video-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 16px;
  background: linear-gradient(180deg, rgba(0,0,0,0.7) 0%, transparent 100%);
  z-index: 10;
}

.back-btn {
  background: rgba(255,255,255,0.15) !important;
  border: none !important;
  color: #fff !important;
}

.back-btn:hover {
  background: rgba(64, 158, 255, 0.5) !important;
}

.header-info {
  flex: 1;
}

.lecture-title {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 600;
  color: #fff;
}

.lecture-meta {
  display: flex;
  gap: 8px;
}

.fullscreen-btn {
  background: rgba(255,255,255,0.15) !important;
  border: none !important;
  color: #fff !important;
}

.fullscreen-btn:hover {
  background: rgba(64, 158, 255, 0.5) !important;
}

.no-video-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  aspect-ratio: 16/9;
  color: #909399;
}

.placeholder-icon {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: rgba(255,255,255,0.05);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 16px;
}

.placeholder-icon .el-icon {
  color: #409eff;
  opacity: 0.4;
}

.placeholder-text {
  font-size: 16px;
  margin: 0;
}

.float-controls {
  position: absolute;
  top: 16px;
  left: 16px;
  z-index: 100;
  display: flex;
  gap: 10px;
}

.float-btn {
  background: rgba(0,0,0,0.6) !important;
  border: none !important;
  color: #fff !important;
}

.float-btn:hover {
  background: #409eff !important;
}

.video-info-section {
  padding: 16px 0;
}

.video-info-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.video-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #fff;
  font-size: 16px;
}

.video-title-row .el-icon {
  color: #409eff;
}

.video-name {
  font-weight: 500;
}

.back-text-btn {
  background: transparent !important;
  border: 1px solid rgba(255,255,255,0.3) !important;
  color: #fff !important;
}

.back-text-btn:hover {
  border-color: #409eff !important;
  color: #409eff !important;
}

.playlist-container {
  width: 100%;
  max-width: 500px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid rgba(255,255,255,0.1);
}

.playlist-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
  color: #fff;
}

.playlist-title .el-icon {
  color: #409eff;
}

.playlist {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.playlist-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: rgba(255,255,255,0.05);
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.playlist-item:hover {
  background: rgba(255,255,255,0.1);
}

.playlist-item.active {
  background: rgba(64, 158, 255, 0.2);
  border: 1px solid rgba(64, 158, 255, 0.4);
}

.item-index {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: rgba(255,255,255,0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  color: #909399;
  flex-shrink: 0;
}

.playlist-item.active .item-index {
  background: #409eff;
  color: #fff;
}

.item-info {
  flex: 1;
}

.item-name {
  font-size: 14px;
  color: #e4e7ed;
}

.playlist-item.active .item-name {
  color: #409eff;
}

.item-play-icon {
  color: #409eff;
  opacity: 0;
  transition: opacity 0.2s;
}

.playlist-item.active .item-play-icon {
  opacity: 1;
}

@media (max-width: 600px) {
  .video-page {
    padding: 12px 16px 16px;
  }
  
  .video-overlay {
    flex-wrap: wrap;
    gap: 8px;
  }
  
  .lecture-title {
    font-size: 14px;
  }
  
  .video-title-row {
    font-size: 14px;
  }
}
</style>
