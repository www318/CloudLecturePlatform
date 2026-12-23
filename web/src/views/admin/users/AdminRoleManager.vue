<template>
  <div class="admin-role-manager">
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle @click="$router.back()" />
        <h2 class="page-title ml-10">管理员权限分配</h2>
      </div>
      <el-button type="primary" :icon="Plus" @click="showAssignDialog">分配管理员</el-button>
    </div>

    <el-card shadow="never" class="stats-card">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="stat-item">
            <div class="stat-value">{{ adminList.length }}</div>
            <div class="stat-label">管理员总数</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-item super">
            <div class="stat-value">{{ superAdminCount }}</div>
            <div class="stat-label">超级管理员</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-item content">
            <div class="stat-value">{{ contentAdminCount }}</div>
            <div class="stat-label">内容管理员</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-item user">
            <div class="stat-value">{{ userAdminCount }}</div>
            <div class="stat-label">用户管理员</div>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <el-card shadow="never" class="table-card">
      <el-table :data="adminList" v-loading="loading" stripe>
        <el-table-column prop="username" label="账号" width="150" />
        <el-table-column prop="name" label="姓名" width="150" />
        <el-table-column prop="adminTypeName" label="管理员类型" width="150">
          <template #default="{ row }">
            <el-tag :type="getAdminTypeTag(row.adminType)">{{ row.adminTypeName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="level" label="级别" width="100">
          <template #default="{ row }">
            <el-tag type="info" size="small">Lv.{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="超级管理员" width="120" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isSuperAdmin" type="danger" size="small">是</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="showEditDialog(row)">编辑</el-button>
            <el-button type="danger" link size="small" @click="revokeAdmin(row)">撤销</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="assignDialogVisible" title="分配管理员" width="500px">
      <el-form :model="assignForm" label-width="100px">
        <el-form-item label="搜索用户">
          <el-select
            v-model="assignForm.userId"
            filterable
            remote
            :remote-method="searchUsers"
            :loading="searchLoading"
            placeholder="输入用户名或姓名搜索"
            style="width: 100%"
          >
            <el-option
              v-for="user in searchResults"
              :key="user.userId"
              :label="`${user.username} - ${user.name} (${user.role})`"
              :value="user.userId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="管理员类型">
          <el-select v-model="assignForm.adminType" placeholder="选择管理员类型" style="width: 100%">
            <el-option
              v-for="type in adminTypes"
              :key="type.key"
              :label="type.name"
              :value="type.key"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="管理员级别">
          <el-input-number v-model="assignForm.level" :min="1" :max="10" />
        </el-form-item>
        <el-form-item label="超级管理员">
          <el-switch v-model="assignForm.isSuperAdmin" />
          <span class="form-tip">超级管理员拥有所有权限</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="assignAdmin" :loading="submitLoading">确认分配</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDialogVisible" title="编辑管理员" width="500px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="账号">
          <el-input :value="editForm.username" disabled />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input :value="editForm.name" disabled />
        </el-form-item>
        <el-form-item label="管理员类型">
          <el-select v-model="editForm.adminType" placeholder="选择管理员类型" style="width: 100%">
            <el-option
              v-for="type in adminTypes"
              :key="type.key"
              :label="type.name"
              :value="type.key"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="管理员级别">
          <el-input-number v-model="editForm.level" :min="1" :max="10" />
        </el-form-item>
        <el-form-item label="超级管理员">
          <el-switch v-model="editForm.isSuperAdmin" />
          <span class="form-tip">超级管理员拥有所有权限</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="updateAdmin" :loading="submitLoading">保存更改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ArrowLeft, Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as AdminPermissionAPI from '@/api/adminPermission'

interface AdminType {
  key: string
  name: string
  permissions: string[]
}

interface AdminInfo {
  id: number
  userId: number
  username: string
  name: string
  avatar: string | null
  level: number
  adminType: string
  adminTypeName: string
  isSuperAdmin: boolean
}

interface UserSearchResult {
  userId: number
  username: string
  name: string
  role: string
}

const loading = ref(false)
const submitLoading = ref(false)
const searchLoading = ref(false)
const adminList = ref<AdminInfo[]>([])
const adminTypes = ref<AdminType[]>([])
const searchResults = ref<UserSearchResult[]>([])

const assignDialogVisible = ref(false)
const editDialogVisible = ref(false)

const assignForm = ref({
  userId: null as number | null,
  adminType: 'general',
  level: 1,
  isSuperAdmin: false
})

const editForm = ref({
  id: 0,
  userId: 0,
  username: '',
  name: '',
  adminType: 'general',
  level: 1,
  isSuperAdmin: false
})

const superAdminCount = computed(() => adminList.value.filter(a => a.isSuperAdmin).length)
const contentAdminCount = computed(() => adminList.value.filter(a => a.adminType === 'content').length)
const userAdminCount = computed(() => adminList.value.filter(a => a.adminType === 'user').length)

const fetchData = async () => {
  loading.value = true
  try {
    const [listRes, typesRes] = await Promise.all([
      AdminPermissionAPI.getAdminList(),
      AdminPermissionAPI.getAdminTypes()
    ])
    adminList.value = (listRes as any).list || []
    adminTypes.value = (typesRes as any).types || []
  } catch (error) {
    console.error('获取数据失败:', error)
    ElMessage.error('获取数据失败')
  } finally {
    loading.value = false
  }
}

const searchUsers = async (keyword: string) => {
  if (!keyword || keyword.length < 1) {
    searchResults.value = []
    return
  }
  searchLoading.value = true
  try {
    const res = await AdminPermissionAPI.searchNonAdmins(keyword)
    searchResults.value = (res as any).list || []
  } catch (error) {
    console.error('搜索用户失败:', error)
  } finally {
    searchLoading.value = false
  }
}

const showAssignDialog = () => {
  assignForm.value = {
    userId: null,
    adminType: 'general',
    level: 1,
    isSuperAdmin: false
  }
  searchResults.value = []
  assignDialogVisible.value = true
}

const showEditDialog = (admin: AdminInfo) => {
  editForm.value = {
    id: admin.id,
    userId: admin.userId,
    username: admin.username,
    name: admin.name,
    adminType: admin.adminType,
    level: admin.level,
    isSuperAdmin: admin.isSuperAdmin
  }
  editDialogVisible.value = true
}

const assignAdmin = async () => {
  if (!assignForm.value.userId) {
    ElMessage.warning('请选择要分配的用户')
    return
  }
  submitLoading.value = true
  try {
    await AdminPermissionAPI.assignAdmin({
      userId: assignForm.value.userId,
      adminType: assignForm.value.adminType,
      level: assignForm.value.level,
      isSuperAdmin: assignForm.value.isSuperAdmin
    })
    ElMessage.success('管理员分配成功')
    assignDialogVisible.value = false
    fetchData()
  } catch (error: any) {
    ElMessage.error(error.message || '分配失败')
  } finally {
    submitLoading.value = false
  }
}

const updateAdmin = async () => {
  submitLoading.value = true
  try {
    await AdminPermissionAPI.updateAdmin(editForm.value.id, {
      adminType: editForm.value.adminType,
      level: editForm.value.level,
      isSuperAdmin: editForm.value.isSuperAdmin
    })
    ElMessage.success('管理员信息更新成功')
    editDialogVisible.value = false
    fetchData()
  } catch (error: any) {
    ElMessage.error(error.message || '更新失败')
  } finally {
    submitLoading.value = false
  }
}

const revokeAdmin = async (admin: AdminInfo) => {
  try {
    await ElMessageBox.confirm(
      `确定要撤销 ${admin.username} 的管理员权限吗？`,
      '确认撤销',
      { type: 'warning' }
    )
    await AdminPermissionAPI.revokeAdmin(admin.id)
    ElMessage.success('管理员权限已撤销')
    fetchData()
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('撤销失败')
    }
  }
}

const getAdminTypeTag = (type: string) => {
  const map: Record<string, string> = {
    super: 'danger',
    content: 'warning',
    user: 'success',
    course: '',
    lecture: 'info',
    general: 'info'
  }
  return map[type] || 'info'
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.admin-role-manager {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.header-left {
  display: flex;
  align-items: center;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.ml-10 {
  margin-left: 10px;
}

.stats-card {
  margin-bottom: 20px;
}

.stat-item {
  text-align: center;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 8px;
}

.stat-item.super {
  background: #fef0f0;
}

.stat-item.content {
  background: #fdf6ec;
}

.stat-item.user {
  background: #f0f9eb;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #303133;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 8px;
}

.table-card {
  margin-bottom: 20px;
}

.form-tip {
  margin-left: 10px;
  font-size: 12px;
  color: #909399;
}
</style>
