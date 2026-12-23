<template>
  <div class="homework-management">
    <div class="page-header-youth">
      <div class="header-content">
        <div class="youth-tag">作业管理</div>
        <h1>我的作业</h1>
        <p>查看并完成课程作业，按时提交以获得更好成绩</p>
      </div>
      <div class="header-stats-glass">
        <div class="stat-item">
          <span class="val">{{ pendingCount }}</span>
          <span class="lab">待完成</span>
        </div>
        <div class="stat-divider"></div>
        <div class="stat-item">
          <span class="val">{{ submittedCount }}</span>
          <span class="lab">已提交</span>
        </div>
        <div class="stat-divider"></div>
        <div class="stat-item">
          <span class="val">{{ upcomingDeadlines }}</span>
          <span class="lab">即将截止</span>
        </div>
      </div>
    </div>

    <div class="homework-filter mt-24">
      <div class="filter-glass-card">
        <div class="filter-wrapper">
          <el-tabs v-model="activeTab" @tab-change="handleTabChange" class="youth-tabs">
            <el-tab-pane label="全部作业" name="all" />
            <el-tab-pane label="待提交" name="pending" />
            <el-tab-pane label="已提交" name="submitted" />
            <el-tab-pane label="已批改" name="graded" />
            <el-tab-pane label="统计分析" name="statistics" />
          </el-tabs>

          <div class="filter-actions">
            <el-select v-model="courseFilter" placeholder="选择课程" clearable @change="handleFilter" class="youth-select">
              <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.name" />
            </el-select>
            <el-input
              v-model="searchQuery"
              placeholder="搜索作业名称"
              :prefix-icon="Search"
              clearable
              @input="handleFilter"
              class="youth-input"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- 批量操作工具栏 -->
    <div v-if="selectedHomeworkIds.length > 0" class="batch-operations mt-16">
      <div class="batch-toolbar">
        <span class="batch-info">已选择 {{ selectedHomeworkIds.length }} 项</span>
        <div class="batch-actions">
          <el-button size="small" @click="clearSelection">取消选择</el-button>
          <el-button size="small" type="primary" @click="batchViewDetails">批量查看</el-button>
          <el-button size="small" type="success" @click="batchMarkImportant">标记重要</el-button>
        </div>
      </div>
    </div>

    <!-- 作业列表 -->
    <div v-if="activeTab !== 'statistics'" class="homework-list mt-32">
      <transition name="fade-slide" mode="out-in">
        <div v-if="homeworkList.length === 0" class="empty-mission" key="empty">
          <div class="empty-icon">📝</div>
          <p>暂无作业，去讲义广场看看吧</p>
          <el-button type="primary" round @click="router.push('/student/lectures')">前往讲义广场</el-button>
        </div>
        <div v-else key="list">
          <transition-group
            name="list-complete"
            tag="div"
            class="el-row"
            :style="{ margin: '0 -12px' }"
          >
            <el-col :xs="24" :sm="12" :md="12" v-for="(item, index) in homeworkList" :key="item.id" class="mb-24">
              <div class="homework-card" :class="[item.status, { 'expired': isExpired(item), 'selected': selectedHomeworkIds.includes(item.id) }]">
                <div class="homework-checkbox">
                  <el-checkbox
                    :model-value="selectedHomeworkIds.includes(item.id)"
                    @update:model-value="(val: boolean) => toggleSelection(item.id, val)"
                  />
                </div>
                <div class="homework-body">
                  <div class="homework-header">
                    <div class="homework-title-section">
                      <h3 class="homework-title">
                        <span class="homework-number">{{ homeworkNumberMap.get(item.id) || index + 1 }}</span>
                        <el-icon class="title-icon"><Document /></el-icon>
                        <span class="title-text">{{ item.title }}</span>
                      </h3>
                      <div class="course-info">
                        <el-icon class="course-icon"><Document /></el-icon>
                        <span>{{ item.courseName }}</span>
                      </div>
                    </div>
                    <el-tag
                      :type="isExpired(item) ? 'info' : getStatusType(item.status)"
                      size="small"
                      class="status-tag"
                    >
                      {{ isExpired(item) ? '已截止' : getStatusLabel(item.status) }}
                    </el-tag>
                  </div>
                  <div class="deadline-section">
                    <el-icon class="deadline-icon"><Timer /></el-icon>
                    <span class="deadline-text">{{ getRemainingTime(item.deadline) }}</span>
                  </div>
                  <div class="progress-section">
                    <div class="progress-bar">
                      <div class="progress-fill" :style="{ width: getDeadlinePercent(item.deadline) + '%' }"></div>
                    </div>
                  </div>
                  <div class="homework-footer">
                    <div v-if="item.score !== undefined" :class="['score-badge', getScoreClass(item.score)]">
                      <span class="score-value">{{ item.score }}</span>
                      <span class="score-label">分</span>
                    </div>
                    <div class="homework-actions">
                      <el-button
                        v-if="item.status === 'pending'"
                        type="primary"
                        class="action-btn"
                        :disabled="isExpired(item)"
                        @click="openSubmitDialog(item)"
                      >
                        {{ isExpired(item) ? '已截止' : '开始作业' }}
                      </el-button>
                      <el-button
                        v-else
                        class="action-btn secondary"
                        @click="viewDetails(item)"
                      >
                        查看详情
                      </el-button>
                    </div>
                  </div>
                </div>
              </div>
            </el-col>
          </transition-group>
        </div>
      </transition>
    </div>

    <!-- 统计分析页面 -->
    <div v-else class="statistics-page mt-32">
      <div class="stats-overview">
        <div class="stat-card">
          <div class="stat-value">{{ totalHomework }}</div>
          <div class="stat-label">总作业数</div>
        </div>
        <div class="stat-card">
          <div class="stat-value">{{ completedHomework }}</div>
          <div class="stat-label">已完成</div>
        </div>
        <div class="stat-card">
          <div class="stat-value">{{ completionRate }}%</div>
          <div class="stat-label">完成率</div>
        </div>
        <div class="stat-card">
          <div class="stat-value">{{ averageScore }}</div>
          <div class="stat-label">平均分数</div>
        </div>
      </div>

      <div class="stats-charts mt-32">
        <div class="chart-card">
          <h3>成绩趋势</h3>
          <div class="chart-container">
            <div class="score-trend-chart">
              <!-- 成绩趋势图表 -->
              <div class="chart-placeholder">
                <div class="chart-bars">
                  <div v-for="(data, index) in scoreTrendData" :key="index" class="chart-bar">
                    <div class="bar" :style="{ height: data.score + '%' }"></div>
                    <div class="bar-label">{{ data.label }}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="chart-card">
          <h3>作业状态分布</h3>
          <div class="chart-container">
            <div class="status-distribution-chart">
              <!-- 状态分布图表 -->
              <div class="distribution-legend">
                <div class="legend-item">
                  <span class="legend-color pending"></span>
                  <span class="legend-label">待完成 ({{ pendingCount }})</span>
                </div>
                <div class="legend-item">
                  <span class="legend-color submitted"></span>
                  <span class="legend-label">已提交 ({{ submittedCount - gradedCount }})</span>
                </div>
                <div class="legend-item">
                  <span class="legend-color graded"></span>
                  <span class="legend-label">已批改 ({{ gradedCount }})</span>
                </div>
              </div>
              <div class="distribution-chart">
                <div class="chart-segment pending" :style="{ width: pendingRate + '%' }"></div>
                <div class="chart-segment submitted" :style="{ width: submittedRate + '%' }"></div>
                <div class="chart-segment graded" :style="{ width: gradedRate + '%' }"></div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="pagination-wrap-youth mt-40" v-if="activeTab !== 'statistics' && total > pageSize">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        v-model:current-page="currentPage"
        :page-size="pageSize"
        @current-change="fetchHomework"
        class="youth-pagination"
      />
    </div>

    <!-- 提交作业对话框 -->
    <el-dialog v-model="submitVisible" :title="`提交作业：${selectedHomework?.title}`" width="600px" class="homework-submit-dialog">
      <div v-if="selectedHomework" class="submit-dialog-content">
        <!-- 作业信息 -->
        <div class="submit-header">
          <div class="submit-course-info">
            <el-icon class="course-icon"><Document /></el-icon>
            <span>{{ selectedHomework.courseName }}</span>
          </div>
          <div class="submit-deadline-info">
            <el-icon class="deadline-icon"><Timer /></el-icon>
            <span>{{ formatDate(selectedHomework.deadline) }} 截止</span>
          </div>
        </div>

        <!-- 任务说明 -->
        <div class="task-description">
          <div class="section-header">
            <el-icon class="section-icon"><Document /></el-icon>
            <h4 class="section-title">任务说明</h4>
          </div>
          <div class="description-content">
            {{ selectedHomework.description || '无具体描述' }}
          </div>
        </div>

        <!-- 老师上传的参考图片 -->
        <div v-if="selectedHomework.teacherImageUrls" class="task-description" style="margin-top: 16px;">
          <div class="section-header">
            <el-icon class="section-icon"><Picture /></el-icon>
            <h4 class="section-title">老师参考图片</h4>
          </div>
          <div class="description-content">
            <div class="teacher-images">
              <el-image
                v-for="(url, index) in selectedHomework.teacherImageUrls.split(',').filter((u: string) => u.trim())"
                :key="index"
                :src="url"
                fit="cover"
                class="teacher-image-preview"
                :preview-src-list="selectedHomework.teacherImageUrls.split(',')"
              />
            </div>
          </div>
        </div>

        <!-- 老师上传的参考附件 -->
        <div v-if="selectedHomework.teacherAttachmentUrls" class="task-description" style="margin-top: 16px;">
          <div class="section-header">
            <el-icon class="section-icon"><Download /></el-icon>
            <h4 class="section-title">老师参考附件</h4>
          </div>
          <div class="description-content">
            <div v-for="(url, index) in selectedHomework.teacherAttachmentUrls.split(',').filter((u: string) => u.trim())" :key="index" class="teacher-attachment-item">
              <el-icon><Document /></el-icon>
              <span class="attachment-name">{{ getOriginalFileName(selectedHomework.teacherAttachmentUrls, selectedHomework.teacherAttachmentOriginalNames, index) || getFileName(url) }}</span>
              <el-link type="primary" :href="url + (getOriginalFileName(selectedHomework.teacherAttachmentUrls, selectedHomework.teacherAttachmentOriginalNames, index) ? '?name=' + encodeURIComponent(getOriginalFileName(selectedHomework.teacherAttachmentUrls, selectedHomework.teacherAttachmentOriginalNames, index)!) : '')" target="_blank">
                <el-icon><Download /></el-icon> 下载
              </el-link>
            </div>
          </div>
        </div>

        <!-- 提交表单 -->
        <el-form :model="submitForm" label-position="top" class="submit-form">
          <el-form-item label="作业描述" required>
            <el-input
              v-model="submitForm.content"
              type="textarea"
              :rows="5"
              placeholder="请输入你的作业描述..."
              class="submit-textarea"
              resize="vertical"
            />
          </el-form-item>

          <!-- 图片上传 -->
          <el-form-item label="上传图片 (可选)">
            <el-upload
              class="image-uploader"
              action="/api/files/upload?type=homework"
              :auto-upload="true"
              :limit="5"
              :file-list="submitImageFiles"
              :on-success="handleImageUploadSuccess"
              :on-error="handleImageUploadError"
              :before-upload="beforeImageUpload"
              accept="image/*"
              name="file"
            >
              <el-button type="primary" :icon="PictureFilled">选择图片</el-button>
              <template #tip>
                <div class="upload-tip">
                  支持上传最多5张图片，单张不超过10MB，格式：JPG、PNG、GIF、WEBP
                </div>
              </template>
            </el-upload>
            <!-- 图片预览 -->
            <div v-if="submitImageUrls.length > 0" class="image-preview-list">
              <div v-for="(url, index) in submitImageUrls" :key="index" class="image-preview-item">
                <el-image :src="url" fit="cover" class="image-preview" />
                <el-icon class="image-remove" @click="removeSubmitImage(index)"><Close /></el-icon>
              </div>
            </div>
          </el-form-item>

          <!-- 附件上传 -->
          <el-form-item label="上传附件 (可选)">
            <el-upload
              class="file-uploader"
              action="/api/files/upload?type=homework"
              :auto-upload="true"
              :limit="3"
              :file-list="submitAttachmentFile"
              :on-success="handleAttachmentUploadSuccess"
              :on-error="handleAttachmentUploadError"
              :before-upload="beforeAttachmentUpload"
              accept=".zip,.rar,.7z,.doc,.docx,.pdf"
              name="file"
            >
              <el-button type="primary" :icon="Upload">选择文件</el-button>
              <template #tip>
                <div class="upload-tip">
                  支持 ZIP、RAR、7Z、DOC、DOCX、PDF，单个文件不超过50MB，最多3个文件
                </div>
              </template>
            </el-upload>
            <!-- 已上传附件列表 -->
            <div v-if="submitAttachmentUrls.length > 0" class="attachment-list">
              <div v-for="(url, index) in submitAttachmentUrls" :key="index" class="attachment-item">
                <el-icon class="attachment-icon"><Document /></el-icon>
                <span class="attachment-name">{{ getFileName(url) }}</span>
                <el-icon class="attachment-remove" @click="removeSubmitAttachment(index)"><Close /></el-icon>
              </div>
            </div>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="submitVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">提交作业</el-button>
        </div>
      </template>
    </el-dialog>



    <!-- 重新提交对话框 -->
    <el-dialog v-model="resubmitVisible" :title="`重新提交：${selectedHomework?.title}`" width="600px" class="homework-resubmit-dialog">
      <div v-if="selectedHomework" class="resubmit-dialog-content">
        <!-- 作业信息 -->
        <div class="resubmit-header">
          <div class="resubmit-course-info">
            <el-icon class="course-icon"><Document /></el-icon>
            <span>{{ selectedHomework.courseName }}</span>
          </div>
          <div class="resubmit-deadline-info">
            <el-icon class="deadline-icon"><Timer /></el-icon>
            <span>{{ formatDate(selectedHomework.deadline) }} 截止</span>
          </div>
        </div>

        <!-- 任务说明 -->
        <div class="task-description">
          <div class="section-header">
            <el-icon class="section-icon"><Document /></el-icon>
            <h4 class="section-title">任务说明</h4>
          </div>
          <div class="description-content">
            {{ selectedHomework.description || '无具体描述' }}
          </div>
        </div>

        <!-- 老师上传的参考图片 -->
        <div v-if="selectedHomework.teacherImageUrls" class="task-description" style="margin-top: 16px;">
          <div class="section-header">
            <el-icon class="section-icon"><Picture /></el-icon>
            <h4 class="section-title">老师参考图片</h4>
          </div>
          <div class="description-content">
            <div class="teacher-images">
              <el-image
                v-for="(url, index) in selectedHomework.teacherImageUrls.split(',').filter((u: string) => u.trim())"
                :key="index"
                :src="url"
                fit="cover"
                class="teacher-image-preview"
                :preview-src-list="selectedHomework.teacherImageUrls.split(',')"
              />
            </div>
          </div>
        </div>

        <!-- 老师上传的参考附件 -->
        <div v-if="selectedHomework.teacherAttachmentUrls" class="task-description" style="margin-top: 16px;">
          <div class="section-header">
            <el-icon class="section-icon"><Download /></el-icon>
            <h4 class="section-title">老师参考附件</h4>
          </div>
          <div class="description-content">
            <div v-for="(url, index) in selectedHomework.teacherAttachmentUrls.split(',').filter((u: string) => u.trim())" :key="index" class="teacher-attachment-item">
              <el-icon><Document /></el-icon>
              <span class="attachment-name">{{ getOriginalFileName(selectedHomework.teacherAttachmentUrls, selectedHomework.teacherAttachmentOriginalNames, index) || getFileName(url) }}</span>
              <el-link type="primary" :href="url + (getOriginalFileName(selectedHomework.teacherAttachmentUrls, selectedHomework.teacherAttachmentOriginalNames, index) ? '?name=' + encodeURIComponent(getOriginalFileName(selectedHomework.teacherAttachmentUrls, selectedHomework.teacherAttachmentOriginalNames, index)!) : '')" target="_blank">
                <el-icon><Download /></el-icon> 下载
              </el-link>
            </div>
          </div>
        </div>

        <!-- 已提交内容 -->
        <div v-if="selectedHomework?.submissionContent || selectedHomework?.imageUrls || selectedHomework?.attachmentUrls" class="submitted-content">
          <div class="section-header">
            <el-icon class="section-icon"><Document /></el-icon>
            <h4 class="section-title">已提交内容</h4>
          </div>
          <div class="submitted-text">
            {{ selectedHomework.submissionContent || '无文字描述' }}
          </div>

          <!-- 显示已提交的图片 -->
          <div v-if="selectedHomework.imageUrls" class="submitted-images">
            <div
              v-for="(url, index) in selectedHomework.imageUrls.split(',').filter((u: string) => u.trim())"
              :key="index"
              class="submitted-image-item"
            >
              <el-image :src="url" fit="cover" class="submitted-image" :preview-src-list="selectedHomework.imageUrls.split(',')" />
            </div>
          </div>

          <!-- 显示已提交的附件 -->
          <div v-if="selectedHomework.attachmentUrls" class="submitted-attachments">
            <div
              v-for="(url, index) in selectedHomework.attachmentUrls.split(',').filter((u: string) => u.trim())"
              :key="index"
              class="submitted-attachment-item"
            >
              <el-icon class="attachment-icon"><Document /></el-icon>
              <span class="attachment-name">{{ getOriginalFileName(selectedHomework.attachmentUrls, selectedHomework.originalAttachmentNames, index) || getFileName(url) }}</span>
              <el-link type="primary" :href="url" target="_blank" class="attachment-link">
                <el-icon><Download /></el-icon> 查看
              </el-link>
            </div>
          </div>
        </div>

        <!-- 重新提交表单 -->
        <el-form :model="resubmitForm" label-position="top" class="resubmit-form">
          <el-form-item label="作业描述" required>
            <el-input
              v-model="resubmitForm.content"
              type="textarea"
              :rows="5"
              placeholder="请输入你的作业描述..."
              class="resubmit-textarea"
              resize="vertical"
            />
          </el-form-item>

          <!-- 已提交的图片 - 可删除 -->
          <el-form-item v-if="resubmitImageUrls.length > 0" label="已提交的图片">
            <div class="submitted-edit-images">
              <div
                v-for="(url, index) in resubmitImageUrls"
                :key="'old-' + index"
                class="submitted-edit-image-item"
              >
                <el-image :src="url" fit="cover" class="submitted-edit-image" />
                <div class="image-overlay">
                  <el-icon class="image-delete-btn" @click="removeResubmitImage(index)"><Delete /></el-icon>
                </div>
              </div>
            </div>
          </el-form-item>

          <!-- 新图片上传 -->
          <el-form-item label="上传新图片 (可选)">
            <el-upload
              class="image-uploader"
              action="/api/files/upload?type=homework"
              :auto-upload="true"
              :limit="5 - resubmitImageUrls.length"
              :on-success="handleResubmitImageSuccess"
              :on-error="handleResubmitImageError"
              :before-upload="beforeImageUpload"
              accept="image/*"
              name="file"
            >
              <el-button type="primary" :icon="PictureFilled">
                {{ resubmitImageUrls.length > 0 ? '继续添加图片' : '选择图片' }}
              </el-button>
              <template #tip>
                <div class="upload-tip">
                  还能上传 {{ 5 - resubmitImageUrls.length }} 张图片
                </div>
              </template>
            </el-upload>
          </el-form-item>

          <!-- 已提交的附件 - 可删除 -->
          <el-form-item v-if="resubmitAttachmentUrls.length > 0" label="已提交的附件">
            <div class="submitted-edit-attachments">
              <div
                v-for="(url, index) in resubmitAttachmentUrls"
                :key="'old-' + index"
                class="submitted-edit-attachment-item"
              >
                <el-icon class="attachment-icon"><Document /></el-icon>
                <span class="attachment-name">{{ getOriginalFileName(selectedHomework?.attachmentUrls, selectedHomework?.originalAttachmentNames, index) || getFileName(url) }}</span>
                <el-icon class="attachment-delete-btn" @click="removeResubmitAttachment(index)"><Delete /></el-icon>
              </div>
            </div>
          </el-form-item>

          <!-- 新附件上传 -->
          <el-form-item label="上传新附件 (可选)">
            <el-upload
              class="file-uploader"
              action="/api/files/upload?type=homework"
              :auto-upload="true"
              :limit="3 - resubmitAttachmentUrls.length"
              :on-success="handleResubmitAttachmentSuccess"
              :on-error="handleResubmitAttachmentError"
              :before-upload="beforeAttachmentUpload"
              accept=".zip,.rar,.7z,.doc,.docx,.pdf"
              name="file"
            >
              <el-button type="primary" :icon="Upload">
                {{ resubmitAttachmentUrls.length > 0 ? '继续添加附件' : '选择文件' }}
              </el-button>
              <template #tip>
                <div class="upload-tip">
                  还能上传 {{ 3 - resubmitAttachmentUrls.length }} 个附件
                </div>
              </template>
            </el-upload>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="resubmitVisible = false">取消</el-button>
          <el-button type="primary" @click="handleResubmit" :loading="resubmitting">
            <el-icon><Check /></el-icon> 确认提交
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Timer, Link, Search, Refresh, Edit, Check, PictureFilled, Picture, Close, Upload, Document, Download, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElUpload } from 'element-plus'
import * as UserAPI from '@/api/user'
import * as StudentAPI from '@/api/student'
import wsService from '@/utils/websocket'

interface Course {
  id: number;
  name: string;
}

interface Homework {
  id: number;
  title: string;
  courseName: string;
  deadline: string;
  status: 'pending' | 'submitted' | 'graded';
  description?: string;
  submissionContent?: string;
  fileUrl?: string;
  imageUrls?: string; // 学生提交的多个图片URL
  attachmentUrls?: string; // 学生提交的多个附件URL
  originalAttachmentNames?: string; // 学生提交附件的原始文件名
  // 老师的参考材料（支持多个）
  teacherImageUrls?: string; // 老师的多个参考图片URL
  teacherAttachmentUrls?: string; // 老师的多个参考附件URL
  teacherAttachmentOriginalNames?: string; // 老师的多个参考附件原始文件名
  // 兼容旧字段
  attachmentUrl?: string;
  attachmentOriginalName?: string;
  score?: number;
  comment?: string;
  isActive?: boolean;
}

const router = useRouter()
const activeTab = ref('all')
const searchQuery = ref('')
const courseFilter = ref('')
const homeworkList = ref<Homework[]>([])
const allHomework = ref<Homework[]>([])
const pendingHomeworkList = ref<Homework[]>([]) // 待提交作业列表（用于 WebSocket 刷新）
const courses = ref<Course[]>([])
const loading = ref(false)
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(12)
const submitVisible = ref(false)
const submitting = ref(false)
const submitForm = ref({
  content: '',
  imageUrls: '',   // 图片URL，多个用逗号分隔
  attachmentUrls: '' // 附件URL，多个用逗号分隔
})
const submitImageFiles = ref<any[]>([])
const submitImageUrls = ref<string[]>([])
const submitAttachmentFile = ref<any[]>([])
const submitAttachmentUrls = ref<string[]>([])

const resubmitVisible = ref(false)
const resubmitting = ref(false)
const resubmitForm = ref({
  content: '',
  remark: '',
  imageUrls: '',
  attachmentUrls: ''
})
const resubmitImageFiles = ref<any[]>([])
const resubmitImageUrls = ref<string[]>([])
const resubmitAttachmentFile = ref<any[]>([])
const resubmitAttachmentUrls = ref<string[]>([])

const selectedHomeworkIds = ref<number[]>([])
const selectedHomework = ref<Homework | null>(null)

// 用于实时更新截止时间的时间戳
const currentTime = ref(Date.now())
const timeUpdateInterval: number | null = null

// 存储作业ID到编号的映射
const homeworkNumberMap = ref<Map<number, number>>(new Map())

const pendingCount = computed(() => allHomework.value.filter(h => h.status === 'pending').length)
const submittedCount = computed(() => allHomework.value.filter(h => h.status !== 'pending').length)
const upcomingDeadlines = computed(() => {
  const now = new Date(currentTime.value)
  const threshold = new Date(now.getTime() + 24 * 60 * 60 * 1000) // 24小时内
  return allHomework.value.filter(h => {
    if (h.status !== 'pending') return false
    const deadline = new Date(h.deadline)
    return deadline > now && deadline <= threshold
  }).length
})

function handleSelectionChange() {
  // 处理选择变化的逻辑
}

function toggleSelection(homeworkId: number, checked: boolean) {
  const index = selectedHomeworkIds.value.indexOf(homeworkId)
  if (checked && index === -1) {
    selectedHomeworkIds.value.push(homeworkId)
  } else if (!checked && index !== -1) {
    selectedHomeworkIds.value.splice(index, 1)
  }
}

function clearSelection() {
  selectedHomeworkIds.value = []
}

function batchViewDetails() {
  if (selectedHomeworkIds.value.length === 0) return
  
  // 批量查看作业详情，这里可以打开第一个选中的作业详情
  const firstSelected = allHomework.value.find(h => h.id === selectedHomeworkIds.value[0])
  if (firstSelected) {
    viewDetails(firstSelected)
  }
}

function batchMarkImportant() {
  if (selectedHomeworkIds.value.length === 0) return
  
  ElMessage({
    message: `已将 ${selectedHomeworkIds.value.length} 个作业标记为重要`,
    type: 'success'
  })
  
  // 这里可以添加标记重要的逻辑
  clearSelection()
}

function handleTabChange(tab: string) {
  if (tab !== 'statistics') {
    fetchHomework()
  }
}

// 统计分析相关计算属性
const totalHomework = computed(() => allHomework.value.length)
const completedHomework = computed(() => allHomework.value.filter(h => h.status === 'graded').length)
const completionRate = computed(() => {
  if (allHomework.value.length === 0) return 0
  return Math.round((completedHomework.value / allHomework.value.length) * 100)
})
const averageScore = computed(() => {
  const gradedHomework = allHomework.value.filter(h => h.status === 'graded' && h.score !== undefined)
  if (gradedHomework.length === 0) return 0
  const totalScore = gradedHomework.reduce((sum, h) => sum + (h.score || 0), 0)
  return Math.round(totalScore / gradedHomework.length)
})
const gradedCount = computed(() => allHomework.value.filter(h => h.status === 'graded').length)
const pendingRate = computed(() => {
  if (allHomework.value.length === 0) return 0
  return Math.round((pendingCount.value / allHomework.value.length) * 100)
})
const submittedRate = computed(() => {
  if (allHomework.value.length === 0) return 0
  return Math.round(((submittedCount.value - gradedCount.value) / allHomework.value.length) * 100)
})
const gradedRate = computed(() => {
  if (allHomework.value.length === 0) return 0
  return Math.round((gradedCount.value / allHomework.value.length) * 100)
})

// 成绩趋势数据
const scoreTrendData = computed(() => {
  // 模拟最近6次作业的成绩数据
  return [
    { label: '作业1', score: 75 },
    { label: '作业2', score: 82 },
    { label: '作业3', score: 78 },
    { label: '作业4', score: 85 },
    { label: '作业5', score: 90 },
    { label: '作业6', score: 88 }
  ]
})

interface ApiResponse {
  data?: Homework[];
  list?: Homework[];
  total?: number;
}

async function fetchHomework() {
  console.log('[作业中心] fetchHomework 被调用, activeTab:', activeTab.value)
  try {
    loading.value = true
    const params: { q?: string; status?: string; page?: number; limit?: number } = {
      page: currentPage.value,
      limit: pageSize.value
    }

    if (activeTab.value === 'pending') {
        console.log('[作业中心] 获取待提交作业')
        const res = await StudentAPI.getMyPendingHomework() as { list?: Homework[] }
        console.log('[作业中心] 待提交作业API返回:', res)
        // 处理直接返回list格式的响应
        allHomework.value = ((res as any)?.list || res || []) as Homework[]
        total.value = allHomework.value.length
        console.log('[作业中心] 待提交作业数量:', allHomework.value.length)
        // 必须调用 applyFilters 更新 homeworkList
        applyFilters()
      } else if (activeTab.value === 'submitted' || activeTab.value === 'graded') {
        // 获取已提交/已批改作业（包含提交详情）
        console.log('[作业中心] 获取已提交作业详情')
        const res = await StudentAPI.getMySubmittedHomework() as { list?: Homework[] }

        let submittedData: Homework[] = []
        if (Array.isArray(res)) {
          submittedData = res
        } else if (res?.list) {
          submittedData = res.list
        } else if (res?.data?.list) {
          submittedData = res.data.list
        }

        console.log('[作业中心] 已提交作业API返回:', submittedData.length, '条')

        // 根据状态过滤
        if (activeTab.value === 'graded') {
          submittedData = submittedData.filter(h => h.status === 'graded')
        } else {
          submittedData = submittedData.filter(h => h.status === 'submitted')
        }

        allHomework.value = submittedData
        total.value = submittedData.length
        applyFilters()
      } else {
        // 获取全部作业
        if (searchQuery.value) {
          params.q = searchQuery.value
        }

        const res = await StudentAPI.getMyHomework(params) as { list?: Homework[]; data?: { list?: Homework[]; total?: number } }

        let submittedData: Homework[] = []
        if (Array.isArray(res)) {
          submittedData = res
        } else if (res.list) {
          submittedData = res.list
        } else if (res.data?.list) {
          submittedData = res.data.list
        }

        let allData = [...submittedData]

        // 合并待提交作业
        console.log('[作业中心] 获取全部作业，合并待提交列表')
        const pendingRes = await StudentAPI.getMyPendingHomework() as { list?: Homework[] }
        const pendingList = ((pendingRes as any)?.list || pendingRes || []) as Homework[]
        console.log('[作业中心] 待提交作业数量:', pendingList.length)

        // 合并两个列表，去重（根据 homeworkId）
        const existingIds = new Set(submittedData.map(h => h.homeworkId || h.id))
        const newPending = pendingList.filter(h => !existingIds.has(h.homeworkId || h.id))
        allData = [...allData, ...newPending]
        console.log('[作业中心] 合并后作业数量:', allData.length)

        allHomework.value = allData
        total.value = allData.length

        applyFilters()
      }

      // 更新作业编号映射
      updateHomeworkNumberMap()
  } catch (error) {
    console.error('获取作业失败:', error)
    ElMessage.error('获取作业列表失败')
  } finally {
    loading.value = false
  }
}

async function fetchCourses() {
  try {
    const res = await UserAPI.getMyCourses()
    courses.value = (res as unknown as Course[]) || []
  } catch (error) {
    console.error('获取课程失败:', error)
  }
}

function handleFilter() {
  currentPage.value = 1
  fetchHomework()
}

function applyFilters() {
  let filtered = [...allHomework.value]

  // 过滤掉已截止且未激活的作业
  filtered = filtered.filter(h => {
    // 如果老师激活了，显示
    if (h.isActive === true) {
      return true
    }
    // 如果未截止，显示
    const now = new Date(currentTime.value)
    const deadline = new Date(h.deadline)
    return deadline >= now
  })

  if (activeTab.value !== 'all') {
    filtered = filtered.filter(h => h.status === activeTab.value)
  }
  if (courseFilter.value) {
    filtered = filtered.filter(h => h.courseName === courseFilter.value)
  }
  // 如果后端已经处理了搜索，这里可以跳过或者作为补充
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    filtered = filtered.filter(h =>
      h.title.toLowerCase().includes(q) ||
      h.courseName.toLowerCase().includes(q)
    )
  }
  homeworkList.value = filtered
}

function getStatusType(status: string) {
  switch (status) {
    case 'pending': return 'warning'
    case 'submitted': return 'primary'
    case 'graded': return 'success'
    default: return 'info'
  }
}

function getStatusLabel(status: string) {
  switch (status) {
    case 'pending': return '待完成'
    case 'submitted': return '待批改'
    case 'graded': return '已批改'
    default: return '未知'
  }
}

function getGradeLevel(score: number): string {
  if (score >= 90) return '优秀'
  if (score >= 80) return '良好'
  if (score >= 70) return '中等'
  if (score >= 60) return '及格'
  return '不及格'
}

function getGradeDescription(score: number): string {
  if (score >= 90) return '表现出色，继续保持！'
  if (score >= 80) return '表现良好，还有提升空间。'
  if (score >= 70) return '基本掌握，需要加强练习。'
  if (score >= 60) return '刚刚及格，需要更加努力。'
  return '需要认真复习，多做练习。'
}

function getScoreClass(score: number): string {
  if (score >= 90) return 'excellent'
  if (score >= 80) return 'good'
  if (score >= 70) return 'average'
  if (score >= 60) return 'pass'
  return 'fail'
}

function getDeadlinePercent(deadline: string) {
  const end = new Date(deadline).getTime()
  const now = currentTime.value
  const start = end - (7 * 24 * 60 * 60 * 1000) // Assume 7 days duration
  const percent = Math.round(((now - start) / (end - start)) * 100)
  return Math.min(Math.max(percent, 5), 100)
}

// 判断作业是否已截止（但老师可以重新激活）
function isExpired(homework: Homework) {
  // 如果老师激活了，即使截止也可以提交
  if (homework.isActive === true) {
    return false
  }
  const now = new Date(currentTime.value)
  const deadline = new Date(homework.deadline)
  return deadline < now
}

function formatDate(dateStr: string) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function getRemainingTime(deadline: string): string {
  const now = new Date(currentTime.value)
  const endTime = new Date(deadline)
  const diff = endTime.getTime() - now.getTime()
  
  if (diff <= 0) {
    return '已截止'
  }
  
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  const hours = Math.floor((diff % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60))
  const minutes = Math.floor((diff % (1000 * 60 * 60)) / (1000 * 60))
  const seconds = Math.floor((diff % (1000 * 60)) / 1000)
  
  if (days > 0) {
    return `${days}天 ${hours}小时后截止`
  } else if (hours > 0) {
    return `${hours}小时 ${minutes}分钟后截止`
  } else if (minutes > 0) {
    return `${minutes}分钟 ${seconds}秒后截止`
  } else {
    return `${seconds}秒后截止`
  }
}

function updateHomeworkNumberMap() {
  const newMap = new Map<number, number>()
  allHomework.value.forEach((homework, index) => {
    newMap.set(homework.id, index + 1)
  })
  homeworkNumberMap.value = newMap
}

function openSubmitDialog(item: Homework) {
  selectedHomework.value = item
  submitForm.value = { content: '', imageUrls: '', attachmentUrls: '' }
  submitImageUrls.value = []
  submitImageFiles.value = []
  submitAttachmentUrls.value = []
  submitAttachmentFile.value = []
  submitVisible.value = true
}

function viewDetails(item: Homework) {
  // 使用 homeworkId 或 id，确保跳转到正确的作业
  const homeworkId = (item as any).homeworkId || item.id
  console.log('[作业中心] 查看作业详情:', homeworkId, item)
  router.push(`/student/homework/${homeworkId}`)
}

async function handleSubmit() {
  if (!selectedHomework.value) return
  if (!submitForm.value.content) {
    return ElMessage.warning('请填写作业内容')
  }

  try {
    submitting.value = true
    // 提交数据，包含图片URL和附件URL
    // 提取纯URL用于后端存储
    const attachmentUrls = submitAttachmentUrls.value.map(url => extractUrl(url)).join(',')
    // 提取原始文件名用于后端存储
    const originalAttachmentNames = submitAttachmentUrls.value.map(url => getOriginalName(url)).join(',')
    const submitData = {
      content: submitForm.value.content,
      imageUrls: submitImageUrls.value.join(','), // 图片URL用逗号分隔
      attachmentUrls: attachmentUrls, // 附件URL用逗号分隔
      originalAttachmentNames: originalAttachmentNames // 原始文件名用逗号分隔
    }
    await StudentAPI.submitHomework(selectedHomework.value.id, submitData)
    ElMessage({
      message: '作业提交成功！',
      type: 'success',
      duration: 3000,
      showClose: true
    })
    submitVisible.value = false
    // 清空表单
    submitForm.value = { content: '', imageUrls: '', attachmentUrls: '' }
    submitImageUrls.value = []
    submitImageFiles.value = []
    submitAttachmentUrls.value = []
    submitAttachmentFile.value = []
    // 重新获取作业列表
    await fetchHomework()
  } catch (error) {
    console.error('提交失败:', error)
    ElMessage({
      message: '提交失败，请稍后重试',
      type: 'error',
      duration: 3000,
      showClose: true
    })
  } finally {
    submitting.value = false
  }
}

// 图片上传成功
function handleImageUploadSuccess(response: any, file: any, fileList: any[]) {
  console.log('[作业中心] 图片上传成功:', response)
  // FileController 返回 fileUrl，不是 url
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    submitImageUrls.value.push(url)
    submitImageFiles.value = [] // 清空文件列表
    console.log('[作业中心] 图片URL已添加:', url)
  } else {
    console.error('[作业中心] 图片上传成功但未返回URL:', response)
  }
}

// 图片上传失败
function handleImageUploadError(error: Error) {
  console.error('[作业中心] 图片上传失败:', error)
  ElMessage.error('图片上传失败，请重试')
}

// 图片上传前校验
function beforeImageUpload(file: any) {
  const isImage = file.type.startsWith('image/')
  const isLt10M = file.size / 1024 / 1024 < 10

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt10M) {
    ElMessage.error('单张图片大小不能超过10MB!')
    return false
  }
  return true
}

// 移除已上传的图片
function removeSubmitImage(index: number) {
  submitImageUrls.value.splice(index, 1)
}

// 附件上传成功
function handleAttachmentUploadSuccess(response: any, file: any) {
  console.log('[作业中心] 附件上传成功:', response)
  // FileController 返回 fileUrl 和 originalFilename
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    // 保存原始文件名，用特殊格式：原始文件名|url
    const fileInfo = {
      url: url,
      originalName: response.data?.originalFilename || response.originalFilename || file.name
    }
    submitAttachmentUrls.value.push(JSON.stringify(fileInfo))
    submitAttachmentFile.value = [] // 清空文件列表
    ElMessage.success('附件上传成功')
    console.log('[作业中心] 附件URL已添加:', url, '原始文件名:', fileInfo.originalName)
  } else {
    console.error('[作业中心] 附件上传成功但未返回URL:', response)
  }
}

// 附件上传失败
function handleAttachmentUploadError(error: Error) {
  console.error('[作业中心] 附件上传失败:', error)
  ElMessage.error('附件上传失败，请重试')
}

// 移除已上传的附件
function removeSubmitAttachment(index: number) {
  submitAttachmentUrls.value.splice(index, 1)
}

// 附件上传前校验
function beforeAttachmentUpload(file: any) {
  // 检查文件大小
  const isLt50M = file.size / 1024 / 1024 < 50
  if (!isLt50M) {
    ElMessage.error('附件大小不能超过50MB!')
    return false
  }

  // 检查文件数量
  if (submitAttachmentUrls.value.length >= 3) {
    ElMessage.error('最多只能上传3个附件!')
    return false
  }

  // 检查文件类型
  const allowedTypes = [
    'application/zip',
    'application/x-rar-compressed',
    'application/x-7z-compressed',
    'application/pdf',
    'application/msword',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
  ]
  const ext = file.name.toLowerCase().slice(file.name.lastIndexOf('.'))
  const allowedExts = ['.zip', '.rar', '.7z', '.pdf', '.doc', '.docx']

  if (!allowedTypes.includes(file.type) && !allowedExts.includes(ext)) {
    ElMessage.error('不支持该文件格式!')
    return false
  }

  return true
}

// 获取文件名（兼容旧格式和带原始文件名的JSON格式）
function getFileName(url: string): string {
  if (!url) return ''
  // 尝试解析JSON格式
  try {
    const fileInfo = JSON.parse(url)
    if (fileInfo.originalName) {
      return fileInfo.originalName
    }
    if (fileInfo.url) {
      const parts = fileInfo.url.split('/')
      return parts[parts.length - 1]
    }
  } catch {
    // 不是JSON格式，按原来的方式处理
  }
  const parts = url.split('/')
  return parts[parts.length - 1]
}

// 根据索引获取原始文件名
function getOriginalFileName(attachmentUrls: string | undefined, originalNames: string | undefined, index: number): string {
  if (!originalNames) return ''
  const names = originalNames.split(',')
  return names[index]?.trim() || ''
}

// 获取URL（从JSON格式中提取）
function extractUrl(url: string): string {
  if (!url) return ''
  try {
    const fileInfo = JSON.parse(url)
    return fileInfo.url || url
  } catch {
    return url
  }
}

// 获取原始文件名
function getOriginalName(url: string): string {
  if (!url) return ''
  try {
    const fileInfo = JSON.parse(url)
    return fileInfo.originalName || ''
  } catch {
    return ''
  }
}

function openResubmitDialog(item: Homework) {
  selectedHomework.value = item
  resubmitForm.value = {
    content: item.submissionContent || '',
    remark: '',
    imageUrls: item.imageUrls || '',
    attachmentUrls: item.attachmentUrls || ''
  }

  // 解析之前提交的图片URL
  if (item.imageUrls) {
    resubmitImageUrls.value = item.imageUrls.split(',').filter((url: string) => url.trim())
  } else {
    resubmitImageUrls.value = []
  }

  // 解析之前提交的附件URL，同时保存原始文件名
  if (item.attachmentUrls) {
    const urls = item.attachmentUrls.split(',').filter((url: string) => url.trim())
    const originalNames = item.originalAttachmentNames ? item.originalAttachmentNames.split(',').filter((name: string) => name.trim()) : []
    // 将URL和原始文件名组合成JSON格式存储
    resubmitAttachmentUrls.value = urls.map((url: string, index: number) => {
      return JSON.stringify({
        url: url,
        originalName: originalNames[index] || getFileName(url)
      })
    })
  } else {
    resubmitAttachmentUrls.value = []
  }

  resubmitImageFiles.value = []
  resubmitAttachmentFile.value = []
  resubmitVisible.value = true
}

// 重新提交-图片上传成功
function handleResubmitImageSuccess(response: any, file: any) {
  // FileController 返回 fileUrl，不是 url
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    resubmitImageUrls.value.push(url)
    resubmitImageFiles.value = []
    console.log('[作业中心] 重新提交-图片URL已添加:', url)
  }
}

function handleResubmitImageError(error: Error) {
  ElMessage.error('图片上传失败，请重试')
}

// 重新提交-附件上传成功
function handleResubmitAttachmentSuccess(response: any, file: any) {
  // FileController 返回 fileUrl 和 originalFilename
  if (response?.data?.fileUrl || response?.fileUrl) {
    const url = response.data?.fileUrl || response.fileUrl
    // 保存原始文件名，用特殊格式：原始文件名|url
    const fileInfo = {
      url: url,
      originalName: response.data?.originalFilename || response.originalFilename || file.name
    }
    resubmitAttachmentUrls.value.push(JSON.stringify(fileInfo))
    resubmitAttachmentFile.value = []
    ElMessage.success('附件上传成功')
    console.log('[作业中心] 重新提交-附件URL已添加:', url, '原始文件名:', fileInfo.originalName)
  }
}

function handleResubmitAttachmentError(error: Error) {
  ElMessage.error('附件上传失败，请重试')
}

// 移除重新提交的图片
function removeResubmitImage(index: number) {
  resubmitImageUrls.value.splice(index, 1)
}

// 移除重新提交的附件
function removeResubmitAttachment(index: number) {
  resubmitAttachmentUrls.value.splice(index, 1)
}

async function handleResubmit() {
  if (!selectedHomework.value) return
  if (!resubmitForm.value.content) {
    return ElMessage.warning('请填写作业内容')
  }

  try {
    resubmitting.value = true
    // 附件URL需要从JSON格式中提取纯URL
    const attachmentUrls = resubmitAttachmentUrls.value.map(url => extractUrl(url)).join(',')
    // 提取原始文件名
    const originalAttachmentNames = resubmitAttachmentUrls.value.map(url => getOriginalName(url)).join(',')
    const resubmitData = {
      content: resubmitForm.value.content,
      imageUrls: resubmitImageUrls.value.join(','),
      attachmentUrls: attachmentUrls,
      originalAttachmentNames: originalAttachmentNames
    }
    await StudentAPI.submitHomework(selectedHomework.value.id, resubmitData)
    ElMessage({
      message: '重新提交成功！',
      type: 'success',
      duration: 3000,
      showClose: true
    })
    resubmitVisible.value = false
    // 清空表单
    resubmitForm.value = { content: '', remark: '', imageUrls: '', attachmentUrls: '' }
    resubmitImageUrls.value = []
    resubmitImageFiles.value = []
    resubmitAttachmentUrls.value = []
    resubmitAttachmentFile.value = []
    // 重新获取作业列表
    await fetchHomework()
  } catch (error: any) {
    console.error('重新提交失败:', error)
    const errorMessage = error?.response?.data?.message || error?.message || '重新提交失败，请稍后重试'
    ElMessage({
      message: errorMessage,
      type: 'error',
      duration: 5000,
      showClose: true
    })
    // 如果是已批改的错误，刷新列表状态
    if (errorMessage.includes('已批改')) {
      resubmitVisible.value = false
      await fetchHomework()
    }
  } finally {
    resubmitting.value = false
  }
}

function checkDeadlineReminders() {
  const now = new Date()
  const threshold = new Date(now.getTime() + 24 * 60 * 60 * 1000) // 24小时内
  const upcoming = allHomework.value.filter(h => {
    if (h.status !== 'pending') return false
    const deadline = new Date(h.deadline)
    return deadline > now && deadline <= threshold
  })

  if (upcoming.length > 0) {
    upcoming.forEach(homework => {
      const deadline = new Date(homework.deadline)
      const hoursLeft = Math.round((deadline.getTime() - now.getTime()) / (1000 * 60 * 60))
      
      // 检查是否已经提醒过
      const reminderKey = `homework_reminder_${homework.id}`
      const hasReminded = localStorage.getItem(reminderKey)
      
      if (!hasReminded) {
        ElMessage({
          message: `作业 "${homework.title}" 将在 ${hoursLeft} 小时后截止，请及时完成！`,
          type: 'warning',
          duration: 10000,
          showClose: true
        })
        
        // 标记为已提醒
        localStorage.setItem(reminderKey, 'true')
      }
    })
  }
}

// 刷新待提交作业列表（用于 WebSocket 通知）
async function refreshPendingHomework() {
  console.log('[作业中心] 刷新待提交作业')
  try {
    const pendingRes = await StudentAPI.getMyPendingHomework() as { list?: Homework[] }
    const pendingList = ((pendingRes as any)?.list || pendingRes || []) as Homework[]
    console.log('[作业中心] 待提交作业API返回:', pendingList.length)

    if (activeTab.value === 'pending') {
      // 待提交标签：直接更新
      allHomework.value = pendingList
      total.value = pendingList.length
      homeworkList.value = pendingList
    } else if (activeTab.value === 'all') {
      // 全部标签：需要合并待提交和已提交的作业
      const submittedRes = await StudentAPI.getMyHomework({}) as { list?: Homework[]; data?: { list?: Homework[] } }
      let submittedList: Homework[] = []
      if (Array.isArray(submittedRes)) {
        submittedList = submittedRes
      } else if (submittedRes.list) {
        submittedList = submittedRes.list
      } else if (submittedRes.data?.list) {
        submittedList = submittedRes.data.list
      }

      // 合并两个列表，去重
      const existingIds = new Set(submittedList.map(h => h.homeworkId || h.id))
      const newPending = pendingList.filter(h => !existingIds.has(h.homeworkId || h.id))
      allHomework.value = [...submittedList, ...newPending]
      total.value = allHomework.value.length
      homeworkList.value = allHomework.value
    } else {
      // 其他标签：只更新待提交计数，显示通知
      allHomework.value = pendingList
      total.value = pendingList.length
      ElMessage({
        message: `您有 ${pendingList.length} 项作业待完成`,
        type: 'info',
        duration: 6000,
        showClose: true
      })
    }

    // 更新作业编号映射
    updateHomeworkNumberMap()
  } catch (error) {
    console.error('刷新待提交作业失败:', error)
  }
}

// 处理 WebSocket 通知
function handleWebSocketNotification(event: Event) {
  const customEvent = event as CustomEvent
  const message = customEvent.detail

  console.log('[作业中心] 收到 WebSocket 通知:', message)

  // 检查是否是新作业通知
  if (message.type === 'NEW_HOMEWORK') {
    console.log('[作业中心] 收到新作业通知，刷新作业列表')
    // 刷新待提交作业列表
    refreshPendingHomework()
  }
  
  // 检查是否是作业批改通知
  if (message.type === 'GRADE_PUBLISHED') {
    console.log('[作业中心] 收到作业批改通知，刷新作业列表')
    // 刷新所有作业列表
    fetchHomework()
  }
}

onMounted(() => {
  fetchHomework()
  fetchCourses()

  // 检查截止时间提醒
  setTimeout(() => {
    checkDeadlineReminders()
  }, 1000)

  // 确保 WebSocket 已连接
  if (!wsService.isConnected()) {
    wsService.autoConnectIfNeeded()
  }

  // 监听 WebSocket 通知
  window.addEventListener('ws-notification', handleWebSocketNotification)

  // 每小时检查一次
  setInterval(() => {
    checkDeadlineReminders()
  }, 60 * 60 * 1000)
})

onUnmounted(() => {
  // 移除 WebSocket 监听
  window.removeEventListener('ws-notification', handleWebSocketNotification)
})
</script>

<style scoped>
.homework-management { padding-bottom: 40px; }

/* Professional Header */
.page-header-youth {
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%);
  border-radius: 16px;
  padding: 32px 40px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.2);
}

.youth-tag {
  background: rgba(255, 255, 255, 0.2);
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
  display: inline-block;
  margin-bottom: 12px;
}

.header-content h1 { font-size: 28px; margin: 0 0 10px 0; font-weight: 700; }
.header-content p { font-size: 14px; opacity: 0.9; margin: 0; }

.header-stats-glass {
  display: flex;
  align-items: center;
  gap: 24px;
  background: rgba(255, 255, 255, 0.15);
  padding: 20px 32px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.stat-item { display: flex; flex-direction: column; align-items: center; }
.stat-item .val { font-size: 28px; font-weight: 700; }
.stat-item .lab { font-size: 12px; opacity: 0.85; margin-top: 4px; font-weight: 500; }
.stat-divider { width: 1px; height: 32px; background: rgba(255, 255, 255, 0.25); }

/* Filter Card */
.filter-glass-card {
  background: #fff;
  border-radius: 12px;
  padding: 8px 20px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.filter-wrapper { display: flex; justify-content: space-between; align-items: center; }
.filter-actions { display: flex; gap: 12px; }

.youth-tabs :deep(.el-tabs__header) { margin-bottom: 0; }
.youth-tabs :deep(.el-tabs__nav-wrap::after) { display: none; }
.youth-tabs :deep(.el-tabs__item) { font-weight: 600; font-size: 14px; height: 52px; line-height: 52px; }

/* Homework Cards */
.homework-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  position: relative;
  transition: all 0.3s ease;
  border: 1px solid #e4e7ed;
  cursor: default;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  overflow: hidden;
}

.homework-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 3px;
  height: 100%;
  background: linear-gradient(180deg, #409eff, #66b1ff);
  border-radius: 12px 0 0 12px;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.homework-card:hover {
  box-shadow: 0 8px 24px rgba(0,0,0,0.08);
  transform: translateY(-2px);
}

.homework-card:hover::before {
  opacity: 1;
}

.homework-checkbox {
  position: absolute;
  top: 20px;
  left: 20px;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
}

.homework-checkbox * {
  display: none !important;
}

.homework-checkbox::before {
  content: '';
  display: inline-block;
  width: 18px;
  height: 18px;
  border: 2px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  transition: all 0.3s ease;
}

.homework-checkbox:hover::before {
  border-color: #409eff;
}

.homework-card.selected .homework-checkbox::before {
  border-color: #409eff;
  background: #ecf5ff;
}

.homework-card.selected .homework-checkbox::after {
  content: '✓';
  display: inline-block;
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  color: #409eff;
  font-size: 12px;
  font-weight: bold;
}

.homework-body {
  padding-left: 56px;
  min-height: 100%;
}

.homework-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #e4e7ed;
  min-height: 28px;
}

.homework-title-section {
  flex: 1;
  margin-right: 16px;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  gap: 8px;
}

.homework-title {
  margin: 0;
  font-size: 16px;
  color: #303133;
  font-weight: 600;
  line-height: 1.4;
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 28px;
  flex-wrap: nowrap;
}

.homework-number {
  width: 24px;
  height: 24px;
  background: #ecf5ff;
  color: #409eff;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
  box-shadow: 0 2px 4px rgba(64, 158, 255, 0.1);
  border: 1px solid #d9ecff;
}

.title-icon {
  font-size: 14px;
  color: #409eff;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
}

.title-text {
  flex: 1;
  min-width: 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 1.4;
  padding-top: 1px;
}

.course-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #606266;
  font-weight: 500;
  min-height: 18px;
}

.course-icon {
  font-size: 12px;
  color: #409eff;
}

.status-tag {
  font-size: 11px;
  font-weight: 600;
  border-radius: 6px;
  padding: 4px 8px;
  align-self: flex-start;
  transition: all 0.3s ease;
}

.deadline-section {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #606266;
  font-weight: 500;
  margin-bottom: 16px;
  padding: 12px 16px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  transition: all 0.3s ease;
}

.deadline-section:hover {
  background: #ecf5ff;
  border-color: #d9ecff;
}

.deadline-icon {
  font-size: 14px;
  color: #409eff;
  flex-shrink: 0;
}

.deadline-text {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.progress-section {
  margin-bottom: 16px;
}

.progress-bar {
  height: 6px;
  background: #f0f2f5;
  border-radius: 3px;
  overflow: hidden;
  position: relative;
  box-shadow: inset 0 1px 2px rgba(0,0,0,0.05);
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #409eff, #66b1ff);
  border-radius: 3px;
  transition: width 0.6s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
}

.progress-fill::after {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.4), transparent);
  animation: shimmer 2s infinite;
}

@keyframes shimmer {
  0% { transform: translateX(-100%); }
  100% { transform: translateX(100%); }
}

.homework-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 12px;
  border-top: 1px solid #e4e7ed;
}

.score-badge {
  background: linear-gradient(135deg, #67C23A, #85ce61);
  color: #fff;
  padding: 4px 12px;
  border-radius: 16px;
  font-size: 10px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 4px;
  box-shadow: 0 3px 8px rgba(103, 194, 58, 0.25);
  transition: all 0.3s ease;
  border: 1px solid rgba(255, 255, 255, 0.2);
  flex-shrink: 0;
}

.score-badge:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 12px rgba(103, 194, 58, 0.3);
}

.score-value {
  font-size: 14px;
  font-weight: 700;
  line-height: 1;
}

.score-label {
  font-size: 10px;
  opacity: 0.9;
}

.homework-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.action-btn {
  font-weight: 500;
  padding: 8px 16px;
  border-radius: 6px;
  transition: all 0.3s ease;
  font-size: 12px;
  min-width: 100px;
  text-align: center;
  border: 1px solid transparent;
}

.action-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
}

.action-btn.secondary {
  background: #f5f7fa;
  border: 1px solid #dcdfe6;
  color: #606266;
}

.action-btn.secondary:hover {
  background: #ecf5ff;
  border-color: #409eff;
  color: #409eff;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.15);
}

/* 为不同分数段添加不同的样式 */
.score-badge.excellent {
  background: linear-gradient(135deg, #67C23A, #85ce61);
  box-shadow: 0 3px 8px rgba(103, 194, 58, 0.25);
}

.score-badge.good {
  background: linear-gradient(135deg, #E6A23C, #ebb563);
  box-shadow: 0 3px 8px rgba(230, 162, 60, 0.25);
}

.score-badge.average {
  background: linear-gradient(135deg, #409EFF, #66b1ff);
  box-shadow: 0 3px 8px rgba(64, 158, 255, 0.25);
}

.score-badge.pass {
  background: linear-gradient(135deg, #909399, #b3b6bb);
  box-shadow: 0 3px 8px rgba(144, 147, 153, 0.25);
}

.score-badge.fail {
  background: linear-gradient(135deg, #F56C6C, #f88c8c);
  box-shadow: 0 3px 8px rgba(245, 108, 108, 0.25);
}





/* 增强视觉效果 */
.homework-card {
  overflow: hidden;
}

.homework-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 4px;
  height: 100%;
  background: linear-gradient(180deg, #409eff, #66b1ff);
  border-radius: 12px 0 0 12px;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.homework-card:hover::before {
  opacity: 1;
}

/* Status Specifics */
.homework-card.submitted .progress-fill { background: #409eff; }
.homework-card.graded .progress-fill { background: #67C23A; }

/* Batch Operations */
.batch-operations {
  margin-top: 16px;
}

.batch-toolbar {
  background: #fff;
  border-radius: 12px;
  padding: 12px 20px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.batch-info {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.batch-actions {
  display: flex;
  gap: 8px;
}

/* Selected Card Style */
.homework-card.selected {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
}

.homework-card.selected::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 3px;
  height: 100%;
  background: #409eff;
  border-radius: 8px 0 0 8px;
}

.youth-tag-inner {
  font-size: 12px;
  font-weight: 500;
}

/* Statistics Page */
.statistics-page {
  margin-top: 32px;
}

.stats-overview {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
}

.stat-card {
  background: #fff;
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  text-align: center;
  transition: transform 0.3s;
}

.stat-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 4px 16px rgba(0,0,0,0.08);
}

.stat-value {
  font-size: 32px;
  font-weight: 700;
  color: #409eff;
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.stats-charts {
  margin-top: 32px;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(400px, 1fr));
  gap: 24px;
}

.chart-card {
  background: #fff;
  border-radius: 12px;
  padding: 24px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.chart-card h3 {
  font-size: 16px;
  color: #303133;
  margin: 0 0 20px 0;
  font-weight: 600;
}

.chart-container {
  min-height: 300px;
}

/* Score Trend Chart */
.score-trend-chart {
  height: 100%;
}

.chart-placeholder {
  height: 280px;
  display: flex;
  align-items: flex-end;
  justify-content: space-around;
  padding-bottom: 40px;
  position: relative;
}

.chart-bars {
  display: flex;
  align-items: flex-end;
  justify-content: space-around;
  width: 100%;
  height: 100%;
}

.chart-bar {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
  max-width: 40px;
}

.chart-bar .bar {
  width: 100%;
  background: linear-gradient(180deg, #409eff 0%, #5b8ff9 100%);
  border-radius: 4px 4px 0 0;
  transition: height 0.5s ease;
  min-height: 20px;
}

.chart-bar .bar-label {
  margin-top: 8px;
  font-size: 12px;
  color: #606266;
  font-weight: 500;
}

/* Status Distribution Chart */
.status-distribution-chart {
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.distribution-legend {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 24px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.legend-color {
  width: 16px;
  height: 16px;
  border-radius: 4px;
}

.legend-color.pending {
  background: #e6a23c;
}

.legend-color.submitted {
  background: #409eff;
}

.legend-color.graded {
  background: #67c23a;
}

.legend-label {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.distribution-chart {
  display: flex;
  height: 20px;
  border-radius: 10px;
  overflow: hidden;
  background: #f5f7fa;
}

.chart-segment {
  height: 100%;
  transition: width 0.5s ease;
}

.chart-segment.pending {
  background: #e6a23c;
}

.chart-segment.submitted {
  background: #409eff;
}

.chart-segment.graded {
  background: #67c23a;
}

/* Responsive Adjustments */
@media (max-width: 768px) {
  .stats-charts {
    grid-template-columns: 1fr;
  }
  
  .stats-overview {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .chart-card {
    padding: 16px;
  }
  
  .stat-card {
    padding: 16px;
  }
  
  .stat-value {
    font-size: 24px;
  }
}

/* 已截止作业样式 */
.homework-card.expired {
  opacity: 0.7;
  background: #f5f7fa;
}
.homework-card.expired:hover {
  box-shadow: 0 2px 8px rgba(0,0,0,0.05);
}
.homework-card.expired .homework-title {
  color: #909399;
}
.homework-card.expired .progress-fill {
  background: #c0c4cc;
}
.homework-card.expired .action-btn {
  opacity: 0.8;
}

/* Empty State */
.empty-mission { text-align: center; padding: 60px 0; }
.empty-icon { font-size: 56px; margin-bottom: 16px; }

/* Dialog Styles */
.youth-dialog :deep(.el-dialog) { border-radius: 16px; overflow: hidden; }
.homework-submit-dialog :deep(.el-dialog) {
  border-radius: 12px;
  overflow: hidden;
}

.homework-submit-dialog :deep(.el-dialog__header) {
  background: #f8f9fa;
  border-bottom: 1px solid #e4e7ed;
  padding: 20px 24px;
}

.homework-submit-dialog :deep(.el-dialog__title) {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.submit-dialog-content {
  padding: 24px;
}

/* Submit Header */
.submit-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e4e7ed;
  flex-wrap: wrap;
  gap: 12px;
}

.submit-course-info,
.submit-deadline-info {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}

/* Resubmit dialog styles */
.resubmit-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e4e7ed;
  flex-wrap: wrap;
  gap: 12px;
}

.resubmit-course-info,
.resubmit-deadline-info {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #606266;
}

.course-icon,
.deadline-icon {
  font-size: 14px;
  color: #909399;
}

/* Task Description */
.task-description {
  margin-bottom: 24px;
  padding: 20px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.section-icon {
  font-size: 16px;
  color: #409eff;
}

.section-title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.description-content {
  font-size: 14px;
  line-height: 1.6;
  color: #606266;
}

/* Submit Form */
.submit-form {
  margin-top: 20px;
}

.submit-textarea :deep(.el-textarea__inner) {
  border-radius: 6px;
  border: 1px solid #dcdfe6;
  font-size: 14px;
  line-height: 1.5;
  min-height: 120px;
}

.submit-input :deep(.el-input__wrapper) {
  border-radius: 6px;
  border: 1px solid #dcdfe6;
}

.input-hint {
  font-size: 12px;
  color: #909399;
  margin-top: 6px;
  line-height: 1.4;
}

/* Dialog Footer */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  background: #f8f9fa;
  border-top: 1px solid #e4e7ed;
}

.dialog-footer .el-button {
  padding: 8px 16px;
  border-radius: 4px;
}

/* Responsive Adjustments */
@media (max-width: 768px) {
  .homework-submit-dialog :deep(.el-dialog) {
    width: 95% !important;
  }

  .submit-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .submit-dialog-content {
    padding: 16px;
  }
}

/* Resubmit Section */
.resubmit-section {
  border-left: 4px solid #409eff;
}

.resubmit-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.resubmit-hint {
  font-size: 13px;
  color: #606266;
  margin: 0;
  line-height: 1.5;
}

/* Resubmit Dialog */
.homework-resubmit-dialog :deep(.el-dialog) {
  border-radius: 10px;
  overflow: hidden;
  max-height: 80vh;
  width: 500px !important;
}

.homework-resubmit-dialog :deep(.el-dialog__body) {
  max-height: 60vh;
  overflow-y: auto;
  padding: 0;
}

.homework-resubmit-dialog :deep(.el-dialog__header) {
  background: #f8f9fa;
  border-bottom: 1px solid #e4e7ed;
  padding: 16px 20px;
}

.homework-resubmit-dialog :deep(.el-dialog__title) {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.resubmit-dialog-content {
  padding: 20px;
}

.resubmit-form {
  margin-top: 16px;
}

.resubmit-textarea :deep(.el-textarea__inner) {
  border-radius: 6px;
  border: 1px solid #dcdfe6;
  font-size: 13px;
  line-height: 1.5;
  min-height: 100px;
}

.resubmit-input :deep(.el-input__wrapper) {
  border-radius: 6px;
  border: 1px solid #dcdfe6;
}

/* Image Uploader */
.image-uploader :deep(.el-upload) {
  margin-bottom: 10px;
}

.image-uploader :deep(.el-button) {
  font-size: 12px;
  padding: 8px 16px;
}

.upload-tip {
  font-size: 11px;
  color: #909399;
  line-height: 1.4;
}

.image-preview-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.image-preview-item {
  position: relative;
  width: 80px;
  height: 80px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #ebeef5;
}

.image-preview {
  width: 100%;
  height: 100%;
}

.image-remove {
  position: absolute;
  top: 4px;
  right: 4px;
  color: #f56c6c;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 50%;
  padding: 2px;
}

.image-remove:hover {
  background: #f56c6c;
  color: #fff;
}

.attachment-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  font-size: 13px;
}

.attachment-info .el-icon:first-child {
  color: #409eff;
}

.attachment-remove {
  margin-left: auto;
  color: #909399;
  cursor: pointer;
}

.attachment-remove:hover {
  color: #f56c6c;
}

.file-uploader :deep(.el-upload) {
  margin-bottom: 10px;
}

.attachment-list {
  margin-top: 12px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  margin-bottom: 8px;
  font-size: 13px;
}

.attachment-icon {
  color: #409eff;
}

.attachment-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.attachment-link {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
}

.input-hint {
  font-size: 11px;
  color: #909399;
  margin-top: 6px;
  line-height: 1.4;
}

/* 已提交内容样式 */
.submitted-content {
  margin-bottom: 20px;
  padding: 16px;
  background: #f0f9eb;
  border-radius: 8px;
  border: 1px solid #c2e7b0;
}

.submitted-content .section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.submitted-content .section-icon {
  color: #67c23a;
}

.submitted-content .section-title {
  font-size: 14px;
  font-weight: 600;
  color: #67c23a;
  margin: 0;
}

.submitted-text {
  font-size: 13px;
  color: #606266;
  line-height: 1.6;
  margin-bottom: 12px;
}

.submitted-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.submitted-image-item {
  width: 80px;
  height: 80px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #dcdfe6;
  cursor: pointer;
}

.submitted-image {
  width: 100%;
  height: 100%;
}

.submitted-attachments {
  margin-top: 12px;
}

.submitted-attachment-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  background: #fff;
  border-radius: 6px;
  margin-bottom: 6px;
  border: 1px solid #e4e7ed;
}

.submitted-attachment-item .attachment-icon {
  font-size: 18px;
}

.submitted-attachment-item .attachment-name {
  flex: 1;
  font-size: 13px;
  color: #606266;
}

/* Responsive Adjustments for Resubmit */
@media (max-width: 768px) {
  .homework-resubmit-dialog :deep(.el-dialog) {
    width: 95% !important;
  }

  .resubmit-dialog-content {
    padding: 16px;
  }
}

.homework-detail-dialog :deep(.el-dialog) {
  border-radius: 10px;
  overflow: hidden;
  max-height: 80vh;
}

.homework-detail-dialog :deep(.el-dialog__body) {
  max-height: 60vh;
  overflow-y: auto;
  padding: 0;
}

.homework-detail-dialog :deep(.el-dialog__header) {
  background: #f8f9fa;
  border-bottom: 1px solid #e4e7ed;
  padding: 16px 20px;
}

.homework-detail-dialog :deep(.el-dialog__title) {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.homework-detail-content {
  padding: 20px;
}

/* Detail Header */
.detail-header {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e4e7ed;
}

.detail-title-section {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.detail-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  flex: 1;
}

.status-badge {
  font-weight: 500;
  font-size: 11px;
  padding: 4px 8px;
}

.detail-meta {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #606266;
}

.meta-icon {
  font-size: 12px;
  color: #909399;
}

/* Detail Sections */
.detail-section {
  margin-bottom: 20px;
  padding: 16px;
  background: #fff;
  border-radius: 6px;
  border: 1px solid #e4e7ed;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 12px;
}

.section-icon {
  font-size: 14px;
  color: #409eff;
}

.section-title {
  margin: 0;
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}

.detail-content-box {
  background: #f8f9fa;
  padding: 12px;
  border-radius: 4px;
  font-size: 13px;
  line-height: 1.5;
  color: #303133;
  min-height: 60px;
}

.detail-content-box.submission {
  background: #f0f9ff;
}

/* Attachment Section */
.attachment-section {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid #e4e7ed;
}

.attachment-link {
  font-size: 12px;
  font-weight: 500;
}

/* Evaluation Section */
.evaluation-section {
  border-left: 3px solid #67c23a;
}

.evaluation-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.score-section {
  display: flex;
  align-items: center;
  gap: 16px;
}

.score-circle {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background: linear-gradient(135deg, #67c23a, #85ce61);
  color: #fff;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  box-shadow: 0 3px 8px rgba(103, 194, 58, 0.25);
}

.score-number {
  font-size: 18px;
  font-weight: 700;
  line-height: 1;
}

.score-label {
  font-size: 10px;
  font-weight: 500;
  margin-top: 2px;
}

.score-info {
  flex: 1;
}

.score-grade {
  font-size: 14px;
  font-weight: 600;
  color: #67c23a;
  margin-bottom: 4px;
}

.score-desc {
  font-size: 12px;
  color: #606266;
}

.comment-section h5 {
  margin: 0 0 8px 0;
  font-size: 12px;
  font-weight: 600;
  color: #303133;
}

.comment-content-box {
  background: #f0f9ff;
  padding: 12px;
  border-radius: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #303133;
  font-style: italic;
}

/* Status Info Section */
.status-info-section {
  background: #f8f9fa;
  border: 1px solid #e4e7ed;
}

.status-info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: 12px;
}

.status-info-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.info-label {
  font-size: 11px;
  color: #909399;
  font-weight: 500;
}

.info-value {
  font-size: 12px;
  color: #303133;
  font-weight: 500;
}

/* Responsive Adjustments */
@media (max-width: 768px) {
  .homework-detail-dialog :deep(.el-dialog) {
    width: 95% !important;
  }

  .detail-content {
    padding: 16px;
  }

  .detail-meta {
    flex-direction: column;
    gap: 8px;
  }

  .score-section {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }

  .status-info-grid {
    grid-template-columns: 1fr;
  }
}

.mt-32 { margin-top: 32px; }
.mt-40 { margin-top: 32px; }
.mb-24 { margin-bottom: 20px; }
.youth-select :deep(.el-input__wrapper) { border-radius: 8px; }
.youth-input :deep(.el-input__wrapper) { border-radius: 8px; }

/* Pagination */
.pagination-wrap-youth {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 16px 0;
  width: 100%;
}

.youth-pagination :deep(.el-pager li) {
  border-radius: 8px;
  font-weight: 600;
  height: 36px;
  min-width: 36px;
  line-height: 36px;
  margin: 0 3px;
  background-color: #f5f7fa !important;
  color: #606266;
  transition: all 0.3s;
}

.youth-pagination :deep(.el-pager li.is-active) {
  background: linear-gradient(135deg, #409eff 0%, #5b8ff9 100%) !important;
  color: #fff !important;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
}

.youth-pagination :deep(.btn-prev),
.youth-pagination :deep(.btn-next) {
  border-radius: 8px;
  height: 36px;
  width: 36px;
  background-color: #f5f7fa !important;
}

/* Transitions */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.3s ease;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateX(12px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateX(-12px);
}

.list-complete-enter-active,
.list-complete-leave-active {
  transition: all 0.4s ease;
}
.list-complete-enter-from,
.list-complete-leave-to {
  opacity: 0;
  transform: translateY(20px);
}
.list-complete-move {
  transition: transform 0.4s ease;
}

/* Editable submitted images in resubmit dialog */
.submitted-edit-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.submitted-edit-image-item {
  position: relative;
  width: 80px;
  height: 80px;
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #e4e7ed;
}

.submitted-edit-image {
  width: 100%;
  height: 100%;
}

.image-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.submitted-edit-image-item:hover .image-overlay {
  opacity: 1;
}

.image-delete-btn {
  color: #fff;
  cursor: pointer;
  font-size: 20px;
  padding: 4px;
  background: rgba(245, 108, 108, 0.9);
  border-radius: 50%;
}

.image-delete-btn:hover {
  background: #f56c6c;
  transform: scale(1.1);
}

/* Editable submitted attachments in resubmit dialog */
.submitted-edit-attachments {
  margin-bottom: 12px;
}

.submitted-edit-attachment-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  margin-bottom: 8px;
  font-size: 13px;
}

.submitted-edit-attachment-item .attachment-icon {
  color: #409eff;
  font-size: 16px;
}

.submitted-edit-attachment-item .attachment-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #606266;
}

.attachment-delete-btn {
  color: #909399;
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: all 0.3s ease;
}

.attachment-delete-btn:hover {
  color: #f56c6c;
  background: #fef0f0;
}

/* 老师参考图片样式 */
.teacher-images {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 12px;
}

.teacher-image-preview {
  width: 120px;
  height: 120px;
  border-radius: 8px;
  object-fit: cover;
  cursor: pointer;
  transition: transform 0.3s ease;
}

.teacher-image-preview:hover {
  transform: scale(1.05);
}

/* 老师参考附件样式 */
.teacher-attachment-item {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  font-size: 13px;
}

.teacher-attachment-item .attachment-name {
  flex: 1;
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>

