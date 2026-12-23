<template>
  <div class="student-contacts-youth">
    <div class="contacts-header-youth">
      <div class="header-content">
        <div class="header-tag">联系人管理</div>
        <h1>我的联系人</h1>
        <p>管理师生联系人，方便沟通交流</p>
      </div>
      <div class="header-actions">
        <el-input
          v-model="searchQuery"
          placeholder="搜索联系人..."
          :prefix-icon="Search"
          clearable
          class="search-input-youth"
        />
      </div>
    </div>

    <div class="contacts-tabs-youth">
      <div
        v-for="tab in tabs"
        :key="tab.id"
        class="tab-pill"
        :class="{ active: activeTab === tab.id }"
        @click="activeTab = tab.id"
      >
        <span class="tab-emoji">{{ tab.emoji }}</span>
        <span class="tab-label">{{ tab.label }}</span>
        <span class="tab-count" v-if="getTabCount(tab.id) > 0">{{ getTabCount(tab.id) }}</span>
      </div>
    </div>

    <div class="contacts-grid-youth" v-loading="isLoading">
      <transition-group name="fade-slide" tag="div" class="grid-wrap">
        <div
          v-for="person in filteredContacts"
          :key="person.id"
          class="contact-card-youth"
        >
          <div class="card-avatar">
            <el-avatar :size="64" :src="person.avatar || '/default-avatar.png'">
              {{ person.name?.charAt(0) }}
            </el-avatar>
          </div>
          <div class="card-info">
            <div class="contact-name">{{ person.name }}</div>
            <div class="contact-role" :class="person.role">
              {{ person.role === 'teacher' ? '👨‍🏫 导师' : '👨‍🎓 学友' }}
            </div>
            <div class="contact-meta" v-if="person.department || person.title">
              {{ person.department || person.title }}
            </div>
          </div>
          <div class="card-actions">
            <el-button
              type="primary"
              circle
              :icon="ChatDotRound"
              @click="handleSendMessage(person)"
              title="发送消息"
            />
            <el-button
              type="info"
              circle
              :icon="User"
              @click="handleViewProfile(person)"
              title="查看资料"
            />
          </div>
        </div>
      </transition-group>

      <div v-if="filteredContacts.length === 0" class="empty-state-youth">
        <div class="empty-icon">🌾</div>
        <p>暂无联系人</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, ChatDotRound, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as ContactsAPI from '@/api/contacts'

defineOptions({
  name: 'StudentContacts'
})

const router = useRouter()

interface Contact {
  id: string | number
  name: string
  avatar?: string
  role: 'teacher' | 'student'
  department?: string
  title?: string
  email?: string
}

const searchQuery = ref('')
const activeTab = ref('all')
const isLoading = ref(false)
const contacts = ref<Contact[]>([])

const tabs = [
  { id: 'all', emoji: '📋', label: '全部' },
  { id: 'teacher', emoji: '👨‍🏫', label: '导师' },
  { id: 'student', emoji: '👨‍🎓', label: '学友' }
]

const filteredContacts = computed(() => {
  let result = contacts.value

  // 角色筛选
  if (activeTab.value !== 'all') {
    result = result.filter(c => c.role === activeTab.value)
  }

  // 搜索筛选
  if (searchQuery.value.trim()) {
    const query = searchQuery.value.toLowerCase()
    result = result.filter(c =>
      c.name?.toLowerCase().includes(query) ||
      c.department?.toLowerCase().includes(query) ||
      c.title?.toLowerCase().includes(query)
    )
  }

  return result
})

function getTabCount(tabId: string): number {
  if (tabId === 'all') return contacts.value.length
  return contacts.value.filter(c => c.role === tabId).length
}

async function fetchContacts() {
  isLoading.value = true
  try {
    const res = await ContactsAPI.getContacts()
    contacts.value = Array.isArray(res) ? res : (res?.data || res?.list || [])
  } catch (error) {
    console.error('Failed to fetch contacts:', error)
    ElMessage.error('加载联系人失败')
    contacts.value = []
  } finally {
    isLoading.value = false
  }
}

function handleSendMessage(person: Contact) {
  router.push({
    path: '/student/chat',
    query: {
      to: person.id,
      name: person.name,
      role: person.role
    }
  })
}

function handleViewProfile(person: Contact) {
  ElMessage.info(`查看 ${person.name} 的详细资料`)
}

onMounted(() => {
  fetchContacts()
})
</script>

<style scoped lang="scss">
.student-contacts-youth {
  padding: 24px;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.contacts-header-youth {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 32px;
  padding: 32px;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(20px);
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.3);

  .header-content {
    .header-tag {
      display: inline-block;
      padding: 6px 16px;
      background: rgba(255, 255, 255, 0.25);
      border-radius: 20px;
      font-size: 13px;
      color: #fff;
      font-weight: 600;
      margin-bottom: 12px;
    }

    h1 {
      font-size: 32px;
      font-weight: 700;
      color: #fff;
      margin: 8px 0;
    }

    p {
      color: rgba(255, 255, 255, 0.85);
      font-size: 14px;
      margin: 0;
    }
  }

  .header-actions {
    .search-input-youth {
      width: 300px;
      :deep(.el-input__wrapper) {
        background: rgba(255, 255, 255, 0.2);
        border: 1px solid rgba(255, 255, 255, 0.3);
        border-radius: 12px;
        backdrop-filter: blur(10px);
        box-shadow: none;

        input {
          color: #fff;
          &::placeholder {
            color: rgba(255, 255, 255, 0.6);
          }
        }
      }
    }
  }
}

.contacts-tabs-youth {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;

  .tab-pill {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px 24px;
    background: rgba(255, 255, 255, 0.15);
    backdrop-filter: blur(10px);
    border: 1px solid rgba(255, 255, 255, 0.25);
    border-radius: 16px;
    color: rgba(255, 255, 255, 0.85);
    font-size: 14px;
    font-weight: 500;
    cursor: pointer;
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

    &:hover {
      background: rgba(255, 255, 255, 0.25);
      border-color: rgba(255, 255, 255, 0.4);
      transform: translateY(-2px);
    }

    &.active {
      background: #fff;
      color: #667eea;
      border-color: #fff;
      box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
      transform: translateY(-2px);
    }

    .tab-emoji {
      font-size: 16px;
    }

    .tab-count {
      padding: 2px 8px;
      background: rgba(102, 126, 234, 0.2);
      border-radius: 10px;
      font-size: 12px;
      font-weight: 600;
    }

    &.active .tab-count {
      background: rgba(102, 126, 234, 0.15);
      color: #667eea;
    }
  }
}

.contacts-grid-youth {
  min-height: 400px;

  .grid-wrap {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
    gap: 20px;
  }

  .contact-card-youth {
    background: rgba(255, 255, 255, 0.95);
    backdrop-filter: blur(10px);
    border-radius: 16px;
    padding: 24px;
    display: flex;
    flex-direction: column;
    align-items: center;
    text-align: center;
    border: 1px solid rgba(255, 255, 255, 0.5);
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

    &:hover {
      transform: translateY(-4px);
      box-shadow: 0 12px 32px rgba(0, 0, 0, 0.12);
    }

    .card-avatar {
      margin-bottom: 16px;
    }

    .card-info {
      width: 100%;
      margin-bottom: 20px;

      .contact-name {
        font-size: 18px;
        font-weight: 600;
        color: #2c3e50;
        margin-bottom: 8px;
      }

      .contact-role {
        font-size: 13px;
        padding: 4px 12px;
        border-radius: 12px;
        display: inline-block;
        margin-bottom: 8px;

        &.teacher {
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          color: #fff;
        }

        &.student {
          background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
          color: #fff;
        }
      }

      .contact-meta {
        font-size: 12px;
        color: #95a5a6;
      }
    }

    .card-actions {
      display: flex;
      gap: 12px;
    }
  }
}

.empty-state-youth {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
  color: rgba(255, 255, 255, 0.85);

  .empty-icon {
    font-size: 64px;
    margin-bottom: 16px;
    opacity: 0.8;
  }

  p {
    font-size: 16px;
    margin: 0;
  }
}

.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.3s ease;
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(20px);
}

.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-20px);
}
</style>
