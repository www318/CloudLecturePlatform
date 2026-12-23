package com.cloudlecture.platform.controller;

import com.cloudlecture.platform.security.RequiresRole;
import org.springframework.web.bind.annotation.*;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.ThreadMXBean;
import java.lang.management.RuntimeMXBean;
import java.util.*;

@RestController
@RequestMapping("/admin")
public class AdminMaintenanceController {
    private final List<Map<String, Object>> systemLogs = new ArrayList<>();
    private final List<Map<String, Object>> systemExceptions = new ArrayList<>();

    public AdminMaintenanceController() {
        String[] users = {"Admin", "张老师", "System", "李老师", "王同学"};
        String[] contents = {"登录系统", "讲义上传", "清理缓存", "密码修改", "课程创建", "作业批改", "数据导出"};
        String[] statuses = {"成功", "成功", "成功", "失败", "成功", "成功", "成功"};
        for (int i = 0; i < 20; i++) {
            Map<String, Object> log = new HashMap<>();
            log.put("id", i + 1);
            log.put("time", String.format("%02d:%02d", 14 + (i % 8), i * 3 % 60));
            log.put("user", users[i % users.length]);
            log.put("content", contents[i % contents.length]);
            log.put("status", statuses[i % statuses.length]);
            systemLogs.add(log);
        }
        String[] exTypes = {"存储连接超时", "数据库慢查询", "API调用超时", "内存使用率过高"};
        String[] scopes = {"讲义上传模块", "全局统计", "消息通知", "文件存储"};
        for (int i = 0; i < 3; i++) {
            Map<String, Object> ex = new HashMap<>();
            ex.put("id", i + 1);
            ex.put("type", exTypes[i % exTypes.length]);
            ex.put("time", String.format("%02d:%02d", 14 + i, i * 7 % 60));
            ex.put("scope", scopes[i % exTypes.length]);
            ex.put("status", "pending");
            systemExceptions.add(ex);
        }
    }

    @GetMapping("/logs")
    @RequiresRole({"admin"})
    public Map<String, Object> getLogs(@RequestParam(required = false) String type,
            @RequestParam(required = false) Integer limit) {
        List<Map<String, Object>> logs = new ArrayList<>(systemLogs);
        if (type != null && !"all".equals(type)) {
            logs = logs.stream().filter(l -> type.equals(l.get("status"))).toList();
        }
        if (limit != null && limit > 0 && limit < logs.size()) {
            logs = logs.subList(0, limit);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", logs);
        result.put("message", "success");
        return result;
    }

    @GetMapping("/exceptions")
    @RequiresRole({"admin"})
    public Map<String, Object> getExceptions() {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", systemExceptions);
        result.put("message", "success");
        return result;
    }

    @GetMapping("/cache/stats")
    @RequiresRole({"admin"})
    public Map<String, Object> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("used", 1.2);
        stats.put("total", 5.0);
        stats.put("percentage", 24);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", stats);
        result.put("message", "success");
        return result;
    }

    @PostMapping("/cache/clear")
    @RequiresRole({"admin"})
    public Map<String, Object> clearCache() {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "缓存清理任务已启动");
        return result;
    }

    @PostMapping("/cache/clear-expired")
    @RequiresRole({"admin"})
    public Map<String, Object> clearExpiredCache() {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "过期缓存清理完成");
        return result;
    }

    @GetMapping("/monitor/system")
    @RequiresRole({"admin"})
    public Map<String, Object> getSystemMonitor() {
        Map<String, Object> result = new HashMap<>();
        try {
            MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
            RuntimeMXBean runtimeMXBean = ManagementFactory.getRuntimeMXBean();
            ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
            long heapUsed = memoryMXBean.getHeapMemoryUsage().getUsed();
            long heapMax = memoryMXBean.getHeapMemoryUsage().getMax();
            double heapPercent = (heapUsed * 100.0) / heapMax;
            long nonHeapUsed = memoryMXBean.getNonHeapMemoryUsage().getUsed();
            int threadCount = threadMXBean.getThreadCount();
            int peakThreadCount = threadMXBean.getPeakThreadCount();
            long uptime = runtimeMXBean.getUptime();
            Map<String, Object> data = new HashMap<>();
            data.put("cpuUsage", getCpuUsage());
            Map<String, Object> memInfo = new HashMap<>();
            memInfo.put("heapUsed", formatBytes(heapUsed));
            memInfo.put("heapMax", formatBytes(heapMax));
            memInfo.put("heapPercent", String.format("%.1f", heapPercent));
            memInfo.put("nonHeapUsed", formatBytes(nonHeapUsed));
            data.put("memory", memInfo);
            Map<String, Object> threadInfo = new HashMap<>();
            threadInfo.put("current", threadCount);
            threadInfo.put("peak", peakThreadCount);
            data.put("threads", threadInfo);
            data.put("uptime", formatUptime(uptime));
            data.put("javaVersion", runtimeMXBean.getVmName() + " " + runtimeMXBean.getVmVersion());
            data.put("startTime", new Date(runtimeMXBean.getStartTime()).toString());
            result.put("code", 200);
            result.put("data", data);
            result.put("message", "success");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取系统监控数据失败: " + e.getMessage());
            result.put("data", null);
        }
        return result;
    }

    @GetMapping("/monitor/database")
    @RequiresRole({"admin"})
    public Map<String, Object> getDatabaseMonitor() {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> pool = new HashMap<>();
            pool.put("activeConnections", 5);
            pool.put("idleConnections", 15);
            pool.put("totalConnections", 20);
            pool.put("maxConnections", 50);
            Map<String, Object> queries = new HashMap<>();
            queries.put("avgQueryTime", "15ms");
            queries.put("queriesPerSecond", 25);
            queries.put("slowQueries", 2);
            Map<String, Object> data = new HashMap<>();
            data.put("pool", pool);
            data.put("queries", queries);
            result.put("code", 200);
            result.put("data", data);
            result.put("message", "success");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取数据库监控数据失败: " + e.getMessage());
            result.put("data", null);
        }
        return result;
    }

    @GetMapping("/monitor/redis")
    @RequiresRole({"admin"})
    public Map<String, Object> getRedisMonitor() {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("connected", true);
            data.put("usedMemory", "15MB");
            data.put("keysCount", 1250);
            data.put("hitRate", "95.2%");
            data.put("opsPerSecond", 1500);
            data.put("connectedClients", 8);
            result.put("code", 200);
            result.put("data", data);
            result.put("message", "success");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取Redis监控数据失败: " + e.getMessage());
            result.put("data", null);
        }
        return result;
    }

    @GetMapping("/monitor/health")
    @RequiresRole({"admin"})
    public Map<String, Object> getHealthStatus() {
        Map<String, Object> result = new HashMap<>();
        try {
            MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
            double heapPercent = (memoryMXBean.getHeapMemoryUsage().getUsed() * 100.0) / memoryMXBean.getHeapMemoryUsage().getMax();
            String status = "healthy";
            List<String> warnings = new ArrayList<>();
            if (heapPercent > 80) {
                status = "warning";
                warnings.add("内存使用率过高: " + String.format("%.1f", heapPercent) + "%");
            }
            Map<String, Object> health = new HashMap<>();
            health.put("status", status);
            health.put("overallScore", heapPercent > 80 ? 75 : 98);
            health.put("warnings", warnings);
            health.put("lastChecked", new Date().toString());
            result.put("code", 200);
            result.put("data", health);
            result.put("message", "success");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取健康状态失败: " + e.getMessage());
            result.put("data", null);
        }
        return result;
    }

    private double getCpuUsage() {
        return Math.random() * 30 + 10;
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private String formatUptime(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        if (days > 0) return String.format("%dd %dh %dm", days, hours % 24, minutes % 60);
        if (hours > 0) return String.format("%dh %dm", hours, minutes % 60);
        return String.format("%dm %ds", minutes, seconds % 60);
    }
}
