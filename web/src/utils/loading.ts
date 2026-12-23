import { reactive } from 'vue'

export const loadingState = reactive({
  isLoading: false,
  progress: 0
})

let timer: ReturnType<typeof setInterval> | null = null

export function startLoading() {
  loadingState.isLoading = true
  loadingState.progress = 10
  if (timer) clearInterval(timer)
  timer = setInterval(() => {
    if (loadingState.progress < 90) {
      loadingState.progress += Math.random() * 5
    }
  }, 200)
}

export function endLoading() {
  loadingState.progress = 100
  if (timer) clearInterval(timer)
  setTimeout(() => {
    loadingState.isLoading = false
    loadingState.progress = 0
  }, 300)
}
