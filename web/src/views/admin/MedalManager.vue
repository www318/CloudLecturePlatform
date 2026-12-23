<template>
  <div class="medal-admin-page">
    <el-card class="stats-card">
      <template #header>
        <span>勋章统计</span>
      </template>

      <div class="stats-grid">
        <div class="stat-item">
          <div class="stat-value">{{ stats.totalMedals || 0 }}</div>
          <div class="stat-label">总勋章数</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.totalUsers || 0 }}</div>
          <div class="stat-label">获得勋章用户数</div>
        </div>
      </div>
    </el-card>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>勋章管理</span>
          <div class="header-actions">
            <el-input
              v-model="searchQuery"
              placeholder="搜索用户名/勋章名"
              style="width: 200px"
              clearable
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-button type="primary" @click="showAwardDialog">
              <el-icon><Plus /></el-icon>
              授予勋章
            </el-button>
          </div>
        </div>
      </template>

      <el-table :data="filteredMedals" stripe v-loading="loading">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="userName" label="用户名" width="120" />
        <el-table-column label="勋章" width="80">
          <template #default="{ row }">
            <span style="font-size: 24px;">{{ row.icon }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="勋章名称" width="150" />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getTypeType(row.type)">
              {{ getTypeLabel(row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="获得时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" link @click="deleteMedal(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="filteredMedals.length === 0 && !loading" description="暂无勋章数据" />
    </el-card>

    <!-- 授予勋章对话框 -->
    <el-dialog v-model="awardDialog.visible" title="授予勋章" width="500px">
      <el-form :model="awardDialog.form" label-width="100px" :rules="rules" ref="formRef">
        <el-form-item label="用户ID" prop="userId" required>
          <el-input-number v-model="awardDialog.form.userId" :min="1" style="width: 200px" />
        </el-form-item>
        <el-form-item label="勋章名称" prop="name" required>
          <el-input v-model="awardDialog.form.name" placeholder="请输入勋章名称" />
        </el-form-item>
        <el-form-item label="勋章图标" prop="icon" required>
          <el-input v-model="awardDialog.form.icon" placeholder="请输入勋章图标（emoji）" />
        </el-form-item>
        <el-form-item label="勋章描述" prop="description">
          <el-input 
            v-model="awardDialog.form.description" 
            type="textarea" 
            :rows="3"
            placeholder="请输入勋章描述"
          />
        </el-form-item>
        <el-form-item label="勋章类型" prop="type" required>
          <el-select v-model="awardDialog.form.type" style="width: 200px">
            <el-option label="作业" value="homework" />
            <el-option label="讲义" value="lecture" />
            <el-option label="学习" value="study" />
            <el-option label="成就" value="achievement" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="awardDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="confirmAward" :loading="awardDialog.loading">授予</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Plus, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { getAllMedals, awardMedal, deleteMedal } from '@/api/medal'

const loading = ref(false)
const medals = ref<any[]>([])
const searchQuery = ref('')
const formRef = ref<FormInstance>()

const stats = ref({
  totalMedals: 0,
  totalUsers: 0
})

const awardDialog = ref({
  visible: false,
  loading: false,
  form: {
    userId: null as number | null,
    name: '',
    icon: '🏆',
    description: '',
    type: 'achievement'
  }
})

const rules = {
  userId: [{ required: true, message: '请输入用户ID', trigger: 'blur' }],
  name: [{ required: true, message: '请输入勋章名称', trigger: 'blur' }],
  icon: [{ required: true, message: '请输入勋章图标', trigger: 'blur' }],
  type: [{ required: true, message: '请选择勋章类型', trigger: 'change' }]
}

const filteredMedals = computed(() => {
  if (!searchQuery.value) return medals.value
  const query = searchQuery.value.toLowerCase()
  return medals.value.filter(m => 
    m.name?.toLowerCase().includes(query) ||
    m.userName?.toLowerCase().includes(query) ||
    String(m.userId).includes(query)
  )
})

const loadMedals = async () => {
  loading.value = true
  try {
    const res: any = await getAllMedals()
    medals.value = res.data || res || []
    
    // 计算统计
    stats.value.totalMedals = medals.value.length
    const uniqueUsers = new Set(medals.value.map(m => m.userId))
    stats.value.totalUsers = uniqueUsers.size
  } catch (error) {
    console.error('加载勋章失败:', error)
    ElMessage.error('加载勋章失败')
  } finally {
    loading.value = false
  }
}

const showAwardDialog = () => {
  awardDialog.value.form = {
    userId: null,
    name: '',
    icon: '🏆',
    description: '',
    type: 'achievement'
  }
  awardDialog.value.visible = true
}

const confirmAward = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    
    awardDialog.value.loading = true
    try {
      await awardMedal(awardDialog.value.form)
      ElMessage.success('勋章授予成功')
      awardDialog.value.visible = false
      loadMedals()
    } catch (error) {
      console.error('授予勋章失败:', error)
      ElMessage.error('授予勋章失败')
    } finally {
      awardDialog.value.loading = false
    }
  })
}

const deleteMedalHandler = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除 "${row.name}" 勋章吗？`,
      '确认删除',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await deleteMedal(row.id)
    ElMessage.success('勋章已删除')
    loadMedals()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除勋章失败:', error)
      ElMessage.error('删除勋章失败')
    }
  }
}

const getTypeType = (type: string) => {
  const types: Record<string, any> = {
    'homework': 'success',
    'lecture': 'warning',
    'study': 'primary',
    'achievement': 'danger'
  }
  return types[type] || 'info'
}

const getTypeLabel = (type: string) => {
  const labels: Record<string, string> = {
    'homework': '作业',
    'lecture': '讲义',
    'study': '学习',
    'achievement': '成就'
  }
  return labels[type] || type
}

const formatTime = (time: string) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

onMounted(() => {
  loadMedals()
})
</script>

<style scoped>
.medal-admin-page {
  padding: 20px;
}

.stats-card {
  margin-bottom: 20px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
  padding: 20px;
}

.stat-item {
  text-align: center;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  color: white;
}

.stat-value {
  font-size: 36px;
  font-weight: bold;
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  opacity: 0.9;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}
</style>
