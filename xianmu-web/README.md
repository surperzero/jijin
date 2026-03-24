# Legacy Frontend Notice

该目录为旧前端实现。

当前默认前端入口已切换到：

- [`../xianmu-web-enterprise`](/D:/study/xianmu/xianmu-web-enterprise)

## 规则

1. 不再作为默认本地启动目录。
2. 不再作为默认 CI 校验目录。
3. 仅用于回退参考、接口对照和历史实现检索。

如需本地启动新版前端，请使用根目录脚本：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\frontend-install.ps1
powershell -ExecutionPolicy Bypass -File .\scripts\frontend-dev.ps1
```
