# Auros Launcher 开发约定

## 版本控制

每次修改都必须纳入 Git 版本控制，不允许留下未提交的代码修改：

1. 修改前先运行 `git status` 确认工作区状态，避免混入无关文件。
2. 一次需求对应一个聚焦的提交，提交信息使用清晰的英文祈使句；只 `git add` 本次相关的文件。
3. 修改完成后必须提交并推送到 `origin main`（除非用户明确要求暂不推送）。
4. 修改完成后检查 `git status`，确保工作区干净。

## 版本号与发布

- 使用语义化版本 `MAJOR.MINOR.PATCH`，当前初始版本为 `0.0.1`。
- 用户可见的功能变更或发布新包时，更新 `app/build.gradle.kts` 中的 `versionCode`（递增）与 `versionName`。
- 正式包按 ABI 拆分（arm64-v8a、armeabi-v7a、x86、x86_64），构建命令：

```bash
JAVA_HOME="<JDK 17 路径>" ./gradlew :app:assembleRelease
```

- 发布 GitHub Release 时需同时提供各架构 APK、`SHA256SUMS.txt`，并使用 `apksigner` 验证签名；发布说明中写明版本、架构对应关系和校验信息。
- 文档、README 中涉及应用名称、版本号、仓库链接的内容需随改动同步更新。

## 代码与界面约定

- 应用名称为 **Auros Launcher**（包名保持 `com.zmszm.lightlauncher`）。
- 修改后至少编译 `:app:assembleDebug` 或 `:app:assembleRelease`；涉及界面交互的改动需在真机验证，不要只依赖静态检查。
- 界面改动优先在现有 Compose 组件和布局内完成，避免叠加不必要的全屏遮罩/模糊层导致闪烁或性能开销。
- 不要删除或覆盖用户的本地配置、密钥和未跟踪的发布产物；`keystore.properties`、`keystore/` 不提交到仓库。
