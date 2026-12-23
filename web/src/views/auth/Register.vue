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
          <h2 class="visual-title">加入云讲义 · 开启数字化研习</h2>
          <p class="visual-desc">一站式数字化讲义闭环管理，让知识在云端自由流动。</p>
          <div class="feature-list">
            <div class="feature-item"><el-icon><CircleCheck /></el-icon> 跨端查阅讲义</div>
            <div class="feature-item"><el-icon><CircleCheck /></el-icon> 沉浸式云备注</div>
            <div class="feature-item"><el-icon><CircleCheck /></el-icon> 学术社区互动</div>
          </div>
        </div>
      </div>

      <div class="login-card">
        <div class="login-header">
          <h1 class="platform-title">账号注册</h1>
          <p class="platform-desc">请填写以下信息完成平台账号注册</p>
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
          <el-form :model="registerForm" :rules="rules" ref="registerFormRef" label-position="top">
            <el-form-item label="登录账号" prop="username">
              <el-input 
                v-model="registerForm.username" 
                placeholder="请输入学号/教工号" 
                :prefix-icon="User"
                class="custom-input"
              />
            </el-form-item>
            <el-form-item label="真实姓名" prop="name">
              <el-input 
                v-model="registerForm.name" 
                placeholder="请输入您的真实姓名" 
                :prefix-icon="Edit"
                class="custom-input"
              />
            </el-form-item>
            <el-form-item label="设置密码" prop="password">
              <el-input 
                v-model="registerForm.password" 
                type="password" 
                placeholder="请输入密码" 
                :prefix-icon="Lock" 
                show-password
                class="custom-input"
              />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input 
                v-model="registerForm.confirmPassword" 
                type="password" 
                placeholder="请再次输入密码" 
                :prefix-icon="Lock" 
                show-password
                class="custom-input"
              />
            </el-form-item>
            
            <el-button type="primary" class="login-submit-btn" @click="handleRegister" :loading="loading">
              立即注册
            </el-button>
          </el-form>
        </div>

        <div class="login-card-footer">
          <span>已有账号？</span>
          <el-button link type="primary" @click="$router.push('/')">返回登录</el-button>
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
  CircleCheck, Edit
} from '@element-plus/icons-vue'
import { ElMessage, type FormInstance } from 'element-plus'
import { register } from '../../api/auth'

const router = useRouter()
const registerFormRef = ref<FormInstance>()
const selectedRole = ref('student')
const loading = ref(false)

const registerForm = reactive({
  username: '',
  name: '',
  password: '',
  confirmPassword: ''
})

const roles = [
  { key: 'student', name: '学生', icon: markRaw(Reading), color: '#67C23A' },
  { key: 'teacher', name: '教师', icon: markRaw(Avatar), color: '#409EFF' }
]

const validatePass = (rule: any, value: any, callback: any) => {
  if (value === '') {
    callback(new Error('请再次输入密码'))
  } else if (value !== registerForm.password) {
    callback(new Error('两次输入密码不一致!'))
  } else {
    callback()
  }
}

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  confirmPassword: [{ validator: validatePass, trigger: 'blur' }]
}

const handleRegister = async () => {
  if (!registerFormRef.value) return
  
  await registerFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await register({
          username: registerForm.username,
          name: registerForm.name,
          password: registerForm.password,
          role: selectedRole.value
        })
        ElMessage.success('注册成功，请登录')
        router.push('/')
      } catch (error: any) {
        console.error('注册失败:', error)
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
@import '@/assets/auth.css';

/* Override/Add specific styles if needed */
.login-card-footer {
  justify-content: center;
  gap: 8px;
}
</style>
