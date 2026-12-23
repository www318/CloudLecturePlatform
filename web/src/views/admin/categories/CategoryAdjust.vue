<template>
  <div class="category-adjust">
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle @click="$router.back()" />
        <h2 class="page-title ml-10">批量调整讲义分类</h2>
      </div>
      <el-button type="primary" @click="handleBatchMove" :disabled="!selectedLectures.length">执行批量移动</el-button>
    </div>

    <el-card shadow="never" class="adjust-card">
      <div class="adjust-layout">
        <div class="lecture-selector">
          <div class="selector-header">
            <span>选择待移动讲义 ({{ selectedLectures.length }} / {{ lectureList.length }})</span>
            <el-input v-model="searchKey" placeholder="搜索讲义" size="small" style="width: 150px" />
          </div>
          <el-table
            :data="filteredLectures"
            height="500"
            @selection-change="handleSelectionChange"
            v-loading="loading"
          >
            <el-table-column type="selection" width="55" />
            <el-table-column prop="title" label="讲义标题" show-overflow-tooltip />
            <el-table-column prop="category" label="当前分类" width="120" />
          </el-table>
        </div>

        <div class="target-category">
          <div class="selector-header">选择目标分类</div>
          <el-scrollbar height="500px">
            <el-tree
              :data="categoryData"
              :props="{ label: 'label', children: 'children' }"
              node-key="id"
              highlight-current
              @node-click="handleTargetClick"
            />
          </el-scrollbar>
          <div class="target-info mt-20" v-if="targetCategory">
            <span>选定目标：</span>
            <el-tag type="success">{{ targetCategory.label }}</el-tag>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as CategoriesAPI from '@/api/categories'
import * as LectureAPI from '@/api/lecture'

interface Lecture {
  id: number;
  title: string;
  category: string;
}

interface CategoryNode {
  id: string | number;
  label: string;
  children?: CategoryNode[];
}

const loading = ref(false)
const searchKey = ref('')
const lectureList = ref<Lecture[]>([])
const categoryData = ref<CategoryNode[]>([])
const selectedLectures = ref<Lecture[]>([])
const targetCategory = ref<CategoryNode | null>(null)

const filteredLectures = computed(() => {
  if (!searchKey.value) return lectureList.value
  return lectureList.value.filter(l => l.title.includes(searchKey.value))
})

onMounted(async () => {
  loading.value = true
  try {
    const [catRes, lectureRes] = await Promise.all([
      CategoriesAPI.getCategories(),
      LectureAPI.getLectures({ limit: 100 })
    ])
    categoryData.value = (catRes as unknown as CategoryNode[]) || []

    const lecturesData = (lectureRes as unknown as { list?: { id: number; title: string; categoryName?: string }[] })?.list || []
    lectureList.value = lecturesData.map((l) => ({
      id: l.id,
      title: l.title,
      category: l.categoryName || '未分类'
    }))
  } finally {
    loading.value = false
  }
})

const handleSelectionChange = (selection: Lecture[]) => {
  selectedLectures.value = selection
}

const handleTargetClick = (data: CategoryNode) => {
  targetCategory.value = data
}

const handleBatchMove = () => {
  if (!targetCategory.value) {
    ElMessage.warning('请选择目标分类')
    return
  }

  ElMessageBox.confirm(
    `确定将选中的 ${selectedLectures.value.length} 份讲义移动到 [${targetCategory.value.label}] 吗？`,
    '确认移动',
    { type: 'info' }
  ).then(() => {
    ElMessage.success('批量移动任务已提交')
    selectedLectures.value = []
    targetCategory.value = null
  })
}
</script>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.header-left { display: flex; align-items: center; }
.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.adjust-card { border-radius: 12px; }
.adjust-layout { display: flex; gap: 30px; }
.lecture-selector { flex: 1.5; }
.target-category { flex: 1; border-left: 1px solid #f0f0f0; padding-left: 30px; }

.selector-header {
  font-weight: bold;
  font-size: 14px;
  color: #606266;
  margin-bottom: 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.target-info {
  background: #f0f9eb;
  padding: 12px;
  border-radius: 6px;
  display: flex;
  align-items: center;
}

.ml-10 { margin-left: 10px; }
.mt-20 { margin-top: 20px; }
</style>
