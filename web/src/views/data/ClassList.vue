<template>
  <div class="class-mgmt-container">
    <div class="page-header">
      <div class="header-left">
        <h2 class="title">班级管理</h2>
        <div class="stats-summary ml-20">
          <div class="summary-item">
            <span class="label">管理班级</span>
            <span class="value">{{ classes.length }}</span>
          </div>
          <div class="summary-item">
            <span class="label">总学生数</span>
            <span class="value">{{ stats.totalStudents }}</span>
          </div>
          <div class="summary-item">
            <span class="label">今日活跃</span>
            <span class="value">{{ stats.todayActive }}</span>
          </div>
        </div>
      </div>
      <div class="header-right">
        <el-button type="primary" :icon="Plus" @click="showCreateDialog">新建班级</el-button>
        <el-button :icon="Download">导出报表</el-button>
      </div>
    </div>

    <div class="class-mgmt-layout">
      <el-scrollbar>
        <div class="class-grid">
          <el-card 
            v-for="c in classes" 
            :key="c.id" 
            class="class-card" 
            shadow="hover"
            @click="showClassDetail(c)"
          >
            <div class="card-header">
              <div class="class-info">
                <h3>{{ c.name }}</h3>
                <span class="class-id">ID: {{ c.id }}</span>
              </div>
              <el-tag size="small" :type="c.activeCount > 10 ? 'success' : 'info'">
                {{ c.activeCount }} 正在学习
              </el-tag>
            </div>
            
            <div class="card-content">
              <div class="stat-row">
                <span class="lab">学生人数</span>
                <span class="val">{{ c.studentCount || 0 }} 人</span>
              </div>
              <div class="stat-row">
                <span class="lab">班级描述</span>
                <span class="val">{{ c.description || '暂无描述' }}</span>
              </div>
              <div class="stat-row">
                <span class="lab">负责教师</span>
                <span class="val">{{ c.teacher || '我' }}</span>
              </div>
            </div>

            <div class="card-footer">
              <span class="last-active">最近活跃: {{ c.lastActive || '刚刚' }}</span>
              <div>
                <el-button link type="info" @click.stop="showStudentManagement(c)">管理学生</el-button>
                <el-button link type="danger" @click.stop="handleDelete(c)">删除</el-button>
                <el-button link type="primary" :icon="ArrowRight">管理详情</el-button>
              </div>
            </div>
          </el-card>
        </div>
      </el-scrollbar>
    </div>

    <!-- 创建班级对话框 -->
    <el-dialog
      v-model="createDialogVisible"
      title="新建班级"
      width="500px"
      destroy-on-close
    >
      <el-form :model="classForm" label-width="100px" label-position="top">
        <el-form-item label="班级名称" required>
          <el-input v-model="classForm.name" placeholder="请输入班级名称" />
        </el-form-item>
        <el-form-item label="班级描述">
          <el-input
            v-model="classForm.description"
            type="textarea"
            :rows="3"
            placeholder="请输入班级描述（可选）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate" :loading="submitting">
          创建
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="classDetailVisible"
      :title="selectedClass?.name + ' - 班级详情'"
      width="900px"
      destroy-on-close
    >
      <div class="class-detail-body">
        <el-tabs type="border-card">
          <el-tab-pane label="学生名单">
            <el-table :data="students" size="small">
              <el-table-column prop="name" label="姓名" width="100" />
              <el-table-column prop="id" label="学号" width="120" />
              <el-table-column prop="duration" label="总学时" />
              <el-table-column prop="views" label="阅读次数" />
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.isOnline ? 'success' : 'info'">
                    {{ row.isOnline ? '在线' : '离线' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="120" fixed="right">
                <template #default>
                  <el-button link type="primary">私信</el-button>
                  <el-button link type="warning">提醒</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
          
          <el-tab-pane label="课程讲义">
            <div class="course-section">
              <div class="course-header">
                <el-select 
                  v-model="selectedCourseId" 
                  placeholder="选择课程" 
                  @change="handleCourseChange"
                  filterable
                  style="width: 300px"
                >
                  <el-option
                    v-for="course in courseList"
                    :key="course.id"
                    :label="course.name"
                    :value="course.id"
                  />
                </el-select>
                <el-button type="primary" :icon="Plus" @click="showUploadLectureDialog">
                  上传讲义
                </el-button>
              </div>
              
              <el-divider />
              
              <div v-if="courseLectures.length > 0" class="lecture-list">
                <el-table :data="courseLectures" size="small">
                  <el-table-column prop="title" label="讲义标题" min-width="200" />
                  <el-table-column prop="type" label="类型" width="100" />
                  <el-table-column prop="viewCount" label="浏览次数" width="100" />
                  <el-table-column prop="status" label="状态" width="100">
                    <template #default="{ row }">
                      <el-tag :type="row.status === 'approved' ? 'success' : 'warning'" size="small">
                        {{ row.status === 'approved' ? '已发布' : '待审核' }}
                      </el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="150" fixed="right">
                    <template #default="{ row }">
                      <el-button link type="primary" size="small" @click="previewLecture(row)">预览</el-button>
                      <el-button link type="danger" size="small" @click="deleteLecture(row)">删除</el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
              <el-empty v-else description="请选择课程或该课程暂无讲义" />
            </div>
          </el-tab-pane>
          
          <el-tab-pane label="班级报告">
            <div class="class-report-empty">
              <el-empty description="报告生成中，请稍后查看" />
            </div>
          </el-tab-pane>
          <el-tab-pane label="设置">
            <el-form label-width="100px" size="small">
              <el-form-item label="班级名称">
                <el-input v-model="selectedClass.name" v-if="selectedClass" />
              </el-form-item>
              <el-form-item label="负责人">
                <el-input v-model="selectedClass.teacher" v-if="selectedClass" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary">保存修改</el-button>
                <el-button type="danger" plain>解散班级</el-button>
              </el-form-item>
            </el-form>
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-dialog>

    <!-- 学生管理对话框 -->
    <el-dialog
      v-model="studentDialogVisible"
      :title="selectedClass?.name + ' - 学生管理'"
      width="700px"
      destroy-on-close
    >
      <div class="student-management">
        <div class="add-student-section">
          <el-button type="success" :icon="Upload" @click="showBatchImportDialog">
            批量导入
          </el-button>
          <el-form :inline="true" :model="studentForm" class="mt-10">
            <el-form-item label="学生ID">
              <el-input v-model="studentForm.studentId" placeholder="输入学生ID" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleAddStudent" :loading="addingStudent">
                添加学生
              </el-button>
            </el-form-item>
          </el-form>
        </div>

        <el-divider />

        <div class="student-list">
          <h4>班级学生 ({{ classStudents.length }})</h4>
          <el-table :data="classStudents" size="small" v-loading="loadingStudents">
            <el-table-column prop="studentId" label="学生ID" width="100" />
            <el-table-column prop="studentName" label="学生姓名" width="120" />
            <el-table-column prop="studentIdNumber" label="学号" width="120" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'active' ? 'success' : 'info'" size="small">
                  {{ row.status === 'active' ? '在读' : row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="joinedAt" label="加入时间" />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="danger" size="small" @click="handleRemoveStudent(row)">
                  移除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </el-dialog>

    <!-- 批量导入学生对话框 -->
    <el-dialog
      v-model="batchImportVisible"
      title="批量导入学生"
      width="500px"
      destroy-on-close
    >
      <div class="batch-import-content">
        <el-alert
          type="info"
          :closable="false"
          class="mb-20"
        >
          <template #title>
            每行填写一个用户名（账号），系统将根据用户名查找学生并添加到班级
          </template>
        </el-alert>

        <el-form label-position="top">
          <el-form-item label="用户名列表">
            <el-input
              v-model="batchImportForm.usernames"
              type="textarea"
              :rows="10"
              placeholder="每行一个用户名，例如：&#10;student001&#10;student002&#10;student003"
            />
          </el-form-item>
        </el-form>

        <div class="import-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>提示：只有已存在的学生用户才能被添加；已在班级中的学生会被自动跳过</span>
        </div>
      </div>

      <template #footer>
        <el-button @click="batchImportVisible = false">取消</el-button>
        <el-button type="primary" @click="handleBatchImport" :loading="batchImporting">
          开始导入
        </el-button>
      </template>
    </el-dialog>

    <!-- 上传讲义对话框 -->
    <el-dialog
      v-model="uploadLectureVisible"
      title="上传讲义到课程"
      width="500px"
      destroy-on-close
    >
      <el-form :model="lectureForm" label-position="top">
        <el-form-item label="讲义标题" required>
          <el-input v-model="lectureForm.title" placeholder="请输入讲义标题" />
        </el-form-item>
        <el-form-item label="讲义描述">
          <el-input v-model="lectureForm.description" type="textarea" :rows="3" placeholder="请输入讲义描述" />
        </el-form-item>
        <el-form-item label="上传文件" required>
          <el-upload
            ref="lectureUploadRef"
            class="lecture-uploader"
            drag
            :auto-upload="false"
            :limit="1"
            :on-change="handleLectureFileChange"
            :on-remove="handleLectureFileRemove"
            accept=".pdf,.doc,.docx,.ppt,.pptx"
          >
            <el-icon class="el-icon--upload"><upload-filled /></el-icon>
            <div class="el-upload__text">拖拽文件到此处或<em>点击上传</em></div>
            <template #tip>
              <div class="el-upload__tip">支持 PDF, Word, PPT 格式</div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadLectureVisible = false">取消</el-button>
        <el-button type="primary" @click="handleUploadLecture" :loading="uploadLectureLoading">
          上传
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive } from 'vue'
import { Plus, ArrowRight, Download, Upload, InfoFilled, UploadFilled } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as ClassAPI from '@/api/class'
import * as CourseAPI from '@/api/course'
import * as LectureAPI from '@/api/lecture'

const classes = ref<any[]>([])
const students = ref<any[]>([])
const classDetailVisible = ref(false)
const createDialogVisible = ref(false)
const studentDialogVisible = ref(false)
const selectedClass = ref<any>(null)
const loading = ref(false)
const submitting = ref(false)
const addingStudent = ref(false)
const loadingStudents = ref(false)
const classStudents = ref<any[]>([])
const batchImportVisible = ref(false)
const batchImporting = ref(false)
const batchImportForm = reactive({
  usernames: ''
})

const courseList = ref<any[]>([])
const selectedCourseId = ref<number | null>(null)
const courseLectures = ref<any[]>([])
const uploadLectureVisible = ref(false)
const uploadLectureLoading = ref(false)
const lectureForm = reactive({
  title: '',
  description: '',
  file: null as File | null
})

const lectureUploadRef = ref()

const classForm = ref({
  name: '',
  description: ''
})

const studentForm = ref({
  studentId: ''
})

const stats = reactive({
  totalStudents: 0,
  todayActive: 0
})

const loadClasses = async () => {
  loading.value = true
  try {
    const res = await ClassAPI.getClasses()
    const resData = res as any
    classes.value = (resData?.data?.list || resData?.list || resData?.data || resData || []) as any[]
    stats.totalStudents = (classes.value as any[]).reduce((sum: number, c: any) => sum + (c.studentCount || 0), 0)
    stats.todayActive = 0
  } catch (e) {
    console.error('加载班级数据失败:', e)
  } finally {
    loading.value = false
  }
}

const showCreateDialog = () => {
  classForm.value = {
    name: '',
    description: ''
  }
  createDialogVisible.value = true
}

const handleCreate = async () => {
  if (!classForm.value.name?.trim()) {
    ElMessage.warning('请输入班级名称')
    return
  }
  
  submitting.value = true
  try {
    await ClassAPI.createClass({
      name: classForm.value.name,
      description: classForm.value.description
    })
    ElMessage.success('创建成功')
    createDialogVisible.value = false
    loadClasses()
  } catch (e: any) {
    console.error('创建班级失败:', e)
    ElMessage.error(e.message || '创建失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (c: any) => {
  try {
    await ElMessageBox.confirm(`确定要删除班级"${c.name}"吗？`, '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await ClassAPI.deleteClass(c.id)
    ElMessage.success('删除成功')
    loadClasses()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '删除失败')
    }
  }
}

const showClassDetail = async (c: any) => {
  selectedClass.value = { ...c }
  classDetailVisible.value = true

  try {
    const res = await ClassAPI.getClassStudents(c.id)
    const resData = res as any
    students.value = (resData?.data?.list || resData?.list || resData?.data || resData || []) as any[]
  } catch (e) {
    console.error('加载学生数据失败:', e)
  }
}

// ========== 学生管理方法 ==========
const showStudentManagement = async (c: any) => {
  selectedClass.value = c
  studentDialogVisible.value = true
  if (c.id) {
    await loadClassStudents(c.id)
  }
}

const loadClassStudents = async (classId: number) => {
  loadingStudents.value = true
  try {
    const res = await ClassAPI.getClassStudents(classId)
    const resData = res as any
    classStudents.value = (resData?.data?.list || resData?.list || resData?.data || resData || []) as any[]
  } catch (e: any) {
    console.error('加载班级学生失败:', e)
    ElMessage.error(e.message || '加载班级学生失败')
  } finally {
    loadingStudents.value = false
  }
}

const handleAddStudent = async () => {
  if (!studentForm.value.studentId) {
    ElMessage.warning('请输入学生ID')
    return
  }

  const studentId = parseInt(studentForm.value.studentId)
  if (isNaN(studentId)) {
    ElMessage.warning('学生ID必须是数字')
    return
  }

  if (!selectedClass.value) return

  addingStudent.value = true
  try {
    await ClassAPI.addStudentToClass(selectedClass.value.id, studentId)
    ElMessage.success('学生添加成功')
    studentForm.value.studentId = ''
    await loadClassStudents(selectedClass.value.id)
    // 刷新班级列表以更新学生数
    await loadClasses()
  } catch (e: any) {
    console.error('添加学生失败:', e)
    ElMessage.error(e.message || '添加学生失败')
  } finally {
    addingStudent.value = false
  }
}

const handleRemoveStudent = async (student: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要将学生"${student.studentName || student.studentId}"从班级中移除吗？`,
      '确认移除',
      {
        confirmButtonText: '移除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    if (!selectedClass.value) return

    await ClassAPI.removeStudentFromClass(selectedClass.value.id, student.studentId)
    ElMessage.success('学生已移除')
    await loadClassStudents(selectedClass.value.id)
    // 刷新班级列表以更新学生数
    await loadClasses()
  } catch (e: any) {
    if (e !== 'cancel') {
      console.error('移除学生失败:', e)
      ElMessage.error(e.message || '移除学生失败')
    }
  }
}

const showBatchImportDialog = () => {
  batchImportForm.usernames = ''
  batchImportVisible.value = true
}

const handleBatchImport = async () => {
  if (!batchImportForm.usernames.trim()) {
    ElMessage.warning('请输入用户名列表')
    return
  }

  if (!selectedClass.value) return

  const usernames = batchImportForm.usernames
    .split('\n')
    .map(s => s.trim())
    .filter(s => s.length > 0)

  if (usernames.length === 0) {
    ElMessage.warning('请输入有效的用户名')
    return
  }

  batchImporting.value = true
  try {
    const res: any = await ClassAPI.importStudentsToClass(selectedClass.value.id, usernames)
    if (res.success) {
      ElMessage.success(res.message || '导入成功')
      batchImportVisible.value = false
      await loadClassStudents(selectedClass.value.id)
      await loadClasses()
    } else {
      ElMessage.error(res.message || '导入失败')
    }
  } catch (e: any) {
    console.error('批量导入失败:', e)
    ElMessage.error(e.message || '批量导入失败')
  } finally {
    batchImporting.value = false
  }
}

const loadCourseList = async () => {
  try {
    const res: any = await CourseAPI.getCourses()
    courseList.value = res?.data?.list || res?.list || res?.data || []
  } catch (e: any) {
    console.error('加载课程列表失败:', e)
  }
}

const handleCourseChange = async () => {
  if (!selectedCourseId.value) {
    courseLectures.value = []
    return
  }
  try {
    const res: any = await LectureAPI.getCourseLectures(selectedCourseId.value)
    courseLectures.value = res?.data?.list || res?.list || res?.data || []
  } catch (e: any) {
    console.error('加载课程讲义失败:', e)
    ElMessage.error('加载讲义失败')
  }
}

const showUploadLectureDialog = () => {
  if (!selectedCourseId.value) {
    ElMessage.warning('请先选择课程')
    return
  }
  lectureForm.title = ''
  lectureForm.description = ''
  lectureForm.file = null
  uploadLectureVisible.value = true
}

const handleLectureFileChange = (file: any) => {
  lectureForm.file = file.raw
}

const handleLectureFileRemove = () => {
  lectureForm.file = null
}

const handleUploadLecture = async () => {
  if (!lectureForm.title.trim()) {
    ElMessage.warning('请输入讲义标题')
    return
  }
  if (!lectureForm.file) {
    ElMessage.warning('请选择上传文件')
    return
  }
  if (!selectedCourseId.value) {
    ElMessage.warning('请选择课程')
    return
  }

  uploadLectureLoading.value = true
  try {
    const formData = new FormData()
    formData.append('file', lectureForm.file)
    
    const uploadRes: any = await fetch('/api/files/upload?type=lecture', {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${localStorage.getItem('auth_token')}`
      },
      body: formData
    }).then(r => r.json())

    if (uploadRes.code === 200 || uploadRes.data?.fileUrl) {
      const fileUrl = uploadRes.data?.fileUrl
      
      const lectureRes: any = await LectureAPI.createLecture({
        title: lectureForm.title,
        content: lectureForm.description,
        courseId: selectedCourseId.value,
        fileUrl: fileUrl,
        type: 'document'
      })
      
      if (lectureRes.id || lectureRes.code === 200) {
        ElMessage.success('讲义上传成功')
        uploadLectureVisible.value = false
        await handleCourseChange()
      } else {
        ElMessage.error(lectureRes.message || '创建讲义失败')
      }
    } else {
      ElMessage.error(uploadRes.message || '文件上传失败')
    }
  } catch (e: any) {
    console.error('上传讲义失败:', e)
    ElMessage.error(e.message || '上传讲义失败')
  } finally {
    uploadLectureLoading.value = false
  }
}

const previewLecture = (lecture: any) => {
  window.open(`/teacher/lectures/preview/${lecture.id}`, '_blank')
}

const deleteLecture = async (lecture: any) => {
  try {
    await ElMessageBox.confirm('确定要删除该讲义吗？', '确认删除', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await LectureAPI.deleteLecture(lecture.id)
    ElMessage.success('讲义已删除')
    await handleCourseChange()
  } catch (e: any) {
    if (e !== 'cancel') {
      console.error('删除讲义失败:', e)
      ElMessage.error(e.message || '删除讲义失败')
    }
  }
}

onMounted(() => {
  loadClasses()
  loadCourseList()
})
</script>

<style scoped>
.class-mgmt-container {
  height: calc(100vh - 120px);
  display: flex;
  flex-direction: column;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.header-left { display: flex; align-items: center; }
.title { margin: 0; font-size: 24px; font-weight: 600; }

.stats-summary { display: flex; gap: 40px; }
.summary-item { display: flex; flex-direction: column; gap: 4px; }
.summary-item .label { font-size: 13px; color: #909399; }
.summary-item .value { font-size: 24px; font-weight: bold; color: #262626; }

.class-mgmt-layout {
  flex: 1;
  background: #fff;
  border-radius: 12px;
  border: 1px solid #f0f0f0;
  padding: 24px;
  overflow: hidden;
}

.class-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
  padding-bottom: 20px;
}

.class-card {
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
  border-radius: 12px;
}

.class-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0,0,0,0.08);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 20px;
}

.card-header h3 { margin: 0 0 4px 0; font-size: 18px; }
.class-id { font-size: 12px; color: #bfbfbf; }

.stat-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.stat-row .lab { font-size: 13px; color: #8c8c8c; }
.stat-row .val { font-size: 14px; font-weight: 500; }

.progress-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 120px;
}

.progress-wrap .el-progress { flex: 1; }
.progress-wrap .percent { font-size: 12px; color: #409EFF; min-width: 32px; }

.card-footer {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.last-active { font-size: 12px; color: #909399; }

.class-detail-body { padding: 10px 0; }
.class-report-empty { padding: 40px 0; }

.ml-20 { margin-left: 20px; }

.student-management {
  padding: 10px 0;
}

.add-student-section {
  margin-bottom: 20px;
}

.student-list h4 {
  margin: 0 0 15px 0;
  font-size: 16px;
  color: #606266;
}

.batch-import-content {
  padding: 10px 0;
}

.import-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px;
  background: #f4f4f5;
  border-radius: 4px;
  font-size: 13px;
  color: #909399;
}

.mt-10 {
  margin-top: 10px;
}

.mb-20 {
  margin-bottom: 20px;
}

.course-section {
  padding: 10px 0;
}

.course-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.lecture-list {
  margin-top: 15px;
}

.lecture-uploader {
  width: 100%;
}
</style>
