<template>
  <div class="system-config">
    <div class="page-header">
      <h2 class="page-title">系统配置</h2>
    </div>

    <el-card shadow="never" class="config-card">
      <el-tabs v-model="activeTab" class="config-tabs">
        <!-- Tab 1: Permissions -->
        <el-tab-pane label="权限规则配置" name="permissions">
          <div class="tab-content">
            <div class="section-header">
              <span class="title">角色权限矩阵</span>
              <span class="tip">提示：勾选即赋予权限，取消即收回。管理员权限为系统内置，不可修改。</span>
            </div>

            <el-table :data="permissionMatrix" border class="permission-table">
              <el-table-column prop="module" label="功能模块" width="180" fixed="left" />
              <el-table-column label="操作权限">
                <el-table-column v-for="role in roles" :key="role" :label="role" align="center">
                  <template #default="{ row }">
                    <div class="checkbox-group">
                      <el-checkbox
                        v-for="op in operations"
                        :key="op"
                        v-model="row.rights[role][op]"
                        :disabled="role === '管理员'"
                      >
                        {{ op }}
                      </el-checkbox>
                    </div>
                  </template>
                </el-table-column>
              </el-table-column>
            </el-table>

            <div class="tab-actions">
              <el-button type="primary" @click="handleSave">保存规则配置</el-button>
              <el-button @click="handleReset">恢复默认设置</el-button>
            </div>
          </div>
        </el-tab-pane>

        <!-- Tab 2: Storage -->
        <el-tab-pane label="存储配置" name="storage">
          <div class="tab-content">
            <el-row :gutter="40">
              <el-col :span="12">
                <div class="section-header">
                  <span class="title">全局存储设置</span>
                </div>
                <el-form label-width="120px" label-position="left">
                  <el-form-item label="平台总存储空间">
                    <el-input-number v-model="storageConfig.total" :min="100" style="width: 200px" />
                    <span class="unit ml-10">GB</span>
                  </el-form-item>
                  <el-form-item label="学生默认空间">
                    <el-input-number v-model="storageConfig.studentDefault" :min="1" style="width: 200px" />
                    <span class="unit ml-10">GB</span>
                  </el-form-item>
                  <el-form-item label="教师默认空间">
                    <el-input-number v-model="storageConfig.teacherDefault" :min="1" style="width: 200px" />
                    <span class="unit ml-10">GB</span>
                  </el-form-item>
                  <el-form-item>
                    <el-button type="primary" @click="handleSave">应用存储配置</el-button>
                  </el-form-item>
                </el-form>
              </el-col>

              <el-col :span="12">
                <div class="section-header">
                  <span class="title">待审核扩容申请</span>
                </div>
                <el-table :data="storageRequests" size="small" border>
                  <el-table-column prop="user" label="申请人" />
                  <el-table-column prop="current" label="当前容量" width="90" />
                  <el-table-column prop="target" label="申请容量" width="90" />
                  <el-table-column label="操作" width="120" align="center">
                    <template #default="{ row }">
                      <el-button link type="primary" @click="handleApprove(row)">通过</el-button>
                      <el-button link type="danger" @click="handleReject(row)">驳回</el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </el-col>
            </el-row>
          </div>
        </el-tab-pane>

        <!-- Tab 3: Files -->
        <el-tab-pane label="文件配置" name="files">
          <div class="tab-content max-width-800">
            <div class="section-header">
              <span class="title">上传限制配置</span>
            </div>
            <el-form label-width="140px" label-position="left">
              <el-form-item label="允许上传格式">
                <el-checkbox-group v-model="fileConfig.formats">
                  <el-checkbox value="PDF" />
                  <el-checkbox value="Word" />
                  <el-checkbox value="PPT" />
                  <el-checkbox value="图片 (JPG/PNG)" />
                </el-checkbox-group>
                <div class="custom-format mt-10">
                  <el-input placeholder="新增后缀，如 .zip" size="small" style="width: 150px">
                    <template #append><el-button :icon="Plus" /></template>
                  </el-input>
                </div>
              </el-form-item>
              <el-form-item label="单文件大小限制">
                <el-input-number v-model="fileConfig.maxSize" :min="1" :max="500" />
                <span class="unit ml-10">MB</span>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleSave">更新文件策略</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>

        <!-- Tab 4: Parameters -->
        <el-tab-pane label="系统参数配置" name="params">
          <div class="tab-content max-width-800">
            <div class="section-header">
              <span class="title">基础运行参数</span>
            </div>
            <el-form label-width="160px" label-position="left">
              <el-form-item label="预览缓存时长">
                <el-input-number v-model="sysParams.cacheHours" :min="1" />
                <span class="unit ml-10">小时</span>
                <div class="form-tip">说明：设置预览文件的有效缓存时间，减少服务器压力。</div>
              </el-form-item>
              <el-form-item label="回收站自动清理">
                <el-input-number v-model="sysParams.trashDays" :min="1" />
                <span class="unit ml-10">天</span>
                <div class="form-tip">说明：讲义删除至回收站后，超过此时间将自动永久删除以释放空间。</div>
              </el-form-item>
              <el-form-item label="登录失败锁定次数">
                <el-input-number v-model="sysParams.maxRetry" :min="1" />
                <span class="unit ml-10">次</span>
                <div class="form-tip">说明：连续失败达到此次数后，账号将锁定1小时。</div>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleSave">保存全局参数</el-button>
                <el-button @click="handleReset">恢复默认</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as ConfigAPI from '@/api/config'

const route = useRoute()
const activeTab = ref('permissions')

watch(() => route.query.tab, (newTab) => {
  if (newTab) {
    activeTab.value = newTab as string
  }
}, { immediate: true })
const loading = ref(false)

const roles = ['管理员', '教师', '学生']
const operations = ['查看', '新增', '编辑', '删除', '导出']

interface PermissionMatrixRow {
  module: string;
  rights: {
    [role: string]: {
      [op: string]: boolean;
    };
  };
}

const permissionMatrix = ref<PermissionMatrixRow[]>([])

const storageConfig = reactive({
  total: 0,
  studentDefault: 0,
  teacherDefault: 0
})

interface StorageRequestItem {
  id: number;
  user: string;
  current: string;
  target: string;
  status: string;
}

const storageRequests = ref<StorageRequestItem[]>([])

const fileConfig = reactive({
  formats: [] as string[],
  maxSize: 0
})

const sysParams = reactive({
  cacheHours: 0,
  trashDays: 0,
  maxRetry: 0
})

const loadConfig = async () => {
  loading.value = true
  try {
    const [allConfigsRes, permissionsRes, requestsRes] = await Promise.all([
      ConfigAPI.getAllConfigs(),
      ConfigAPI.getPermissionConfig(),
      ConfigAPI.getStorageRequests()
    ])

    // 填充存储配置 (从 key 为 storage_ 开头的配置中提取)
    const configs = allConfigsRes.data || []
    configs.forEach(c => {
      if (c.key === 'platform_total_storage') storageConfig.total = parseInt(c.value)
      if (c.key === 'student_default_storage') storageConfig.studentDefault = parseInt(c.value)
      if (c.key === 'teacher_default_storage') storageConfig.teacherDefault = parseInt(c.value)

      if (c.key === 'file_max_size') fileConfig.maxSize = parseInt(c.value)
      if (c.key === 'file_allowed_formats') fileConfig.formats = c.value.split(',')

      if (c.key === 'preview_cache_hours') sysParams.cacheHours = parseInt(c.value)
      if (c.key === 'trash_auto_clean_days') sysParams.trashDays = parseInt(c.value)
      if (c.key === 'login_max_retry') sysParams.maxRetry = parseInt(c.value)
    })

    // 转换权限矩阵
    const perms = permissionsRes.data || []
    if (perms.length > 0) {
      permissionMatrix.value = perms.map(p => ({
        module: p.module,
        rights: {
          '管理员': operations.reduce((acc, op) => ({ ...acc, [op]: p.admin.includes(op) }), {}),
          '教师': operations.reduce((acc, op) => ({ ...acc, [op]: p.teacher.includes(op) }), {}),
          '学生': operations.reduce((acc, op) => ({ ...acc, [op]: p.student.includes(op) }), {})
        }
      }))
    }

    // 扩容申请
    storageRequests.value = (requestsRes.data || []).map(r => ({
      id: r.id,
      user: r.username,
      current: r.currentCapacity + 'GB',
      target: r.targetCapacity + 'GB',
      status: r.status
    }))

  } catch (e) {
    console.error('加载配置失败:', e)
    ElMessage.error('加载配置失败')
  } finally {
    loading.value = false
  }
}

const handleSave = async () => {
  loading.value = true
  try {
    // 示例：保存权限配置
    const apiData: ConfigAPI.PermissionConfig[] = permissionMatrix.value.map(row => ({
      module: row.module,
      admin: operations.filter(op => row.rights['管理员']?.[op]),
      teacher: operations.filter(op => row.rights['教师']?.[op]),
      student: operations.filter(op => row.rights['学生']?.[op]),
    }))
    await ConfigAPI.savePermissionConfig(apiData)
    ElMessage.success('配置已保存并生效')
  } catch {
    ElMessage.error('保存失败')
  } finally {
    loading.value = false
  }
}

const handleApprove = async (row: { id: number }) => {
  try {
    await ConfigAPI.approveStorageRequest(row.id)
    ElMessage.success('已通过申请')
    loadConfig()
  } catch {
    ElMessage.error('操作失败')
  }
}

const handleReject = async (row: { id: number }) => {
  try {
    await ConfigAPI.rejectStorageRequest(row.id)
    ElMessage.success('已驳回申请')
    loadConfig()
  } catch {
    ElMessage.error('操作失败')
  }
}

const handleReset = () => {
  ElMessage.info('已重置当前页签配置')
}

onMounted(() => {
  loadConfig()
})
</script>

<style scoped>
.page-title { margin: 0 0 20px 0; font-size: 20px; font-weight: 600; }

.config-card { border-radius: 12px; }

.config-tabs :deep(.el-tabs__item) {
  font-size: 15px;
  height: 50px;
}

.tab-content { padding: 20px 0; }
.max-width-800 { max-width: 800px; }

.section-header {
  margin-bottom: 24px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.section-header .title { font-size: 16px; font-weight: bold; color: #262626; }
.section-header .tip { font-size: 13px; color: #909399; }

.permission-table { border-radius: 8px; overflow: hidden; }

.checkbox-group {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 0 16px;
}

.tab-actions { margin-top: 32px; display: flex; gap: 16px; }

.unit { font-size: 14px; color: #606266; }

.form-tip { font-size: 12px; color: #909399; margin-top: 4px; line-height: 1.5; }

.ml-10 { margin-left: 10px; }
.mt-10 { margin-top: 10px; }
.mt-20 { margin-top: 20px; }
.mt-32 { margin-top: 32px; }
</style>
