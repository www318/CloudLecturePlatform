<template>
  <div class="faq-manager">
    <el-card>
      <template #header>
        <div class="header">
          <h2>📚 FAQ知识库管理</h2>
          <el-button type="primary" @click="showDialog = true">
            + 添加问题
          </el-button>
        </div>
      </template>

      <el-table :data="faqList" v-loading="loading">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="question" label="问题" min-width="200" />
        <el-table-column prop="category" label="分类" width="100">
          <template #default="{ row }">
            <el-tag>{{ getCategoryName(row.category) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览" width="80" />
        <el-table-column prop="usefulCount" label="好评" width="80" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 'active' ? 'success' : 'info'">
              {{ row.status === 'active' ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="editFaq(row)">编辑</el-button>
            <el-button 
              size="small" 
              :type="row.status === 'active' ? 'warning' : 'success'"
              @click="toggleStatus(row)"
            >
              {{ row.status === 'active' ? '禁用' : '启用' }}
            </el-button>
            <el-button size="small" type="danger" @click="deleteFaq(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog 
      v-model="showDialog" 
      :title="editingFaq ? '编辑FAQ' : '添加FAQ'" 
      width="600px"
    >
      <el-form :model="form" label-width="80px">
        <el-form-item label="问题">
          <el-input v-model="form.question" placeholder="请输入问题" />
        </el-form-item>
        <el-form-item label="答案">
          <el-input v-model="form.answer" type="textarea" :rows="4" placeholder="请输入答案" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" placeholder="请选择分类">
            <el-option label="通用" value="general" />
            <el-option label="账号问题" value="account" />
            <el-option label="课程问题" value="course" />
            <el-option label="作业问题" value="homework" />
            <el-option label="其他" value="other" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="form.keywords" placeholder="关键词，用逗号分隔" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="saveFaq" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAllFaqs, createFaq, updateFaq, deleteFaq, type Faq } from '@/api/faq'

const loading = ref(false)
const saving = ref(false)
const faqList = ref<Faq[]>([])
const showDialog = ref(false)
const editingFaq = ref<Faq | null>(null)

const form = ref({
  question: '',
  answer: '',
  category: 'general',
  keywords: ''
})

onMounted(() => {
  loadFaqs()
})

async function loadFaqs() {
  loading.value = true
  try {
    const res = await getAllFaqs()
    faqList.value = res || []
  } catch (error) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

function editFaq(faq: Faq) {
  editingFaq.value = faq
  form.value = {
    question: faq.question,
    answer: faq.answer,
    category: faq.category,
    keywords: faq.keywords || ''
  }
  showDialog.value = true
}

async function saveFaq() {
  if (!form.value.question || !form.value.answer) {
    ElMessage.warning('请填写问题和答案')
    return
  }
  
  saving.value = true
  try {
    if (editingFaq.value) {
      await updateFaq(editingFaq.value.id, form.value)
      ElMessage.success('更新成功')
    } else {
      await createFaq(form.value)
      ElMessage.success('添加成功')
    }
    showDialog.value = false
    loadFaqs()
    resetForm()
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    saving.value = false
  }
}

async function toggleStatus(faq: Faq) {
  const newStatus = faq.status === 'active' ? 'inactive' : 'active'
  try {
    await updateFaq(faq.id, { status: newStatus })
    ElMessage.success(newStatus === 'active' ? '已启用' : '已禁用')
    loadFaqs()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

async function deleteFaq(faq: Faq) {
  try {
    await ElMessageBox.confirm('确定删除这个问题吗？', '提示', {
      type: 'warning'
    })
    await deleteFaq(faq.id)
    ElMessage.success('删除成功')
    loadFaqs()
  } catch (error) {
    // cancelled
  }
}

function resetForm() {
  editingFaq.value = null
  form.value = {
    question: '',
    answer: '',
    category: 'general',
    keywords: ''
  }
}

function getCategoryName(category: string) {
  const names: Record<string, string> = {
    general: '通用',
    account: '账号',
    course: '课程',
    homework: '作业',
    other: '其他'
  }
  return names[category] || category
}
</script>

<style scoped>
.faq-manager {
  padding: 20px;
}
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.header h2 {
  margin: 0;
}
</style>
