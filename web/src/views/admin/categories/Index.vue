<template>
  <div class="category-mgmt">
    <!-- Header -->
    <div class="page-header">
      <h2 class="page-title">讲义分类管理</h2>
      <div class="header-actions">
        <el-button type="primary" :icon="Plus" @click="handleAddRoot">新增根分类</el-button>
        <el-button type="danger" plain :icon="Delete" :disabled="!selectedNode">批量删除</el-button>
        <el-button :icon="Refresh" @click="refreshTree">刷新</el-button>
      </div>
    </div>

    <div class="split-layout">
      <!-- Left: Category Tree -->
      <el-card shadow="never" class="tree-card">
        <div class="tree-search">
          <el-input 
            v-model="filterText" 
            placeholder="搜索分类名称" 
            :prefix-icon="Search"
            clearable 
          />
        </div>
        <el-scrollbar height="calc(100vh - 280px)">
          <el-tree
            ref="treeRef"
            :data="categoryData"
            :props="defaultProps"
            node-key="id"
            default-expand-all
            highlight-current
            :expand-on-click-node="false"
            :filter-node-method="filterNode"
            @node-click="handleNodeClick"
          >
            <template #default="{ node, data }">
              <span class="custom-tree-node">
                <span class="node-label">
                  <el-icon class="mr-6"><FolderOpened v-if="node.expanded" /><Folder v-else /></el-icon>
                  {{ node.label }}
                </span>
                <span class="node-meta">
                  <span class="count">{{ data.fileCount || 0 }}份</span>
                  <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, data)">
                    <el-icon class="more-icon"><MoreFilled /></el-icon>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item command="add">新增子分类</el-dropdown-item>
                        <el-dropdown-item command="edit">编辑名称</el-dropdown-item>
                        <el-dropdown-item command="up">上移</el-dropdown-item>
                        <el-dropdown-item command="down">下移</el-dropdown-item>
                        <el-dropdown-item command="delete" divided class="text-danger">删除</el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                </span>
              </span>
            </template>
          </el-tree>
        </el-scrollbar>
      </el-card>

      <!-- Right: Category Detail -->
      <div class="detail-panel">
        <el-card shadow="never" v-if="selectedNode" class="detail-card">
          <template #header>
            <div class="detail-header">
              <span class="title">分类详情</span>
              <el-tag size="small" effect="plain">{{ selectedNode.id }}</el-tag>
            </div>
          </template>
          
          <el-form label-position="top">
            <el-form-item label="分类名称">
              <el-input v-model="selectedNode.label" size="large" />
            </el-form-item>
            <el-form-item label="层级路径">
              <el-breadcrumb separator-icon="ArrowRight">
                <el-breadcrumb-item>讲义平台</el-breadcrumb-item>
                <el-breadcrumb-item v-for="p in nodePath" :key="p">{{ p }}</el-breadcrumb-item>
              </el-breadcrumb>
            </el-form-item>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-form-item label="排序序号">
                  <el-input-number v-model="selectedNode.sort" :min="1" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="讲义关联">
                  <div class="link-info">
                    <span class="count-val">{{ selectedNode.fileCount || 0 }} 份</span>
                    <el-button link type="primary">查看讲义列表</el-button>
                  </div>
                </el-form-item>
              </el-col>
            </el-row>
            <div class="form-actions mt-20">
              <el-button type="primary" size="large" style="width: 120px" @click="saveNode">保存修改</el-button>
              <el-button size="large" @click="handleAddSub">新增子分类</el-button>
              <el-button type="danger" plain size="large" @click="confirmDelete">删除分类</el-button>
            </div>
          </el-form>
          
          <div class="detail-tip mt-40">
            <el-alert 
              title="操作提示" 
              type="info" 
              show-icon 
              :closable="false"
              description="排序序号决定前端展示顺序，数值越小越靠前；若分类下仍有讲义或子分类，系统将阻止删除操作。"
            />
          </div>
        </el-card>

        <div v-else class="empty-panel">
          <el-empty description="请选择左侧分类以查看或编辑详情" :image-size="120">
            <template #image>
              <el-icon :size="80" color="#f0f2f5"><Folder /></el-icon>
            </template>
          </el-empty>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { 
  Plus, Delete, Refresh, Search, Folder, FolderOpened, 
  MoreFilled, ArrowRight 
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as CategoriesAPI from '@/api/categories'

const filterText = ref('')
const treeRef = ref<any>()
const selectedNode = ref<any>(null)
const nodePath = ref<string[]>([])
const isLoading = ref(false)

const categoryData = ref<any[]>([])

const defaultProps = {
  children: 'children',
  label: 'label'
}

onMounted(() => {
  fetchCategories()
})

async function fetchCategories() {
  try {
    isLoading.value = true
    const res = await CategoriesAPI.getCategories()
    categoryData.value = (res as any[]) || []
  } catch (error) {
    console.error('获取分类失败:', error)
  } finally {
    isLoading.value = false
  }
}

watch(filterText, (val) => {
  treeRef.value?.filter(val)
})

const filterNode = (value: string, data: any) => {
  if (!value) return true
  return data.label?.toLowerCase().includes(value.toLowerCase())
}

const handleNodeClick = (data: any, node: any) => {
  selectedNode.value = { ...data }
  const path: string[] = []
  let current = node
  while (current && current.label) {
    path.unshift(current.label)
    current = current.parent
  }
  nodePath.value = path
}

const handleCommand = async (cmd: string, data: any) => {
  if (cmd === 'delete') {
    confirmDelete(data)
  } else if (cmd === 'add') {
    handleAddSub(data)
  } else if (cmd === 'edit') {
    selectedNode.value = { ...data }
  } else {
    ElMessage.info(`执行操作: ${cmd}`)
  }
}

const confirmDelete = async (node?: any) => {
  const target = node || selectedNode.value
  if (!target) return
  
  if (target.children?.length > 0 || target.fileCount > 0) {
    ElMessageBox.alert('该分类下仍有子分类或讲义，请先清理后再试。', '无法删除', { type: 'error' })
    return
  }
  
  try {
    await ElMessageBox.confirm('确定要删除该分类吗？此操作不可逆。', '警告', { type: 'warning' })
    await CategoriesAPI.deleteCategory(target.id)
    ElMessage.success('删除成功')
    selectedNode.value = null
    fetchCategories()
  } catch (err) {}
}

const saveNode = async () => {
  if (!selectedNode.value) return
  try {
    await CategoriesAPI.updateCategory(selectedNode.value.id, {
      label: selectedNode.value.label,
      sort: selectedNode.value.sort
    })
    ElMessage.success('分类信息已保存')
    fetchCategories()
  } catch (err) {}
}

const handleAddRoot = async () => {
  const label = '新分类'
  try {
    await CategoriesAPI.createCategory({ label, sort: 99 })
    ElMessage.success('根分类创建成功')
    fetchCategories()
  } catch (err) {}
}

const handleAddSub = async (node?: any) => {
  const target = node || selectedNode.value
  if (!target) {
    ElMessage.warning('请先选择一个分类')
    return
  }
  const label = '新子分类'
  try {
    await CategoriesAPI.createCategory({ parentId: target.id, label, sort: 99 })
    ElMessage.success('子分类创建成功')
    fetchCategories()
  } catch (err) {}
}

const refreshTree = async () => {
  await fetchCategories()
  ElMessage.success('已刷新分类数据')
}
</script>

<style scoped>
.category-mgmt {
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

.page-title { margin: 0; font-size: 20px; font-weight: 600; }

.split-layout {
  flex: 1;
  display: flex;
  gap: 20px;
  overflow: hidden;
}

.tree-card {
  width: 380px;
  border-radius: 12px;
}

.tree-search { margin-bottom: 16px; }

.custom-tree-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  padding-right: 8px;
}

.node-label { display: flex; align-items: center; }
.node-meta { display: flex; align-items: center; gap: 12px; }
.node-meta .count { font-size: 12px; color: #bfbfbf; }
.more-icon { cursor: pointer; color: #909399; }
.more-icon:hover { color: #409EFF; }

.detail-panel { flex: 1; display: flex; flex-direction: column; }
.detail-card { border-radius: 12px; height: 100%; }

.detail-header { display: flex; align-items: center; gap: 12px; }
.detail-header .title { font-weight: bold; }

.link-info {
  display: flex;
  align-items: center;
  gap: 16px;
  background: #f8f9fb;
  padding: 0 12px;
  border-radius: 6px;
  height: 32px;
}
.count-val { font-weight: 600; color: #409EFF; }

.empty-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  border: 1px dashed #dcdfe6;
  border-radius: 12px;
}

.mr-6 { margin-right: 6px; }
.mt-20 { margin-top: 20px; }
.mt-40 { margin-top: 40px; }
.text-danger { color: #f5222d; }
</style>