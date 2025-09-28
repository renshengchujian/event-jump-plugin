# Spring Event Jump Plugin

一个 IntelliJ IDEA 插件，提供 Spring 事件跳转功能，帮助开发者快速从 Spring 事件类跳转到对应的事件处理器方法。

## 功能特性

- ✅ **智能事件检测** - 自动识别 `ApplicationEvent` 子类
- ✅ **精确方法匹配** - 查找参数包含事件类的方法
- ✅ **注解验证** - 检查 `@EventListener` 注解
- ✅ **快捷键跳转** - `Ctrl+Alt+G` 快速跳转
- ✅ **图标跳转** - 点击事件类前的图标实现跳转
- ✅ **支持多种元素类型** - 类名、方法、变量等

## 版本兼容性

### 支持的 IntelliJ IDEA 版本

| 版本 | 构建号 | 状态 |
|------|--------|------|
| 2024.2 | 242.* | ✅ 完全支持 |
| 2024.3 | 243.* | ✅ 完全支持 |
| 2025.1 | 251.* | ✅ 完全支持 |

### 系统要求

- **Java**: JDK 21+
- **IntelliJ IDEA**: 2024.2 或更高版本
- **操作系统**: Windows, macOS, Linux

## 安装方法

### 方法一：从源码构建

1. 克隆项目：
```bash
git clone <repository-url>
cd event-jump-plugin
```

2. 构建插件：
```bash
./gradlew build
```

3. 在 IntelliJ IDEA 中安装：
   - 打开 `File` → `Settings` → `Plugins`
   - 点击 `Install Plugin from Disk...`
   - 选择 `build/distributions/` 目录下的 `.zip` 文件

### 方法二：开发模式运行

```bash
./gradlew runIde
```

## 使用方法

### 快捷键跳转

1. 选中 Spring 事件类名（如 `CreateOperateLogEvent`）
2. 按 `Ctrl+Alt+G`（Windows/Linux）或 `Cmd+Alt+G`（macOS）
3. 插件会自动跳转到对应的事件处理器方法

### 图标跳转

1. 在 Spring 事件类前会显示一个图标
2. 点击图标即可跳转到对应的事件处理器方法

## 支持的代码模式

### 事件类定义
```java
public class UserCreatedEvent extends ApplicationEvent {
    public UserCreatedEvent(Object source) {
        super(source);
    }
}
```

### 事件处理器
```java
@Component
public class UserEventHandler {
    
    @EventListener
    public void handleUserCreated(UserCreatedEvent event) {
        // 处理用户创建事件
    }
}
```

### 事件使用
```java
@Service
public class UserService {
    
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    
    public void createUser() {
        // 这里会显示跳转图标
        UserCreatedEvent event = new UserCreatedEvent(this);
        eventPublisher.publishEvent(event);
    }
}
```

## 开发信息

### 技术栈

- **语言**: Kotlin
- **构建工具**: Gradle
- **IntelliJ Platform**: 2024.2+
- **Java**: JDK 21

### 项目结构

```
src/main/kotlin/com/jack/leaning/eventjumpplugin/
├── SpringEventJumpAction.kt          # 主要跳转逻辑
├── EventJumpLineMarkerProvider.kt    # 行标记提供器
├── EventJumpLineMarkerInfo.kt       # 行标记信息
├── EventHandlersListPopupStep.kt     # 弹窗步骤（备用）
└── EventJumpService.kt               # 项目服务
```

### 构建命令

```bash
# 清理构建
./gradlew clean

# 构建插件
./gradlew build

# 运行开发环境
./gradlew runIde

# 构建发布版本
./gradlew buildPlugin
```

## 许可证

MIT License

## 贡献

欢迎提交 Issue 和 Pull Request！

## 更新日志

### 1.0.0
- 初始版本发布
- Spring 事件跳转功能
- 支持快捷键和图标跳转
- 智能事件检测和处理器匹配
- 支持 IntelliJ IDEA 2024.2+ 版本
# event-jump-plugin
