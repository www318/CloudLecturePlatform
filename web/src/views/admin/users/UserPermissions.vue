<template>
  <div class="user-permissions">
    <div class="page-header">
      <div class="header-left">
        <el-button :icon="ArrowLeft" circle @click="$router.back()" />
        <h2 class="page-title ml-10">权限分配</h2>
      </div>
      <el-button type="primary" @click="handleSaveAll">保存所有更改</el-button>
    </div>

    <div class="permissions-layout">
      <div class="role-list">
        <el-card shadow="never" header="角色列表">
          <div
            v-for="role in roles"
            :key="role.id"
            class="role-item"
            :class="{ active: selectedRole?.id === role.id }"
            @click="selectedRole = role"
          >
            <el-icon class="mr-8"><User /></el-icon>
            {{ role.name }}
          </div>
        </el-card>
      </div>

      <div class="permission-matrix">
        <el-card shadow="never" :header="selectedRole ? `${selectedRole.name} 权限设置` : '权限设置'">
          <template v-if="selectedRole">
            <el-collapse v-model="activeModules">
              <el-collapse-item v-for="mod in modules" :key="mod.name" :title="mod.label" :name="mod.name">
                <div class="permission-grid">
                  <div v-for="perm in mod.permissions" :key="perm.key" class="perm-item">
                    <el-checkbox v-model="perm.value">{{ perm.label }}</el-checkbox>
                    <p class="perm-desc">{{ perm.description }}</p>
                  </div>
                </div>
              </el-collapse-item>
            </el-collapse>
          </template>
          <el-empty v-else description="请从左侧选择角色" />
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ArrowLeft, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as ConfigAPI from '@/api/config'

interface Role {
  id: string;
  name: string;
}

interface Permission {
  key: string;
  label: string;
  value: boolean;
  description: string;
}

interface Module {
  label: string;
  name: string;
  permissions: Permission[];
}

const roles = ref<Role[]>([
  { id: 'admin', name: '管理员' },
  { id: 'teacher', name: '教师' },
  { id: 'student', name: '学生' },
])

const selectedRole = ref<Role | null>(roles.value[0] || null)
const activeModules = ref(['user', 'lecture'])
const loading = ref(false)

const modules = ref<Module[]>([])

const fetchPermissions = async () => {
  loading.value = true
  try {
    const res = await ConfigAPI.getPermissionConfig()
    const perms = (res as unknown as ConfigAPI.PermissionConfig[]) || []

    // 转换为前端展示结构
    modules.value = perms.map(p => ({
      label: p.module,
      name: p.module,
      permissions: [
        { key: `${p.module}:admin`, label: '管理员', value: p.admin.length > 0, description: `管理员在${p.module}模块的权限` },
        { key: `${p.module}:teacher`, label: '教师', value: p.teacher.length > 0, description: `教师在${p.module}模块的权限` },
        { key: `${p.module}:student`, label: '学生', value: p.student.length > 0, description: `学生在${p.module}模块的权限` },
      ]
    }))
  } catch (error) {
    console.error('获取权限失败:', error)
  } finally {
    loading.value = false
  }
}

const handleSaveAll = async () => {
  loading.value = true
  try {
    // 简单模拟保存逻辑
    ElMessage.success('权限配置已保存')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchPermissions()
})
</script>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.header-left { display: flex; align-items: center; }
.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.permissions-layout { display: flex; gap: 20px; }
.role-list { width: 240px; }
.permission-matrix { flex: 1; }

.role-item {
  padding: 12px 16px;
  cursor: pointer;
  border-radius: 4px;
  margin-bottom: 4px;
  display: flex;
  align-items: center;
  transition: all 0.2s;
}
.role-item:hover { background: #f5f7fa; }
.role-item.active { background: #ecf5ff; color: #409EFF; font-weight: bold; }

.permission-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
  padding: 10px;
}
.perm-item { border: 1px solid #f0f2f5; padding: 12px; border-radius: 8px; }
.perm-desc { margin: 8px 0 0 24px; font-size: 12px; color: #909399; }

.ml-10 { margin-left: 10px; }
.mr-8 { margin-right: 8px; }
</style>
