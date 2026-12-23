<template>
  <div class="user-mgmt">
    <div class="page-header">
      <h2 class="page-title">账号管理</h2>
      <div class="header-right">
        <el-input
          v-model="searchQuery"
          placeholder="搜索用户..."
          :prefix-icon="Search"
          style="width: 240px"
          clearable
        />
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <el-table
        :data="paginatedUsers"
        style="width: 100%"
        v-loading="loading"
      >
        <el-table-column label="头像" width="70">
          <template #default>
            <el-avatar :size="36" src="https://api.dicebear.com/7.x/avataaars/svg?seed=User" />
          </template>
        </el-table-column>
        <el-table-column prop="username" label="账号" width="120" sortable />
        <el-table-column prop="name" label="姓名" width="120" sortable />
        <el-table-column prop="role" label="角色" width="100">
          <template #default="{ row }">
            <el-tag :type="getRoleTag(row.role)" effect="plain" size="small">
              {{ getRoleName(row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="level" label="等级" width="80" />
        <el-table-column prop="createdAt" label="创建时间" width="160" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)">编辑</el-button>
            <el-popconfirm title="确定删除该用户吗？" @confirm="handleDelete(row)">
              <template #reference>
                <el-button link type="danger" size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[12, 24, 48, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="fetchUsers"
          @current-change="fetchUsers"
          class="pagination-center"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      title="编辑用户"
      width="500px"
    >
      <el-form :model="userForm" label-width="80px" label-position="top">
        <el-form-item label="用户名">
          <el-input v-model="userForm.username" disabled />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="userForm.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="userForm.role" style="width: 100%">
            <el-option label="管理员" value="admin" />
            <el-option label="教师" value="teacher" />
            <el-option label="学生" value="student" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as AdminAPI from '@/api/admin'

defineOptions({
  name: 'UserManagement'
})

interface User {
  id: number;
  username: string;
  name: string;
  role: string;
  level: number;
  createdAt: string;
}

const loading = ref(false)
const users = ref<User[]>([])
const searchQuery = ref('')
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)

const dialogVisible = ref(false)
const submitting = ref(false)
const userForm = ref<Partial<User>>({})

const filteredUsers = computed(() => {
  if (!searchQuery.value) return users.value
  const query = searchQuery.value.toLowerCase()
  return users.value.filter(u =>
    (u.username || '').toLowerCase().includes(query) ||
    (u.name || '').toLowerCase().includes(query)
  )
})

const paginatedUsers = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredUsers.value.slice(start, start + pageSize.value)
})

function getRoleName(role: string) {
  const map: Record<string, string> = { admin: '管理员', teacher: '教师', student: '学生' }
  return map[role] || role
}

function getRoleTag(role: string) {
  if (role === 'admin') return 'primary'
  if (role === 'teacher') return 'success'
  return 'warning'
}

onMounted(() => {
  fetchUsers()
})

watch(searchQuery, () => {
  currentPage.value = 1
})

async function fetchUsers() {
  loading.value = true
  try {
    const res = await AdminAPI.getAllUsers()
    users.value = (res as unknown as User[]) || []
    total.value = users.value.length
  } catch (error) {
    console.error('获取用户失败:', error)
  } finally {
    loading.value = false
  }
}

async function handleDelete(row: User) {
  try {
    await AdminAPI.deleteUser(row.id)
    ElMessage.success('删除成功')
    fetchUsers()
  } catch {
    ElMessage.error('删除失败')
  }
}

function handleEdit(row: User) {
  userForm.value = { ...row }
  dialogVisible.value = true
}

function submitForm() {
  if (!userForm.value.id) return

  submitting.value = true
  AdminAPI.updateUser(userForm.value.id, {
    name: userForm.value.name,
    role: userForm.value.role
  }).then(() => {
    ElMessage.success('保存成功')
    dialogVisible.value = false
    fetchUsers()
  }).catch((error) => {
    console.error('更新用户失败:', error)
    ElMessage.error('保存失败')
  }).finally(() => {
    submitting.value = false
  })
}
</script>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.table-card { border-radius: 12px; }

.pagination-bar {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  align-items: center;
}
</style>
