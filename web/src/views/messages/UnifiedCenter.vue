<template>
  <div class="unified-message-center" :class="{ 'chat-only-mode': isChatOnlyMode }">
    <div class="page-header">
      <div class="header-info">
        <template v-if="isChatOnlyMode">
          <el-button :icon="ArrowLeft" text @click="router.back()">返回</el-button>
          <div class="chat-title">
            <el-avatar :size="32" :src="activeChatContact?.avatar">{{ activeChatContact?.name?.charAt(0) }}</el-avatar>
            <span class="title">{{ activeChatContact?.name || '未知用户' }}</span>
          </div>
        </template>
        <template v-else>
          <h2 class="title">消息中心</h2>
          <span class="subtitle">{{ totalUnread }} 条未读消息</span>
        </template>
      </div>
      <div v-if="!isChatOnlyMode" class="header-actions">
        <el-button type="primary" plain :disabled="totalUnread === 0" @click="markAllAsRead">
          全部标记已读
        </el-button>
        <el-button :icon="Refresh" @click="refreshAll">刷新</el-button>
        <el-button type="danger" plain :disabled="notifications.length === 0" @click="clearAllMessages">
          清空消息
        </el-button>
        <el-button type="primary" :icon="UserFilled" @click="showAddFriendDialog = true">
          添加好友
        </el-button>
        <el-button plain @click="goToContacts">
          <el-icon><User /></el-icon>
          联系人
        </el-button>
      </div>
    </div>

    <div class="main-layout" :class="{ 'chat-only': isChatOnlyMode }">
      <div class="left-panel" v-if="!isChatOnlyMode">
        <div class="panel-tabs">
          <div
            v-for="tab in tabs"
            :key="tab.id"
            class="tab-item"
            :class="{ active: activeTab === tab.id }"
            @click="activeTab = tab.id"
          >
            <span class="tab-icon">{{ tab.icon.icon }}</span>
            <span class="tab-label">{{ tab.label }}</span>
          </div>
        </div>

        <div class="panel-search" v-if="activeTab !== 'chat'">
          <el-input
            v-model="searchQuery"
            :placeholder="getSearchPlaceholder()"
            :prefix-icon="Search"
            clearable
          />
        </div>

        <el-scrollbar class="panel-content">
          <template v-if="activeTab === 'notifications'">
            <div
              v-for="msg in filteredNotifications"
              :key="msg.id"
              class="list-item notification-item"
              :class="{ active: selectedNotification?.id === msg.id, unread: !msg.isRead }"
              @click="selectNotification(msg)"
            >
              <div class="item-indicator" v-if="!msg.isRead"></div>
              <template v-if="msg.type === 'friend'">
                <div class="item-avatar friend">
                  <el-avatar :size="40" :src="msg.data?.fromUserAvatar">{{ msg.data?.fromUserName?.charAt(0) }}</el-avatar>
                </div>
                <div class="item-info">
                  <div class="item-top">
                    <span class="item-name">{{ msg.data?.fromUserName || '好友申请' }}</span>
                    <span class="item-time">{{ formatShortTime(msg.createdAt) }}</span>
                  </div>
                  <div class="item-desc">请求添加您为好友</div>
                </div>
              </template>
              <template v-else-if="msg.type === 'friend_accepted'">
                <div class="item-avatar friend-accepted">
                  <el-avatar :size="40" :src="msg.data?.fromUserAvatar">{{ msg.data?.fromUserName?.charAt(0) }}</el-avatar>
                </div>
                <div class="item-info">
                  <div class="item-top">
                    <span class="item-name">{{ msg.data?.fromUserName || '系统通知' }}</span>
                    <span class="item-time">{{ formatShortTime(msg.createdAt) }}</span>
                  </div>
                  <div class="item-desc">好友申请已通过</div>
                </div>
              </template>
              <template v-else-if="msg.type === 'friend_rejected'">
                <div class="item-avatar friend-rejected">
                  <el-avatar :size="40" :src="msg.data?.fromUserAvatar">{{ msg.data?.fromUserName?.charAt(0) }}</el-avatar>
                </div>
                <div class="item-info">
                  <div class="item-top">
                    <span class="item-name">{{ msg.data?.fromUserName || '系统通知' }}</span>
                    <span class="item-time">{{ formatShortTime(msg.createdAt) }}</span>
                  </div>
                  <div class="item-desc">好友申请已拒绝</div>
                </div>
              </template>
              <template v-else-if="msg.type === 'lecture_approved'">
                <div class="item-avatar lecture-approved">
                  <el-icon><CircleCheck /></el-icon>
                </div>
                <div class="item-info">
                  <div class="item-top">
                    <span class="item-name">讲义审核通过</span>
                    <span class="item-time">{{ formatShortTime(msg.createdAt) }}</span>
                  </div>
                  <div class="item-desc">{{ msg.content }}</div>
                </div>
              </template>
              <template v-else-if="msg.type === 'lecture_rejected'">
                <div class="item-avatar lecture-rejected">
                  <el-icon><CircleClose /></el-icon>
                </div>
                <div class="item-info">
                  <div class="item-top">
                    <span class="item-name">讲义审核未通过</span>
                    <span class="item-time">{{ formatShortTime(msg.createdAt) }}</span>
                  </div>
                  <div class="item-desc">{{ msg.content }}</div>
                </div>
              </template>
              <template v-else-if="msg.type === 'message'">
                <div class="item-avatar message">
                  <el-avatar :size="40" :src="msg.data?.senderAvatar">{{ msg.data?.senderName?.charAt(0) }}</el-avatar>
                </div>
                <div class="item-info">
                  <div class="item-top">
                    <span class="item-name">{{ msg.data?.senderName || '未知用户' }}</span>
                    <span class="item-time">{{ formatShortTime(msg.createdAt) }}</span>
                  </div>
                  <div class="item-desc">{{ msg.summary }}</div>
                </div>
              </template>
              <template v-else>
                <div class="item-avatar" :class="msg.type">
                  <el-icon v-if="msg.type === 'system'"><Bell /></el-icon>
                  <el-icon v-else-if="msg.type === 'homework'"><Document /></el-icon>
                  <el-icon v-else-if="msg.type === 'grade'"><Trophy /></el-icon>
                  <el-icon v-else><ChatDotRound /></el-icon>
                </div>
                <div class="item-info">
                  <div class="item-top">
                    <span class="item-title">{{ msg.title }}</span>
                    <span class="item-time">{{ formatShortTime(msg.createdAt) }}</span>
                  </div>
                  <div class="item-desc">{{ msg.summary }}</div>
                </div>
              </template>
            </div>
            <el-empty v-if="filteredNotifications.length === 0" description="暂无通知" :image-size="60" />
          </template>

          <template v-else-if="activeTab === 'chat'">
            <div
              v-for="chat in filteredChats"
              :key="chat.id"
              class="list-item chat-item"
              :class="{ active: activeChatContact?.id === chat.id }"
              @click="selectChat(chat)"
            >
              <el-badge :value="chat.unreadCount" :hidden="!chat.unreadCount">
                <el-avatar :size="44" :src="chat.avatar">{{ chat.name?.charAt(0) }}</el-avatar>
              </el-badge>
              <div class="item-info">
                <div class="item-top">
                  <span class="item-title">{{ chat.name }}</span>
                  <span class="item-time">{{ formatShortTime(chat.lastTime) }}</span>
                </div>
                <div class="item-brief">{{ chat.lastMessage || '开始聊天吧...' }}</div>
              </div>
            </div>
            <el-empty v-if="filteredChats.length === 0" description="暂无聊天" :image-size="60" />
          </template>

          <template v-else-if="activeTab === 'friends'">
            <div class="friends-header">
              <el-button size="small" @click="goToMessages">
                <el-icon><Bell /></el-icon>
                消息中心
              </el-button>
            </div>
            <div
              v-for="friend in filteredFriends"
              :key="friend.id"
              class="list-item friend-item"
              :class="{ active: selectedFriend?.id === friend.id }"
              @click="selectFriend(friend)"
            >
              <el-avatar :size="44" :src="friend.avatar">{{ friend.name?.charAt(0) }}</el-avatar>
              <div class="item-info">
                <div class="item-top">
                  <span class="item-title">{{ friend.name }}</span>
                </div>
                <div class="item-brief">
                  <el-tag v-if="friend.role === 'teacher'" size="small" type="info">导师</el-tag>
                  <el-tag v-else size="small" type="success">学友</el-tag>
                </div>
              </div>
            </div>
            <el-empty v-if="filteredFriends.length === 0" description="暂无好友" :image-size="60" />
          </template>
        </el-scrollbar>
      </div>

      <div class="center-panel" :class="{ 'full-width': isChatOnlyMode }">
        <!-- 纯聊天模式：直接显示聊天界面 -->
        <template v-if="isChatOnlyMode">
          <div class="chat-container">
            <div class="messages-container" ref="messagesContainer">
              <div v-if="isLoading" class="loading-indicator">
                <el-icon class="is-loading"><Loading /></el-icon>
                <span>加载中...</span>
              </div>
              <div
                v-for="msg in chatMessages"
                :key="msg.id"
                class="message-item"
                :class="{ 'is-mine': msg.isMine }"
              >
                <el-avatar :size="36" :src="msg.isMine ? currentUserAvatar : (msg.senderAvatar || activeChatContact?.avatar)">
                  {{ msg.isMine ? '我' : (msg.senderName?.charAt(0) || activeChatContact?.name?.charAt(0)) }}
                </el-avatar>
                <div class="message-content">
                  <div class="message-bubble">{{ msg.content }}</div>
                  <div class="message-time">{{ formatMsgTime(msg.createdAt) }}</div>
                </div>
              </div>
              <div v-if="chatMessages.length === 0 && !isLoading" class="empty-messages">
                <div class="empty-icon">💬</div>
                <p>暂无消息，发送第一条消息开始聊天吧</p>
              </div>
            </div>

            <div class="chat-input-area">
              <div class="input-wrapper">
                <el-input
                  v-model="inputMessage"
                  type="textarea"
                  :rows="2"
                  placeholder="输入消息，按 Enter 发送..."
                  resize="none"
                  @keydown.enter.exact.prevent="sendMessage"
                />
                <el-button
                  type="primary"
                  class="send-btn"
                  :icon="Promotion"
                  :loading="isSending"
                  @click="sendMessage"
                  :disabled="!inputMessage.trim()"
                >
                  发送
                </el-button>
              </div>
            </div>
          </div>
        </template>

        <!-- 普通模式：显示所有功能 -->
        <template v-else-if="!isChatOnlyMode">
          <template v-if="activeTab === 'notifications' && selectedNotification">
            <div class="detail-header">
              <template v-if="selectedNotification.type === 'friend'">
                <el-avatar :size="48" :src="selectedNotification.data?.fromUserAvatar">{{ selectedNotification.data?.fromUserName?.charAt(0) }}</el-avatar>
                <div class="sender-info">
                  <h2 class="detail-name">{{ selectedNotification.data?.fromUserName || '好友申请' }}</h2>
                  <div class="send-time">{{ formatFullTime(selectedNotification.createdAt) }}</div>
                </div>
              </template>
              <template v-else-if="selectedNotification.type === 'friend_accepted'">
                <el-avatar :size="48" :src="selectedNotification.data?.fromUserAvatar">{{ selectedNotification.data?.fromUserName?.charAt(0) }}</el-avatar>
                <div class="sender-info">
                  <h2 class="detail-name">{{ selectedNotification.data?.fromUserName || '系统通知' }}</h2>
                  <div class="send-time">{{ formatFullTime(selectedNotification.createdAt) }}</div>
                </div>
              </template>
              <template v-else-if="selectedNotification.type === 'friend_rejected'">
                <el-avatar :size="48" :src="selectedNotification.data?.fromUserAvatar">{{ selectedNotification.data?.fromUserName?.charAt(0) }}</el-avatar>
                <div class="sender-info">
                  <h2 class="detail-name">{{ selectedNotification.data?.fromUserName || '系统通知' }}</h2>
                  <div class="send-time">{{ formatFullTime(selectedNotification.createdAt) }}</div>
                </div>
              </template>
              <template v-else-if="selectedNotification.type === 'message'">
                <el-avatar :size="48" :src="selectedNotification.data?.senderAvatar">{{ selectedNotification.data?.senderName?.charAt(0) }}</el-avatar>
                <div class="sender-info">
                  <h2 class="detail-name">{{ selectedNotification.data?.senderName || '未知用户' }}</h2>
                  <div class="send-time">{{ formatFullTime(selectedNotification.createdAt) }}</div>
                </div>
              </template>
              <template v-else>
                <el-avatar :size="48" :src="getMessageAvatar(selectedNotification)">{{ getSenderName(selectedNotification).charAt(0) }}</el-avatar>
                <div class="sender-info">
                  <h2 class="detail-name">{{ getSenderName(selectedNotification) }}</h2>
                  <div class="send-time">{{ formatFullTime(selectedNotification.createdAt) }}</div>
                </div>
              </template>
              <div class="detail-actions">
                <el-button type="danger" size="small" @click="confirmDeleteMsg">
                  <el-icon><Delete /></el-icon>
                  删除
                </el-button>
              </div>
            </div>

            <div class="message-body">
              <!-- 待处理的好友申请 -->
              <template v-if="selectedNotification.type === 'friend'">
                <div class="message-card friend-card">
                  <div class="request-info">
                    <div class="request-item">
                      <span class="request-label">申请内容：</span>
                      <span class="request-value">{{ selectedNotification.content || '请求添加您为好友' }}</span>
                    </div>
                    <div v-if="selectedNotification.data?.courseName" class="request-item">
                      <span class="request-label">所属班级：</span>
                      <span class="request-value">{{ selectedNotification.data.courseName }}</span>
                    </div>
                  </div>
                  <div class="request-buttons">
                    <el-button type="success" @click="handleAcceptFriend">
                      <el-icon><Check /></el-icon>
                      接受
                    </el-button>
                    <el-button type="info" plain @click="handleRejectFriend">
                      <el-icon><Close /></el-icon>
                      拒绝
                    </el-button>
                  </div>
                </div>
              </template>

              <!-- 已接受的好友申请 -->
              <template v-else-if="selectedNotification.type === 'friend_accepted'">
                <div class="message-card friend-result-card">
                  <div class="result-status accepted">
                    <el-icon :size="20"><Select /></el-icon>
                    <span>{{ selectedNotification.content || '好友申请已通过' }}</span>
                  </div>
                  <div class="result-tip">你们已经成为好友，可以开始聊天了</div>
                </div>
              </template>

              <!-- 已拒绝的好友申请 -->
              <template v-else-if="selectedNotification.type === 'friend_rejected'">
                <div class="message-card friend-result-card">
                  <div class="result-status rejected">
                    <el-icon :size="20"><CircleClose /></el-icon>
                    <span>{{ selectedNotification.content || '好友申请已拒绝' }}</span>
                  </div>
                  <div class="result-tip">对方拒绝了您的好友申请</div>
                </div>
              </template>

              <!-- 讲义审核通过 -->
              <template v-else-if="selectedNotification.type === 'lecture_approved'">
                <div class="message-card lecture-result-card">
                  <div class="result-status approved">
                    <el-icon :size="20"><CircleCheck /></el-icon>
                    <span>{{ selectedNotification.title || '讲义审核通过' }}</span>
                  </div>
                  <div class="result-content">{{ selectedNotification.content }}</div>
                  <div v-if="selectedNotification.data?.lectureTitle" class="result-tip">
                    讲义：{{ selectedNotification.data.lectureTitle }}
                  </div>
                </div>
              </template>

              <!-- 讲义审核未通过 -->
              <template v-else-if="selectedNotification.type === 'lecture_rejected'">
                <div class="message-card lecture-result-card">
                  <div class="result-status rejected">
                    <el-icon :size="20"><CircleClose /></el-icon>
                    <span>{{ selectedNotification.title || '讲义审核未通过' }}</span>
                  </div>
                  <div class="result-content">{{ selectedNotification.content }}</div>
                  <div v-if="selectedNotification.data?.rejectReason" class="result-tip">
                    拒绝原因：{{ selectedNotification.data.rejectReason }}
                  </div>
                </div>
              </template>

              <!-- 聊天消息 -->
              <template v-else-if="selectedNotification.type === 'message'">
                <div class="message-card chat-card" @click="handleChatJump" style="cursor: pointer;">
                  <div class="card-content">{{ selectedNotification.content }}</div>
                  <div class="card-action-hint">
                    <el-icon><Right /></el-icon>
                    <span>点击进入聊天</span>
                  </div>
                </div>
              </template>

              <!-- 系统通知 -->
              <template v-else-if="selectedNotification.type === 'system'">
                <div class="message-card system-card">
                  <div class="card-content">{{ selectedNotification.content }}</div>
                </div>
              </template>

              <!-- 作业消息 -->
              <template v-else-if="selectedNotification.type === 'homework'">
                <div class="message-card homework-card">
                  <div class="card-header">
                    <el-icon><EditPen /></el-icon>
                    <span>{{ selectedNotification.title }}</span>
                  </div>
                  <div class="card-content">{{ selectedNotification.content }}</div>
                  <div v-if="selectedNotification.data?.courseName" class="card-extra">
                    <el-icon><OfficeBuilding /></el-icon>
                    {{ selectedNotification.data.courseName }}
                  </div>
                  <el-button v-if="selectedNotification.link" type="primary" size="small" class="card-action" @click="handleJump(selectedNotification.link)">
                    查看作业
                  </el-button>
                </div>
              </template>

              <!-- 成绩消息 -->
              <template v-else-if="selectedNotification.type === 'grade'">
                <div class="message-card grade-card">
                  <div class="card-header">
                    <el-icon><Trophy /></el-icon>
                    <span>{{ selectedNotification.title }}</span>
                  </div>
                  <div class="card-content">{{ selectedNotification.content }}</div>
                  <div v-if="selectedNotification.data?.score !== undefined" class="card-extra">
                    <el-icon><Medal /></el-icon>
                    成绩: {{ selectedNotification.data.score }}分
                  </div>
                </div>
              </template>
            </div>
          </template>

          <template v-else-if="activeTab === 'chat' && activeChatContact">
            <div class="chat-header">
              <div class="header-left">
                <el-avatar :size="40" :src="activeChatContact.avatar">{{ activeChatContact.name?.charAt(0) }}</el-avatar>
                <div class="contact-detail">
                  <div class="name">{{ activeChatContact.name }}</div>
                </div>
              </div>
              <div class="header-right">
                <el-button 
                  v-if="chatMessages.length > 0" 
                  type="danger" 
                  size="small" 
                  :icon="Delete" 
                  @click="deleteAllChatMessages"
                >
                  清空消息
                </el-button>
              </div>
            </div>

            <div class="messages-container" ref="messagesContainer">
              <div v-if="isLoading" class="loading-indicator">
                <el-icon class="is-loading"><Loading /></el-icon>
                <span>加载中...</span>
              </div>
              <div
                v-for="msg in chatMessages"
                :key="msg.id"
                class="message-item"
                :class="{ 'is-mine': msg.isMine }"
              >
                <el-avatar :size="32" :src="msg.isMine ? currentUserAvatar : (msg.senderAvatar || activeChatContact?.avatar)">
                  {{ msg.isMine ? '我' : (msg.senderName?.charAt(0) || activeChatContact?.name?.charAt(0)) }}
                </el-avatar>
                 <div class="message-content">
                   <div class="message-bubble">{{ msg.content }}</div>
                   <div class="message-time">{{ formatMsgTime(msg.createdAt) }}</div>
                 </div>
              </div>
              <div v-if="chatMessages.length === 0 && !isLoading" class="empty-messages">
                <p>暂无消息，开始聊天吧！</p>
              </div>
            </div>

            <div class="chat-input">
              <el-input
                v-model="inputMessage"
                type="textarea"
                :rows="3"
                placeholder="输入消息..."
                @keydown.enter.exact.prevent="sendMessage"
              />
              <el-button
                type="primary"
                :icon="Promotion"
                :loading="isSending"
                @click="sendMessage"
                :disabled="!inputMessage.trim()"
              >
                发送
              </el-button>
            </div>
          </template>

          <template v-else-if="activeTab === 'friends' && selectedFriend">
            <div class="friend-detail">
              <div class="friend-header">
                <el-avatar :size="80" :src="selectedFriend.avatar">{{ selectedFriend.name?.charAt(0) }}</el-avatar>
                <div class="friend-info">
                  <h1 class="friend-name">{{ selectedFriend.name }}</h1>
                  <div class="friend-meta">
                    <el-tag :type="selectedFriend.role === 'teacher' ? 'info' : 'success'" size="small">
                      {{ selectedFriend.role === 'teacher' ? '导师' : '学友' }}
                    </el-tag>
                    <span class="friend-group">{{ selectedFriend.group }}</span>
                  </div>
                </div>
              </div>

              <div class="friend-actions">
                <el-button type="primary" :icon="ChatDotRound" @click="startChatWithFriend">
                  发起聊天
                </el-button>
                <el-button :icon="Delete" type="danger" plain @click="deleteFriend">
                  删除好友
                </el-button>
              </div>

              <div class="friend-chat-section">
                <div class="section-header">
                  <span class="section-title">聊天记录</span>
                  <el-button v-if="friendMessages.length > 0" type="danger" size="small" :icon="Delete" @click="deleteAllFriendMessages">
                    清空聊天
                  </el-button>
                </div>
                <div class="friend-messages" ref="friendMessagesContainer">
                  <div v-if="isLoadingFriendMessages" class="loading-indicator">
                    <el-icon class="is-loading"><Loading /></el-icon>
                    <span>加载中...</span>
                  </div>
                  <div v-else-if="friendMessages.length === 0" class="empty-messages">
                    <el-icon :size="32"><ChatDotRound /></el-icon>
                    <p>暂无聊天记录</p>
                  </div>
                  <div
                    v-for="msg in friendMessages"
                    :key="msg.id"
                    class="message-item"
                    :class="{ 'is-mine': msg.isMine }"
                  >
                    <el-avatar :size="32" :src="msg.isMine ? currentUserAvatar : selectedFriend.avatar">
                      {{ msg.isMine ? '我' : selectedFriend.name?.charAt(0) }}
                    </el-avatar>
                    <div class="message-content">
                      <div class="message-bubble">{{ msg.content }}</div>
                      <div class="message-time">
                        {{ formatMsgTime(msg.createdAt) }}
                        <el-icon v-if="msg.isMine" class="delete-btn" @click="deleteSingleFriendMessage(msg)"><Delete /></el-icon>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </template>

          <div v-else class="empty-state">
            <el-icon :size="64" color="#E4E7ED"><Message /></el-icon>
            <p>{{ getEmptyText() }}</p>
          </div>
        </template>

        <div v-else class="empty-state">
          <el-icon :size="64" color="#E4E7ED"><Message /></el-icon>
          <p>加载中...</p>
        </div>
      </div>
    </div>

    <el-dialog v-model="showAddFriendDialog" title="添加好友" width="500px">
      <div class="add-friend-content">
        <el-input
          v-model="addFriendQuery"
          placeholder="输入用户名搜索..."
          :prefix-icon="Search"
          clearable
          @input="handleSearchUsers"
        />

        <div class="search-tips">
          <el-text type="info" size="small">
            请输入用户名（如：teacher001、student002）
          </el-text>
        </div>

        <el-scrollbar v-if="searchResults.length > 0" max-height="300px" class="search-results">
          <div
            v-for="user in searchResults"
            :key="user.id"
            class="search-result-item"
          >
            <el-avatar :size="40" :src="user.avatar">{{ user.name?.charAt(0) }}</el-avatar>
            <div class="result-info">
              <span class="result-name">{{ user.name }}</span>
              <el-tag :type="user.role === 'teacher' ? 'info' : 'success'" size="small">
                {{ user.role === 'teacher' ? '导师' : '学友' }}
              </el-tag>
            </div>
            <el-button
              type="primary"
              size="small"
              :icon="UserFilled"
              @click="openRemarkDialog(user)"
              :disabled="user.isAdding"
            >
              {{ user.isAdding ? '发送中...' : '添加' }}
            </el-button>
          </div>
        </el-scrollbar>
        
        <el-empty
          v-if="addFriendQuery && searchResults.length === 0 && !isSearching"
          description="未找到匹配的用户"
          :image-size="60"
        />
      </div>
    </el-dialog>

    <el-dialog v-model="showRemarkDialog" title="添加好友" width="400px">
      <div class="remark-content">
        <div class="user-info-row">
          <el-avatar :size="50" :src="selectedUserForRequest?.avatar">
            {{ selectedUserForRequest?.name?.charAt(0) }}
          </el-avatar>
          <div class="user-detail">
            <span class="user-name">{{ selectedUserForRequest?.name }}</span>
            <el-tag :type="selectedUserForRequest?.role === 'teacher' ? 'info' : 'success'" size="small">
              {{ selectedUserForRequest?.role === 'teacher' ? '导师' : '学友' }}
            </el-tag>
          </div>
        </div>
        
        <el-input
          v-model="addFriendRemark"
          type="textarea"
          :rows="3"
          placeholder="请输入备注信息（可选）"
          maxlength="100"
          show-word-limit
        />
      </div>
      <template #footer>
        <el-button @click="showRemarkDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmSendFriendRequest" :loading="selectedUserForRequest?.isAdding">
          发送申请
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  Bell,
  Document,
  Trophy,
  UserFilled,
  ChatDotRound,
  Search,
  Refresh,
  More,
  Delete,
  Message,
  Check,
  Loading,
  Promotion,
  ArrowLeft,
  Close,
  OfficeBuilding,
  ChatLineRound,
  Select,
  CircleClose,
  CircleCheck,
  Right
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as MessageAPI from '@/api/messages'
import * as ChatAPI from '@/api/chat'
import * as ContactsAPI from '@/api/contacts'
import * as FriendshipAPI from '@/api/friendship'
import type { Message as MessageType } from '@/api/messages'
import { useMessageStore } from '@/stores/message'
import { getUser } from '@/utils/request'

const router = useRouter()
const route = useRoute()
const messageStore = useMessageStore()
const currentUser = getUser()
const currentUserAvatar = computed(() => currentUser?.avatar || '')

// 接收路由参数
const props = defineProps<{
  userId?: string
}>()

// 是否为纯聊天模式（通过路由参数判断）
const isChatOnlyMode = computed(() => !!props.userId)

const activeTab = ref('notifications')
const searchQuery = ref('')

const selectedNotification = ref<MessageType | null>(null)

const chatContacts = ref<any[]>([])
const activeChatContact = ref<any>(null)
const chatMessages = ref<any[]>([])
const inputMessage = ref('')
const isLoading = ref(false)
const isSending = ref(false)
const messagesContainer = ref<HTMLElement>()

const friends = ref<any[]>([])
const selectedFriend = ref<any>(null)
const friendMessages = ref<any[]>([])
const isLoadingFriendMessages = ref(false)
const friendMessagesContainer = ref<HTMLElement>()
const showAddFriendDialog = ref(false)
const addFriendQuery = ref('')
const addFriendRemark = ref('')
const searchResults = ref<any[]>([])
const isSearching = ref(false)
const selectedUserForRequest = ref<any>(null)
const showRemarkDialog = ref(false)

const tabs = [
  { id: 'notifications', label: '通知', icon: { icon: '🔔' } },
  { id: 'chat', label: '聊天', icon: { icon: '💬' } },
  { id: 'friends', label: '好友', icon: { icon: '👥' } }
]

const notifications = computed(() => messageStore.notifications)
const unreadNotifications = computed(() => messageStore.unreadCount)

const totalUnread = computed(() => {
  return unreadNotifications.value + chatContacts.value.reduce((sum, c) => sum + (c.unreadCount || 0), 0)
})

const filteredNotifications = computed(() => {
  let result = notifications.value
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    result = result.filter(n => 
      n.title.toLowerCase().includes(q) || 
      n.content.toLowerCase().includes(q)
    )
  }
  return result
})

const filteredChats = computed(() => {
  return chatContacts.value
})

const filteredFriends = computed(() => {
  let result = friends.value
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    result = result.filter(f => 
      f.name?.toLowerCase().includes(q) ||
      f.group?.toLowerCase().includes(q)
    )
  }
  return result
})

onMounted(() => {
  loadNotifications()
  loadChats()
  loadFriends()
  window.addEventListener('ws-notification', handleNotification as EventListener)
  window.addEventListener('ws-chat-message', handleChatMessage as EventListener)
  window.addEventListener('friend-rejected', handleFriendRejected as EventListener)

// 检查是否从联系人页面跳转，自动打开聊天
  const toUserId = props.userId || route.query.to
  const toUserName = route.query.name

  // 如果有 userId，直接进入聊天模式
  if (props.userId) {
    const tempContact = {
      id: Number(props.userId),
      userId: Number(props.userId),
      name: route.query.name as string || '未知用户',
      avatar: '',
      group: ''
    }
    // 先设置 activeChatContact，再设置 tab，确保模板正确渲染
    activeChatContact.value = tempContact
    activeTab.value = 'chat'
    // 异步加载消息
    loadMessages()
  } else if (toUserId) {
    // 从消息中心跳转
    const tempContact = {
      id: Number(toUserId),
      userId: Number(toUserId),
      name: toUserName || '未知用户',
      avatar: '',
      group: ''
    }
    activeChatContact.value = tempContact
    activeTab.value = 'chat'
    loadMessages()
  }
})

// 监听路由参数变化，处理从消息中心跳转的情况
watch(() => [props.userId, route.query.to, route.query.name], async ([newUserId, newTo, newName]) => {
  const userId = newUserId || newTo
  const name = newName as string

  if (userId) {
    const uid = Number(userId)

    // 先尝试从好友列表获取头像
    let avatar = ''
    let friendName = name || '未知用户'

    if (friends.value.length > 0) {
      const friend = friends.value.find((f: any) => String(f.userId) === String(uid))
      if (friend) {
        avatar = friend.avatar || ''
        friendName = friend.name || friendName
      }
    }

    const tempContact = {
      id: uid,
      userId: uid,
      name: friendName,
      avatar: avatar,
      group: ''
    }
    activeChatContact.value = tempContact
    activeTab.value = 'chat'

    // 如果没有头像，异步加载消息来获取
    if (!avatar) {
      loadMessages()
    } else {
      await loadMessages()
      // 尝试更新头像（以消息中的为准）
      if (chatMessages.value.length > 0) {
        const partnerMsg = chatMessages.value.find((m: any) => m.senderId !== currentUser?.id)
        if (partnerMsg?.senderAvatar) {
          activeChatContact.value.avatar = partnerMsg.senderAvatar
        }
        if (partnerMsg?.senderName) {
          activeChatContact.value.name = partnerMsg.senderName
        }
      }
    }
  }
}, { immediate: true })

// 监听好友列表变化，更新当前聊天联系人的头像
watch(friends, () => {
  if (activeChatContact.value && friends.value.length > 0) {
    const friend = friends.value.find((f: any) => String(f.userId) === String(activeChatContact.value.userId))
    if (friend) {
      if (!activeChatContact.value.avatar && friend.avatar) {
        activeChatContact.value.avatar = friend.avatar
      }
      if (!activeChatContact.value.name && friend.name) {
        activeChatContact.value.name = friend.name
      }
    }
  }
}, { deep: true })

onUnmounted(() => {
  window.removeEventListener('ws-notification', handleNotification as EventListener)
  window.removeEventListener('ws-chat-message', handleChatMessage as EventListener)
  window.removeEventListener('friend-rejected', handleFriendRejected as EventListener)
})

// 收到 WebSocket 通知
const handleNotification = (event: Event) => {
  const customEvent = event as CustomEvent
  loadNotifications()
  loadChats()
}

// 处理实时聊天消息
const handleChatMessage = (event: Event) => {
  const customEvent = event as CustomEvent
  const message = customEvent.detail

  // 如果当前正在与发送者聊天，刷新消息列表
  if (activeChatContact.value && message.data) {
    const senderId = message.data.senderId
    if (activeChatContact.value.userId === senderId) {
      loadMessages()
      // 标记为已读
      markConversationAsRead(activeChatContact.value.userId)
    }
  }

  // 刷新会话列表
  loadChats()

  // 显示通知
  ElMessage.info(`收到来自 ${message.data?.senderName || '某人'} 的新消息`)
}

const handleFriendRejected = (event: CustomEvent) => {
  const { friendId } = event.detail
  // Remove from friends list
  friends.value = friends.value.filter(f => f.userId !== friendId)
  if (selectedFriend.value?.userId === friendId) {
    selectedFriend.value = null
  }
}

async function loadNotifications() {
  try {
    await messageStore.fetchNotifications()
  } catch (error) {
    console.error('Failed to load notifications:', error)
  }
}

async function loadChats() {
  try {
    const res = await ChatAPI.getConversations()
    const friendRes = await FriendshipAPI.getFriends()
    const friendIds = friendRes.list.map((f: any) => Number(f.userId || f))
    
    // 创建好友信息映射
    const friendMap = new Map()
    friendRes.list.forEach((f: any) => {
      friendMap.set(Number(f.userId || f), {
        name: f.name || f.username,
        avatar: f.avatar,
        group: f.group || ''
      })
    })
    
    chatContacts.value = res.list
      .map((c: any) => {
        const partnerId = c.partnerId || c.senderId || c.receiverId
        const friendInfo = friendMap.get(Number(partnerId)) || {}
        return {
          id: partnerId,
          userId: partnerId,
          name: friendInfo.name || c.partnerName || '未知',
          avatar: friendInfo.avatar || c.partnerAvatar || '',
          group: friendInfo.group || '',
          lastMessage: c.content,
          lastTime: c.createdAt,
          unreadCount: c.unreadCount || 0
        }
      })
      .filter(chat => friendIds.includes(Number(chat.userId)))
  } catch (error) {
    console.error('Failed to load chats:', error)
  }
}

async function loadFriends() {
  try {
    const friendRes = await FriendshipAPI.getFriends()
    if (!friendRes.list || friendRes.list.length === 0) {
      friends.value = []
      return
    }
    friends.value = friendRes.list.map((f: { userId: number; name: string; avatar?: string; role: string; group: string }) => ({
      userId: f.userId,
      name: f.name,
      avatar: f.avatar,
      role: f.role,
      group: f.group
    }))
  } catch (error) {
    console.error('Failed to load friends:', error)
    friends.value = []
  }
}

function getSearchPlaceholder() {
  if (activeTab.value === 'notifications') return '搜索通知...'
  if (activeTab.value === 'friends') return '搜索好友...'
  return ''
}

function getEmptyText() {
  if (activeTab.value === 'notifications') return '请在左侧选择一条通知查看详情'
  if (activeTab.value === 'chat') return '请在左侧选择一个聊天开始对话'
  if (activeTab.value === 'friends') return '请在左侧选择一个好友查看详情'
  return ''
}

async function selectNotification(msg: MessageType) {
  if (msg.type === 'message') {
    if (msg.data?.senderId) {
      if (!msg.isRead) {
        await messageStore.markMessageAsRead(Number(msg.id))
      }
      router.push({
        path: `/teacher/chat/${msg.data.senderId}`,
        query: { name: msg.data.senderName || '未知用户' }
      })
    }
    return
  }

  selectedNotification.value = msg
  if (!msg.isRead) {
    await messageStore.markMessageAsRead(msg.id)
  }
}

async function selectChat(chat: any) {
  activeChatContact.value = chat
  selectedNotification.value = null
  selectedFriend.value = null

  // 立即加载消息，不等待
  if (chat.userId) {
    isLoading.value = true
    const res = await ChatAPI.getChatMessages(chat.userId)
    chatMessages.value = res.list.map((m: any) => ({
      ...m,
      isMine: m.senderId === currentUser?.id
    }))

    // 从消息中获取对方头像和名字
    if (res.list.length > 0) {
      const partnerMessage = res.list.find((m: any) => m.senderId !== currentUser?.id)
      if (partnerMessage) {
        if (!activeChatContact.value.avatar && partnerMessage.senderAvatar) {
          activeChatContact.value.avatar = partnerMessage.senderAvatar
        }
        if (!activeChatContact.value.name && partnerMessage.senderName) {
          activeChatContact.value.name = partnerMessage.senderName
        }
      }
    }

    scrollToBottom()
    isLoading.value = false
  }

  // 如果好友列表已加载，尝试更新联系人信息
  if (friends.value.length > 0 && activeChatContact.value) {
    const friend = friends.value.find((f: any) => String(f.userId) === String(chat.userId))
    if (friend) {
      if (!activeChatContact.value.avatar && friend.avatar) {
        activeChatContact.value.avatar = friend.avatar
      }
      if (!activeChatContact.value.name && friend.name) {
        activeChatContact.value.name = friend.name
      }
    }
  }
}

async function selectFriend(friend: any) {
  selectedFriend.value = friend
  selectedNotification.value = null
  activeChatContact.value = null
  await loadFriendMessages()
}

async function loadMessages() {
  if (!activeChatContact.value?.userId) return
  isLoading.value = true
  try {
    const res = await ChatAPI.getChatMessages(activeChatContact.value.userId)
    chatMessages.value = res.list.map((m: any) => ({
      ...m,
      isMine: m.senderId === currentUser?.id
    }))

    // 从消息中获取对方头像和名字
    if (res.list.length > 0 && activeChatContact.value) {
      // 找到对方发送的最新消息
      const partnerMessage = res.list.find((m: any) => m.senderId !== currentUser?.id)
      if (partnerMessage) {
        if (!activeChatContact.value.avatar && partnerMessage.senderAvatar) {
          activeChatContact.value.avatar = partnerMessage.senderAvatar
        }
        if (!activeChatContact.value.name && partnerMessage.senderName) {
          activeChatContact.value.name = partnerMessage.senderName
        }
      }
    }

    scrollToBottom()
  } catch (error) {
    console.error('Failed to load messages:', error)
  } finally {
    isLoading.value = false
  }
}

async function sendMessage() {
  if (!inputMessage.value.trim() || !activeChatContact.value?.userId) return
  const content = inputMessage.value.trim()
  const receiverId = activeChatContact.value.userId
  const receiverName = activeChatContact.value.name || ''
  isSending.value = true
  try {
    await ChatAPI.sendMessage({
      receiverId,
      receiverUsername: receiverName,
      content
    })
    inputMessage.value = ''
    
    chatMessages.value.push({
      id: Date.now(),
      content,
      createdAt: new Date().toISOString(),
      isMine: true
    })
    scrollToBottom()
  } catch (error) {
    console.error('Failed to send message:', error)
    ElMessage.error('发送失败')
  } finally {
    isSending.value = false
  }
}

async function deleteAllChatMessages() {
  if (!activeChatContact.value?.userId) return
  
  try {
    await ElMessageBox.confirm(`确定要清空与 ${activeChatContact.value.name} 的所有聊天记录吗？`, '删除确认', { type: 'warning' })
    
    // 删除自己发的所有消息
    const deletePromises = chatMessages.value
      .filter(m => m.isMine)
      .map(m => ChatAPI.deleteChatMessage(m.id))
    await Promise.all(deletePromises)
    
    ElMessage.success('聊天记录已清空')
    chatMessages.value = []
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('Failed to delete all messages:', error)
      ElMessage.error('删除失败')
    }
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

function startChatWithFriend() {
  if (!selectedFriend.value) return
  
  const friendId = selectedFriend.value.userId
  const friendIds = friends.value.map(f => Number(f.userId))
  
  if (!friendIds.includes(Number(friendId))) {
    ElMessage.warning('该用户不是您的好友，无法发起聊天')
    return
  }
  
  activeTab.value = 'chat'
  const existingChat = chatContacts.value.find(c => c.userId === selectedFriend.value.userId)
  if (existingChat) {
    selectChat(existingChat)
  } else {
    const newChat = {
      id: selectedFriend.value.userId,
      userId: selectedFriend.value.userId,
      name: selectedFriend.value.name,
      avatar: selectedFriend.value.avatar,
      lastMessage: '',
      lastTime: new Date().toISOString(),
      unreadCount: 0
    }
    chatContacts.value.unshift(newChat)
    selectChat(newChat)
  }
}

async function loadFriendMessages() {
  if (!selectedFriend.value?.userId) return
  
  isLoadingFriendMessages.value = true
  try {
    const res = await ChatAPI.getChatMessages(selectedFriend.value.userId)
    friendMessages.value = res.list.map((m: any) => ({
      ...m,
      isMine: m.senderId === currentUser?.id
    }))
    scrollFriendMessagesToBottom()
  } catch (error) {
    console.error('Failed to load friend messages:', error)
  } finally {
    isLoadingFriendMessages.value = false
  }
}

function scrollFriendMessagesToBottom() {
  nextTick(() => {
    if (friendMessagesContainer.value) {
      friendMessagesContainer.value.scrollTop = friendMessagesContainer.value.scrollHeight
    }
  })
}

async function deleteSingleFriendMessage(msg: any) {
  try {
    await ElMessageBox.confirm('确定要删除这条消息吗？', '删除确认', { type: 'warning' })
    await ChatAPI.deleteChatMessage(msg.id)
    ElMessage.success('消息已删除')
    friendMessages.value = friendMessages.value.filter(m => m.id !== msg.id)
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('Failed to delete message:', error)
      ElMessage.error('删除失败')
    }
  }
}

async function deleteAllFriendMessages() {
  if (!selectedFriend.value?.userId) return
  
  try {
    await ElMessageBox.confirm(`确定要清空与 ${selectedFriend.value.name} 的所有聊天记录吗？`, '删除确认', { type: 'warning' })
    
    // 删除所有消息
    const deletePromises = friendMessages.value.map(msg => 
      msg.isMine ? ChatAPI.deleteChatMessage(msg.id) : Promise.resolve()
    )
    await Promise.all(deletePromises)
    
    ElMessage.success('聊天记录已清空')
    friendMessages.value = []
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('Failed to delete messages:', error)
      ElMessage.error('删除失败')
    }
  }
}

async function deleteFriend() {
  if (!selectedFriend.value?.userId) return
  try {
    await ElMessageBox.confirm(`确定要删除好友 ${selectedFriend.value.name} 吗？相关的聊天记录也将被删除。`, '删除确认', { type: 'warning' })
    
    // 先删除相关的聊天消息
    try {
      const res = await ChatAPI.getChatMessages(selectedFriend.value.userId)
      const messages = res.list || []
      // 删除自己发的消息
      const deletePromises = messages
        .filter((m: any) => m.isMine || m.senderId === currentUser?.id)
        .map((m: any) => ChatAPI.deleteChatMessage(m.id))
      await Promise.all(deletePromises)
      console.log('[deleteFriend] Deleted', deletePromises.length, 'chat messages')
    } catch (e) {
      console.error('[deleteFriend] Failed to delete chat messages:', e)
    }
    
    // 再删除好友关系
    await FriendshipAPI.deleteFriendship(selectedFriend.value.userId)
    ElMessage.success('已删除好友及相关消息')
    
    // 从列表中移除
    friends.value = friends.value.filter(f => f.userId !== selectedFriend.value.userId)
    chatContacts.value = chatContacts.value.filter(c => c.userId !== selectedFriend.value.userId)
    friendMessages.value = []
    selectedFriend.value = null
  } catch (error) {
    console.error('Failed to delete friend:', error)
  }
}

async function deleteNotification(msg: MessageType) {
  try {
    await ElMessageBox.confirm('确定要删除这条通知吗？', '删除确认', { type: 'warning' })
    await MessageAPI.deleteMessage(msg.id)
    ElMessage.success('通知已删除')
    selectedNotification.value = null
    loadNotifications()
  } catch (error) {
    console.error('Failed to delete notification:', error)
  }
}

async function confirmDeleteMsg() {
  if (!selectedNotification.value) return
  try {
    await ElMessageBox.confirm('确定要删除这条消息吗？', '删除确认', { type: 'warning' })
    await MessageAPI.deleteMessage(selectedNotification.value.id)
    ElMessage.success('消息已删除')
    selectedNotification.value = null
    loadNotifications()
  } catch (error) {
    console.error('Failed to delete message:', error)
  }
}

async function markAllAsRead() {
  await messageStore.markAllMessagesAsRead()
  ElMessage.success('已全部标记为已读')
}

async function clearAllMessages() {
  try {
    await ElMessageBox.confirm('确定要清空所有消息吗？此操作不可恢复。', '清空确认', { type: 'warning' })
    
    // 获取所有消息ID
    const messageIds = messageStore.notifications.map((msg: any) => msg.id)
    
    // 逐个删除消息
    for (const id of messageIds) {
      try {
        await MessageAPI.deleteMessage(id)
      } catch (e) {
        console.error('Failed to delete message:', id, e)
      }
    }
    
    ElMessage.success('消息已清空')
    selectedNotification.value = null
    await messageStore.fetchNotifications()
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('Failed to clear messages:', error)
      ElMessage.error('清空失败')
    }
  }
}

async function markNotificationAsRead() {
  if (selectedNotification.value && !selectedNotification.value.isRead) {
    await messageStore.markMessageAsRead(selectedNotification.value.id)
    ElMessage.success('已标记为已读')
  }
}

async function handleAcceptFriend() {
  if (!selectedNotification.value) return

  const msg = selectedNotification.value
  const senderName = msg.data?.fromUserName || msg.content?.split(' ')[0]
  // 保存原始的 data 字段，包含发送人信息
  const originalData = msg.data

  try {
    const pendingRes = await FriendshipAPI.getPendingRequests()
    const pendingList = pendingRes.list || []
    const matchingRequest = pendingList.find((req: any) =>
      req.name === senderName || req.fromUserName === senderName
    )

    if (!matchingRequest) {
      ElMessage.error('未找到对应的好友申请')
      return
    }

    await FriendshipAPI.acceptFriendRequest(Number(matchingRequest.id))
    ElMessage.success('已成为好友！')

    // 保留原始的 data 字段，更新其他字段
    selectedNotification.value = {
      ...msg,
      data: originalData,
      isRead: true,
      type: 'friend_accepted',
      content: '好友申请已接受'
    }

    loadNotifications()
    loadFriends()
  } catch (error) {
    console.error('Accept friend failed:', error)
    ElMessage.error('操作失败')
  }
}

async function handleRejectFriend() {
  if (!selectedNotification.value) return

  const msg = selectedNotification.value
  const senderName = msg.data?.fromUserName || msg.content?.split(' ')[0]
  // 保存原始的 data 字段，包含发送人信息
  const originalData = msg.data

  try {
    await ElMessageBox.confirm('确定要拒绝该好友申请吗？', '提示', { type: 'warning' })

    const pendingRes = await FriendshipAPI.getPendingRequests()
    const pendingList = pendingRes.list || []
    const matchingRequest = pendingList.find((req: any) =>
      req.name === senderName || req.fromUserName === senderName
    )

    if (!matchingRequest) {
      ElMessage.error('未找到对应的好友申请')
      return
    }

    await FriendshipAPI.rejectFriendRequest(Number(matchingRequest.id))
    ElMessage.success('已拒绝好友申请')

    // 保留原始的 data 字段，更新其他字段
    selectedNotification.value = {
      ...msg,
      data: originalData,
      isRead: true,
      type: 'friend_rejected',
      content: '好友申请已拒绝'
    }

    loadNotifications()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Reject friend failed:', error)
      ElMessage.error('操作失败')
    }
  }
}

async function markConversationAsRead(partnerId: number) {
  try {
    await ChatAPI.markConversationAsRead(partnerId)
    // 更新本地状态
    const chat = chatContacts.value.find(c => c.userId === partnerId)
    if (chat) {
      chat.unreadCount = 0
    }
  } catch (error) {
    console.error('Failed to mark conversation as read:', error)
  }
}

function handleJump(link: string) {
  if (link) router.push(link)
}

function refreshAll() {
  loadNotifications()
  loadChats()
  loadFriends()
  ElMessage.success('已刷新')
}

function goToContacts() {
  router.push('/teacher/contacts')
}

function goToMessages() {
  activeTab.value = 'notifications'
}

async function handleSearchUsers() {
  if (!addFriendQuery.value.trim()) {
    searchResults.value = []
    return
  }

  isSearching.value = true
  try {
    // 使用新的搜索 API，支持按用户名和姓名搜索
    const results = await ContactsAPI.searchUsers(addFriendQuery.value.trim())
    const friendIds = friends.value.map(f => Number(f.userId))

    searchResults.value = results
      .filter((c: any) => {
        const isFriend = friendIds.includes(Number(c.userId) || Number(c.id))
        const isSelf = Number(c.userId) === currentUser?.id
        return !isFriend && !isSelf
      })
      .map((c: any) => ({ ...c, isAdding: false }))

    searchResults.value = results
  } catch (error) {
    console.error('Failed to search users:', error)
  } finally {
    isSearching.value = false
  }
}

function openRemarkDialog(user: any) {
  selectedUserForRequest.value = user
  addFriendRemark.value = ''
  showRemarkDialog.value = true
}

async function confirmSendFriendRequest() {
  if (!selectedUserForRequest.value) return
  
  try {
    selectedUserForRequest.value.isAdding = true
    
    const params = {
      friendId: selectedUserForRequest.value.userId || selectedUserForRequest.value.id,
      senderName: currentUser?.name,
      remark: addFriendRemark.value || undefined
    }
    
    await FriendshipAPI.sendFriendRequest(params)
    ElMessage.success(`已向 ${selectedUserForRequest.value.name} 发送好友申请`)
    
    searchResults.value = searchResults.value.filter((u: any) => u.id !== selectedUserForRequest.value.id)
    addFriendQuery.value = ''
    addFriendRemark.value = ''
    showRemarkDialog.value = false
    
    if (searchResults.value.length === 0) {
      showAddFriendDialog.value = false
    }
  } catch (error) {
    console.error('Failed to send friend request:', error)
    ElMessage.error('发送好友申请失败')
  } finally {
    selectedUserForRequest.value.isAdding = false
  }
}

function getSenderName(msg: MessageType) {
  if (msg.type === 'friend') {
    return msg.data?.fromUserName || '好友请求'
  }
  const typeMap: Record<string, string> = {
    system: '系统管理员',
    homework: '课程作业',
    grade: '教学办公室',
    message: '私信'
  }
  return typeMap[msg.type] || '云讲义平台'
}

function getMessageAvatar(msg: MessageType) {
  if (msg.type === 'message' && msg.data?.senderAvatar) {
    return msg.data.senderAvatar
  }
  if (msg.type === 'friend' && msg.data?.fromUserAvatar) {
    return msg.data.fromUserAvatar
  }
  if (msg.type === 'grade') return ''
  return msg.avatar || ''
}

async function handleChatJump() {
  if (!selectedNotification.value) return

  const msg = selectedNotification.value
  if (msg.type === 'message' && msg.data?.senderId) {
    if (!msg.isRead) {
      await messageStore.markMessageAsRead(Number(msg.id))
    }
    router.push({
      path: `/teacher/chat/${msg.data.senderId}`,
      query: { name: msg.data.senderName || '未知用户' }
    })
  }
}

function formatShortTime(time?: string) {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  
  if (days === 0) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  } else if (days === 1) {
    return '昨天'
  } else if (days < 7) {
    return `${days}天前`
  } else {
    return `${date.getMonth() + 1}-${date.getDate()}`
  }
}

function formatFullTime(time?: string) {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function formatMsgTime(time?: string) {
  if (!time) return ''
  return new Date(time).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

function formatKey(key: string) {
  const keyMap: Record<string, string> = {
    courseName: '课程名称',
    homeworkTitle: '作业标题',
    deadline: '截止时间',
    score: '成绩',
    studentName: '学生姓名',
    senderName: '发送人',
    friendName: '好友姓名'
  }
  return keyMap[key] || key
}
</script>

<style scoped lang="scss">
.unified-message-center {
  height: calc(100vh - 120px);
  display: flex;
  flex-direction: column;
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #f0f0f0;
  background: #fafafa;

  .header-info {
    .title {
      margin: 0;
      font-size: 24px;
      font-weight: 600;
      color: #303133;
    }

    .subtitle {
      font-size: 14px;
      color: #909399;
      margin-left: 12px;
    }
  }
}

.main-layout {
  flex: 1;
  display: flex;
  overflow: hidden;
  min-height: 0;
}

.left-panel {
  width: 320px;
  border-right: 1px solid #f0f0f0;
  display: flex;
  flex-direction: column;
  background: #fafafa;
  overflow: hidden;
}

.friends-header {
  padding: 8px 16px;
  border-bottom: 1px solid #f0f0f0;
}

.panel-tabs {
  display: flex;
  padding: 12px 16px;
  gap: 8px;
  border-bottom: 1px solid #f0f0f0;
  overflow: hidden;
  flex-shrink: 0;
}

.tab-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-radius: 20px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.2s;

  &:hover {
    background: #f5f7fa;
  }

  &.active {
    background: #409eff;
    color: #fff;
  }

  .tab-icon {
    font-size: 16px;
  }

  .tab-label {
    font-weight: 500;
  }
}

.panel-search {
  padding: 12px 16px;
  border-bottom: 1px solid #f0f0f0;
  flex-shrink: 0;
}

.panel-content {
  flex: 1;
  overflow-y: auto;
  min-height: 0;
}

.list-item {
  padding: 16px;
  display: flex;
  gap: 12px;
  cursor: pointer;
  position: relative;
  transition: all 0.2s;
  border-bottom: 1px solid #f0f0f0;

  &:hover {
    background: #f5f7fa;
  }

  &.active {
    background: #ecf5ff;
  }

  &.unread {
    background: #fff;
  }
}

.item-indicator {
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 24px;
  background: #409eff;
  border-radius: 0 2px 2px 0;
}

.item-avatar {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  &.system { background: #e6f7ff; color: #1890ff; }
  &.homework { background: #fff7e6; color: #faad14; }
  &.grade { background: #f6ffed; color: #52c41a; }
  &.friend { background: #f9f0ff; color: #722ed1; }
  &.friend-accepted { background: #f6ffed; color: #52c41a; }
  &.friend-rejected { background: #f5f5f5; color: #909399; }
  &.lecture-approved { background: #f6ffed; color: #52c41a; }
  &.lecture-rejected { background: #fff1f0; color: #f5222d; }
  &.message { background: #e6f7ff; color: #1890ff; }
}

.item-info {
  flex: 1;
  min-width: 0;
}

.item-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.item-name {
  font-weight: 600;
  font-size: 14px;
  color: #262626;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
}

.item-time {
  font-size: 12px;
  color: #8c8c8c;
  margin-left: 8px;
  flex-shrink: 0;
}

.item-brief {
  font-size: 12px;
  color: #8c8c8c;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
  line-height: 1.4;
}

.center-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: #fff;
  overflow: hidden;
}

.content-header {
  padding: 20px 24px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.sender-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.sender-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;

  &.system { background: #e6f7ff; color: #1890ff; }
  &.homework { background: #fff7e6; color: #faad14; }
  &.grade { background: #f6ffed; color: #52c41a; }
  &.friend { background: #f9f0ff; color: #722ed1; }
  &.message { background: #e6f7ff; color: #1890ff; }
}

.sender-detail {
  .sender-name {
    font-weight: 600;
    font-size: 16px;
    color: #262626;
  }

  .msg-full-time {
    font-size: 12px;
    color: #8c8c8c;
    margin-top: 4px;
  }
}

.content-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.notification-detail {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.detail-header {
  padding: 20px 24px;
  background: #fff;
  border-bottom: 1px solid #ebeef5;

  &.system {
    background: linear-gradient(135deg, #f6ffed 0%, #d9f7be 100%);
  }

  &.homework {
    background: linear-gradient(135deg, #fff7e6 0%, #ffd591 100%);
  }

  &.grade {
    background: linear-gradient(135deg, #fff1f0 0%, #ffccc7 100%);
  }

  &.friend {
    background: linear-gradient(135deg, #fff0f6 0%, #ffd6e7 100%);
  }
}

.sender-info {
  display: flex;
  align-items: center;
  gap: 14px;
}

.sender-avatar {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;

  &.system {
    background: #52c41a;
    color: #fff;
  }

  &.homework {
    background: #faad14;
    color: #fff;
  }

  &.grade {
    background: #f5222d;
    color: #fff;
  }

  &.default {
    background: #409eff;
    color: #fff;
  }
}

.sender-detail {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.sender-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.sender-badge {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #909399;
}

.msg-full-time {
  font-size: 12px;
  color: #909399;
}

.detail-name {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px 0;
}

.send-time {
  font-size: 13px;
  color: #909399;
}

.detail-content {
  flex: 1;
  padding: 20px 24px;
  overflow-y: auto;
}

.content-card {
  background: #fff;
  border-radius: 10px;
  padding: 20px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.04);

  &.system {
    border-left: 4px solid #52c41a;
  }

  &.homework {
    border-left: 4px solid #faad14;
  }

  &.grade {
    border-left: 4px solid #f5222d;
  }

  &.friend {
    border-left: 4px solid #eb2f96;
  }
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 12px 0;
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f0f0;
}

.card-text {
  font-size: 14px;
  line-height: 1.8;
  color: #606266;
  white-space: pre-wrap;
  word-break: break-word;
}

.info-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed #ebeef5;
}

.tag-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  font-size: 13px;
  color: #606266;

  .el-icon {
    color: #909399;
  }
}

.detail-actions {
  margin-left: auto;
  display: flex;
  gap: 8px;
}

.message-body {
  flex: 1;
  padding: 20px 24px;
  overflow-y: auto;
}

.message-card {
  background: #fff;
  border-radius: 10px;
  padding: 20px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.04);
  cursor: pointer;

  &.system-card {
    background: linear-gradient(135deg, #f6ffed 0%, #d9f7be 100%);
    border-color: #b7eb8f;
  }

  &.homework-card {
    background: linear-gradient(135deg, #fff7e6 0%, #ffd591 15%);
    border-color: #ffd591;
  }

  &.grade-card {
    background: linear-gradient(135deg, #fff1f0 0%, #ffccc7 100%);
    border-color: #ffa39e;
  }

  &.friend-card {
    border-left: 4px solid #eb2f96;
    background: linear-gradient(135deg, #fff0f6 0%, #ffd6e7 100%);
  }

  &.chat-card {
    background: linear-gradient(135deg, #f0f9ff 0%, #e6f7ff 100%);
    border-color: #91d5ff;
    cursor: pointer;
    
    &:hover {
      background: linear-gradient(135deg, #e6f7ff 0%, #bae7ff 100%);
    }
  }

  &.friend-result-card {
    background: #fff;
    border-left: 4px solid #52c41a;
    padding: 24px 20px;
    text-align: center;
  }

  &.friend-card {
    background: linear-gradient(135deg, #fff0f6 0%, #ffd6e7 100%);
    border-color: #ffadd2;
  }
}

.friend-result-card .result-status {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 12px;
}

.friend-result-card .result-status.accepted {
  color: #52c41a;
}

.friend-result-card .result-status.rejected {
  color: #909399;
}

.friend-result-card .result-tip {
  font-size: 14px;
  color: #909399;
}

.lecture-result-card {
  background: #fff;
  padding: 24px 20px;
  text-align: center;
}

.lecture-result-card .result-status {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 12px;
}

.lecture-result-card .result-status.approved {
  color: #52c41a;
}

.lecture-result-card .result-status.rejected {
  color: #f5222d;
}

.lecture-result-card .result-content {
  font-size: 14px;
  color: #303133;
  margin-bottom: 12px;
  line-height: 1.6;
}

.lecture-result-card .result-tip {
  font-size: 14px;
  color: #909399;
}

.message-card .card-header {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.requester-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}

.request-tip {
  font-size: 13px;
  color: #909399;
}

.request-buttons {
  display: flex;
  gap: 12px;
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;
}

.result-icon {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
}

.friend-accepted-card .result-icon {
  background: #f6ffed;
  color: #52c41a;
}

.friend-rejected-card .result-icon {
  background: #f5f5f5;
  color: #909399;
}

.result-text {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.result-time {
  font-size: 13px;
  color: #909399;
}

.chat-header {
  padding: 16px 24px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  align-items: center;
  justify-content: space-between;

  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .header-right {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .name {
    font-size: 16px;
    font-weight: 600;
    color: #262626;
  }
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
}

.loading-indicator {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #909399;
  font-size: 14px;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;

  &.is-mine {
    flex-direction: row-reverse;

    .message-bubble {
      background: #409eff;
      color: #fff;
    }
  }
}

.message-bubble {
  background: #f5f7fa;
  padding: 12px 16px;
  border-radius: 12px;
  max-width: 400px;
  font-size: 14px;
  line-height: 1.5;
}

.card-action-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px dashed #ebeef5;
  color: #409eff;
  font-size: 13px;
}

.message-time {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
  text-align: right;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;

  .delete-btn {
    cursor: pointer;
    opacity: 0;
    transition: opacity 0.2s;
    color: #909399;

    &:hover {
      color: #F56C6C;
    }
  }
}

.message-item:hover .delete-btn {
  opacity: 1;
}

.empty-messages {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #909399;

  p {
    margin-top: 16px;
  }
}

.chat-input {
  padding: 16px 24px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  gap: 12px;

  :deep(.el-textarea) {
    flex: 1;
  }
}

.friend-detail {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 40px;
  overflow-y: auto;
}

.friend-header {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 40px;
}

.friend-info {
  .friend-name {
    font-size: 28px;
    font-weight: 700;
    color: #1a1a1a;
    margin: 0 0 12px 0;
  }

  .friend-meta {
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 14px;
    color: #606266;
  }
}

.friend-actions {
  display: flex;
  gap: 12px;
}

.friend-chat-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  margin-top: 30px;
  border-top: 1px solid #f0f0f0;
  padding-top: 20px;
  min-height: 300px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.friend-messages {
  flex: 1;
  overflow-y: auto;
  padding: 10px 0;
}

.friend-messages .message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;

  &.is-mine {
    flex-direction: row-reverse;

    .message-bubble {
      background: #409EFF;
      color: #fff;
    }
  }
}

.friend-messages .message-bubble {
  background: #f5f7fa;
  padding: 12px 16px;
  border-radius: 12px;
  max-width: 300px;
  font-size: 14px;
}

.friend-messages .message-time {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;

  .delete-btn {
    cursor: pointer;
    opacity: 0;
    transition: opacity 0.2s;
    color: #909399;

    &:hover {
      color: #F56C6C;
    }
  }
}

.friend-messages .message-item:hover .delete-btn {
  opacity: 1;
}

.friend-messages .empty-messages {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #909399;
  gap: 8px;
  padding: 40px 0;
}

.friend-messages .loading-indicator {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #909399;
}

.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #bfbfbf;
  gap: 16px;

  p {
    margin: 0;
    font-size: 14px;
  }
}

.add-friend-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.search-tips {
  padding: 0 4px;
}

.search-results {
  .search-result-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px;
    border-radius: 8px;
    transition: all 0.2s;

    &:hover {
      background: #f5f7fa;
    }

    .result-info {
      flex: 1;
      display: flex;
      align-items: center;
      gap: 8px;

      .result-name {
        font-size: 14px;
        font-weight: 500;
        color: #303133;
      }
    }
  }
}

.remark-content {
  display: flex;
  flex-direction: column;
  gap: 20px;

  .user-info-row {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 16px;
    background: #f5f7fa;
    border-radius: 8px;

    .user-detail {
      display: flex;
      flex-direction: column;
      gap: 8px;

      .user-name {
        font-size: 16px;
        font-weight: 600;
        color: #303133;
      }
    }
  }
}

/* 纯聊天模式样式 */
.chat-only-mode {
  .page-header {
    padding: 12px 24px;
    border-bottom: 1px solid #e4e7ed;

    .header-info {
      display: flex;
      align-items: center;
      gap: 16px;

      .chat-title {
        display: flex;
        align-items: center;
        gap: 12px;

        .title {
          font-size: 18px;
          font-weight: 600;
          color: #303133;
        }
      }
    }
  }

  .main-layout {
    height: calc(100vh - 140px);

    &.chat-only {
      .center-panel {
        flex: 1;
        border-radius: 0;
        box-shadow: none;
      }
    }
  }

  .chat-container {
    display: flex;
    flex-direction: column;
    height: 100%;

    .messages-container {
      flex: 1;
      overflow-y: auto;
      padding: 20px;
      background: #f5f7fa;

      .message-item {
        margin-bottom: 16px;

        .message-bubble {
          max-width: 70%;
          padding: 12px 16px;
          border-radius: 12px;
          font-size: 14px;
          line-height: 1.6;
          word-break: break-word;
        }

        &.is-mine {
          .message-bubble {
            background: #409eff;
            color: #fff;
            border-bottom-right-radius: 4px;
          }
        }

        &:not(.is-mine) {
          .message-bubble {
            background: #fff;
            color: #303133;
            border-bottom-left-radius: 4px;
            box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
          }
        }
      }

      .empty-messages {
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        height: 100%;
        color: #909399;

        .empty-icon {
          font-size: 48px;
          margin-bottom: 12px;
        }

        p {
          font-size: 14px;
        }
      }
    }

    .chat-input-area {
      padding: 16px 20px;
      background: #fff;
      border-top: 1px solid #e4e7ed;

      .input-wrapper {
        display: flex;
        gap: 12px;
        align-items: flex-end;

        .el-textarea {
          flex: 1;

          :deep(.el-textarea__inner) {
            border-radius: 8px;
            resize: none;
            padding: 10px 14px;
            font-size: 14px;

            &:focus {
              border-color: #409eff;
            }
          }
        }

        .send-btn {
          height: 40px;
          padding: 0 24px;
          border-radius: 8px;
          font-weight: 500;
        }
      }
    }
  }
}

.center-panel.full-width {
  flex: 1;
  max-width: none;
}
</style>
