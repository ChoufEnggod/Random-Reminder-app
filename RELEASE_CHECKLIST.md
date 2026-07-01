# 第一次开源发布清单

## 仓库公开前

- [x] README 面向外部读者说明项目用途、功能、技术栈和本地开发方式。
- [x] LICENSE 已添加。
- [x] PRIVACY 已说明本地数据、权限和无联网现状。
- [x] CONTRIBUTING 已说明贡献流程和提交前检查。
- [x] CHANGELOG 已记录当前开源发布版本。
- [x] `.gitignore` 已忽略本机配置、构建产物、APK 和 AAB。
- [x] 敏感信息扫描未发现密钥、token 或签名配置。

## 发布前验证

- [x] `.\gradlew.bat testDebugUnitTest`
- [x] `.\gradlew.bat :app:compileDebugKotlin`
- [x] `.\gradlew.bat assembleDebug`
- [x] 确认 `git status --short` 只包含本次开源准备文件。

## GitHub Release

- [ ] 创建 `v1.2.0` tag。
- [ ] 发布说明引用 `CHANGELOG.md`。
- [ ] 如需附带 APK，只上传调试或内部测试用途明确的 APK，不上传密钥或签名文件。
