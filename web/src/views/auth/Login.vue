<template>
  <div class="login-container">
    <!-- Decorative background elements -->
    <div class="bg-decoration">
      <div class="circle circle-1"></div>
      <div class="circle circle-2"></div>
      <div class="circle circle-3"></div>
    </div>

    <div class="login-card-wrapper">
      <div class="login-visual">
        <div class="visual-content">
          <el-icon :size="64" color="#fff"><Cloudy /></el-icon>
          <h2 class="visual-title">云讲义平台 · 数字化学习领航者</h2>
          <p class="visual-desc">一站式数字化讲义闭环管理，实现讲义云端共享与高效协作。</p>
          <div class="feature-list">
            <div class="feature-item"><el-icon><CircleCheck /></el-icon> 云端实时同步</div>
            <div class="feature-item"><el-icon><CircleCheck /></el-icon> 智能笔记批注</div>
            <div class="feature-item"><el-icon><CircleCheck /></el-icon> 教学资源共享</div>
          </div>
        </div>
      </div>

      <div class="login-card">
        <div class="login-header">
          <h1 class="platform-title">欢迎登录</h1>
          <p class="platform-desc">请选择身份并输入账号密码进入系统</p>
        </div>

        <div class="role-selector">
          <div 
            v-for="role in roles" 
            :key="role.key" 
            class="role-item" 
            :class="{ active: selectedRole === role.key }"
            @click="selectedRole = role.key"
          >
            <div class="role-icon-box" :style="{ color: role.color }">
              <el-icon :size="20"><component :is="role.icon" /></el-icon>
            </div>
            <span class="role-label">{{ role.name }}</span>
          </div>
        </div>

        <div class="login-form">
          <el-form :model="loginForm" label-position="top">
            <el-form-item label="登录账号">
              <el-input 
                v-model="loginForm.username" 
                placeholder="用户名 / 手机号" 
                :prefix-icon="User"
                class="custom-input"
              />
            </el-form-item>
            <el-form-item label="登录密码">
              <el-input 
                v-model="loginForm.password" 
                type="password" 
                placeholder="请输入您的密码" 
                :prefix-icon="Lock" 
                show-password
                class="custom-input"
              />
            </el-form-item>
            
            <div class="form-footer-ops">
              <el-checkbox v-model="rememberMe">记住我的选择</el-checkbox>
              <el-button link type="primary">忘记密码？</el-button>
            </div>

            <el-button type="primary" class="login-submit-btn" @click="handleLogin" :loading="loading">
              登录系统
            </el-button>
          </el-form>
        </div>

        <div class="login-card-footer">
          <span>还没有账号？</span>
          <el-button link type="primary" @click="$router.push('/register')">立即注册</el-button>
          <div class="third-party">
            <el-button circle :icon="ChatRound" />
            <el-button circle :icon="Message" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, markRaw } from 'vue'
import { useRouter } from 'vue-router'
import { 
  Cloudy, User, Lock, Avatar, Reading, Setting, 
  CircleCheck, ChatRound, Message 
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { login } from '../../api/auth'

const router = useRouter()
const selectedRole = ref('student')
const loading = ref(false)
const rememberMe = ref(true)

const loginForm = reactive({
  username: '',
  password: ''
})

const roles = [
  { key: 'student', name: '学生', icon: markRaw(Reading), color: '#67C23A' },
  { key: 'teacher', name: '教师', icon: markRaw(Avatar), color: '#409EFF' },
  { key: 'admin', name: '管理员', icon: markRaw(Setting), color: '#F56C6C' }
]

const handleLogin = async () => {
  if (!loginForm.username || !loginForm.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  
  loading.value = true
  try {
    const res: any = await login({
      username: loginForm.username,
      password: loginForm.password,
      role: selectedRole.value
    })
    
    localStorage.setItem('token', res.token)
    localStorage.setItem('role', res.user.role)
    localStorage.setItem('user', JSON.stringify(res.user))
    
    ElMessage.success(`登录成功，欢迎 ${res.user.name}！`)
    
    const targetRole = res.user.role
    
    setTimeout(() => {
      if (targetRole === 'admin') {
        router.push('/admin')
      } else if (targetRole === 'teacher') {
        router.push('/teacher')
      } else {
        router.push('/student')
      }
    }, 500)
    
  } catch (error: any) {
    ElMessage.error(error.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
@import '@/assets/auth.css';
</style>