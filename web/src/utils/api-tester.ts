import * as ChatAPI from '@/api/chat'
import * as ContactsAPI from '@/api/contacts'
import * as FriendshipAPI from '@/api/friendship'

export interface ApiTestResult {
  name: string
  endpoint: string
  method: string
  success: boolean
  duration: number
  error?: string
  data?: any
}

export class ApiTester {
  private results: ApiTestResult[] = []

  async testAll(): Promise<ApiTestResult[]> {
    this.results = []
    
    await this.testChatApis()
    await this.testContactsApis()
    await this.testFriendshipApis()
    
    return this.results
  }

  private async testChatApis() {
    console.log('=== Testing Chat APIs ===')
    
    await this.runTest('getConversations', '/chat/conversations', 'GET', () => ChatAPI.getConversations())
    
    await this.runTest('getUnreadCount', '/chat/unread-count', 'GET', () => ChatAPI.getUnreadCount())
  }

  private async testContactsApis() {
    console.log('=== Testing Contacts APIs ===')
    
    await this.runTest('getContacts', '/contacts', 'GET', () => ContactsAPI.getContacts())
    await this.runTest('getAllContacts', '/contacts/all', 'GET', () => ContactsAPI.getAllContacts())
    await this.runTest('getStudents', '/contacts/students', 'GET', () => ContactsAPI.getStudents())
    await this.runTest('getTeachers', '/contacts/teachers', 'GET', () => ContactsAPI.getTeachers())
  }

  private async testFriendshipApis() {
    console.log('=== Testing Friendship APIs ===')
    
    await this.runTest('getPendingRequests', '/friendships/pending', 'GET', () => FriendshipAPI.getPendingRequests())
    await this.runTest('getSentRequests', '/friendships/sent', 'GET', () => FriendshipAPI.getSentRequests())
    await this.runTest('getFriends', '/friendships', 'GET', () => FriendshipAPI.getFriends())
  }

  private async runTest(
    name: string,
    endpoint: string,
    method: string,
    testFn: () => Promise<any>
  ): Promise<void> {
    const startTime = Date.now()
    let success = false
    let error: string | undefined
    let data: any

    try {
      data = await testFn()
      success = true
    } catch (e: any) {
      error = e?.message || 'Unknown error'
      success = false
    }

    const duration = Date.now() - startTime
    const result: ApiTestResult = {
      name,
      endpoint,
      method,
      success,
      duration,
      error,
      data: success ? this.sanitizeData(data) : undefined
    }

    this.results.push(result)
    this.logResult(result)
  }

  private sanitizeData(data: any): any {
    if (!data) return null
    
    if (Array.isArray(data)) {
      return `[Array with ${data.length} items]`
    }
    
    if (typeof data === 'object') {
      if (data.list) {
        return `{ list: [${data.list?.length || 0} items], total: ${data.total || 0} }`
      }
      return Object.keys(data).reduce((acc, key) => {
        acc[key] = typeof data[key] === 'object' ? '[Object]' : data[key]
        return acc
      }, {} as any)
    }
    
    return data
  }

  private logResult(result: ApiTestResult) {
    const status = result.success ? '✅' : '❌'
    const duration = `${result.duration}ms`
    const info = result.success 
      ? `Success - ${duration}` 
      : `Failed - ${result.error} (${duration})`
    
    console.log(`${status} ${result.name}: ${info}`)
  }

  getResults(): ApiTestResult[] {
    return this.results
  }

  getFailedTests(): ApiTestResult[] {
    return this.results.filter(r => !r.success)
  }

  getSuccessRate(): number {
    if (this.results.length === 0) return 0
    const successCount = this.results.filter(r => r.success).length
    return Math.round((successCount / this.results.length) * 100)
  }

  printSummary() {
    console.log('\n=== API Test Summary ===')
    console.log(`Total Tests: ${this.results.length}`)
    console.log(`Successful: ${this.results.filter(r => r.success).length}`)
    console.log(`Failed: ${this.results.filter(r => !r.success).length}`)
    console.log(`Success Rate: ${this.getSuccessRate()}%`)
    
    if (this.getFailedTests().length > 0) {
      console.log('\n=== Failed Tests ===')
      this.getFailedTests().forEach(test => {
        console.log(`❌ ${test.name}: ${test.error}`)
      })
    }
  }
}

export const apiTester = new ApiTester()

export async function testAllApis() {
  console.log('Starting API Tests...\n')
  await apiTester.testAll()
  apiTester.printSummary()
  return apiTester.getResults()
}
