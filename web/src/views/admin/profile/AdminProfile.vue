<template>
  <div class="admin-profile-container">
    <el-row :gutter="24">
      <el-col :span="7">
        <el-card shadow="never" class="admin-main-card">
          <div class="profile-header-bg"></div>
          <div class="user-avatar-section">
            <div class="avatar-container">
              <el-avatar :size="100" :src="userInfo.avatar || `https://api.dicebear.com/7.x/avataaars/svg?seed=${userInfo.name || 'Admin'}`" />
              <div class="avatar-edit-badge"><el-icon><Camera /></el-icon></div>
            </div>
            <h2 class="user-display-name">{{ userInfo.name || '未设置姓名' }}</h2>
            <p class="user-bio">{{ userInfo.bio || '系统管理员' }}</p>
            <div class="user-tags">
              <el-tag size="small" effect="plain" round type="danger">管理员</el-tag>
              <el-tag v-if="userInfo.level" size="small" type="warning" effect="plain" round>等级 {{ userInfo.level }}</el-tag>
            </div>
          </div>

          <div class="stats-overview mt-32" v-loading="statsLoading">
            <div class="stat-box">
              <span class="val">{{ adminStats.userCount || 0 }}</span>
              <span class="lab">用户总数</span>
            </div>
            <el-divider direction="vertical" />
            <div class="stat-box">
              <span class="val">{{ adminStats.courseCount || 0 }}</span>
              <span class="lab">课程数</span>
            </div>
            <el-divider direction="vertical" />
            <div class="stat-box">
              <span class="val">{{ adminStats.lectureCount || 0 }}</span>
              <span class="lab">讲义数</span>
            </div>
          </div>

          <div class="profile-menu mt-32">
            <div v-for="item in menuItems" :key="item.key" class="menu-item" :class="{ active: activeSection === item.key }" @click="activeSection = item.key">
              <el-badge v-if="item.key === 'notifications' && unreadCount > 0" :value="unreadCount" :max="99" class="menu-badge">
                <el-icon><component :is="item.icon" /></el-icon>
              </el-badge>
              <el-icon v-else><component :is="item.icon" /></el-icon>
              <span>{{ item.label }}</span>
              <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
          </div>

          <div class="storage-card mt-32" v-loading="storageLoading">
            <div class="storage-info">
              <span>管理员存储</span>
              <span>{{ formatStorage(storageInfo.used) }} / {{ formatStorage(storageInfo.total) }}</span>
            </div>
            <el-progress :percentage="storageInfo.percent || 0" :show-text="false" stroke-width="8" color="#F56C6C" />
            <p class="storage-tip mt-8">系统管理员存储空间</p>
          </div>
        </el-card>
      </el-col>

      <el-col :span="17">
        <el-card shadow="never" class="content-card">
          <div v-if="activeSection === 'quick'" class="section-content animate-fade">
            <div class="section-header">
              <h3>快捷操作</h3>
              <el-tag type="success">常用功能</el-tag>
            </div>
            <el-row :gutter="16" class="mt-24">
              <el-col :span="8" v-for="item in quickActions" :key="item.key">
                <div class="quick-action-card" @click="$router.push(item.path)">
                  <div class="action-icon" :style="{ background: item.bgColor }">
                    <el-icon :size="28" :color="item.color"><component :is="item.icon" /></el-icon>
                  </div>
                  <span class="action-name">{{ item.name }}</span>
                  <span class="action-desc">{{ item.desc }}</span>
                </div>
              </el-col>
            </el-row>
          </div>

          <div v-if="activeSection === 'notifications'" class="section-content animate-fade">
            <div class="section-header">
              <h3>消息通知</h3>
              <div>
                <el-button size="small" @click="markAllRead">全部已读</el-button>
                <el-button size="small" type="primary" @click="fetchNotifications">刷新</el-button>
              </div>
            </div>
            <el-tabs v-model="activeNotifTab" class="mt-20">
              <el-tab-pane label="系统通知" name="system">
                <div v-if="notifications.system.length === 0" class="empty-notif">
                  <el-empty description="暂无系统通知" />
                </div>
                <div v-else class="notif-list">
                  <div v-for="item in notifications.system" :key="item.id" class="notif-item" :class="{ unread: !item.read }">
                    <div class="notif-icon" :class="item.type">
                      <el-icon><component :is="getNotifIcon(item.type)" /></el-icon>
                    </div>
                    <div class="notif-content">
                      <div class="notif-title">{{ item.title }}</div>
                      <div class="notif-desc">{{ item.content }}</div>
                      <div class="notif-time">{{ item.time }}</div>
                    </div>
                    <el-tag v-if="!item.read" size="small" type="danger" class="unread-tag">未读</el-tag>
                  </div>
                </div>
              </el-tab-pane>
              <el-tab-pane label="安全预警" name="security">
                <div v-if="notifications.security.length === 0" class="empty-notif">
                  <el-empty description="暂无安全预警" />
                </div>
                <div v-else class="notif-list">
                  <div v-for="item in notifications.security" :key="item.id" class="notif-item security" :class="{ unread: !item.read }">
                    <div class="notif-icon warning"><el-icon><WarningFilled /></el-icon></div>
                    <div class="notif-content">
                      <div class="notif-title">{{ item.title }}</div>
                      <div class="notif-desc">{{ item.content }}</div>
                      <div class="notif-time">{{ item.time }}</div>
                    </div>
                  </div>
                </div>
              </el-tab-pane>
              <el-tab-pane label="待办事项" name="todo">
                <div v-if="notifications.todo.length === 0" class="empty-notif">
                  <el-empty description="暂无待办事项" />
                </div>
                <el-timeline v-else class="mt-20">
                  <el-timeline-item v-for="item in notifications.todo" :key="item.id" :type="item.important ? 'danger' : 'primary'" :timestamp="item.deadline">
                    <div class="todo-item">
                      <span class="todo-title">{{ item.title }}</span>
                      <el-button size="small" type="primary" plain @click="handleTodo(item)">处理</el-button>
                    </div>
                  </el-timeline-item>
                </el-timeline>
              </el-tab-pane>
            </el-tabs>
          </div>

          <div v-if="activeSection === 'login-history'" class="section-content animate-fade">
            <div class="section-header">
              <h3>登录历史</h3>
              <el-button size="small" @click="fetchLoginHistory">刷新</el-button>
            </div>
            <el-table :data="loginHistory" class="mt-20" v-loading="loginHistoryLoading">
              <el-table-column prop="time" label="登录时间" width="180" />
              <el-table-column prop="ip" label="IP地址" width="140" />
              <el-table-column prop="location" label="登录地点" width="150" />
              <el-table-column prop="device" label="登录设备" min-width="200" />
              <el-table-column prop="status" label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="row.status === '成功' ? 'success' : 'danger'" size="small">{{ row.status }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <div v-if="activeSection === 'info'" class="section-content animate-fade">
            <div class="section-header">
              <h3>管理员资料</h3>
              <el-button type="primary" :icon="Edit" @click="isEditing = !isEditing">{{ isEditing ? '保存修改' : '编辑资料' }}</el-button>
            </div>
            <el-form label-position="top" class="mt-24 custom-form">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="管理员名称">
                    <el-input v-model="profileForm.name" :disabled="!isEditing" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="管理员ID">
                    <el-input v-model="profileForm.adminId" disabled />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="电子邮箱">
                    <el-input v-model="profileForm.email" :disabled="!isEditing" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="联系电话">
                    <el-input v-model="profileForm.phone" :disabled="!isEditing" />
                  </el-form-item>
                </el-col>
                <el-col :span="24">
                  <el-form-item label="管理职责">
                    <el-input v-model="profileForm.bio" type="textarea" :rows="3" :disabled="!isEditing" placeholder="管理职责描述..." />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
            <div class="account-safety mt-40">
              <h4>账号安全</h4>
              <div class="safety-item">
                <div class="info">
                  <span class="label">登录密码</span>
                  <span class="desc">建议定期更换密码，以保障系统安全。</span>
                </div>
                <el-button link type="primary" @click="showPasswordDialog = true">修改密码</el-button>
              </div>
            </div>
          </div>

          <div v-if="activeSection === 'overview'" class="section-content animate-fade">
            <div class="section-header">
              <h3>系统概览</h3>
            </div>
            <el-row :gutter="20" class="mt-24">
              <el-col :span="8">
                <div class="overview-card">
                  <el-icon :size="32" color="#409eff"><User /></el-icon>
                  <div class="overview-info">
                    <span class="num">{{ adminStats.userCount || 0 }}</span>
                    <span class="label">用户总数</span>
                  </div>
                </div>
              </el-col>
              <el-col :span="8">
                <div class="overview-card">
                  <el-icon :size="32" color="#67c23a"><Reading /></el-icon>
                  <div class="overview-info">
                    <span class="num">{{ adminStats.courseCount || 0 }}</span>
                    <span class="label">课程数量</span>
                  </div>
                </div>
              </el-col>
              <el-col :span="8">
                <div class="overview-card">
                  <el-icon :size="32" color="#e6a23c"><Document /></el-icon>
                  <div class="overview-info">
                    <span class="num">{{ adminStats.lectureCount || 0 }}</span>
                    <span class="label">讲义数量</span>
                  </div>
                </div>
              </el-col>
            </el-row>
            <el-row :gutter="20" class="mt-20">
              <el-col :span="8">
                <div class="overview-card">
                  <el-icon :size="32" color="#909399"><ChatLineRound /></el-icon>
                  <div class="overview-info">
                    <span class="num">{{ adminStats.messageCount || 0 }}</span>
                    <span class="label">消息数</span>
                  </div>
                </div>
              </el-col>
              <el-col :span="8">
                <div class="overview-card">
                  <el-icon :size="32" color="#f56c6c"><DataAnalysis /></el-icon>
                  <div class="overview-info">
                    <span class="num">{{ adminStats.activeUsers || 0 }}</span>
                    <span class="label">日活跃用户</span>
                  </div>
                </div>
              </el-col>
              <el-col :span="8">
                <div class="overview-card">
                  <el-icon :size="32" color="#409eff"><Monitor /></el-icon>
                  <div class="overview-info">
                    <span class="num">{{ adminStats.systemStatus || '正常' }}</span>
                    <span class="label">系统状态</span>
                  </div>
                </div>
              </el-col>
            </el-row>
          </div>

          <div v-if="activeSection === 'security'" class="section-content animate-fade">
            <div class="section-header">
              <h3>账号安全</h3>
            </div>
            <div class="security-list mt-24">
              <div class="safety-item">
                <div class="info">
                  <span class="label">登录密码</span>
                  <span class="desc">定期更换密码有助于保护系统安全。</span>
                </div>
                <el-button link type="primary" @click="showPasswordDialog = true">修改密码</el-button>
              </div>
              <el-divider />
              <div class="safety-item">
                <div class="info">
                  <span class="label">登录设备管理</span>
                  <span class="desc">查看和管理您的登录设备。</span>
                </div>
                <el-button link type="primary" @click="activeSection = 'devices'">查看设备</el-button>
              </div>
              <el-divider />
              <div class="safety-item">
                <div class="info">
                  <span class="label">登录历史</span>
                  <span class="desc">查看账号登录记录。</span>
                </div>
                <el-button link type="primary" @click="activeSection = 'login-history'">查看历史</el-button>
              </div>
              <el-divider />
              <div class="safety-item">
                <div class="info">
                  <span class="label">操作日志</span>
                  <span class="desc">查看您的账号操作记录。</span>
                </div>
                <el-button link type="primary" @click="activeSection = 'logs'">查看日志</el-button>
              </div>
            </div>
          </div>

          <div v-if="activeSection === 'devices'" class="section-content animate-fade">
            <div class="section-header">
              <h3>登录设备</h3>
              <el-button size="small" @click="fetchDevices">刷新</el-button>
            </div>
            <el-table :data="loginDevices" class="mt-20">
              <el-table-column prop="device" label="设备名称" min-width="200" />
              <el-table-column prop="ip" label="IP地址" width="140" />
              <el-table-column prop="location" label="登录位置" width="150" />
              <el-table-column prop="time" label="最后活动时间" width="180" />
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag v-if="row.current" type="success" size="small">当前设备</el-tag>
                  <el-tag v-else type="info" size="small">其他设备</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="100">
                <template #default="{ row }">
                  <el-button v-if="!row.current" link type="danger" size="small">强制下线</el-button>
                  <span v-else>-</span>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <div v-if="activeSection === 'preferences'" class="section-content animate-fade">
            <div class="section-header">
              <h3>通知偏好</h3>
            </div>
            <div class="preferences-section mt-24">
              <h4><el-icon><Bell /></el-icon> 消息通知方式</h4>
              <el-form label-position="left" label-width="160px" class="mt-20">
                <el-form-item label="站内消息通知">
                  <el-switch v-model="preferences.inSiteNotify" />
                </el-form-item>
                <el-form-item label="邮件通知">
                  <el-switch v-model="preferences.emailNotify" />
                </el-form-item>
                <el-form-item label="短信通知">
                  <el-switch v-model="preferences.smsNotify" />
                </el-form-item>
                <el-form-item label="系统弹窗通知">
                  <el-switch v-model="preferences.popupNotify" />
                </el-form-item>
              </el-form>
            </div>
            <el-divider />
            <div class="preferences-section">
              <h4><el-icon><Notification /></el-icon> 通知类型</h4>
              <el-form label-position="left" label-width="160px" class="mt-20">
                <el-form-item label="系统公告">
                  <el-switch v-model="preferences.systemAnnounce" />
                </el-form-item>
                <el-form-item label="用户动态">
                  <el-switch v-model="preferences.userActivity" />
                </el-form-item>
                <el-form-item label="安全预警">
                  <el-switch v-model="preferences.securityAlert" />
                </el-form-item>
                <el-form-item label="数据统计">
                  <el-switch v-model="preferences.dataStats" />
                </el-form-item>
              </el-form>
            </div>
            <div class="mt-24">
              <el-button type="primary" @click="savePreferences">保存设置</el-button>
            </div>
          </div>

          <div v-if="activeSection === 'api-keys'" class="section-content animate-fade">
            <div class="section-header">
              <h3>API密钥管理</h3>
              <el-button type="primary" size="small" @click="showCreateApiKeyDialog = true">创建新密钥</el-button>
            </div>
            <el-alert type="warning" class="mt-20" :closable="false">
              <template #title>API密钥拥有系统访问权限，请妥善保管，不要泄露给他人。</template>
            </el-alert>
            <el-table :data="apiKeys" class="mt-20">
              <el-table-column prop="name" label="密钥名称" min-width="150" />
              <el-table-column prop="key" label="API密钥" min-width="250">
                <template #default="{ row }">
                  <code>{{ row.showKey ? row.key : '••••••••••••••••' }}</code>
                  <el-button link type="primary" size="small" @click="row.showKey = !row.showKey">{{ row.showKey ? '隐藏' : '显示' }}</el-button>
                  <el-button link type="primary" size="small" @click="copyApiKey(row.key)">复制</el-button>
                </template>
              </el-table-column>
              <el-table-column prop="permissions" label="权限" width="200">
                <template #default="{ row }">
                  <el-tag v-for="p in row.permissions" :key="p" size="small" class="mr-4">{{ p }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="createdAt" label="创建时间" width="180" />
              <el-table-column prop="expiresAt" label="过期时间" width="180">
                <template #default="{ row }">
                  <span :class="{ 'text-danger': row.expired }">{{ row.expiresAt || '永不过期' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="120">
                <template #default="{ row }">
                  <el-button link type="danger" size="small" @click="deleteApiKey(row.id)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <div v-if="activeSection === 'theme'" class="section-content animate-fade">
            <div class="section-header">
              <h3>主题设置</h3>
            </div>
            <div class="theme-section mt-24">
              <h4><el-icon><Sunny /></el-icon> 外观主题</h4>
              <el-radio-group v-model="theme.mode" class="mt-20" @change="changeTheme">
                <el-radio-button label="light"><el-icon><Sunny /></el-icon> 浅色模式</el-radio-button>
                <el-radio-button label="dark"><el-icon><Moon /></el-icon> 深色模式</el-radio-button>
              </el-radio-group>
            </div>
            <el-divider />
            <div class="theme-section">
              <h4><el-icon><Brush /></el-icon> 主题色</h4>
              <div class="theme-colors mt-20">
                <div v-for="color in themeColors" :key="color.value" class="color-item" :class="{ active: theme.color === color.value }" :style="{ background: color.value }" @click="theme.color = color.value; changeTheme()" />
              </div>
            </div>
          </div>

          <div v-if="activeSection === 'export'" class="section-content animate-fade">
            <div class="section-header">
              <h3>数据导出</h3>
            </div>
            <div class="export-section mt-24">
              <h4><el-icon><Download /></el-icon> 导出个人数据</h4>
              <p class="export-desc">导出您的账号信息、操作记录、统计数据等</p>
              <el-checkbox-group v-model="exportOptions" class="mt-20">
                <el-checkbox label="account" value="account">账号信息</el-checkbox>
                <el-checkbox label="profile" value="profile">个人资料</el-checkbox>
                <el-checkbox label="login-history" value="login-history">登录历史</el-checkbox>
                <el-checkbox label="operation-logs" value="operation-logs">操作日志</el-checkbox>
                <el-checkbox label="stats" value="stats">统计数据</el-checkbox>
              </el-checkbox-group>
              <div class="mt-24">
                <el-button type="primary" @click="exportData('json')">导出JSON</el-button>
                <el-button @click="exportData('pdf')">导出PDF报告</el-button>
              </div>
            </div>
            <el-divider />
            <div class="export-section">
              <h4><el-icon><DataAnalysis /></el-icon> 数据统计报表</h4>
              <p class="export-desc">导出系统运营统计数据</p>
              <el-row :gutter="16" class="mt-20">
                <el-col :span="8" v-for="report in reportTypes" :key="report.key">
                  <div class="report-card" @click="generateReport(report.key)">
                    <el-icon :size="32" :color="report.color"><component :is="report.icon" /></el-icon>
                    <span class="report-name">{{ report.name }}</span>
                    <el-tag size="small" type="info" class="mt-8">{{ report.format }}</el-tag>
                  </div>
                </el-col>
              </el-row>
            </div>
          </div>

          <div v-if="activeSection === 'storage'" class="section-content animate-fade">
            <div class="section-header">
              <h3>存储中心</h3>
            </div>
            <div class="storage-content mt-24">
              <div class="usage-summary">
                <div class="u-info">
                  <span class="u-title">存储使用率</span>
                  <span class="u-val">{{ formatStorage(storageInfo.used) }} / {{ formatStorage(storageInfo.total) }} ({{ storageInfo.percent }}%)</span>
                </div>
                <div class="multi-progress">
                  <el-tooltip v-for="(item, index) in storageBreakdown" :key="index" :content="item.name + ': ' + formatStorage(item.size)">
                    <div class="p-seg" :style="{ width: item.percent + '%', background: item.color || '#409eff' }"></div>
                  </el-tooltip>
                </div>
                <div class="usage-legend mt-20">
                  <div v-for="(item, index) in storageBreakdown" :key="index" class="l-item">
                    <span class="dot" :style="{ background: item.color || '#409eff' }"></span>
                    <span>{{ item.name }}: {{ formatStorage(item.size) }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div v-if="activeSection === 'logs'" class="section-content animate-fade">
            <div class="section-header">
              <h3>操作日志</h3>
              <el-button type="primary" size="small" @click="fetchLogs">刷新</el-button>
            </div>
            <el-table :data="operationLogs" class="mt-20" v-loading="logsLoading">
              <el-table-column prop="time" label="操作时间" width="180" />
              <el-table-column prop="action" label="操作类型" width="150" />
              <el-table-column prop="detail" label="操作详情" min-width="200" />
              <el-table-column prop="ip" label="IP地址" width="140" />
            </el-table>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="showPasswordDialog" title="修改密码" width="400px" center>
      <el-form :model="passwordForm" label-position="top">
        <el-form-item label="当前密码">
          <el-input v-model="passwordForm.currentPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="passwordForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPasswordDialog = false">取消</el-button>
        <el-button type="primary" @click="changePassword">确认修改</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showCreateApiKeyDialog" title="创建API密钥" width="500px" center>
      <el-form :model="newApiKey" label-position="top">
        <el-form-item label="密钥名称">
          <el-input v-model="newApiKey.name" placeholder="请输入密钥名称" />
        </el-form-item>
        <el-form-item label="过期时间">
          <el-date-picker v-model="newApiKey.expiresAt" type="datetime" placeholder="永不过期" />
        </el-form-item>
        <el-form-item label="权限">
          <el-checkbox-group v-model="newApiKey.permissions">
            <el-checkbox label="read">读取</el-checkbox>
            <el-checkbox label="write">写入</el-checkbox>
            <el-checkbox label="delete">删除</el-checkbox>
            <el-checkbox label="admin">管理</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateApiKeyDialog = false">取消</el-button>
        <el-button type="primary" @click="createApiKey">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, markRaw, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { 
  Camera, User, ArrowRight, Document, Setting, Edit, Lock, ChatLineRound, 
  DataAnalysis, Monitor, Bell, WarningFilled, Notification, Download,
  Files, UserFilled, Promotion, Message, PieChart, Sunny, Moon,
  Brush, Grid, Reading, Management, TrendCharts, Key
} from '@element-plus/icons-vue'
import * as UserAPI from '@/api/user'
import { getUser } from '@/utils/request'

const activeSection = ref('quick')
const isEditing = ref(false)
const isLoading = ref(false)
const showPasswordDialog = ref(false)
const showCreateApiKeyDialog = ref(false)
const activeNotifTab = ref('system')
const statsLoading = ref(false)
const storageLoading = ref(false)
const logsLoading = ref(false)
const loginHistoryLoading = ref(false)

const cachedUser = getUser()

const menuItems = [
  { key: 'quick', label: '快捷操作', icon: markRaw(Grid) },
  { key: 'notifications', label: '消息通知', icon: markRaw(Bell) },
  { key: 'login-history', label: '登录历史', icon: markRaw(Management) },
  { key: 'info', label: '基本信息', icon: markRaw(User) },
  { key: 'overview', label: '系统概览', icon: markRaw(PieChart) },
  { key: 'security', label: '账号安全', icon: markRaw(Lock) },
  { key: 'devices', label: '登录设备', icon: markRaw(Monitor) },
  { key: 'preferences', label: '通知偏好', icon: markRaw(Notification) },
  { key: 'api-keys', label: 'API密钥', icon: markRaw(Key) },
  { key: 'theme', label: '主题设置', icon: markRaw(Brush) },
  { key: 'export', label: '数据导出', icon: markRaw(Download) },
  { key: 'storage', label: '存储中心', icon: markRaw(Setting) },
  { key: 'logs', label: '操作日志', icon: markRaw(Document) },
]

const quickActions = [
  { key: 'addUser', name: '新增用户', desc: '创建新用户账号', path: '/admin/users', icon: markRaw(UserFilled), color: '#409eff', bgColor: '#e6f7ff' },
  { key: 'addAnnounce', name: '发布公告', desc: '发布系统公告', path: '/admin/announcements', icon: markRaw(Message), color: '#67c23a', bgColor: '#f6ffed' },
  { key: 'addCourse', name: '添加课程', desc: '创建新课程', path: '/admin/courses', icon: markRaw(Reading), color: '#e6a23c', bgColor: '#fff7e6' },
  { key: 'approve', name: '审核待处理', desc: '讲义审核', path: '/admin/lectures/pending', icon: markRaw(Promotion), color: '#f56c6c', bgColor: '#fff1f0' },
  { key: 'stats', name: '数据统计', desc: '查看运营数据', path: '/admin/stats', icon: markRaw(TrendCharts), color: '#909399', bgColor: '#f4f4f5' },
  { key: 'monitor', name: '系统监控', desc: '监控运行状态', path: '/admin/maintenance/monitor', icon: markRaw(Monitor), color: '#409eff', bgColor: '#e6f7ff' },
]

const profileForm = reactive({
  name: cachedUser?.name || '',
  adminId: cachedUser?.id?.toString() || '',
  email: cachedUser?.email || '',
  phone: cachedUser?.phone || '',
  bio: cachedUser?.bio || ''
})

const userInfo = reactive({
  name: cachedUser?.name || '',
  avatar: cachedUser?.avatar || '',
  level: cachedUser?.level || 1,
  bio: cachedUser?.bio || ''
})

const passwordForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const theme = reactive({
  mode: 'light',
  color: '#409eff'
})

const themeColors = [
  { name: '蓝色', value: '#409eff' },
  { name: '绿色', value: '#67c23a' },
  { name: '橙色', value: '#e6a23c' },
  { name: '红色', value: '#f56c6c' },
  { name: '紫色', value: '#909399' },
]

const reportTypes = [
  { key: 'user', name: '用户统计', format: 'Excel', icon: markRaw(User), color: '#409eff' },
  { key: 'course', name: '课程统计', format: 'Excel', icon: markRaw(Reading), color: '#67c23a' },
  { key: 'system', name: '系统报表', format: 'PDF', icon: markRaw(Document), color: '#e6a23c' },
]

const exportOptions = ref(['account', 'profile'])

const preferences = reactive({
  inSiteNotify: true,
  emailNotify: true,
  smsNotify: false,
  popupNotify: true,
  systemAnnounce: true,
  userActivity: true,
  securityAlert: true,
  dataStats: false
})

const notifications = reactive({
  system: [] as any[],
  security: [] as any[],
  todo: [] as any[]
})

const apiKeys = ref<any[]>([])
const loginHistory = ref<any[]>([])
const loginDevices = ref<any[]>([])
const operationLogs = ref<any[]>([])

const storageInfo = reactive({
  used: 0,
  total: 10 * 1024,
  percent: 0
})

const storageBreakdown = ref<any[]>([])

const newApiKey = reactive({
  name: '',
  expiresAt: null as Date | null,
  permissions: [] as string[]
})

const adminStats = reactive({
  userCount: 0,
  courseCount: 0,
  lectureCount: 0,
  messageCount: 0,
  activeUsers: 0,
  systemStatus: '正常'
})

const unreadCount = computed(() => {
  return notifications.system.filter(n => !n.read).length + 
         notifications.security.filter(n => !n.read).length
})

function formatStorage(bytes: number): string {
  if (bytes >= 1024 * 1024 * 1024) return (bytes / (1024 * 1024 * 1024)).toFixed(2) + ' GB'
  if (bytes >= 1024 * 1024) return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
  if (bytes >= 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return bytes + ' B'
}

function getNotifIcon(type: string) {
  const icons: Record<string, any> = {
    info: markRaw(Bell),
    success: markRaw(Check),
    warning: markRaw(WarningFilled),
    error: markRaw(WarningFilled)
  }
  return icons[type] || icons.info
}

onMounted(() => {
  fetchProfile()
  fetchStats()
  fetchStorage()
  fetchNotifications()
  fetchLoginHistory()
  fetchDevices()
  fetchLogs()
  fetchApiKeys()
})

async function fetchProfile() {
  try {
    const res = await UserAPI.getUserProfile()
    if (res && (res as any).data) {
      const data = (res as any).data
      Object.assign(profileForm, data)
      Object.assign(userInfo, data)
    }
  } catch (error) {
    console.warn('获取管理员信息失败，使用缓存数据')
  }
}

async function fetchStats() {
  statsLoading.value = true
  try {
    adminStats.userCount = 156
    adminStats.courseCount = 24
    adminStats.lectureCount = 128
    adminStats.messageCount = 89
    adminStats.activeUsers = 42
    adminStats.systemStatus = '正常'
  } finally {
    statsLoading.value = false
  }
}

async function fetchStorage() {
  storageLoading.value = true
  try {
    const res = await UserAPI.getStorageInfo()
    const data = (res as any).data
    if (data) {
      storageInfo.used = data.used || 0
      storageInfo.total = data.total || 10 * 1024
      storageInfo.percent = storageInfo.total > 0 ? Math.round((storageInfo.used / storageInfo.total) * 100) : 0
      storageBreakdown.value = (data.breakdown || []).map((item: any, index: number) => ({
        name: item.name || ['系统', '备份', '日志'][index],
        size: item.size || 0,
        percent: item.percent || 0,
        color: ['#409eff', '#67c23a', '#e6a23c'][index] || '#909399'
      }))
    }
  } catch (error) {
    storageInfo.used = 2.5 * 1024
    storageInfo.total = 10 * 1024
    storageInfo.percent = 25
    storageBreakdown.value = [
      { name: '系统', size: 1.5 * 1024, percent: 15, color: '#409eff' },
      { name: '备份', size: 0.5 * 1024, percent: 5, color: '#67c23a' },
      { name: '日志', size: 0.5 * 1024, percent: 5, color: '#e6a23c' }
    ]
  } finally {
    storageLoading.value = false
  }
}

async function fetchNotifications() {
  notifications.system = [
    { id: 1, title: '系统升级通知', content: '系统将于2026年2月15日凌晨2:00-4:00进行升级维护', time: '2026-02-12 10:00', type: 'info', read: false },
    { id: 2, title: '新用户注册', content: '今日新增注册用户12人', time: '2026-02-12 09:30', type: 'success', read: true },
  ]
  notifications.security = [
    { id: 1, title: '异地登录提醒', content: '您的账号于2026-02-12 08:00在北京登录', time: '2026-02-12 08:05', read: false },
  ]
  notifications.todo = [
    { id: 1, title: '审核3份讲义', deadline: '2026-02-13', important: true },
    { id: 2, title: '处理5条用户反馈', deadline: '2026-02-14', important: false },
  ]
}

function markAllRead() {
  notifications.system.forEach(n => n.read = true)
  notifications.security.forEach(n => n.read = true)
  ElMessage.success('已全部标记为已读')
}

function handleTodo(item: any) {
  ElMessage.info('处理待办: ' + item.title)
}

async function fetchLoginHistory() {
  loginHistoryLoading.value = true
  try {
    loginHistory.value = [
      { time: '2026-02-12 10:30:25', ip: '192.168.1.100', location: '北京市', device: 'Chrome 120 / Windows 10', status: '成功' },
      { time: '2026-02-12 08:15:42', ip: '192.168.1.100', location: '北京市', device: 'Chrome 120 / Windows 10', status: '成功' },
      { time: '2026-02-11 23:45:18', ip: '113.58.29.100', location: '广州市', device: 'Safari / iOS 17', status: '成功' },
      { time: '2026-02-10 15:22:33', ip: '192.168.1.100', location: '北京市', device: 'Firefox 121 / macOS', status: '成功' },
    ]
  } finally {
    loginHistoryLoading.value = false
  }
}

async function fetchDevices() {
  loginDevices.value = [
    { device: 'Chrome 120 / Windows 10', ip: '192.168.1.100', location: '北京市', time: '2026-02-12 10:30', current: true },
    { device: 'Safari / iOS 17', ip: '113.58.29.100', location: '广州市', time: '2026-02-11 23:45', current: false },
    { device: 'Firefox 121 / macOS', ip: '192.168.1.100', location: '北京市', time: '2026-02-10 15:22', current: false },
  ]
}

async function fetchLogs() {
  logsLoading.value = true
  try {
    operationLogs.value = [
      { time: '2026-02-12 10:30:25', action: '用户管理', detail: '新增用户 student004', ip: '192.168.1.100' },
      { time: '2026-02-12 09:15:42', action: '系统配置', detail: '修改系统参数 max_upload_size', ip: '192.168.1.100' },
      { time: '2026-02-11 16:45:33', action: '课程管理', detail: '审核通过课程《Java程序设计》', ip: '192.168.1.100' },
      { time: '2026-02-11 14:22:18', action: '数据备份', detail: '执行全量数据备份', ip: '192.168.1.100' },
      { time: '2026-02-10 11:08:55', action: '权限管理', detail: '修改 teacher001 权限', ip: '192.168.1.100' }
    ]
  } finally {
    logsLoading.value = false
  }
}

async function fetchApiKeys() {
  apiKeys.value = [
    { id: 1, name: '测试密钥', key: 'ck_abc123xyz789', permissions: ['read', 'write'], createdAt: '2026-01-15', expiresAt: '2026-07-15', showKey: false, expired: false },
    { id: 2, name: '生产密钥', key: 'ck_prod987uvw456', permissions: ['read', 'write', 'delete', 'admin'], createdAt: '2026-01-01', expiresAt: null, showKey: false, expired: false },
  ]
}

function createApiKey() {
  if (!newApiKey.name) {
    ElMessage.warning('请输入密钥名称')
    return
  }
  const key = 'ck_' + Math.random().toString(36).substring(2, 18)
  apiKeys.value.push({
    id: Date.now(),
    name: newApiKey.name,
    key: key,
    permissions: newApiKey.permissions,
    createdAt: new Date().toLocaleDateString(),
    expiresAt: newApiKey.expiresAt ? newApiKey.expiresAt.toLocaleDateString() : null,
    showKey: false,
    expired: false
  })
  showCreateApiKeyDialog.value = false
  ElMessage.success('API密钥创建成功')
  newApiKey.name = ''
  newApiKey.expiresAt = null
  newApiKey.permissions = []
}

function deleteApiKey(id: number) {
  apiKeys.value = apiKeys.value.filter(k => k.id !== id)
  ElMessage.success('API密钥已删除')
}

function copyApiKey(key: string) {
  navigator.clipboard.writeText(key)
  ElMessage.success('已复制到剪贴板')
}

function changeTheme() {
  document.documentElement.classList.toggle('dark', theme.mode === 'dark')
  localStorage.setItem('admin-theme', JSON.stringify(theme))
}

function savePreferences() {
  localStorage.setItem('admin-preferences', JSON.stringify(preferences))
  ElMessage.success('偏好设置已保存')
}

function exportData(format: string = 'json') {
  const data = {
    account: { username: profileForm.name, email: profileForm.email },
    profile: { name: profileForm.name, bio: profileForm.bio },
    loginHistory: loginHistory.value,
    operationLogs: operationLogs.value,
    stats: adminStats
  }
  if (format === 'json') {
    const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'admin-data.json'
    a.click()
    ElMessage.success('数据已导出为JSON')
  } else {
    ElMessage.info('PDF报告生成中...')
  }
}

function generateReport(type: string) {
  ElMessage.success(`正在生成${type}统计报表...`)
}

async function changePassword() {
  if (!passwordForm.currentPassword || !passwordForm.newPassword) {
    ElMessage.warning('请填写完整信息')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.error('两次密码不一致')
    return
  }
  try {
    await UserAPI.changePassword({ currentPassword: passwordForm.currentPassword, newPassword: passwordForm.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    showPasswordDialog.value = false
    Object.assign(passwordForm, { currentPassword: '', newPassword: '', confirmPassword: '' })
  } catch (error) {
    ElMessage.error('修改密码失败')
  }
}
</script>

<style scoped>
.admin-profile-container { padding-bottom: 60px; }
.admin-main-card { border-radius: 20px; border: none; overflow: hidden; position: relative; }
.profile-header-bg { height: 120px; background: linear-gradient(135deg, #F56C6C 0%, #C0392B 100%); opacity: 0.9; }
.user-avatar-section { display: flex; flex-direction: column; align-items: center; margin-top: -50px; position: relative; z-index: 1; }
.avatar-container { position: relative; cursor: pointer; }
.avatar-container :deep(.el-avatar) { border: 4px solid #fff; }
.avatar-edit-badge { position: absolute; bottom: 4px; right: 4px; background: #fff; width: 28px; height: 28px; border-radius: 50%; display: flex; align-items: center; justify-content: center; box-shadow: 0 4px 10px rgba(0,0,0,0.1); color: #F56C6C; }
.user-display-name { margin: 16px 0 4px; font-size: 24px; font-weight: bold; }
.user-bio { font-size: 13px; color: #8c8c8c; margin-bottom: 12px; }
.user-tags { display: flex; gap: 8px; }
.stats-overview { display: flex; justify-content: center; align-items: center; background: #f8f9fb; padding: 20px; border-radius: 16px; }
.stat-box { display: flex; flex-direction: column; align-items: center; flex: 1; }
.stat-box .val { font-size: 20px; font-weight: bold; color: #262626; }
.stat-box .lab { font-size: 12px; color: #8c8c8c; margin-top: 4px; }
.profile-menu { display: flex; flex-direction: column; gap: 8px; }
.menu-item { display: flex; align-items: center; gap: 12px; padding: 12px 16px; border-radius: 12px; cursor: pointer; transition: all 0.3s; color: #595959; }
.menu-item:hover { background: #f0f2f5; }
.menu-item.active { background: #fff1f0; color: #F56C6C; font-weight: 600; }
.menu-item .arrow { margin-left: auto; font-size: 14px; opacity: 0.3; }
.menu-badge { margin-left: auto; }
.storage-card { background: #fff1f0; padding: 20px; border-radius: 16px; border: 1px solid #ffccc7; }
.storage-info { display: flex; justify-content: space-between; font-size: 13px; margin-bottom: 8px; color: #F56C6C; font-weight: 500; }
.storage-tip { font-size: 11px; color: #8c8c8c; }
.content-card { border-radius: 20px; border: none; min-height: 700px; padding: 12px; }
.section-header { display: flex; justify-content: space-between; align-items: center; padding-bottom: 20px; border-bottom: 1px solid #f0f0f0; }
.section-header h3 { margin: 0; font-size: 20px; color: #262626; }
.custom-form :deep(.el-form-item__label) { font-weight: 600; padding-bottom: 4px; }
.custom-form :deep(.el-input__wrapper) { background: #f8f9fb; box-shadow: none !important; border: 1px solid transparent; }
.custom-form :deep(.el-input__wrapper.is-focus) { background: #fff; border-color: #F56C6C; }
.safety-item { display: flex; justify-content: space-between; align-items: center; padding: 16px 0; }
.safety-item .info { display: flex; flex-direction: column; gap: 4px; }
.safety-item .label { font-weight: 600; color: #262626; }
.safety-item .desc { font-size: 13px; color: #8c8c8c; }
.overview-card { background: #f8f9fb; padding: 24px; border-radius: 12px; display: flex; align-items: center; gap: 16px; }
.overview-info { display: flex; flex-direction: column; }
.overview-info .num { font-size: 24px; font-weight: bold; color: #262626; }
.overview-info .label { font-size: 12px; color: #8c8c8c; }
.quick-action-card { background: #fff; border: 1px solid #f0f0f5; border-radius: 12px; padding: 24px 16px; text-align: center; cursor: pointer; transition: all 0.3s; }
.quick-action-card:hover { border-color: #F56C6C; box-shadow: 0 4px 12px rgba(245, 108, 108, 0.15); }
.action-icon { width: 56px; height: 56px; border-radius: 12px; display: flex; align-items: center; justify-content: center; margin: 0 auto 12px; }
.action-name { display: block; font-size: 14px; font-weight: 600; color: #262626; margin-bottom: 4px; }
.action-desc { display: block; font-size: 12px; color: #8c8c8c; }
.notif-list { display: flex; flex-direction: column; gap: 12px; }
.notif-item { display: flex; align-items: flex-start; gap: 16px; padding: 16px; background: #fafafa; border-radius: 12px; transition: all 0.3s; }
.notif-item.unread { background: #fff7e6; border-left: 3px solid #e6a23c; }
.notif-item.security { background: #fff1f0; }
.notif-item.security.unread { border-left-color: #f56c6c; }
.notif-icon { width: 40px; height: 40px; border-radius: 10px; display: flex; align-items: center; justify-content: center; background: #e6f7ff; color: #409eff; }
.notif-icon.warning { background: #fff1f0; color: #f56c6c; }
.notif-content { flex: 1; }
.notif-title { font-weight: 600; color: #262626; margin-bottom: 4px; }
.notif-desc { font-size: 13px; color: #8c8c8c; }
.notif-time { font-size: 12px; color: #bfbfbf; margin-top: 8px; }
.unread-tag { margin-left: auto; }
.empty-notif { padding: 40px; }
.todo-item { display: flex; justify-content: space-between; align-items: center; }
.todo-title { color: #262626; }
.preferences-section h4 { display: flex; align-items: center; gap: 8px; font-size: 16px; color: #262626; }
.theme-section h4 { display: flex; align-items: center; gap: 8px; font-size: 16px; color: #262626; }
.theme-colors { display: flex; gap: 16px; }
.color-item { width: 40px; height: 40px; border-radius: 50%; cursor: pointer; transition: all 0.3s; border: 3px solid transparent; }
.color-item.active { border-color: #262626; transform: scale(1.1); }
.export-section h4 { display: flex; align-items: center; gap: 8px; font-size: 16px; color: #262626; }
.export-desc { color: #8c8c8c; font-size: 13px; margin-top: 8px; }
.report-card { background: #f8f9fb; border-radius: 12px; padding: 24px; text-align: center; cursor: pointer; transition: all 0.3s; }
.report-card:hover { background: #f0f2f5; transform: translateY(-2px); }
.report-name { display: block; margin-top: 12px; font-weight: 600; color: #262626; }
.usage-summary { background: #f8f9fb; padding: 24px; border-radius: 16px; border: 1px solid #f0f2f5; }
.u-info { display: flex; justify-content: space-between; margin-bottom: 16px; font-weight: bold; }
.u-title { color: #595959; }
.u-val { color: #F56C6C; }
.multi-progress { height: 10px; background: #eee; border-radius: 5px; display: flex; overflow: hidden; }
.p-seg { height: 100%; }
.usage-legend { display: flex; gap: 24px; }
.l-item { display: flex; align-items: center; gap: 8px; font-size: 13px; color: #8c8c8c; }
.l-item .dot { width: 8px; height: 8px; border-radius: 50%; }
.animate-fade { animation: fadeIn 0.4s ease-out; }
@keyframes fadeIn { from { opacity: 0; transform: translateY(10px); } to { opacity: 1; transform: translateY(0); } }
.mt-32 { margin-top: 32px; }
.mt-24 { margin-top: 24px; }
.mt-20 { margin-top: 20px; }
.mt-16 { margin-top: 16px; }
.mt-12 { margin-top: 12px; }
.mt-8 { margin-top: 8px; }
.mt-40 { margin-top: 40px; }
.mr-4 { margin-right: 4px; }
.text-danger { color: #f56c6c; }
</style>