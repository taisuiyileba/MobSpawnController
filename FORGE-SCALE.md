# Forge 1.20.1 · 生物尺寸

需要服务端和客户端都安装包含此功能的 Forge 版 MobSpawnController。原来的规则配置通道仍是可选的，但旧版或未安装的客户端没有这套模型、视线和碰撞行为，不是受支持的缩放组合。1.21.1、Fabric 和存档格式没有被替换。

**属性：** `mobspawncontroller:generic.scale`，默认 1，范围 0.0625–16。它使用本模组自己的命名空间，不抢占 Mojang 的 `minecraft:generic.scale`。例如：

```mcfunction
/attribute @e[type=minecraft:cow,sort=nearest,limit=1] mobspawncontroller:generic.scale base set 2
```

恢复原大小把末尾改为 1。使用模组的生物属性界面则会把值作为该类**新生成**生物的基础值；不会追溯修改世界里所有旧实体。已有实体可以通过上面的命令修改。原版属性修饰符、属性数据包、NBT 保存/加载沿用 1.20.1 引擎。只改变尺寸，不额外调整血量、移动速度或玩家交互距离。

**与 1.21.1 对齐的部分：** 在年龄/变种/姿态基础上应用倍率，更新模型、实体宽高、眼高、阴影和常见骑乘偏移；睡眠固定尺寸不放大，末影龙不受影响，潜影贝有效上限为 3，并处理开壳边界与推挤。主动刷怪先用目标尺寸检查空间。对于替换整个实体渲染器或碰撞/骑乘实现的其他模组，仍需分别验证。1.20.1 没有 1.21.1 的完整 attachment API，不能保证每个扩展锚点或每个第三方模型完全相同。

## 开发验证

在本目录运行：

```bat
gradlew.bat :forge:build :common:test :forge:runGameTestServer
```

只验证客户端模型与阴影注入、且不打开窗口时，可运行 `gradlew.bat :forge:runClient -PscaleClientSmoke -x :forge:downloadAssets`。成功标志为 `MOBSPAWNCONTROLLER_SCALE_CLIENT_TRANSFORMS_OK`；这不是画面截图对比。

游戏测试代码位于 `forge/src/gameTest`，不进入发布 JAR。无界面的 GameTest 服务端使用 `forge/build/scale-gametest-world`，不使用已有玩家世界。图形端可在独立测试世界对比 0.5× / 1× / 2× 牛、幼体、潜影贝，使用 F3+B 检查碰撞/眼高，并用第二个客户端检查同步。
