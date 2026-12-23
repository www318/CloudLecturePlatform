<template>
  <div class="share-container">
    <!-- Header -->
    <div class="page-header">
      <div class="left">
        <el-button :icon="ArrowLeft" link @click="$router.back()">返回我的讲义</el-button>
        <h2 class="title">讲义分享 - SpringBoot核心教程 V2.1</h2>
      </div>
      <div class="right">
        <el-button :icon="View" plain>预览讲义</el-button>
      </div>
    </div>

    <!-- Main Content -->
    <el-card class="share-card" shadow="never">
      <el-tabs v-model="activeTab" class="share-tabs">
        <!-- Tab 1: Targeted Share -->
        <el-tab-pane label="指定分享" name="target">
          <div class="target-share-layout">
            <div class="student-selection">
              <div class="selection-header">
                <el-input
                  v-model="studentSearch"
                  placeholder="搜索学生姓名/学号"
                  :prefix-icon="Search"
                  clearable
                />
                <el-button type="primary" plain :icon="Upload">批量导入</el-button>
              </div>
              <el-table
                ref="studentTableRef"
                :data="filteredStudents"
                style="width: 100%"
                height="400"
                @selection-change="handleStudentSelection"
              >
                <el-table-column type="selection" width="55" />
                <el-table-column prop="name" label="姓名" />
                <el-table-column prop="id" label="学号" width="100" />
                <el-table-column prop="class" label="班级" />
              </el-table>
            </div>

            <div class="selected-students">
              <div class="selection-header">
                <span class="selected-title">已选学生 (共 {{ selectedStudents.length }} 人)</span>
                <el-button link type="danger" @click="clearSelection">清空</el-button>
              </div>
              <div class="selected-list">
                <el-tag
                  v-for="student in selectedStudents"
                  :key="student.id"
                  closable
                  class="student-tag"
                  @close="removeStudent(student)"
                >
                  {{ student.name }} ({{ student.id }})
                </el-tag>
                <el-empty v-if="selectedStudents.length === 0" description="未选择学生" :image-size="60" />
              </div>

              <div class="share-config">
                <el-form label-position="top">
                  <el-form-item label="分享备注">
                    <el-input
                      v-model="shareRemark"
                      type="textarea"
                      placeholder="请输入提示文字（学生接收时可见）"
                      :rows="3"
                    />
                  </el-form-item>
                  <el-form-item label="分享范围">
                    <el-radio-group v-model="shareScope">
                      <el-radio value="selected">仅选中学生</el-radio>
                      <el-radio value="class">该班级全体学生</el-radio>
                    </el-radio-group>
                  </el-form-item>
                  <div class="actions">
                    <el-button type="primary" size="large" @click="submitShare">立即分享</el-button>
                    <el-button size="large" @click="$router.back()">取消</el-button>
                  </div>
                </el-form>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <!-- Tab 2: Public Share -->
        <el-tab-pane label="公开分享" name="public">
          <div class="public-share-layout">
            <div class="share-config-left">
              <el-alert
                title="生成公开链接后，任何人都可以通过链接访问该讲义。"
                type="info"
                show-icon
                :closable="false"
                class="mb-24"
              />
              
              <el-form label-width="100px" label-position="top">
                <el-form-item label="分享链接">
                  <div class="link-box">
                    <el-input v-model="publicLink" readonly>
                      <template #append>
                        <el-button @click="copyLink">复制链接</el-button>
                      </template>
                    </el-input>
                    <el-button type="primary" @click="generateLink" style="margin-left: 10px">生成新链接</el-button>
                  </div>
                  <div class="tip-text">重新生成后旧链接将自动失效</div>
                </el-form-item>

                <div class="form-row">
                  <el-form-item label="有效期" style="flex: 1">
                    <el-select v-model="expireDays" placeholder="选择有效期" style="width: 100%">
                      <el-option label="永久有效" value="0" />
                      <el-option label="7天" value="7" />
                      <el-option label="30天" value="30" />
                      <el-option label="自定义日期" value="custom" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="访问密码" style="flex: 1; margin-left: 20px">
                    <el-input v-model="sharePassword" placeholder="可选，留空则免密" />
                  </el-form-item>
                </div>

                <el-form-item label="访问权限控制">
                  <div class="perm-card">
                    <div class="perm-item">
                      <div class="p-info">
                        <span class="p-title">允许预览</span>
                        <span class="p-desc">访客可以直接在线阅读讲义</span>
                      </div>
                      <el-switch v-model="permPreview" />
                    </div>
                    <el-divider />
                    <div class="perm-item">
                      <div class="p-info">
                        <span class="p-title">允许下载</span>
                        <span class="p-desc">访客可以保存原文件到本地</span>
                      </div>
                      <el-switch v-model="permDownload" />
                    </div>
                    <el-divider />
                    <div class="perm-item">
                      <div class="p-info">
                        <span class="p-title">允许互动批注</span>
                        <span class="p-desc">访客可以查看并添加公开评论</span>
                      </div>
                      <el-switch v-model="permAnnotate" />
                    </div>
                  </div>
                </el-form-item>

                <div class="mt-32">
                  <el-button type="primary" size="large">保存并更新配置</el-button>
                  <el-button type="danger" plain size="large">停止分享</el-button>
                </div>
              </el-form>
            </div>

            <div class="share-preview-right">
              <div class="qr-card">
                <div class="qr-title">扫码快速预览</div>
                <div class="qr-box">
                  <div class="mock-qr">
                    <el-icon :size="100" color="#409eff"><FullScreen /></el-icon>
                    <div class="qr-inner-logo"><el-icon><Cloudy /></el-icon></div>
                  </div>
                </div>
                <p class="qr-tip">支持微信/钉钉扫码访问</p>
                <el-button link type="primary">下载二维码</el-button>
              </div>

              <div class="live-stats mt-24">
                <div class="stats-header">实时访问动态</div>
                <div class="stats-grid">
                  <div class="s-item">
                    <span class="s-label">累计访问</span>
                    <span class="s-val">1,258</span>
                  </div>
                  <div class="s-item">
                    <span class="s-label">今日访问</span>
                    <span class="s-val">84</span>
                  </div>
                  <div class="s-item">
                    <span class="s-label">转存次数</span>
                    <span class="s-val">12</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- Share Records -->
    <el-card class="mt-20" shadow="never" header="最近分享记录">
      <el-table :data="shareRecords" style="width: 100%">
        <el-table-column prop="type" label="分享方式" width="120">
          <template #default="{ row }">
            <el-tag :type="row.type === '指定分享' ? '' : 'warning'">{{ row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="target" label="接收对象" />
        <el-table-column prop="time" label="分享时间" width="180" />
        <el-table-column prop="expire" label="有效期" width="150" />
        <el-table-column prop="count" label="访问次数" width="100" />
        <el-table-column label="操作" width="150">
          <template #default>
            <el-button link type="primary">查看详情</el-button>
            <el-button link type="danger">停止分享</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ArrowLeft, View, Upload, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as ShareAPI from '@/api/share'
import * as StudentAPI from '@/api/student'

const activeTab = ref('target')
const studentSearch = ref('')
const selectedStudents = ref<any[]>([])
const shareRemark = ref('')
const shareScope = ref('selected')
const loading = ref(false)

const allStudents = ref<any[]>([])
const shareRecords = ref<any[]>([])

const filteredStudents = computed(() => {
  if (!studentSearch.value) return allStudents.value
  const q = studentSearch.value.toLowerCase()
  return allStudents.value.filter(s => 
    s.name?.toLowerCase().includes(q) || 
    s.id?.toString().includes(q)
  )
})

const handleStudentSelection = (selection: any[]) => {
  selectedStudents.value = selection
}

const clearSelection = () => {
  selectedStudents.value = []
}

const removeStudent = (student: any) => {
  const idx = selectedStudents.value.findIndex(s => s.id === student.id)
  if (idx > -1) selectedStudents.value.splice(idx, 1)
}

const submitShare = async () => {
  if (selectedStudents.value.length === 0) {
    ElMessage.warning('请选择学生')
    return
  }
  loading.value = true
  try {
    for (const student of selectedStudents.value) {
      await ShareAPI.createShare({
        lectureId: 1,
        studentId: student.id,
        shareType: shareScope.value,
        remark: shareRemark.value
      })
    }
    ElMessage.success('分享成功')
    clearSelection()
    shareRemark.value = ''
  } catch (e) {
    ElMessage.error('分享失败')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    allStudents.value = [
      { id: 1, name: '陈小明', class: '软件2101' },
      { id: 2, name: '刘洋', class: '软件2101' },
      { id: 3, name: '赵芳', class: '计科2102' },
      { id: 4, name: '周杰', class: '计科2102' }
    ]
    shareRecords.value = [
      { id: 1, student: '张三', lecture: 'SpringBoot教程', time: '2026-01-28 14:30' },
      { id: 2, student: '李四', lecture: 'Vue3实战', time: '2026-01-27 10:20' }
    ]
  } catch (e) {
    console.error('加载数据失败:', e)
  }
})
</script>

<style scoped>
.share-container {
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header .left {
  display: flex;
  align-items: center;
  gap: 15px;
}

.title {
  margin: 0;
  font-size: 18px;
  color: #303133;
}

.share-card {
  border: none;
}

.target-share-layout {
  display: flex;
  gap: 30px;
}

.student-selection {
  flex: 3;
}

.selected-students {
  flex: 2;
  background-color: #f8f9fb;
  padding: 20px;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
}

.selection-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  gap: 10px;
}

.selected-title {
  font-weight: bold;
  font-size: 14px;
}

.selected-list {
  flex: 1;
  min-height: 200px;
  max-height: 300px;
  overflow-y: auto;
  margin-bottom: 20px;
  padding: 10px;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
}

.student-tag {
  margin: 0 5px 5px 0;
}

.share-config {
  border-top: 1px solid #e4e7ed;
  padding-top: 20px;
}

.actions {
  display: flex;
  gap: 10px;
  margin-top: 20px;
}

.public-share-layout {
  padding: 20px 0;
  display: flex;
  gap: 40px;
}

.share-config-left { flex: 1; max-width: 700px; }
.form-row { display: flex; align-items: flex-start; }

.perm-card {
  background: #f8f9fb;
  border-radius: 12px;
  padding: 16px 24px;
  border: 1px solid #f0f2f5;
}
.perm-item { display: flex; justify-content: space-between; align-items: center; padding: 12px 0; }
.perm-item .p-title { display: block; font-weight: bold; font-size: 14px; color: #262626; margin-bottom: 4px; }
.perm-item .p-desc { font-size: 12px; color: #8c8c8c; }

.share-preview-right { width: 320px; }

.qr-card {
  background: #fff;
  border-radius: 16px;
  padding: 32px 24px;
  text-align: center;
  border: 1px solid #f0f2f5;
  box-shadow: 0 4px 12px rgba(0,0,0,0.02);
}
.qr-title { font-weight: bold; margin-bottom: 24px; }
.qr-box {
  width: 160px;
  height: 160px;
  margin: 0 auto 16px;
  padding: 10px;
  border: 1px solid #f0f2f5;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.mock-qr {
  width: 100%;
  height: 100%;
  background: #f0f7ff;
  border-radius: 8px;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
}
.qr-inner-logo {
  position: absolute;
  top: 50%; left: 50%; transform: translate(-50%, -50%);
  width: 32px; height: 32px; background: #fff; border-radius: 6px;
  display: flex; align-items: center; justify-content: center;
  color: #409eff; box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}
.qr-tip { font-size: 12px; color: #8c8c8c; margin: 12px 0; }

.live-stats {
  background: #fff;
  border-radius: 16px;
  padding: 24px;
  border: 1px solid #f0f2f5;
}
.stats-header { font-weight: bold; font-size: 14px; margin-bottom: 20px; }
.stats-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.s-item { display: flex; flex-direction: column; gap: 4px; }
.s-label { font-size: 11px; color: #8c8c8c; }
.s-val { font-size: 18px; font-weight: bold; color: #262626; }

.link-box {
  display: flex;
  width: 100%;
}

.tip-text {
  font-size: 12px;
  color: #909399;
  margin-top: 5px;
}

.mb-24 { margin-bottom: 24px; }
.mt-32 { margin-top: 32px; }
.mb-20 { margin-bottom: 20px; }
.mt-20 { margin-top: 20px; }
.mt-24 { margin-top: 24px; }
</style>