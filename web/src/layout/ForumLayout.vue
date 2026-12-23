<template>
  <div class="forum-layout">
    <StudentLayout v-if="isStudent">
      <router-view />
    </StudentLayout>
    <TeacherLayout v-else>
      <router-view />
    </TeacherLayout>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import TeacherLayout from './Index.vue'
import StudentLayout from './student/StudentLayout.vue'

const isStudent = computed(() => localStorage.getItem('auth_role') === 'student')
</script>

<style scoped>
.forum-layout {
  min-height: 100vh;
}
</style>
