import { createRouter, createWebHistory } from 'vue-router'
import { startLoading, endLoading } from '@/utils/loading'
import { getToken, getRole, clearToken } from '@/utils/request'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    } else {
      return { top: 0, behavior: 'smooth' }
    }
  },
  routes: [
    {
      path: '/',
      name: 'login',
      component: () => import('../views/auth/UserLogin.vue'),
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/auth/UserRegister.vue'),
    },
    {
      path: '/teacher',
      component: () => import('../layout/Index.vue'),
      children: [
        {
          path: '',
          name: 'dashboard',
          redirect: '/teacher/home',
        },
        {
          path: 'home',
          name: 'teacher-home',
          component: () => import('../views/dashboard/Index.vue'),
        },
        {
          path: 'lectures',
          name: 'lectures',
          component: () => import('../views/lectures/List.vue'),
        },
        {
          path: 'share/:id?',
          name: 'share',
          component: () => import('../views/lectures/Share.vue'),
        },
        {
          path: 'annotate/:id?',
          name: 'annotate',
          component: () => import('../views/lectures/Annotate.vue'),
        },
        {
          path: 'editor/:id?',
          name: 'online-editor',
          component: () => import('../views/lectures/editor/OnlineEditor.vue'),
        },
        {
          path: 'student-data',
          name: 'student-data',
          component: () => import('../views/data/StudentStats.vue'),
        },
        {
          path: 'class-mgmt',
          name: 'class-mgmt',
          component: () => import('../views/data/ClassList.vue'),
        },
        {
          path: 'courses',
          name: 'teacher-courses',
          component: () => import('../views/teacher/courses/CourseManager.vue'),
        },
        {
          path: 'profile',
          name: 'teacher-profile',
          component: () => import('../views/profile/Index.vue'),
        },
        {
          path: 'messages',
          name: 'teacher-messages',
          component: () => import('../views/messages/UnifiedCenter.vue'),
        },
        {
          path: 'contacts',
          name: 'teacher-contacts',
          component: () => import('../views/messages/UnifiedCenter.vue'),
        },
        {
          path: 'chat/:userId?',
          name: 'teacher-chat',
          component: () => import('../views/messages/UnifiedCenter.vue'),
          props: true
        },
        {
          path: 'homework',
          name: 'teacher-homework',
          component: () => import('../views/homework/TeacherHomework.vue'),
        },
        {
          path: 'favorites',
          name: 'teacher-favorites',
          component: () => import('../views/student/favorites/FavoriteLectures.vue'),
        },
        {
          path: 'classes/:classId/students',
          name: 'teacher-class-students',
          component: () => import('../views/teacher/ClassStudents.vue'),
          props: true,
        },
        {
          path: 'courses/:courseId/students',
          name: 'teacher-course-students',
          component: () => import('../views/teacher/CourseStudents.vue'),
          props: true,
        },
        {
          path: 'grades',
          name: 'teacher-grades',
          component: () => import('../views/teacher/GradeManager.vue'),
        },
        {
          path: 'announcements',
          name: 'teacher-announcements',
          component: () => import('../views/teacher/AnnouncementManager.vue'),
        },
        {
          path: 'faq',
          name: 'teacher-faq',
          component: () => import('../views/student/faq/SmartQa.vue'),
        },
      ],
    },
    {
      path: '/admin',
      component: () => import('../layout/AdminLayout.vue'),
      children: [
        {
          path: '',
          redirect: '/admin/dashboard',
        },
        {
          path: 'dashboard',
          name: 'admin-dashboard',
          component: () => import('../views/admin/dashboard/AdminDashboard.vue'),
        },
        {
          path: 'faq',
          name: 'admin-faq',
          component: () => import('../views/admin/FaqManager.vue'),
        },
        {
          path: 'users',
          children: [
            {
              path: '',
              name: 'admin-users',
              component: () => import('../views/admin/users/Index.vue'),
            },
            {
              path: 'import',
              name: 'admin-users-import',
              component: () => import('../views/admin/users/UserImport.vue'),
            },
            {
              path: 'permissions',
              name: 'admin-users-permissions',
              component: () => import('../views/admin/users/UserPermissions.vue'),
            },
            {
              path: 'role-manager',
              name: 'admin-users-role-manager',
              component: () => import('../views/admin/users/AdminRoleManager.vue'),
            },
          ],
        },
        {
          path: 'categories',
          children: [
            {
              path: '',
              name: 'admin-categories',
              component: () => import('../views/admin/categories/CategoryManager.vue'),
            },
            {
              path: 'adjust',
              name: 'admin-categories-adjust',
              component: () => import('../views/admin/categories/CategoryAdjust.vue'),
            },
            {
              path: 'stats',
              name: 'admin-categories-stats',
              component: () => import('../views/admin/categories/CategoryStats.vue'),
            },
          ],
        },
        {
          path: 'courses',
          name: 'admin-courses',
          component: () => import('../views/admin/courses/CourseManager.vue'),
        },
        {
          path: 'lectures',
          name: 'admin-lectures',
          component: () => import('../views/admin/lectures/LectureManager.vue'),
        },
        {
          path: 'lectures/pending',
          name: 'admin-lectures-pending',
          component: () => import('../views/admin/lectures/PendingApproval.vue'),
        },
        {
          path: 'forum/moderation',
          name: 'admin-forum-moderation',
          component: () => import('../views/admin/forum/PostModeration.vue'),
        },
        {
          path: 'forum/post/:id',
          name: 'admin-forum-post-detail',
          component: () => import('../views/admin/forum/PostDetail.vue'),
        },
        {
          path: 'lectures/preview/:id',
          name: 'admin-lecture-preview',
          component: () => import('../views/student/lectures/LectureAnnotate.vue'),
        },
        {
          path: 'config',
          name: 'admin-config',
          component: () => import('../views/admin/config/SystemConfig.vue'),
        },
        {
          path: 'stats',
          name: 'admin-stats',
          component: () => import('../views/admin/stats/DataStatistics.vue'),
        },
        {
          path: 'maintenance',
          children: [
            {
              path: '',
              name: 'admin-maintenance',
              component: () => import('../views/admin/maintenance/MaintenanceTools.vue'),
            },
            {
              path: 'logs',
              name: 'admin-maintenance-logs',
              component: () => import('../views/admin/maintenance/SystemLogs.vue'),
            },
            {
              path: 'monitor',
              name: 'admin-maintenance-monitor',
              component: () => import('../views/admin/maintenance/SystemMonitor.vue'),
            },
          ],
        },
        {
          path: 'storage-requests',
          name: 'admin-storage-requests',
          component: () => import('../views/admin/StorageRequests.vue'),
        },
        {
          path: 'announcements',
          name: 'admin-announcements',
          component: () => import('../views/admin/AnnouncementManager.vue'),
        },
        {
          path: 'medals',
          name: 'admin-medals',
          component: () => import('../views/admin/MedalManager.vue'),
        },
        {
          path: 'devices',
          name: 'admin-devices',
          component: () => import('../views/admin/DeviceManager.vue'),
        },
        {
          path: 'profile',
          name: 'admin-profile',
          component: () => import('../views/admin/profile/AdminProfile.vue'),
        },
      ],
    },
    {
      path: '/student',
      component: () => import('../layout/student/StudentLayout.vue'),
      children: [
        {
          path: '',
          redirect: '/student/home',
        },
        {
          path: 'home',
          name: 'student-home',
          component: () => import('../views/student/Home.vue'),
        },
        {
          path: 'faq',
          name: 'student-faq',
          component: () => import('../views/student/faq/SmartQa.vue'),
        },
        {
          path: 'lectures',
          name: 'student-lectures',
          component: () => import('../views/student/lectures/LectureLibrary.vue'),
        },
        {
          path: 'courses',
          name: 'student-courses',
          component: () => import('../views/student/CourseList.vue'),
        },
        {
          path: 'courses/:id',
          name: 'student-course-detail',
          component: () => import('../views/student/courses/CourseDetail.vue'),
        },
        {
          path: 'homework',
          name: 'student-homework',
          component: () => import('../views/student/homework/HomeworkCenter.vue'),
        },
        {
          path: 'homework/:id',
          name: 'student-homework-detail',
          component: () => import('../views/student/homework/HomeworkDetail.vue'),
        },
        {
          path: 'classes',
          name: 'student-classes',
          component: () => import('../views/student/classes/MyClasses.vue'),
        },
        {
          path: 'classes/lectures',
          name: 'student-class-lectures',
          component: () => import('../views/student/classes/ClassLectures.vue'),
        },
        {
          path: 'annotate/:id',
          name: 'student-annotate',
          component: () => import('../views/student/lectures/LectureAnnotate.vue'),
        },
        {
          path: 'video/:id',
          name: 'student-video',
          component: () => import('../views/student/lectures/LectureVideo.vue'),
        },
        {
          path: 'favorites',
          name: 'student-favorites',
          component: () => import('../views/student/favorites/FavoriteLectures.vue'),
        },
        {
          path: 'history',
          name: 'student-history',
          component: () => import('../views/student/history/LearningHistory.vue'),
        },
        {
          path: 'profile',
          name: 'student-profile',
          component: () => import('../views/student/profile/UserProfile.vue'),
        },
        {
          path: 'messages',
          name: 'student-messages',
          component: () => import('../views/student/messages/MessageCenter.vue'),
        },
        {
          path: 'chat',
          redirect: '/student/messages',
        },
        {
          path: 'contacts',
          name: 'student-contacts',
          component: () => import('../views/student/contacts/ContactsIndex.vue'),
        },
        {
          path: 'friends',
          name: 'student-friends',
          component: () => import('../views/student/friends/FriendsList.vue'),
        },
        {
          path: 'friends/requests',
          name: 'student-friend-requests',
          component: () => import('../views/student/friends/FriendRequests.vue'),
        },
        {
          path: 'chat/:userId?',
          name: 'student-chat-window',
          component: () => import('../views/messages/UnifiedCenter.vue'),
          props: true
        },
        {
          path: 'medals',
          name: 'student-medals',
          component: () => import('../views/student/Medal.vue'),
        },
        {
          path: 'storage',
          name: 'student-storage',
          component: () => import('../views/student/Storage.vue'),
        },
        {
          path: 'devices',
          name: 'student-devices',
          component: () => import('../views/student/Device.vue'),
        },
        {
          path: 'my-posts',
          name: 'student-my-posts',
          component: () => import('../views/student/forum/MyPosts.vue'),
        },
      ],
    },
    // 论坛路由（根据角色选择布局）
    {
      path: '/forum',
      component: () => import('../layout/ForumLayout.vue'),
      children: [
        {
          path: '',
          name: 'forum-index',
          component: () => import('../views/forum/Index.vue'),
        },
        {
          path: 'post/:id',
          name: 'forum-post-detail',
          component: () => import('../views/forum/PostDetail.vue'),
        },
        {
          path: 'create',
          name: 'forum-create',
          component: () => import('../views/forum/CreatePost.vue'),
        },
        {
          path: 'edit/:id',
          name: 'forum-edit',
          component: () => import('../views/forum/CreatePost.vue'),
        },
        {
          path: 'my-posts',
          name: 'forum-my-posts',
          component: () => import('../views/forum/MyPosts.vue'),
        },
      ],
    },
  ],
})

// 路由守卫：拦截未登录访问
// 路由守卫：拦截未登录访问
router.beforeEach((to, from, next) => {
  startLoading()

  const token = getToken()
  const role = getRole()
  const whiteList = ['/', '/register'] // 登录和注册在白名单中

  console.log('[Router] Guard:', { to: to.path, hasToken: !!token, role, from: from.path })

  if (token) {
    // 已登录：如果去登录页则重定向到对应首页
    if (to.path === '/') {
      if (role === 'admin') {
        next('/admin/dashboard')
      } else if (role === 'teacher') {
        next('/teacher/home')
      } else if (role === 'student') {
        next('/student/home')
      } else {
        // 角色无效，清除凭证并跳转到登录页
        console.warn('Invalid role, clearing token and redirecting to login')
        clearToken()
        next('/')
      }
    } else {
      // 角色权限检查：阻止跨角色访问
      const path = to.path
      let authorized = false

      if (role === 'admin' && (path.startsWith('/admin') || path.startsWith('/forum'))) {
        authorized = true
      } else if (role === 'teacher' && (path.startsWith('/teacher') || path.startsWith('/forum'))) {
        authorized = true
      } else if (role === 'student' && (path.startsWith('/student') || path.startsWith('/forum'))) {
        authorized = true
      }

      if (!authorized) {
        console.warn(`User with role '${role}' trying to access route: ${path}`)
        // 重定向到用户对应的首页
        if (role === 'admin') {
          next('/admin/dashboard')
        } else if (role === 'teacher') {
          next('/teacher/home')
        } else if (role === 'student') {
          next('/student/home')
        } else {
          next('/')
        }
        return
      }
      next()
    }
  } else {
    // 未登录：在白名单则放行，否则重定向到登录页
    if (whiteList.includes(to.path)) {
      next()
    } else {
      console.log('Unauthorized access, redirecting to login')
      next('/')
    }
  }
})

router.afterEach(() => {
  endLoading()
})

export default router
