# Mac dmg手动安装 IDEA 2024.1 纯系统原生卸载（不装任何第三方工具，严格校对无错）
## 前置必做（缺一不可）
1. 彻底退出 IDEA
   顶部菜单栏点击 `IntelliJ IDEA` -> `退出 IntelliJ IDEA`；右键Dock图标确认无后台残留。
2. Dock移除图标
   Dock右键IDEA图标 -> 选项 -> 从Dock中移除。

## 第一步：删除主程序
1. 打开访达 Finder -> 应用程序
2. 根据版本找到对应文件：
    - 旗舰版：`IntelliJ IDEA.app`
    - 社区版：`IntelliJ IDEA Community Edition.app`
3. 将文件拖入废纸篓，暂时不清空。

## 第二步：删除用户目录下全部配置/缓存/日志（统一快捷键 `Shift+Command+G`，粘贴路径回车进入，删除对应文件夹/文件）
IDEA 2024.1 固定目录名：`IntelliJIdea2024.1`
1. 插件、自定义配置目录
   粘贴路径：`~/Library/Application Support/JetBrains/`
   删除：`IntelliJIdea2024.1` 文件夹

2. 索引、编译缓存（占用空间最大）
   粘贴路径：`~/Library/Caches/JetBrains/`
   删除：`IntelliJIdea2024.1` 文件夹

3. 运行日志目录
   粘贴路径：`~/Library/Logs/JetBrains/`
   删除：`IntelliJIdea2024.1` 文件夹

4. 软件偏好设置
   粘贴路径：`~/Library/Preferences/`
   删除两项：
    - 文件夹 `IntelliJIdea2024.1`
    - 文件 `com.jetbrains.intellij.plist`

5. 隐藏配置目录（极易遗漏）
   粘贴路径：`~/.config/JetBrains/`
   删除：`IntelliJIdea2024.1` 文件夹

## 第三步：删除系统级全局残留（可选，多用户环境建议执行）
1. 访达快捷键 `Shift+Command+G`
   路径1：`/Library/Application Support/JetBrains/`
   删除 `IntelliJIdea2024.1`（存在才删，没有跳过）
2. 路径2：`/Library/Preferences/`
   删除 `IntelliJIdea2024.1`（存在才删，没有跳过）

## 第四步：清理钥匙串激活记录（解决重装激活报错，原生工具，无需安装软件）
1. 启动台 -> 其他 -> 钥匙串访问
2. 左侧选中「登录」钥匙串
3. 右上角搜索框输入：`jetbrains`
4. 选中所有搜索出的授权、账号、许可证条目，右键删除全部。

## 第五步：收尾清理
1. 右键 Dock 废纸篓 -> 清倒废纸篓
2. 重启 Mac，卸载完成，无任何残留。

## 校对避错关键点（严格遵守防止删不干净/误删）
1. 所有目录只删除带 `2024.1` 的文件夹，不要删除整个 JetBrains 文件夹，避免删掉 PyCharm、WebStorm 等其他IDE配置；
2. `Library` 文件夹默认隐藏，必须用 `Shift+Command+G` 输入路径才能进入，直接访达看不到；
3. 区分旗舰版和社区版，两者主程序文件名不同，但残留目录名统一为 `IntelliJIdea2024.1`；
4. 若某路径下没有对应文件夹，直接跳过，不影响卸载；
5. 钥匙串清理不能省略，否则重装后会出现激活失效、许可异常。


# 结论
你电脑**只装了IDEA，没有其他JetBrains全家桶（PyCharm、CLion、GoLand等）**，那 `~/Library/Application Support/JetBrains/` 整个文件夹**完全可以全部删除**，里面所有jar、conf、版本文件夹都是IDE配置+破解补丁残留，删掉无任何负面影响。

## 1. 一键删除整条目录（终端执行）
先彻底退出IDEA，活动监视器关掉所有IntelliJ、java相关进程，再运行：
```bash
rm -rf ~/Library/Application\ Support/JetBrains
```
执行完这个目录直接清空，里面所有破解生成的jar、配置文件、2024.1文件夹全部清除。

## 2. 配套清理全套JetBrains用户残留（一次性干净）
一并执行下面全套命令，根除所有破解痕迹：
```bash
# 缓存目录
rm -rf ~/Library/Caches/JetBrains
# 偏好设置
rm -rf ~/Library/Preferences/JetBrains
# 日志
rm -rf ~/Library/Logs/JetBrains
# 隐藏补丁目录（绝大多数破解工具存放agent.jar）
rm -rf ~/.jetbrains
rm -rf ~/.config/JetBrains
```

## 3. 两个必做额外检查（只删文件夹不够）
### 1 清理vmoptions里的破解javaagent
访达进入 `/Applications/IntelliJ IDEA.app/Contents/bin`
打开 `idea64.vmoptions`，删掉所有 `-javaagent=xxx.jar` 开头的行，保存。

### 2 恢复hosts文件（屏蔽官网会导致正版激活失败）
```bash
sudo nano /etc/hosts
```
删掉所有包含 `jetbrains` 的行，`Control+O` 保存，`Control+X` 退出。

### 3 钥匙串清理
打开「钥匙串访问」，搜索 JetBrains，删除所有许可证、激活相关记录。

## 4. 删除后影响说明
删除后第一次打开IDEA：
- 之前的项目列表、界面布局、插件配置全部重置；
- 旧破解补丁彻底消失，不会再出现许可证报错、闪退；
- 等同于全新初始化IDE，后续登录正版账号/教育授权可正常激活。

## 补充：如果之后想保留配置再清理
若你舍不得现有插件/设置，可以只删 `IntelliJIdea2024.1` 文件夹，不删整个JetBrains目录：
```bash
rm -rf ~/Library/Application\ Support/JetBrains/IntelliJIdea2024.1
```
但目录里散落的破解jar、conf补丁文件还会留存，依然有激活校验报错风险，**想要彻底干净推荐直接删整个文件夹**。