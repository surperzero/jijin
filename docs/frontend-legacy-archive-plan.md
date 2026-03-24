# Legacy Frontend Archive Plan

旧前端目录：

- [`xianmu-web`](/D:/study/xianmu/xianmu-web)

默认前端目录：

- [`xianmu-web-enterprise`](/D:/study/xianmu/xianmu-web-enterprise)

## 当前策略

1. `xianmu-web-enterprise` 作为默认前端工作区。
2. CI 只校验 `xianmu-web-enterprise`。
3. `xianmu-web` 保留，用于回退参考和接口行为对照。

## 旧前端处理建议

### 阶段 1：归档

1. 禁止新增业务开发进入 `xianmu-web`。
2. 只允许读取、对照，不再作为默认启动入口。
3. 在旧目录中加入归档说明。

### 阶段 2：观测

1. 使用联调清单验证新前端核心链路。
2. 确认至少一次真实业务回归通过。
3. 确认部署环境已改为从 `xianmu-web-enterprise` 构建。

### 阶段 3：下线

满足以下条件后，可以考虑删除旧前端：

1. 新前端在生产或预发布环境稳定运行。
2. 没有任何部署脚本再引用 `xianmu-web`。
3. 团队确认不再需要旧页面做视觉或接口参考。

## 回退策略

如果新前端联调发现阻塞问题：

1. 保持 `xianmu-web` 目录不删。
2. 将部署入口临时切回旧前端。
3. 修复阻塞问题后再重新切回 `xianmu-web-enterprise`。

## 立即执行项

1. 本地启动统一使用根级 `scripts/*.ps1`。
2. 部署脚本统一改为进入 `xianmu-web-enterprise`。
3. 旧目录仅保留为归档参考。
